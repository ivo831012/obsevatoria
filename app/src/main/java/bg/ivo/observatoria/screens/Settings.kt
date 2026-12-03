package bg.ivo.observatoria.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.data.Alerts
import bg.ivo.observatoria.data.Planner
import bg.ivo.observatoria.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val s = app.settings
    val scope = rememberCoroutineScope()
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.store.exportAll(app.settings, app.collection.toList(), app.log.toList())
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }; true
                }.getOrDefault(false)
            }
            app.say(if (ok) "Архивът е запазен" else "Архивът не можа да се запише")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull() }
            val ok = text != null && app.importBackup(text)
            app.say(if (ok) "Всичко е възстановено" else "Този файл не е архив от Обсерватория")
        }
    }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { app.refresh() }

    var latText by remember { mutableStateOf(String.format(Locale.US, "%.4f", s.lat)) }
    var lonText by remember { mutableStateOf(String.format(Locale.US, "%.4f", s.lon)) }
    var placeText by remember { mutableStateOf(s.place) }
    var newEp by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding()
            .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 40.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.BACK, { app.pop() }, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Txt("Настройки", T.display(26.sp, FontWeight.SemiBold, pal.text))
        }

        SectionHead("Чие е небето")
        Field("Име, което да се показва при отваряне", s.ownerName, { app.update(s.copy(ownerName = it)) }, placeholder = "напр. Мартин")

        // themes
        SectionHead("Цветове")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (Palettes.presets + Palettes.custom(s.customHue)).forEach { p ->
                val sel = s.themeId == p.id && !s.redMode
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.pressable({ app.update(s.copy(themeId = p.id, redMode = false)) })) {
                    ThemeOrb(p, sel)
                    Spacer(Modifier.height(6.dp))
                    Txt(p.title, T.body(11.sp, FontWeight.Bold, if (sel) pal.text else pal.textFaint))
                }
            }
        }
        if (s.themeId == "custom" && !s.redMode) {
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HueRing(s.customHue) { app.update(s.copy(customHue = it)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow("Нощно червено", "Пази тъмната адаптация на очите до телескопа", s.redMode, Color(0xFFFF4A3A)) {
            app.update(s.copy(redMode = it))
        }

        // telescope
        SectionHead("Телескоп")
        Glass(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Txt("Отвор", T.body(13.sp, FontWeight.SemiBold, pal.textDim), Modifier.weight(1f))
                    Txt("${s.aperture} мм", T.display(18.sp, FontWeight.Normal, pal.text))
                }
                StarSlider(s.aperture.toFloat(), 50f..400f, { app.update(s.copy(aperture = (it / 5).roundToInt() * 5)) })
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Txt("Фокусно разстояние", T.body(13.sp, FontWeight.SemiBold, pal.textDim), Modifier.weight(1f))
                    Txt("${s.focal} мм", T.display(18.sp, FontWeight.Normal, pal.text))
                }
                StarSlider(s.focal.toFloat(), 300f..3000f, { app.update(s.copy(focal = (it / 10).roundToInt() * 10)) })
                Spacer(Modifier.height(14.dp))
                Txt("Окуляри", T.body(13.sp, FontWeight.SemiBold, pal.textDim))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.eyepieces.sortedDescending().forEach { ep ->
                        StarChip("$ep мм, ${s.focal / ep}×  ✕", true, { app.update(s.copy(eyepieces = s.eyepieces - ep)) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Field("Нов окуляр, мм", newEp, { newEp = it.filter { c -> c.isDigit() } }, Modifier.weight(1f), numeric = true, placeholder = "напр. 6")
                    Spacer(Modifier.width(10.dp))
                    LensButton(Ico.PLUS, {
                        val v = newEp.toIntOrNull()
                        if (v != null && v in 2..60 && v !in s.eyepieces) { app.update(s.copy(eyepieces = s.eyepieces + v)); newEp = "" }
                    }, size = 54.dp, filled = true)
                }
                Spacer(Modifier.height(14.dp))
                val lim = Planner.limitingMag(s.aperture)
                Txt(
                    "Вижда звезди до величина ${String.format(Locale("bg"), "%.1f", lim)}. Полезно увеличение до около ${s.aperture * 2}×. Светлосила f/${String.format(Locale("bg"), "%.1f", s.focal.toDouble() / s.aperture)}.",
                    T.body(13.sp, FontWeight.Medium, pal.textFaint)
                )
            }
        }

        // location
        SectionHead("Място")
        ToggleRow("Местоположение от телефона", "Обновява се при всяко отваряне", s.useGps, pal.accent) {
            app.update(s.copy(useGps = it))
            if (it) locPerm.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
        }
        Spacer(Modifier.height(12.dp))
        if (s.useGps) {
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Ico.PIN, pal.accent, 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(s.place, T.display(16.sp, FontWeight.SemiBold, pal.text))
                        Txt(String.format(Locale.US, "%.3f°, %.3f°", s.lat, s.lon), T.body(12.sp, FontWeight.Medium, pal.textDim))
                    }
                    LensButton(Ico.REFRESH, { app.refresh() }, size = 42.dp)
                }
            }
        } else {
            Field("Име на мястото", placeText, { placeText = it })
            Spacer(Modifier.height(10.dp))
            Row {
                Field("Ширина", latText, { latText = it }, Modifier.weight(1f), numeric = true)
                Spacer(Modifier.width(10.dp))
                Field("Дължина", lonText, { lonText = it }, Modifier.weight(1f), numeric = true)
            }
            Spacer(Modifier.height(12.dp))
            OrbitButton("Запази мястото", {
                val la = latText.replace(',', '.').toDoubleOrNull(); val lo = lonText.replace(',', '.').toDoubleOrNull()
                if (la != null && lo != null && abs(la) <= 90 && abs(lo) <= 180) {
                    app.update(s.copy(lat = la, lon = lo, place = placeText.ifBlank { "Моето място" }))
                    app.refresh(locate = false); app.say("Мястото е запазено")
                } else app.say("Провери координатите")
            }, Modifier.fillMaxWidth(), primary = false, ico = Ico.PIN)
        }

        // notifications
        SectionHead("Известия")
        ToggleRow("Кажи ми, когато нощта е ясна", "Проверява прогнозата всяка вечер около 17:30", s.notify, pal.good) {
            app.update(s.copy(notify = it))
            Alerts.schedule(ctx)
            if (it && Build.VERSION.SDK_INT >= 33) notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        // backup
        SectionHead("Архив")
        Txt("Един файл с цялата колекция, снимките и дневника. Пази го в Google Drive и при нов телефон само го зареди.",
            T.body(13.sp, FontWeight.Medium, pal.textDim))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OrbitButton("Запази архив", { exportLauncher.launch("observatoria-${fmtDateYear(System.currentTimeMillis()).replace(' ', '-')}.json") },
                Modifier.weight(1f), ico = Ico.DOWN)
            OrbitButton("Зареди", { importLauncher.launch(arrayOf("application/json", "*/*")) }, Modifier.weight(1f), primary = false, ico = Ico.UP)
        }

        // updates
        SectionHead("Обновления")
        if (app.update != null) UpdateBanner()
        else OrbitButton("Провери за нова версия", { app.checkUpdate(manual = true) }, Modifier.fillMaxWidth(), primary = false, ico = Ico.REFRESH)
        Spacer(Modifier.height(8.dp))
        Txt("Приложението проверява само при всяко отваряне. Сега си на версия $version.", T.body(12.sp, FontWeight.Medium, pal.textFaint))

        Spacer(Modifier.height(40.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt("Обсерватория", T.display(16.sp, FontWeight.SemiBold, pal.text))
            Spacer(Modifier.height(4.dp))
            Txt("Разработено от Ивайло Анастасов", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
            Txt("версия $version", T.body(11.sp, FontWeight.Medium, pal.textFaint))
        }
    }
}

