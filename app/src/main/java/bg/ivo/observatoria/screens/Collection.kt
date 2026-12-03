package bg.ivo.observatoria.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.data.Meteorite
import bg.ivo.observatoria.data.MetCatalog
import bg.ivo.observatoria.data.MetClasses
import bg.ivo.observatoria.data.MetRec
import bg.ivo.observatoria.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.*
import kotlin.random.Random

@Composable
fun rememberPhoto(name: String?): ImageBitmap? {
    val app = LocalApp.current
    var img by remember(name) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(name) {
        if (name == null) return@LaunchedEffect
        img = withContext(Dispatchers.IO) {
            runCatching {
                val f = app.store.photoFile(name)
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                var s = 1
                while (o.outWidth / s > 1200) s *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
            }.getOrNull()
        }
    }
    return img
}

fun redFilter(): ColorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0.33f, 0.5f, 0.17f, 0f, 0f,
    0f, 0f, 0f, 0f, 0f,
    0f, 0f, 0f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f
)))

/** Procedural meteorite (used when there is no photo). */
@Composable
fun RockArt(seed: String, modifier: Modifier = Modifier, iron: Boolean = false) {
    val pal = LocalPalette.current
    Canvas(modifier) {
        val rnd = Random(seed.hashCode())
        val c = center
        val r = size.minDimension * 0.34f
        val path = Path()
        val n = 11
        for (i in 0 until n) {
            val a = i * 2 * PI / n
            val k = 0.78f + rnd.nextFloat() * 0.3f
            val p = c + Offset((cos(a) * r * k * 1.15f).toFloat(), (sin(a) * r * k).toFloat())
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        path.close()
        val base = if (pal.isRed) pal.accent.copy(alpha = 0.6f) else if (iron) Color(0xFF8C8E96) else Color(0xFF5A4A40)
        drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.25f), Color.Transparent), c, r * 2.2f), r * 2.2f, c)
        drawPath(path, Brush.radialGradient(listOf(base.copy(red = min(1f, base.red * 1.6f), green = min(1f, base.green * 1.6f), blue = min(1f, base.blue * 1.6f)), base, Color(0xFF16110F)),
            c - Offset(r * 0.4f, r * 0.5f), r * 1.8f))
        // fusion crust thumbprints
        repeat(7) {
            val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 1.3f, (rnd.nextFloat() - 0.5f) * r * 1.1f)
            val rr = r * (0.08f + rnd.nextFloat() * 0.12f)
            drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), p + Offset(rr * 0.2f, rr * 0.2f), rr), rr, p)
            drawArc(Color.White.copy(alpha = 0.12f), 200f, 100f, false, p - Offset(rr, rr), androidx.compose.ui.geometry.Size(rr * 2, rr * 2), style = Stroke(1.5f))
        }
        drawPath(path, Color.White.copy(alpha = 0.1f), style = Stroke(1.5f))
    }
}

