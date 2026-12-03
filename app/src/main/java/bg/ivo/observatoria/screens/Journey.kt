package bg.ivo.observatoria.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.astro.Astro
import bg.ivo.observatoria.astro.Catalog
import bg.ivo.observatoria.ui.*
import kotlin.math.*
import kotlin.random.Random

/** What the journey flies to. kind: 0 star, 1 planet, 2 moon, 3 sun, 4 deep-sky. */
class JourneyTarget(val kind: Int, val name: String, val ref: String?, val color: Color, val sub: String)

private class WarpStar(var x: Float, var y: Float, var z: Float, val tint: Float)

@Composable
fun JourneyView(target: JourneyTarget, onClose: () -> Unit) {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val prog = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { prog.animateTo(1f, tween(2800, easing = LinearEasing)) }
    LaunchedEffect(leaving) {
        if (leaving) { prog.animateTo(0f, tween(900, easing = FastOutLinearInEasing)); onClose() }
    }
    BackHandler { leaving = true }

    val stars = remember {
        val r = Random(target.name.hashCode())
        List(420) { WarpStar((r.nextFloat() - 0.5f) * 2f, (r.nextFloat() - 0.5f) * 2f, 0.05f + r.nextFloat(), r.nextFloat()) }
    }
    var frame by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1e9f; last = now
            val p = prog.value
            val warp = if (leaving) 1.2f else (if (p < 0.75f) (p / 0.75f).pow(2) * 2.4f else 2.4f * (1 - (p - 0.75f) / 0.25f)).coerceAtLeast(0.03f)
            for (s in stars) {
                s.z -= dt * warp
                if (s.z <= 0.02f) { s.z = 1f; s.x = (Random.nextFloat() - 0.5f) * 2f; s.y = (Random.nextFloat() - 0.5f) * 2f }
            }
            frame = now
        }
    }
    val spin = rememberInfiniteTransition(label = "spin").animateFloat(0f, 1f, infiniteRepeatable(tween(40000, easing = LinearEasing)), label = "r")
    val info = remember(target) { journeyFacts(target) }
    val arrive = ((prog.value - 0.7f) / 0.3f).coerceIn(0f, 1f)

    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) {}) {
        Canvas(Modifier.fillMaxSize()) {
            if (frame < 0L) return@Canvas
            val c = Offset(size.width / 2, size.height * 0.40f)
            val f = size.minDimension * 0.55f
            val p = prog.value
            // nebula glow of the destination
            drawCircle(Brush.radialGradient(listOf(target.color.copy(alpha = 0.25f * p), Color.Transparent), c, size.maxDimension * 0.7f), size.maxDimension * 0.7f, c)
            // warp streaks
            val streak = if (p < 0.75f) 0.02f + p * 0.12f else 0.11f * (1 - arrive) + 0.004f
            for (s in stars) {
                val sx = c.x + s.x / s.z * f; val sy = c.y + s.y / s.z * f
                val z2 = s.z + streak
                val tx = c.x + s.x / z2 * f; val ty = c.y + s.y / z2 * f
                val a = ((1 - s.z) * 1.2f).coerceIn(0f, 1f)
                val col = if (pal.isRed) pal.accent else if (s.tint < 0.2f) Color(0xFFBFD4FF) else if (s.tint > 0.85f) Color(0xFFFFD9B0) else Color.White
                drawLine(col.copy(alpha = a), Offset(tx, ty), Offset(sx, sy), (1.6f - s.z) * 1.8f, StrokeCap.Round)
            }
            // the destination grows from a point
            val grow = (p.pow(3)).coerceIn(0f, 1f)
            val r = 4f + (size.minDimension * 0.33f) * grow
            drawDestination(target, c, r, spin.value, pal)
        }

        // info panel
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(20.dp).alpha(arrive)
        ) {
            Glass(Modifier.fillMaxWidth()) {
                Column {
                    Eyebrow(target.sub.ifBlank { "Обект" })
                    Spacer(Modifier.height(4.dp))
                    Txt(target.name, T.display(26.sp, FontWeight.SemiBold, pal.text))
                    Spacer(Modifier.height(12.dp))
                    info.forEach { (k, v) ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Txt(k, T.body(13.sp, FontWeight.Medium, pal.textDim), Modifier.width(120.dp))
                            Txt(v, T.body(14.sp, FontWeight.SemiBold, pal.text), Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OrbitButton("Обратно", { leaving = true }, Modifier.weight(1f), primary = false, ico = Ico.BACK)
                        if (target.kind == 4 && target.ref != null) {
                            OrbitButton("Цел", { app.push(Route.Target(target.ref)) }, Modifier.weight(1f), ico = Ico.TARGET)
                        } else if (target.kind != 3) {
                            OrbitButton("Запиши", { app.push(Route.EditLog(null, target.name)) }, Modifier.weight(1f), ico = Ico.BOOK)
                        }
                    }
                }
            }
        }
        Txt(if (prog.value < 0.7f) "Полет към ${target.name}…" else "", T.body(14.sp, FontWeight.SemiBold, pal.textDim),
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 24.dp))
    }
}