@Composable
private fun ThemeOrb(p: Palette, selected: Boolean) {
    val pal = LocalPalette.current
    val sc by animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = 0.5f), label = "orb")
    Canvas(Modifier.size(60.dp)) {
        val r = size.minDimension / 2 * 0.78f * sc
        val c = center
        if (selected) drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.6f), Color.Transparent), c, r * 1.5f), r * 1.5f, c)
        drawCircle(Brush.radialGradient(listOf(p.nebulaA, p.bg1, p.bg0), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f), r, c)
        drawCircle(Brush.radialGradient(listOf(p.nebulaB.copy(alpha = 0.8f), Color.Transparent), c + Offset(r * 0.4f, r * 0.3f), r * 0.8f), r * 0.8f, c + Offset(r * 0.4f, r * 0.3f))
        drawCircle(p.accent, r * 0.16f, c + Offset(-r * 0.2f, r * 0.1f))
        drawCircle(p.accent2, r * 0.09f, c + Offset(r * 0.35f, -r * 0.35f))
        drawCircle(if (selected) pal.text else p.glassEdge, r, c, style = Stroke(if (selected) 2.5.dp.toPx() else 1.dp.toPx()))
    }
}

@Composable
private fun HueRing(hue: Float, onChange: (Float) -> Unit) {
    val pal = LocalPalette.current
    val cb by rememberUpdatedState(onChange)
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                fun set(p: Offset) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val a = (atan2(p.y - c.y, p.x - c.x) * 180 / PI).toFloat()
                    cb(((a + 360f) % 360f))
                }
                awaitEachGesture {
                    val d = awaitFirstDown(); set(d.position)
                    drag(d.id) { ch -> set(ch.position); ch.consume() }
                }
            }
        ) {
            val sw = 22.dp.toPx()
            val r = size.minDimension / 2 - sw
            drawCircle(Brush.sweepGradient(List(13) { Color.hsv((it * 30f) % 360f, 0.55f, 1f) }, center), r, center, style = Stroke(sw))
            val a = hue * PI.toFloat() / 180f
            val k = center + Offset(cos(a) * r, sin(a) * r)
            drawCircle(Color.hsv(hue, 0.55f, 1f), sw * 0.75f, k)
            drawCircle(Color.White, sw * 0.75f, k, style = Stroke(3.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt("Твой цвят", T.display(15.sp, FontWeight.SemiBold, pal.text))
            Txt("плъзни по кръга", T.body(12.sp, FontWeight.Medium, pal.textDim))
        }
    }
}

