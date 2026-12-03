package bg.ivo.observatoria

import android.content.Context
import android.location.Geocoder
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.astro.Observer
import bg.ivo.observatoria.astro.SatPass
import bg.ivo.observatoria.data.*
import bg.ivo.observatoria.screens.*
import bg.ivo.observatoria.ui.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class Tab(val title: String, val ico: Ico) {
    TONIGHT("Нощта", Ico.MOON), SKY("Небе", Ico.SKY), TARGETS("Цели", Ico.TARGET),
    COLLECTION("Колекция", Ico.ROCK), LOG("Дневник", Ico.BOOK)
}

sealed class Route {
    object Settings : Route()
    object Showers : Route()
    data class Meteor(val id: String) : Route()
    data class EditMeteor(val id: String?) : Route()
    data class Target(val id: String) : Route()
    data class EditLog(val id: String?, val target: String? = null) : Route()
}

class AppState(val ctx: Context, private val scope: CoroutineScope) {
    val store = Store(ctx)
    var settings by mutableStateOf(store.loadSettings())
        private set
    val collection = mutableStateListOf<Meteorite>().apply { addAll(store.loadCollection()) }
    val log = mutableStateListOf<LogEntry>().apply { addAll(store.loadLog()) }
    var forecast by mutableStateOf(Net.cachedForecast(store))
    var tonight by mutableStateOf<Tonight?>(null)
    var passes by mutableStateOf<List<SatPass>>(emptyList())
    var loading by mutableStateOf(false)
    var toast by mutableStateOf<String?>(null)
    var immersive by mutableStateOf(false)
    var update by mutableStateOf<UpdateInfo?>(null)
    var updProgress by mutableStateOf<Float?>(null)
    private var tle: String? = store.readText("iss.json")?.let { runCatching { org.json.JSONObject(it).optString("tle") }.getOrNull() }

    var tab by mutableStateOf(Tab.TONIGHT)
    val stack = mutableStateListOf<Route>()

    val observer: Observer get() = Observer(settings.lat, settings.lon, settings.place)

    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }

    fun say(msg: String) {
        toast = msg
        scope.launch { delay(2600); if (toast == msg) toast = null }
    }

    fun update(s: Settings, recalc: Boolean = false) {
        val old = settings
        settings = s
        store.saveSettings(s)
        if (recalc || old.lat != s.lat || old.lon != s.lon || old.aperture != s.aperture || old.focal != s.focal || old.eyepieces != s.eyepieces) recompute()
    }

    fun recompute() {
        val o = observer; val s = settings; val fc = forecast; val tl = tle
        scope.launch {
            val now = System.currentTimeMillis()
            val t = withContext(Dispatchers.Default) { runCatching { Planner.compute(o, now, fc, s.aperture, s.focal, s.eyepieces) }.getOrNull() }
            if (t != null) tonight = t
            val p = withContext(Dispatchers.Default) { runCatching { Planner.issPasses(tl, o, now) }.getOrDefault(emptyList()) }
            passes = p
        }
    }

    fun refresh(locate: Boolean = true) {
        if (loading) return
        loading = true
        scope.launch {
            if (locate && settings.useGps && Geo.hasPermission(ctx)) {
                val loc = runCatching { Geo.locate(ctx) }.getOrNull()
                if (loc != null) {
                    val name = withContext(Dispatchers.IO) {
                        runCatching {
                            @Suppress("DEPRECATION")
                            Geocoder(ctx, Locale("bg")).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                                ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
                        }.getOrNull()
                    } ?: "Тук"
                    settings = settings.copy(lat = loc.latitude, lon = loc.longitude, place = name)
                    store.saveSettings(settings)
                }
            }
            val fc = Net.forecast(settings.lat, settings.lon, store)
            if (fc != null) forecast = fc else say("Няма връзка — показвам последната прогноза")
            tle = Net.issTle(store) ?: tle
            loading = false
            recompute()
        }
    }

    fun saveMeteorite(m: Meteorite) {
        val i = collection.indexOfFirst { it.id == m.id }
        if (i >= 0) collection[i] = m else collection.add(0, m)
        store.saveCollection(collection.toList())
    }

    fun deleteMeteorite(id: String) {
        val m = collection.firstOrNull { it.id == id } ?: return
        (m.allPhotos + listOfNotNull(m.certPhoto)).forEach { store.deletePhoto(it) }
        collection.remove(m)
        store.saveCollection(collection.toList())
    }

    fun saveLog(e: LogEntry) {
        val i = log.indexOfFirst { it.id == e.id }
        if (i >= 0) log[i] = e else log.add(0, e)
        log.sortByDescending { it.time }
        store.saveLog(log.toList())
    }

    fun deleteLog(id: String) {
        log.removeAll { it.id == id }
        store.saveLog(log.toList())
    }

    fun checkUpdate(manual: Boolean = false) {
        scope.launch {
            val u = Updater.check(ctx)
            update = u
            if (manual) say(if (u != null) "Има нова версия ${u.version}" else "Имаш най-новата версия")
        }
    }

    fun installUpdate() {
        val u = update ?: return
        if (updProgress != null) return
        if (!Updater.canInstall(ctx)) {
            say("Разреши инсталиране от Обсерватория и натисни пак")
            Updater.openInstallPermission(ctx); return
        }
        updProgress = 0f
        scope.launch {
            val f = Updater.download(ctx, u) { updProgress = it }
            updProgress = null
            if (f != null) Updater.install(ctx, f) else say("Свалянето не успя — провери интернета")
        }
    }

    fun importBackup(text: String): Boolean {
        val imp = store.importAll(text) ?: return false
        collection.clear(); collection.addAll(imp.collection)
        log.clear(); log.addAll(imp.log.sortedByDescending { it.time })
        store.saveCollection(collection.toList()); store.saveLog(log.toList())
        update(imp.settings, recalc = true)
        return true
    }
}