private val starLy = mapOf(
    "sirius" to 8.6, "vega" to 25.0, "arcturus" to 37.0, "capella" to 43.0, "rigel" to 860.0, "betelgeuse" to 550.0,
    "procyon" to 11.5, "aldebaran" to 65.0, "antares" to 550.0, "spica" to 250.0, "pollux" to 34.0, "deneb" to 2600.0,
    "altair" to 16.7, "regulus" to 79.0, "polaris" to 433.0, "castor" to 51.0, "fomalhaut" to 25.0, "mirfak" to 510.0,
    "algol" to 90.0, "bellatrix" to 250.0, "alnilam" to 2000.0, "dubhe" to 123.0, "mizar" to 83.0, "alkaid" to 104.0,
    "alioth" to 81.0, "kochab" to 130.0, "hamal" to 66.0, "alphard" to 180.0, "denebola" to 36.0, "alpheratz" to 97.0,
    "mirach" to 200.0, "almach" to 350.0, "eltanin" to 154.0, "rasalhague" to 49.0, "albireo" to 430.0, "shaula" to 570.0,
    "adhara" to 430.0, "wezen" to 1600.0, "alhena" to 109.0, "elnath" to 134.0, "menkalinan" to 81.0, "alphecca" to 75.0,
    "izar" to 200.0, "enif" to 690.0, "markab" to 133.0, "scheat" to 196.0, "schedar" to 228.0, "caph" to 54.0
)

private val dsoDist = mapOf(
    "M31" to 2_500_000.0, "M33" to 2_700_000.0, "M45" to 444.0, "M42" to 1344.0, "M1" to 6500.0, "M13" to 22_200.0,
    "M57" to 2300.0, "M27" to 1360.0, "M51" to 23_000_000.0, "M81" to 12_000_000.0, "M82" to 12_000_000.0,
    "M101" to 21_000_000.0, "M104" to 31_000_000.0, "M87" to 53_000_000.0, "M44" to 577.0, "DC" to 7500.0,
    "ALB" to 430.0, "MIZ" to 83.0, "M8" to 4100.0, "M20" to 4100.0, "M17" to 5500.0, "M16" to 7000.0, "M22" to 10_600.0,
    "M11" to 6200.0, "M15" to 33_600.0, "M2" to 37_500.0, "M3" to 33_900.0, "M5" to 24_500.0, "M92" to 26_700.0,
    "M35" to 2800.0, "M36" to 4100.0, "M37" to 4500.0, "M38" to 4200.0, "M41" to 2300.0, "M67" to 2700.0, "M97" to 2030.0,
    "M63" to 29_000_000.0, "M64" to 17_000_000.0, "M65" to 35_000_000.0, "M66" to 36_000_000.0, "NAN" to 2200.0,
    "M39" to 1000.0, "BSB" to 1800.0, "OWL" to 7900.0, "M52" to 5000.0, "M34" to 1500.0, "M46" to 5400.0, "M47" to 1600.0,
    "M48" to 1500.0, "M78" to 1350.0, "ESK" to 5000.0, "M4" to 7200.0, "M6" to 1600.0, "M7" to 980.0, "M71" to 13_000.0,
    "M10" to 14_300.0, "M12" to 16_400.0, "VEIL" to 2400.0, "M76" to 2500.0, "M77" to 47_000_000.0, "M74" to 32_000_000.0
)