@Composable
fun CollectionScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val list = app.collection
    val total = list.sumOf { it.weight }
    var globe by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp)) {
            ScreenTitle("Метеорити", "Колекция") {
                LensButton(if (globe) Ico.GRID else Ico.GLOBE, { globe = !globe }, size = 44.dp)
                Spacer(Modifier.width(10.dp))
                LensButton(Ico.PLUS, { app.push(Route.EditMeteor(null)) }, size = 52.dp, filled = true)
            }
        }
        AnimatedContent(globe, Modifier.weight(1f), transitionSpec = {
            (fadeIn(tween(400)) + androidx.compose.animation.scaleIn(tween(500), 0.85f)) togetherWith fadeOut(tween(200))
        }, label = "globe") { g ->
            if (g) {
                Column(Modifier.fillMaxSize().padding(bottom = 110.dp)) {
                    GlobeView(list, Modifier.fillMaxWidth().weight(1f)) { app.push(Route.Meteor(it)) }
                    val noPlace = list.count { it.lat == null }
                    Txt(
                        "Ярките точки са твоите метеорити, бледите — всички известни находки на Земята." +
                                if (noPlace > 0) " $noPlace без място: избери ги от световния каталог при редакция." else "",
                        T.body(13.sp, FontWeight.Medium, pal.textDim), Modifier.padding(horizontal = 24.dp),
                        align = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else LazyVerticalGrid(
                GridCells.Fixed(2),
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 130.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (list.isNotEmpty()) item(span = { GridItemSpan(2) }) {
                    Glass(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                        Row {
                            Stat("Броя", list.size.toString(), Modifier.weight(1f))
                            Stat("Общо тегло", fmtWeight(total), Modifier.weight(1f))
                            Stat("Класове", list.map { it.type }.distinct().size.toString(), Modifier.weight(1f))
                        }
                    }
                }
                if (list.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            RockArt("empty", Modifier.size(200.dp))
                            Txt("Тук ще е витрината", T.display(20.sp, FontWeight.SemiBold, pal.text))
                            Spacer(Modifier.height(8.dp))
                            Txt("Снимай всеки метеорит и го намери в световния каталог — класът, годината и мястото се попълват сами.",
                                T.body(14.sp, FontWeight.Medium, pal.textDim), align = androidx.compose.ui.text.style.TextAlign.Center)
                            Spacer(Modifier.height(22.dp))
                            OrbitButton("Добави първия метеорит", { app.push(Route.EditMeteor(null)) }, ico = Ico.CAMERA)
                        }
                    }
                }
                items(list, key = { it.id }) { m -> Exhibit(m) { app.push(Route.Meteor(m.id)) } }
            }
        }
    }
}

