package bg.ivo.observatoria.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.astro.Catalog
import bg.ivo.observatoria.astro.Dso
import bg.ivo.observatoria.astro.DsoType
import bg.ivo.observatoria.data.Planner
import bg.ivo.observatoria.ui.*
import kotlin.math.*
import kotlin.random.Random

private enum class Filter(val title: String, val types: Set<DsoType>?) {
    ALL("Всички", null),
    GAL("Галактики", setOf(DsoType.GALAXY)),
    CLU("Купове", setOf(DsoType.OPEN, DsoType.GLOBULAR)),
    NEB("Мъглявини", setOf(DsoType.NEBULA, DsoType.PLANETARY, DsoType.SNR)),
    DBL("Двойни звезди", setOf(DsoType.DOUBLE))
}

@Composable
fun TargetsScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val t = app.tonight
    var filter by remember { mutableStateOf(Filter.ALL) }
    var whole by remember { mutableStateOf(false) }

    val tonightIds = t?.targets?.associateBy { it.dso.id } ?: emptyMap()
    val list: List<Dso> = (if (whole) Catalog.dsos else t?.targets?.map { it.dso } ?: emptyList())
        .filter { filter.types == null || it.type in filter.types!! }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 12.dp)) {
            ScreenTitle(if (whole) "Каталог" else "Видими тази нощ", "Цели") {
                LensButton(if (whole) Ico.MOON else Ico.SPARK, { whole = !whole }, size = 44.dp)
            }
            Spacer(Modifier.height(6.dp))
            Txt(
                if (whole) "Всички ${Catalog.dsos.size} обекта. Сивите не се издигат достатъчно тази нощ."
                else "Подредени по това колко добре ще се виждат с твоя ${app.settings.aperture} мм телескоп.",
                T.body(13.sp, FontWeight.Medium, pal.textDim)
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Filter.values().forEach { f -> StarChip(f.title, f == filter, { filter = f }) }
        }
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item {
                Txt("Няма подходящи обекти в тази група тази нощ. Разгледай целия каталог.", T.body(14.sp, FontWeight.Medium, pal.textDim), Modifier.padding(top = 30.dp))
            }
            items(list, key = { it.id }) { d ->
                val pick = tonightIds[d.id]
                val dim = whole && pick == null
                val o = app.observer
                val night = t?.night
                val curve = remember(d.id, night) {
                    if (night == null) emptyList() else Planner.altitudeCurve(d.raH, d.dec, o, night.sunset, night.sunrise, 30)
                }
                Glass(
                    Modifier.fillMaxWidth().pressable({ app.push(Route.Target(d.id)) }, pressedScale = 0.98f),
                    padding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        EyepieceThumb(d, 60.dp, Modifier.then(if (dim) Modifier.clip(androidx.compose.foundation.shape.CircleShape) else Modifier))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(d.name, T.display(15.sp, FontWeight.SemiBold, if (dim) pal.textFaint else pal.text), maxLines = 1)
                            Spacer(Modifier.height(3.dp))
                            Txt("${d.type.bg} в ${d.constellation}", T.body(12.sp, FontWeight.Medium, pal.textDim), maxLines = 1)
                            Spacer(Modifier.height(6.dp))
                            if (pick != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                DifficultyDot(pick.difficulty)
                                Spacer(Modifier.width(6.dp))
                                Txt("${pick.difficulty}, ${fmtTime(pick.bestTime)}", T.body(12.sp, FontWeight.SemiBold, pal.textFaint))
                            }
                        }
                        if (curve.isNotEmpty()) AltitudeChart(curve, Modifier.width(78.dp).height(44.dp), color = if (dim) pal.textFaint else null, showAxis = false)
                    }
                }
            }
        }
    }
}

@Composable
fun DifficultyDot(label: String) {
    val pal = LocalPalette.current
    val c = when (label) { "Лесно" -> pal.good; "Средно" -> pal.accent; "Трудно" -> pal.warn; else -> pal.bad }
    Canvas(Modifier.size(8.dp)) { drawCircle(c) }
}