private val planetFacts = mapOf(
    "MERCURY" to "Година там трае 88 дни, а денят — 176.",
    "VENUS" to "Най-горещата планета — около 465°C под гъсти облаци от сярна киселина.",
    "MARS" to "Олимп е най-високият вулкан в Слънчевата система — 22 км.",
    "JUPITER" to "Голямото червено петно е буря, по-голяма от Земята, която духа от поне 300 години.",
    "SATURN" to "Пръстените са широки 280 000 км, но дебели едва около 10 метра.",
    "URANUS" to "Върти се легнал на една страна — полюсите му гледат към Слънцето.",
    "NEPTUNE" to "Ветровете там стигат 2100 км/ч — най-бързите в Слънчевата система."
)

private fun lyText(ly: Double): String = when {
    ly >= 1_000_000 -> String.format(java.util.Locale("bg"), "%.1f милиона светлинни години", ly / 1_000_000)
    ly >= 1000 -> String.format(java.util.Locale("bg"), "%,.0f светлинни години", ly)
    else -> String.format(java.util.Locale("bg"), "%.0f светлинни години", ly)
}

fun journeyFacts(t: JourneyTarget): List<Pair<String, String>> {
    val now = System.currentTimeMillis()
    return when (t.kind) {
        1 -> {
            val p = runCatching { Astro.Planet.valueOf(t.ref ?: "") }.getOrNull()
            if (p == null) emptyList() else {
                val pp = Astro.planet(p, now)
                val km = pp.distAU * 149.6e6
                listOfNotNull(
                    "Разстояние" to String.format(java.util.Locale("bg"), "%,.0f милиона км", km / 1e6),
                    "Светлината" to String.format(java.util.Locale("bg"), "пътува до теб %.0f минути", pp.distAU * 8.317),
                    "Яркост" to String.format(java.util.Locale("bg"), "звездна величина %.1f", pp.mag),
                    planetFacts[p.name]?.let { "Знаеш ли" to it }
                )
            }
        }
        2 -> {
            val m = Astro.moon(now)
            listOf(
                "Разстояние" to String.format(java.util.Locale("bg"), "%,.0f км", m.distEarthRadii * 6371),
                "Светлината" to "пътува до теб 1,3 секунди",
                "Осветена" to "${(m.illum * 100).roundToInt()}%, ${moonPhaseName(m.illum, m.waxing)}",
                "Знаеш ли" to "Луната се отдалечава от Земята с около 3,8 см всяка година."
            )
        }
        3 -> listOf(
            "Разстояние" to "150 милиона км",
            "Светлината" to "пътува до теб 8 минути и 20 секунди",
            "Внимание" to "Никога не насочвай телескопа към Слънцето без специален филтър — ослепява за миг."
        )
        4 -> {
            val d = Catalog.dsos.firstOrNull { it.id == t.ref }
            listOfNotNull(
                dsoDist[t.ref]?.let { "Разстояние" to "около " + lyText(it) },
                dsoDist[t.ref]?.let { "Светлината" to "тръгнала, когато " + eraFor(it) },
                d?.let { "Съзвездие" to it.constellation },
                d?.let { "Знаеш ли" to it.about }
            )
        }
        else -> {
            val s = Catalog.stars.firstOrNull { it.id == t.ref }
            listOfNotNull(
                starLy[t.ref]?.let { "Разстояние" to lyText(it) },
                starLy[t.ref]?.let { "Светлината" to "тръгнала, когато " + eraFor(it) },
                s?.let { "Яркост" to String.format(java.util.Locale("bg"), "звездна величина %.2f", it.mag) },
                s?.let { "Съзвездие" to (Catalog.constellations.firstOrNull { c -> c.lines.any { l -> l.first == it.id || l.second == it.id } }?.name ?: "—") }
            )
        }
    }
}

private fun eraFor(ly: Double): String = when {
    ly < 30 -> "си бил по-малък — преди ${ly.roundToInt()} години"
    ly < 120 -> "са живели прабабите и прадядовците ни"
    ly < 700 -> "в Европа е било Средновековието"
    ly < 3000 -> "са строени пирамидите или малко след това"
    ly < 12000 -> "хората са рисували по стените на пещерите"
    ly < 200_000 -> "още не е имало градове на Земята"
    ly < 4_000_000 -> "по Земята са ходели първите предци на човека"
    else -> "на Земята е нямало хора — преди милиони години"
}