@Composable
fun MeteorScreen(id: String) {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val m = app.collection.firstOrNull { it.id == id }
    if (m == null) { LaunchedEffect(Unit) { app.pop() }; return }
    val photos = m.allPhotos
    var idx by remember { mutableStateOf(0) }
    val img = rememberPhoto(photos.getOrNull(idx.coerceAtMost(photos.lastIndex.coerceAtLeast(0))))
    var flipped by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, spring(dampingRatio = 0.7f, stiffness = 120f), label = "flip")
    var armed by remember { mutableStateOf(false) }
    var showClass by remember { mutableStateOf(false) }
    var making by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val inf = rememberInfiniteTransition(label = "vitrine")
    val sway by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sw")
    val iron = m.type in listOf("Железен", "Палазит", "Мезосидерит")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 60.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.BACK, { app.pop() }, size = 44.dp)
            Spacer(Modifier.weight(1f))
            LensButton(Ico.EDIT, { app.push(Route.EditMeteor(m.id)) }, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            LensButton(Ico.TRASH, {
                if (armed) { app.deleteMeteorite(m.id); app.say("Изтрито"); app.pop() }
                else { armed = true; app.say("Натисни пак, за да изтриеш"); scope.launch { delay(3000); armed = false } }
            }, size = 44.dp, tint = if (armed) pal.bad else null, filled = armed)
        }
        Spacer(Modifier.height(10.dp))
        // vitrine with spotlight
        Box(
            Modifier
                .fillMaxWidth()
                .height(380.dp)
                .drawBehind {
                    val top = Offset(size.width / 2 + sway * 30f, -40f)
                    val cone = Path().apply {
                        moveTo(top.x - 30f, top.y); lineTo(top.x + 30f, top.y)
                        lineTo(size.width * 0.95f, size.height); lineTo(size.width * 0.05f, size.height); close()
                    }
                    drawPath(cone, Brush.verticalGradient(listOf(pal.text.copy(alpha = 0.16f), pal.accent.copy(alpha = 0.05f), Color.Transparent)))
                    drawOval(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.35f), Color.Transparent), Offset(size.width / 2, size.height - 20f), size.width * 0.45f),
                        Offset(size.width * 0.1f, size.height - 60f), androidx.compose.ui.geometry.Size(size.width * 0.8f, 80f))
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(260.dp, 330.dp)
                    .graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                    .pressable({ flipped = !flipped }, pressedScale = 0.97f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(pal.bg1, pal.bg0)))
                    .border(1.5.dp, Brush.linearGradient(listOf(pal.accent, pal.accent2.copy(alpha = 0.3f), pal.accent)), RoundedCornerShape(28.dp))
            ) {
                if (rot <= 90f) {
                    if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (pal.isRed) redFilter() else null)
                    else RockArt(m.id, Modifier.fillMaxSize(), iron = iron)
                    Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) { Glyph(Ico.FLIP, pal.text.copy(alpha = 0.7f), 22.dp) }
                } else {
                    Column(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Eyebrow("Етикет на витрината")
                        Stat("Клас", listOf(m.type, m.cls).filter { it.isNotBlank() }.distinct().joinToString(", "))
                        Stat("Тегло", if (m.weight > 0) fmtWeight(m.weight) else "—")
                        Stat(if (m.fall) "Паднал" else "Намерен", m.date.ifBlank { "—" })
                        Stat("Място", m.origin.ifBlank { "—" })
                    }
                }
            }
        }
        if (photos.size > 1) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                photos.forEachIndexed { i, p -> Thumb(p, i == idx, Modifier.pressable({ idx = i; flipped = false })) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Txt(m.name.ifBlank { "Без име" }, T.display(28.sp, FontWeight.SemiBold, pal.text))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StarChip(listOf(m.type, m.cls).filter { it.isNotBlank() }.distinct().joinToString(", "), showClass, { showClass = !showClass })
        }
        androidx.compose.animation.AnimatedVisibility(showClass) {
            ClassCard(m.type, m.cls, Modifier.padding(top = 12.dp))
        }

        // compared with the whole find
        if (m.catMass > 0 && m.weight > 0) {
            SectionHead("Колко е от цялата находка")
            Glass(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val share = m.weight / m.catMass
                    Canvas(Modifier.size(110.dp)) {
                        val big = size.minDimension / 2 * 0.9f
                        drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.55f), pal.accent.copy(alpha = 0.12f)), center, big), big, center)
                        val small = max(2.5f * density, big * sqrt(share.toFloat()))
                        val p = center + Offset(big * 0.35f, -big * 0.3f)
                        drawCircle(Brush.radialGradient(listOf(Color.White, pal.accent2), p, small * 1.4f), small, p)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Txt("Цялата находка ${m.catName}: ${fmtWeight(m.catMass)}", T.body(14.sp, FontWeight.SemiBold, pal.text))
                        Spacer(Modifier.height(6.dp))
                        val pct = share * 100
                        Txt(
                            if (pct >= 0.01) "Твоето парче е ${String.format(java.util.Locale("bg"), "%.2f", pct)}% от нея."
                            else "Твоето парче е 1 на ${String.format(java.util.Locale("bg"), "%,.0f", 1 / share)} части от нея.",
                            T.body(14.sp, FontWeight.Medium, pal.textDim)
                        )
                    }
                }
            }
        }

        if (m.lat != null && m.lon != null) {
            SectionHead("Откъде е")
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(8.dp)) {
                GlobeView(listOf(m), Modifier.fillMaxWidth().height(240.dp)) { }
            }
        }

        if (m.price > 0 || m.seller.isNotBlank() || m.bought.isNotBlank() || m.certificate) {
            SectionHead("Произход на парчето")
            Glass(Modifier.fillMaxWidth()) {
                Column {
                    Row {
                        Stat("Цена", if (m.price > 0) String.format(java.util.Locale("bg"), "%.2f €", m.price) else "—", Modifier.weight(1f))
                        Stat("Купено", m.bought.ifBlank { "—" }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    Row {
                        Stat("От", m.seller.ifBlank { "—" }, Modifier.weight(1f))
                        Stat("Сертификат", if (m.certificate) "Има" else "Няма", Modifier.weight(1f), color = if (m.certificate) pal.good else null)
                    }
                    if (m.certPhoto != null) {
                        Spacer(Modifier.height(12.dp))
                        Thumb(m.certPhoto, false, Modifier.size(90.dp))
                    }
                }
            }
        }

        if (m.notes.isNotBlank()) {
            SectionHead("Бележки")
            Glass(Modifier.fillMaxWidth()) { Txt(m.notes, T.body(15.sp, FontWeight.Normal, pal.text)) }
        }

        Spacer(Modifier.height(24.dp))
        OrbitButton(if (making) "Подготвям етикета…" else "Етикет с QR код за витрината", {
            if (making) return@OrbitButton
            making = true
            scope.launch {
                val f = withContext(Dispatchers.IO) {
                    runCatching { makeLabel(ctx, m, app.settings.ownerName, m.photo?.let { app.store.photoFile(it) }) }.getOrNull()
                }
                making = false
                if (f != null) shareFile(ctx, f, "image/png", "Етикет за ${m.name}") else app.say("Етикетът не се получи")
            }
        }, Modifier.fillMaxWidth(), ico = Ico.LABEL)
        if (m.catName.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OrbitButton("Виж в Метеоритния бюлетин", {
                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(MetCatalog.metBullUrl(m.catName)))) }
            }, Modifier.fillMaxWidth(), primary = false, ico = Ico.LINK)
        }
        Spacer(Modifier.height(14.dp))
        Txt("Докосни витрината, за да я обърнеш.", T.body(12.sp, FontWeight.Medium, pal.textFaint))
    }
}