val LocalApp = staticCompositionLocalOf<AppState> { error("no app") }

@Composable
fun App() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = remember { AppState(ctx.applicationContext, scope) }
    val tilt = rememberTilt()
    val pal = Palettes.of(app.settings.themeId, app.settings.customHue, app.settings.redMode)
    var introDone by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { app.refresh() }
    LaunchedEffect(Unit) {
        app.recompute()
        runCatching { Alerts.schedule(ctx) }
        app.checkUpdate()
        val perms = buildList {
            if (app.settings.useGps && !Geo.hasPermission(ctx)) {
                add(android.Manifest.permission.ACCESS_FINE_LOCATION); add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (android.os.Build.VERSION.SDK_INT >= 33 && app.settings.notify &&
                ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray()) else app.refresh()
    }
    // recompute every 10 minutes so "now" stays fresh
    LaunchedEffect(Unit) { while (true) { delay(600_000); app.recompute() } }

    BackHandler(enabled = app.stack.isNotEmpty()) { app.pop() }
    BackHandler(enabled = app.stack.isEmpty() && app.tab != Tab.TONIGHT) { app.tab = Tab.TONIGHT }

    CompositionLocalProvider(LocalPalette provides pal, LocalTilt provides tilt, LocalApp provides app) {
        Box(Modifier.fillMaxSize().background(pal.bg0)) {
            SpaceBackground()

            AnimatedContent(
                targetState = app.tab,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (fadeIn(tween(380)) + slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 6 * dir } +
                            scaleIn(tween(420), initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(220)) + slideOutHorizontally(tween(300)) { -it / 8 * dir })
                },
                label = "tabs"
            ) { tab ->
                when (tab) {
                    Tab.TONIGHT -> TonightScreen()
                    Tab.SKY -> SkyScreen()
                    Tab.TARGETS -> TargetsScreen()
                    Tab.COLLECTION -> CollectionScreen()
                    Tab.LOG -> LogScreen()
                }
            }

            val hideDock = app.tab == Tab.SKY && app.stack.isEmpty()
            AnimatedVisibility(
                visible = app.stack.isEmpty() && !app.immersive,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) { Dock(app.tab, compact = hideDock) { app.tab = it } }

            // pushed screens
            AnimatedContent(
                targetState = app.stack.lastOrNull(),
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 5 } + scaleIn(tween(420), 0.94f)) togetherWith
                            (fadeOut(tween(220)) + scaleOut(tween(260), 0.96f))
                },
                label = "stack"
            ) { r ->
                if (r != null) {
                    Box(Modifier.fillMaxSize().background(pal.bg0.copy(alpha = 0.55f)).clickable(remember { MutableInteractionSource() }, null) {}) {
                        SpaceBackground(Modifier.alpha(0.9f))
                        when (r) {
                            is Route.Settings -> SettingsScreen()
                            is Route.Showers -> ShowersScreen()
                            is Route.Meteor -> MeteorScreen(r.id)
                            is Route.EditMeteor -> EditMeteorScreen(r.id)
                            is Route.Target -> TargetScreen(r.id)
                            is Route.EditLog -> EditLogScreen(r.id, r.target)
                        }
                    }
                }
            }

            Toast(app.toast, Modifier.align(Alignment.TopCenter))

            if (!introDone) Intro { introDone = true }
        }
    }
}