/* ---------- destination rendering ---------- */

private fun DrawScope.drawDestination(t: JourneyTarget, c: Offset, r: Float, spin: Float, pal: Palette) {
    val red = pal.isRed
    fun tc(col: Color) = if (red) Color(col.red * 0.8f + col.green * 0.2f, 0f, 0f, col.alpha) else col
    when (t.kind) {
        1 -> when (t.ref) {
            "JUPITER" -> banded(c, r, spin, listOf(0xFFF2E2C4, 0xFFC48E5E, 0xFFE8CFA6, 0xFFA86F48, 0xFFF4E6CC, 0xFFB98458, 0xFFE3C9A0), red, spot = true)
            "SATURN" -> {
                rings(c, r, back = true, red = red)
                banded(c, r, spin, listOf(0xFFF3E3B5, 0xFFE2C98C, 0xFFF0DCA4, 0xFFD6BA7C, 0xFFF3E3B5), red, spot = false)
                rings(c, r, back = false, red = red)
            }
            "MARS" -> rocky(c, r, spin, Color(0xFFD9653B), Color(0xFF8A3A22), red, cap = true)
            "MERCURY" -> rocky(c, r, spin, Color(0xFFA59E95), Color(0xFF6E6862), red, cap = false)
            "VENUS" -> banded(c, r, spin * 0.3f, listOf(0xFFFFF3D6, 0xFFF1DDAE, 0xFFFFF0CC, 0xFFEAD3A0), red, spot = false)
            "URANUS" -> banded(c, r, spin, listOf(0xFFB8F0F2, 0xFFA2E4E8, 0xFFB0ECEE), red, spot = false)
            else -> banded(c, r, spin, listOf(0xFF5C7CFF, 0xFF4767E0, 0xFF6A89FF, 0xFF3F5BD0), red, spot = false)
        }
        2 -> {
            val m = Astro.moon(System.currentTimeMillis())
            drawMoon(c, r, m.illum, m.waxing, tc(Color(0xFFEDE8DA)), tc(Color(0xFF1E1D2C)))
            val rnd = Random(3)
            repeat(26) {
                val a = rnd.nextFloat() * 6.28f; val d = sqrt(rnd.nextFloat()) * r * 0.85f
                val p = c + Offset(cos(a) * d, sin(a) * d)
                drawCircle(tc(Color(0x22000000)), r * (0.03f + rnd.nextFloat() * 0.07f), p, style = Stroke(r * 0.012f))
            }
        }
        3 -> {
            drawCircle(Brush.radialGradient(listOf(tc(Color(0xFFFFF4D0)), tc(Color(0xFFFFB13B)), tc(Color(0x55FF7A1A)), Color.Transparent), c, r * 1.8f), r * 1.8f, c)
            drawCircle(Brush.radialGradient(listOf(tc(Color.White), tc(Color(0xFFFFD36B))), c, r), r * 0.9f, c)
        }
        4 -> {
            val d = Catalog.dsos.firstOrNull { it.id == t.ref }
            if (d != null) drawEyepiece(d, c, r * 1.1f, 1f, pal, thumb = false)
        }
        else -> {
            val col = tc(t.color)
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.9f), col.copy(alpha = 0.25f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
            for (k in 0 until 4) {
                rotate(k * 45f + spin * 20f, c) {
                    drawLine(Brush.horizontalGradient(listOf(Color.Transparent, col, Color.Transparent), c.x - r * 2.2f, c.x + r * 2.2f),
                        Offset(c.x - r * 2.2f, c.y), Offset(c.x + r * 2.2f, c.y), if (k % 2 == 0) r * 0.05f else r * 0.025f)
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color.White, col), c, r * 0.35f), r * 0.32f, c)
        }
    }
}