@Composable
fun Thumb(name: String, selected: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val img = rememberPhoto(name)
    Box(
        modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(pal.glass)
            .border(if (selected) 2.dp else 1.dp, if (selected) pal.accent else pal.glassEdge, RoundedCornerShape(16.dp))
    ) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (pal.isRed) redFilter() else null)
    }
}

@Composable
fun ClassCard(type: String, cls: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val g = MetClasses.group(type)
    val sub = MetClasses.subOf(type, cls)
    val pet = Regex("(\\d)").find(cls)?.value?.toIntOrNull()
    Glass(modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CutSurface(MetClasses.cutOf(type, cls), Modifier.size(120.dp), seed = (type + cls).hashCode())
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Txt(sub?.title ?: type, T.display(16.sp, FontWeight.SemiBold, pal.text))
                    Spacer(Modifier.height(4.dp))
                    Txt("Така изглежда отрязан и полиран.", T.body(12.sp, FontWeight.Medium, pal.textFaint))
                }
            }
            Spacer(Modifier.height(12.dp))
            if (g != null) Txt(g.about, T.body(14.sp, FontWeight.Normal, pal.text))
            if (sub != null) { Spacer(Modifier.height(8.dp)); Txt(sub.about, T.body(14.sp, FontWeight.Medium, pal.textDim)) }
            if (g?.petrologic == true && pet != null) {
                MetClasses.petrologicInfo[pet]?.let { Spacer(Modifier.height(8.dp)); Txt("Тип $it.", T.body(13.sp, FontWeight.Medium, pal.textDim)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditMeteorScreen(id: String?) {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val original = remember(id) { app.collection.firstOrNull { it.id == id } }
    var m by remember(id) { mutableStateOf(original ?: Meteorite()) }
    var step by remember { mutableStateOf(0) }
    var weightText by remember { mutableStateOf(if ((original?.weight ?: 0.0) > 0) original!!.weight.toString().removeSuffix(".0") else "") }
    var priceText by remember { mutableStateOf(if ((original?.price ?: 0.0) > 0) original!!.price.toString().removeSuffix(".0") else "") }
    var kg by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val added = remember { mutableStateListOf<String>() }
    var catalog by remember { mutableStateOf<List<MetRec>>(emptyList()) }
    var hits by remember { mutableStateOf<List<MetRec>>(emptyList()) }
    var fromCatalog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { catalog = MetCatalog.all(ctx) }
    LaunchedEffect(m.name, catalog) {
        delay(160)
        hits = if (fromCatalog && m.catName == m.name) emptyList()
        else withContext(Dispatchers.Default) { MetCatalog.search(catalog, m.name) }
    }

    fun addPhoto(uri: Uri?, cert: Boolean) {
        if (uri == null) return
        busy = true
        scope.launch {
            val name = withContext(Dispatchers.IO) { app.store.importPhoto(uri) }
            busy = false
            if (name == null) { app.say("Снимката не се отвори"); return@launch }
            added.add(name)
            m = if (cert) m.copy(certPhoto = name)
            else if (m.photo == null) m.copy(photo = name) else m.copy(photos = m.photos + name)
        }
    }
    fun removePhoto(name: String) {
        m = if (m.photo == name) {
            val rest = m.photos.filter { it != name }
            m.copy(photo = rest.firstOrNull(), photos = rest.drop(1))
        } else m.copy(photos = m.photos - name)
        if (name in added) { app.store.deletePhoto(name); added.remove(name) }
    }
    fun pick(r: MetRec) {
        val (g, c) = MetClasses.fromRecclass(r.cls)
        fromCatalog = true
        m = m.copy(name = r.name, catName = r.name, catMass = r.mass, type = g, cls = c, fall = r.fell,
            date = if (r.year > 0) r.year.toString() else m.date, lat = r.lat, lon = r.lon)
        hits = emptyList()
        val la = r.lat; val lo = r.lon
        if (la != null && lo != null) scope.launch {
            val country = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    android.location.Geocoder(ctx, java.util.Locale("bg")).getFromLocation(la, lo, 1)?.firstOrNull()?.countryName
                }.getOrNull()
            }
            if (country != null && m.origin.isBlank()) m = m.copy(origin = country)
        }
        app.say("Попълнено от световния каталог")
    }
    fun close() {
        added.filter { it != m.photo && it !in m.photos && it != m.certPhoto }.forEach { app.store.deletePhoto(it) }
        app.pop()
    }

    var certMode by remember { mutableStateOf(false) }
    val camFile = remember { File(File(ctx.cacheDir, "cam").apply { mkdirs() }, "shot.jpg") }
    val camUri = remember { FileProvider.getUriForFile(ctx, "bg.ivo.observatoria.files", camFile) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) addPhoto(camUri, certMode) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris -> uris.forEach { addPhoto(it, false) } }
    val certPick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> addPhoto(uri, true) }
    val steps = listOf("Снимки", "Име", "Клас", "Тегло и място", "Покупка", "Бележки")

    fun save() {
        val w = weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
        val pr = priceText.replace(',', '.').toDoubleOrNull() ?: 0.0
        original?.let { o -> (o.allPhotos + listOfNotNull(o.certPhoto)).filter { it != m.photo && it !in m.photos && it != m.certPhoto }.forEach { app.store.deletePhoto(it) } }
        app.saveMeteorite(m.copy(weight = if (kg) w * 1000 else w, price = pr))
        app.say(if (original == null) "Добавено в колекцията" else "Запазено")
        app.pop()
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.CLOSE, { close() }, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Eyebrow(if (original == null) "Нов метеорит" else "Промяна")
                Txt(steps[step], T.display(22.sp, FontWeight.SemiBold, pal.text))
            }
        }
        Spacer(Modifier.height(16.dp))
        StepDots(step, steps.size)
        Spacer(Modifier.height(22.dp))

        AnimatedContent(step, Modifier.weight(1f), transitionSpec = {
            val d = if (targetState > initialState) 1 else -1
            (fadeIn(tween(260)) + slideInHorizontally(tween(320)) { it / 3 * d }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 3 * d })
        }, label = "wiz") { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (s) {
                    0 -> {
                        val img = rememberPhoto(m.photo)
                        Box(
                            Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(28.dp)).background(pal.glass)
                                .border(1.dp, pal.glassEdge, RoundedCornerShape(28.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (pal.isRed) redFilter() else null)
                            else RockArt(m.id, Modifier.fillMaxSize())
                            if (busy) Txt("Зареждам…", T.body(14.sp, FontWeight.Bold, pal.text))
                        }
                        if (m.allPhotos.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                m.allPhotos.forEach { p ->
                                    Box {
                                        Thumb(p, p == m.photo, Modifier.pressable({
                                            if (p != m.photo) m = m.copy(photo = p, photos = listOfNotNull(m.photo) + m.photos.filter { it != p })
                                        }))
                                        Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(22.dp).clip(RoundedCornerShape(50)).background(pal.bg0.copy(alpha = 0.8f))
                                            .pressable({ removePhoto(p) }), contentAlignment = Alignment.Center) { Glyph(Ico.CLOSE, pal.text, 12.dp) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Txt("Докосни снимка, за да е главна.", T.body(12.sp, FontWeight.Medium, pal.textFaint))
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LensButton(Ico.CAMERA, { certMode = false; runCatching { camera.launch(camUri) }.onFailure { app.say("Няма приложение за камера") } }, size = 72.dp, filled = true)
                                Spacer(Modifier.height(8.dp)); Txt("Снимай", T.body(13.sp, FontWeight.Bold, pal.textDim))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LensButton(Ico.IMAGE, { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, size = 72.dp)
                                Spacer(Modifier.height(8.dp)); Txt("От галерията", T.body(13.sp, FontWeight.Bold, pal.textDim))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Txt("Добави цялото парче, разреза и отблизо. Можеш и по-късно.", T.body(13.sp, FontWeight.Medium, pal.textFaint))
                    }
                    1 -> {
                        Field("Име или търсене в световния каталог", m.name, { fromCatalog = false; m = m.copy(name = it) }, placeholder = "напр. Сеймчан, Чинге, NWA 869")
                        Spacer(Modifier.height(12.dp))
                        if (catalog.isEmpty()) Txt("Зареждам каталога…", T.body(13.sp, FontWeight.Medium, pal.textFaint))
                        hits.forEach { r ->
                            Glass(Modifier.fillMaxWidth().padding(bottom = 8.dp).pressable({ pick(r) }, pressedScale = 0.98f), padding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Txt(r.name, T.display(15.sp, FontWeight.SemiBold, pal.text))
                                        Txt(listOfNotNull(r.cls, r.year.takeIf { it > 0 }?.toString(), if (r.fell) "видян да пада" else "намерен",
                                            if (r.mass > 0) fmtWeight(r.mass) else null).joinToString(", "), T.body(12.sp, FontWeight.Medium, pal.textDim))
                                    }
                                    Glyph(Ico.PLUS, pal.accent, 20.dp)
                                }
                            }
                        }
                        if (m.catName.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glyph(Ico.CHECK, pal.good, 18.dp); Spacer(Modifier.width(8.dp))
                                Txt("Свързан с „${m.catName}“ от световния каталог", T.body(13.sp, FontWeight.SemiBold, pal.good))
                            }
                        } else if (catalog.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Txt("Каталогът има ${String.format(java.util.Locale("bg"), "%,d", catalog.size)} официални метеорита. Пиши на латиница или на кирилица.",
                                T.body(13.sp, FontWeight.Medium, pal.textFaint))
                        }
                    }
                    2 -> {
                        val g = MetClasses.group(m.type)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetClasses.groups.forEach { gr -> StarChip(gr.title, m.type == gr.title, { m = m.copy(type = gr.title, cls = "") }) }
                        }
                        if (g != null) {
                            Spacer(Modifier.height(18.dp))
                            Txt("Подклас", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
                            Spacer(Modifier.height(8.dp))
                            val curSub = MetClasses.subOf(m.type, m.cls)
                            val pet = Regex("(\\d)").find(m.cls)?.value
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                g.subs.forEach { sb -> StarChip(sb.title, curSub?.code == sb.code, { m = m.copy(cls = sb.code + (if (g.petrologic) (pet ?: "") else "")) }, color = pal.accent2) }
                            }
                            if (g.petrologic && curSub != null) {
                                Spacer(Modifier.height(18.dp))
                                Txt("Петрологичен тип", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    (3..7).forEach { n -> StarChip(n.toString(), pet == n.toString(), { m = m.copy(cls = curSub.code + n) }) }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            ClassCard(m.type, m.cls)
                        }
                    }
                    3 -> {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Field("Тегло на твоето парче", weightText, { weightText = it }, Modifier.weight(1f), numeric = true, placeholder = "0")
                            Spacer(Modifier.width(10.dp))
                            StarChip("г", !kg, { kg = false }); Spacer(Modifier.width(6.dp)); StarChip("кг", kg, { kg = true })
                        }
                        Spacer(Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StarChip("Намерен", !m.fall, { m = m.copy(fall = false) })
                            StarChip("Видян да пада", m.fall, { m = m.copy(fall = true) })
                        }
                        Spacer(Modifier.height(18.dp))
                        Field(if (m.fall) "Кога е паднал" else "Кога е намерен", m.date, { m = m.copy(date = it) }, placeholder = "напр. 1947")
                        Spacer(Modifier.height(18.dp))
                        Field("Място", m.origin, { m = m.copy(origin = it) }, placeholder = "напр. Мароко, Сахара")
                        if (m.lat != null && m.lon != null) {
                            Spacer(Modifier.height(10.dp))
                            Txt(String.format(java.util.Locale.US, "Координати от каталога: %.2f°, %.2f°", m.lat, m.lon), T.body(12.sp, FontWeight.Medium, pal.textFaint))
                        }
                    }
                    4 -> {
                        Field("Цена в евро", priceText, { priceText = it }, numeric = true, placeholder = "0")
                        Spacer(Modifier.height(18.dp))
                        Field("Откъде е купено", m.seller, { m = m.copy(seller = it) }, placeholder = "магазин, сайт или човек")
                        Spacer(Modifier.height(18.dp))
                        Field("Кога е купено", m.bought, { m = m.copy(bought = it) }, placeholder = "напр. март 2025")
                        Spacer(Modifier.height(18.dp))
                        ToggleRow("Има сертификат", "Документ за автентичност от продавача", m.certificate, pal.good) { m = m.copy(certificate = it) }
                        if (m.certificate) {
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (m.certPhoto != null) { Thumb(m.certPhoto!!, false); Spacer(Modifier.width(12.dp)) }
                                OrbitButton(if (m.certPhoto == null) "Снимай сертификата" else "Нова снимка", {
                                    certMode = true; runCatching { camera.launch(camUri) }
                                }, Modifier.weight(1f), primary = false, ico = Ico.CAMERA)
                                Spacer(Modifier.width(10.dp))
                                LensButton(Ico.IMAGE, { certPick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, size = 54.dp)
                            }
                        }
                    }
                    else -> {
                        Field("Бележки", m.notes, { m = m.copy(notes = it) }, singleLine = false, minHeight = 180.dp,
                            placeholder = "Интересни подробности, история на парчето…")
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) { LensButton(Ico.BACK, { step-- }, size = 54.dp); Spacer(Modifier.width(12.dp)) }
            OrbitButton(if (step < steps.size - 1) "Напред" else "Запази в колекцията", {
                if (step < steps.size - 1) step++ else save()
            }, Modifier.weight(1f), ico = if (step < steps.size - 1) null else Ico.CHECK)
        }
        if (step in 1 until steps.size - 1) {
            Spacer(Modifier.height(8.dp))
            Txt("Запази сега", T.body(13.sp, FontWeight.Bold, pal.accent), Modifier.align(Alignment.CenterHorizontally).pressable({ save() }))
        }
    }
}