@Composable
fun Dock(current: Tab, compact: Boolean, onSelect: (Tab) -> Unit) {
    val pal = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val idx by animateFloatAsState(current.ordinal.toFloat(), spring(dampingRatio = 0.62f, stiffness = 260f), label = "dock")
    val tabs = Tab.values()
    Box(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(if (compact) 64.dp else 74.dp)
            .drawBehind {
                val cr = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                drawRoundRect(Brush.verticalGradient(listOf(pal.bg1.copy(alpha = 0.92f), pal.bg0.copy(alpha = 0.96f))), cornerRadius = cr)
                drawRoundRect(Brush.horizontalGradient(listOf(pal.glassEdge, pal.accent.copy(alpha = 0.35f), pal.glassEdge)), cornerRadius = cr,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                val slot = size.width / tabs.size
                val cx = slot * (idx + 0.5f)
                val c = Offset(cx, size.height * 0.42f)
                drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.55f), pal.accent2.copy(alpha = 0.15f), Color.Transparent), c, size.height * 0.75f),
                    size.height * 0.75f, c)
                drawLine(Brush.horizontalGradient(listOf(Color.Transparent, pal.accent, Color.Transparent), cx - slot * 0.3f, cx + slot * 0.3f),
                    Offset(cx - slot * 0.22f, size.height - 3.dp.toPx()), Offset(cx + slot * 0.22f, size.height - 3.dp.toPx()), 2.5.dp.toPx())
            }
    ) {
        Row(Modifier.fillMaxSize()) {
            tabs.forEach { t ->
                val sel = t == current
                val sc by animateFloatAsState(if (sel) 1.18f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "s")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, null) {
                            if (!sel) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(t) }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Glyph(t.ico, if (sel) pal.text else pal.textFaint, 24.dp, Modifier.scale(sc))
                    if (!compact) {
                        Spacer(Modifier.height(5.dp))
                        Txt(t.title, T.body(10.sp, FontWeight.Bold, if (sel) pal.text else pal.textFaint))
                    }
                }
            }
        }
    }
}

@Composable
fun Toast(msg: String?, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    AnimatedVisibility(msg != null, modifier.statusBarsPadding().padding(top = 12.dp),
        enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
        var last by remember { mutableStateOf("") }
        if (msg != null) last = msg
        Box(
            Modifier
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(pal.bg1.copy(alpha = 0.96f))
                .border(1.dp, pal.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) { Txt(last, T.body(14.sp, FontWeight.SemiBold, pal.text)) }
    }
}

/** Opening animation: telescope iris blades open onto the sky. */
@Composable
fun Intro(onDone: () -> Unit) {
    val pal = LocalPalette.current
    val app = LocalApp.current
    val open = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val textA = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { textA.animateTo(1f, tween(700, 150)) }
        delay(500)
        open.animateTo(1f, tween(1300, easing = CubicBezierEasing(0.7f, 0f, 0.2f, 1f)))
        fade.animateTo(0f, tween(350))
        onDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .alpha(fade.value)
            .clickable(remember { MutableInteractionSource() }, null) { onDone() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val maxR = size.maxDimension
            val hole = (size.minDimension * 0.06f) + open.value * maxR
            val blades = 9
            for (i in 0 until blades) {
                val base = i * 360f / blades + open.value * 70f
                rotate(base, c) {
                    val p = Path().apply {
                        moveTo(c.x + hole, c.y)
                        lineTo(c.x + maxR * 2, c.y - maxR * 0.2f)
                        lineTo(c.x + maxR * 2, c.y + maxR * 1.6f)
                        lineTo(c.x + hole * cos(0.72f), c.y + hole * sin(0.72f))
                        close()
                    }
                    drawPath(p, Brush.linearGradient(listOf(Color(0xFF15141F), Color(0xFF07070C)), c, c + Offset(maxR, maxR)))
                    drawLine(pal.accent.copy(alpha = 0.35f * (1 - open.value)), Offset(c.x + hole, c.y),
                        Offset(c.x + maxR * 2, c.y - maxR * 0.2f), 1.5f)
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color.Transparent, pal.accent.copy(alpha = 0.4f * (1 - open.value)), Color.Transparent),
                c, hole * 1.3f + 1f), hole * 1.3f + 1f, c)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 90.dp).alpha(textA.value * (1 - open.value * 0.9f)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt("ОБСЕРВАТОРИЯ", T.display(26.sp, FontWeight.Bold, Color.White))
            Spacer(Modifier.height(8.dp))
            val who = app.settings.ownerName
            Txt(if (who.isBlank()) "небето тази нощ" else "небето на $who", T.label(11.sp, pal.accent))
        }
    }
}