private fun DrawScope.banded(c: Offset, r: Float, spin: Float, cols: List<Long>, red: Boolean, spot: Boolean) {
    fun tc(l: Long) = Color(l).let { if (red) Color(it.red * 0.8f + it.green * 0.2f, 0f, 0f) else it }
    drawCircle(Brush.radialGradient(listOf(tc(cols[0]).copy(alpha = 0.3f), Color.Transparent), c, r * 1.5f), r * 1.5f, c)
    val clip = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    clipPath(clip) {
        val n = cols.size * 2
        for (i in 0 until n) {
            val y0 = c.y - r + 2 * r * i / n
            val h = 2 * r / n + 1
            drawRect(tc(cols[i % cols.size]), Offset(c.x - r, y0), Size(2 * r, h))
            // turbulent edge
            val path = Path(); path.moveTo(c.x - r, y0)
            var x = c.x - r
            while (x <= c.x + r) { path.lineTo(x, y0 + sin((x - c.x) / r * 9f + spin * 40f + i) * h * 0.18f); x += r / 20 }
            path.lineTo(c.x + r, y0 - h * 0.3f); path.lineTo(c.x - r, y0 - h * 0.3f); path.close()
            drawPath(path, tc(cols[(i + 1) % cols.size]).copy(alpha = 0.5f))
        }
        if (spot) {
            val sx = c.x + ((spin * 4f % 2f) - 1f) * r * 1.3f
            drawOval(tc(0xFFC0503A), Offset(sx - r * 0.18f, c.y + r * 0.28f), Size(r * 0.36f, r * 0.2f))
            drawOval(tc(0xFFE09070), Offset(sx - r * 0.12f, c.y + r * 0.31f), Size(r * 0.24f, r * 0.12f))
        }
        // limb darkening + terminator
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.55f)), c, r), r, c)
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), c.x + r * 0.2f, c.x + r), Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
    }
}

private fun DrawScope.rings(c: Offset, r: Float, back: Boolean, red: Boolean) {
    val col = if (red) Color(0xFFB03020) else Color(0xFFE8D6A8)
    val oval = Rect(c.x - r * 2.2f, c.y - r * 0.55f, c.x + r * 2.2f, c.y + r * 0.55f)
    val inner = Rect(c.x - r * 1.75f, c.y - r * 0.42f, c.x + r * 1.75f, c.y + r * 0.42f)
    val start = if (back) 180f else 0f
    for ((rect, a, w) in listOf(Triple(oval, 0.85f, r * 0.22f), Triple(inner, 0.6f, r * 0.14f))) {
        drawArc(col.copy(alpha = a), start, 180f, false, rect.topLeft, rect.size, style = Stroke(w))
    }
    drawArc(Color.Black.copy(alpha = 0.6f), start, 180f, false,
        Offset(c.x - r * 1.98f, c.y - r * 0.485f), Size(r * 3.96f, r * 0.97f), style = Stroke(r * 0.025f))
}

private fun DrawScope.rocky(c: Offset, r: Float, spin: Float, base: Color, dark: Color, red: Boolean, cap: Boolean) {
    fun tc(col: Color) = if (red) Color(col.red * 0.8f + col.green * 0.2f, 0f, 0f, col.alpha) else col
    drawCircle(Brush.radialGradient(listOf(tc(base).copy(alpha = 0.3f), Color.Transparent), c, r * 1.5f), r * 1.5f, c)
    val clip = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    clipPath(clip) {
        drawCircle(tc(base), r, c)
        val rnd = Random(11)
        repeat(18) {
            val lon = rnd.nextFloat() * 6.28f + spin * 6.28f * 2
            val lat = (rnd.nextFloat() - 0.5f) * 2.4f
            val x = sin(lon) * cos(lat); val front = cos(lon)
            if (front > -0.2f) {
                val p = c + Offset(x * r, -sin(lat) * r)
                val s = r * (0.06f + rnd.nextFloat() * 0.16f)
                drawOval(tc(dark).copy(alpha = 0.55f), Offset(p.x - s * front.coerceAtLeast(0.2f), p.y - s * 0.6f), Size(2 * s * front.coerceAtLeast(0.2f), s * 1.2f))
            }
        }
        if (cap) drawOval(tc(Color(0xFFF6F2EC)), Offset(c.x - r * 0.45f, c.y - r * 1.08f), Size(r * 0.9f, r * 0.42f))
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.6f)), c, r), r, c)
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), c.x + r * 0.2f, c.x + r), Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
    }
}