@Composable
fun TargetScreen(id: String) {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val d = Catalog.dsos.firstOrNull { it.id == id } ?: return
    val t = app.tonight
    val pick = t?.targets?.firstOrNull { it.dso.id == id }
    val night = t?.night
    val curve = remember(id, night) { if (night == null) emptyList() else Planner.altitudeCurve(d.raH, d.dec, app.observer, night.sunset, night.sunrise, 60) }
    val mags = Planner.magnifications(app.settings.focal, app.settings.eyepieces)
    val mag = pick?.magnification ?: Planner.pickMagnification(d, mags, app.settings.aperture)
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(id) { reveal.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 60.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.BACK, { app.pop() }, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Eyebrow("${d.type.bg} в ${d.constellation}")
                Txt(d.name, T.display(24.sp, FontWeight.SemiBold, pal.text))
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EyepieceView(d, 280.dp, reveal.value)
        }
        Spacer(Modifier.height(10.dp))
        Txt(
            "Приблизително така изглежда в окуляра" + (mag?.let { " при ${it}×" } ?: ""),
            T.body(13.sp, FontWeight.Medium, pal.textFaint), Modifier.fillMaxWidth(), align = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Txt(d.about, T.body(16.sp, FontWeight.Normal, pal.text))

        Spacer(Modifier.height(20.dp))
        Glass(Modifier.fillMaxWidth()) {
            Column {
                Row {
                    Stat("Звездна величина", String.format(java.util.Locale("bg"), "%.1f", d.mag), Modifier.weight(1f))
                    Stat("Размер", if (d.sizeArcmin >= 1) "${d.sizeArcmin.roundToInt()}′" else "${(d.sizeArcmin * 60).roundToInt()}″", Modifier.weight(1f))
                    Stat("Трудност", pick?.difficulty ?: "—", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    Stat("Най-високо", pick?.let { fmtTime(it.bestTime) } ?: "—", Modifier.weight(1f))
                    Stat("Височина", pick?.let { fmtDeg(it.maxAlt) } ?: "ниско", Modifier.weight(1f))
                    Stat("Увеличение", mag?.let { "${it}×" } ?: "—", Modifier.weight(1f))
                }
            }
        }
        if (curve.isNotEmpty()) {
            SectionHead("Височина през нощта")
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Column {
                    AltitudeChart(curve, Modifier.fillMaxWidth().height(140.dp), now = System.currentTimeMillis())
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Txt(fmtTime(curve.first().first), T.body(11.sp, FontWeight.SemiBold, pal.textFaint), Modifier.weight(1f))
                        Txt("линиите са 0°, 30° и 60°", T.body(11.sp, FontWeight.Medium, pal.textFaint))
                        Txt(fmtTime(curve.last().first), T.body(11.sp, FontWeight.SemiBold, pal.textFaint), Modifier.weight(1f),
                            align = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        OrbitButton("Запиши наблюдение", { app.push(Route.EditLog(null, d.name)) }, Modifier.fillMaxWidth(), ico = Ico.BOOK)
    }
}

/* ---------- eyepiece simulation ---------- */

@Composable
fun EyepieceThumb(d: Dso, size: Dp, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Canvas(modifier.size(size)) { drawEyepiece(d, center, this.size.minDimension / 2, 1f, pal, thumb = true) }
}

@Composable
fun EyepieceView(d: Dso, size: Dp, reveal: Float) {
    val pal = LocalPalette.current
    val inf = rememberInfiniteTransition(label = "ep")
    val drift by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "d")
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        // eyepiece barrel
        drawCircle(Brush.radialGradient(listOf(Color(0xFF2A2A34), Color(0xFF0C0C12), Color.Black), center, r), r, center)
        drawCircle(Brush.sweepGradient(listOf(pal.accent.copy(alpha = 0.6f), pal.accent2.copy(alpha = 0.2f), pal.accent.copy(alpha = 0.6f)), center),
            r * 0.97f, center, style = Stroke(2.dp.toPx()))
        withTransform({ translate(drift * 4f - 2f, drift * 2f - 1f) }) {
            drawEyepiece(d, center, r * 0.86f, reveal, pal, thumb = false)
        }
    }
}

fun DrawScope.drawEyepiece(d: Dso, c: Offset, r: Float, reveal: Float, pal: Palette, thumb: Boolean) {
    val rnd = Random(d.id.hashCode())
    val red = pal.isRed
    fun tone(col: Color) = if (red) pal.accent.copy(alpha = col.alpha) else col
    val field = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    clipPath(field) {
        drawCircle(if (red) Color(0xFF080000) else Color(0xFF05060B), r, c)
        val a = reveal
        // field stars
        repeat(if (thumb) 14 else 60) {
            val ang = rnd.nextFloat() * 6.283f; val dist = sqrt(rnd.nextFloat()) * r
            val p = c + Offset(cos(ang) * dist, sin(ang) * dist)
            val b = rnd.nextFloat()
            drawCircle(tone(Color.White.copy(alpha = (0.2f + 0.6f * b) * a)), (0.5f + b * 1.3f) * density * (if (thumb) 0.6f else 1f), p)
        }
        val ang = rnd.nextFloat() * 180f
        val s = (d.sizeArcmin / 40.0).coerceIn(0.12, 0.9).toFloat()
        when (d.type) {
            DsoType.GALAXY -> {
                val flat = 0.25f + rnd.nextFloat() * 0.5f
                rotate(ang, c) {
                    withTransform({ scale(1f, flat, c) }) {
                        drawCircle(Brush.radialGradient(listOf(tone(Color(0xFFE8E6F0).copy(alpha = 0.55f * a)), tone(Color(0xFFB8B6D0).copy(alpha = 0.18f * a)), Color.Transparent), c, r * s * 1.2f),
                            r * s * 1.2f, c)
                    }
                    drawCircle(Brush.radialGradient(listOf(tone(Color.White.copy(alpha = 0.95f * a)), Color.Transparent), c, r * 0.09f), r * 0.09f, c)
                }
            }
            DsoType.GLOBULAR -> {
                val cr = r * s * 0.9f
                drawCircle(Brush.radialGradient(listOf(tone(Color(0xFFFFF4DA).copy(alpha = 0.85f * a)), tone(Color(0xFFFFE9C0).copy(alpha = 0.15f * a)), Color.Transparent), c, cr), cr, c)
                repeat(if (thumb) 40 else 260) {
                    val g = (rnd.nextFloat() + rnd.nextFloat() + rnd.nextFloat()) / 3f
                    val an = rnd.nextFloat() * 6.283f
                    val dd = abs(g - 0.5f) * 2f * cr * 1.3f
                    drawCircle(tone(Color.White.copy(alpha = 0.75f * a)), (0.6f + rnd.nextFloat()) * density * (if (thumb) 0.5f else 0.8f), c + Offset(cos(an) * dd, sin(an) * dd))
                }
            }
            DsoType.OPEN -> {
                repeat(if (thumb) 16 else 70) {
                    val an = rnd.nextFloat() * 6.283f; val dd = sqrt(rnd.nextFloat()) * r * s * 1.1f
                    val b = rnd.nextFloat()
                    val col = if (rnd.nextFloat() < 0.2f) Color(0xFFBFD4FF) else if (rnd.nextFloat() < 0.15f) Color(0xFFFFD2A0) else Color.White
                    val p = c + Offset(cos(an) * dd, sin(an) * dd)
                    drawCircle(tone(col.copy(alpha = (0.5f + 0.5f * b) * a)), (1f + b * 2.2f) * density * (if (thumb) 0.5f else 1f), p)
                }
            }
            DsoType.NEBULA -> {
                repeat(6) {
                    val an = rnd.nextFloat() * 6.283f; val dd = rnd.nextFloat() * r * s * 0.6f
                    val p = c + Offset(cos(an) * dd, sin(an) * dd)
                    val rr = r * s * (0.5f + rnd.nextFloat() * 0.6f)
                    val col = if (rnd.nextBoolean()) Color(0xFFA8D8CC) else Color(0xFFD9C2E8)
                    drawCircle(Brush.radialGradient(listOf(tone(col.copy(alpha = 0.32f * a)), Color.Transparent), p, rr), rr, p)
                }
                if (d.id == "M42") repeat(4) { i ->
                    val p = c + Offset((i % 2) * 7f * density - 3f * density, (i / 2) * 6f * density - 3f * density)
                    drawCircle(tone(Color.White.copy(alpha = a)), 1.6f * density, p)
                }
            }
            DsoType.PLANETARY -> {
                val pr = r * (if (d.sizeArcmin > 2) 0.16f else 0.08f)
                val col = Color(0xFF9FE8E0)
                if (d.id == "M57") {
                    drawCircle(tone(col.copy(alpha = 0.7f * a)), pr, c, style = Stroke(pr * 0.5f))
                    drawCircle(Brush.radialGradient(listOf(tone(col.copy(alpha = 0.3f * a)), Color.Transparent), c, pr * 2f), pr * 2f, c)
                } else {
                    drawCircle(Brush.radialGradient(listOf(tone(col.copy(alpha = 0.9f * a)), tone(col.copy(alpha = 0.3f * a)), Color.Transparent), c, pr * 1.6f), pr * 1.6f, c)
                }
            }
            DsoType.SNR -> {
                repeat(5) { i ->
                    val start = rnd.nextFloat() * 360f
                    drawArc(tone(Color(0xFFB9E3F2).copy(alpha = 0.35f * a)), start, 60f + rnd.nextFloat() * 90f, false,
                        c - Offset(r * s * (0.6f + i * 0.08f), r * s * (0.5f + i * 0.07f)),
                        androidx.compose.ui.geometry.Size(r * s * (1.2f + i * 0.16f), r * s * (1.0f + i * 0.14f)), style = Stroke(1.5f * density))
                }
            }
            DsoType.DOUBLE -> {
                val gap = r * 0.18f
                val p1 = c - Offset(gap / 2, gap / 4); val p2 = c + Offset(gap / 2, gap / 4)
                val c1 = if (d.id == "ALB") Color(0xFFFFCF7A) else Color.White
                val c2 = if (d.id == "ALB") Color(0xFF7FA8FF) else Color(0xFFEAF0FF)
                drawCircle(Brush.radialGradient(listOf(tone(c1.copy(alpha = a)), Color.Transparent), p1, r * 0.12f), r * 0.12f, p1)
                drawCircle(tone(c1.copy(alpha = a)), r * 0.03f, p1)
                drawCircle(Brush.radialGradient(listOf(tone(c2.copy(alpha = a)), Color.Transparent), p2, r * 0.08f), r * 0.08f, p2)
                drawCircle(tone(c2.copy(alpha = a)), r * 0.02f, p2)
            }
        }
        // edge vignette
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.85f)), c, r), r, c)
    }
}