@Composable
private fun Exhibit(m: Meteorite, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val img = rememberPhoto(m.photo)
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .pressable(onClick, pressedScale = 0.96f)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(pal.bg1, pal.bg0)))
            .border(1.dp, Brush.verticalGradient(listOf(pal.accent.copy(alpha = 0.5f), pal.glassEdge)), shape)
    ) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = if (pal.isRed) redFilter() else null)
        else RockArt(m.id, Modifier.fillMaxSize().padding(bottom = 40.dp), iron = m.type in listOf("Железен", "Палазит", "Мезосидерит"))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to pal.bg0.copy(alpha = 0.95f))))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Txt(m.name.ifBlank { "Без име" }, T.display(15.sp, FontWeight.SemiBold, pal.text), maxLines = 1)
            Txt(m.cls.ifBlank { m.type } + if (m.weight > 0) ", ${fmtWeight(m.weight)}" else "", T.body(11.sp, FontWeight.SemiBold, pal.textDim), maxLines = 1)
        }
    }
}

@Composable
fun StepDots(current: Int, count: Int) {
    val pal = LocalPalette.current
    val prog by animateFloatAsState(current.toFloat(), spring(dampingRatio = 0.7f, stiffness = 200f), label = "dots")
    Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val y = size.height / 2
        val gap = size.width / (count - 1).coerceAtLeast(1)
        drawLine(pal.glassEdge, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
        drawLine(Brush.horizontalGradient(listOf(pal.accent2, pal.accent)), Offset(0f, y), Offset(gap * prog, y), 2.5.dp.toPx())
        for (i in 0 until count) {
            val p = Offset(gap * i, y)
            val on = i <= current
            if (i == current) drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.6f), Color.Transparent), p, 16.dp.toPx()), 16.dp.toPx(), p)
            drawCircle(if (on) pal.accent else pal.bg1, 6.dp.toPx(), p)
            drawCircle(if (on) pal.text else pal.glassEdge, 6.dp.toPx(), p, style = Stroke(1.5.dp.toPx()))
        }
    }
}