@Composable
fun ToggleRow(title: String, sub: String, value: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    val pal = LocalPalette.current
    val k by animateFloatAsState(if (value) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "tg")
    Glass(Modifier.fillMaxWidth().pressable({ onChange(!value) }, pressedScale = 0.98f), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(title, T.body(15.sp, FontWeight.Bold, pal.text))
                Txt(sub, T.body(12.sp, FontWeight.Medium, pal.textDim))
            }
            Spacer(Modifier.width(12.dp))
            Canvas(Modifier.size(58.dp, 32.dp)) {
                val h = size.height
                val cr = androidx.compose.ui.geometry.CornerRadius(h / 2)
                drawRoundRect(androidx.compose.ui.graphics.lerp(pal.glass, color.copy(alpha = 0.85f), k), cornerRadius = cr)
                drawRoundRect(androidx.compose.ui.graphics.lerp(pal.glassEdge, color, k), cornerRadius = cr, style = Stroke(1.dp.toPx()))
                val x = h / 2 + (size.width - h) * k
                val c = Offset(x, h / 2)
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f * k), Color.Transparent), c, h), h, c)
                drawCircle(pal.text, h * 0.36f, c)
                drawCircle(androidx.compose.ui.graphics.lerp(pal.bg1, color, k), h * 0.16f, c)
            }
        }
    }
}
