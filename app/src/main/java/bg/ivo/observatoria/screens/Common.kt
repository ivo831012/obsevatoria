package bg.ivo.observatoria.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.ui.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

private val hm = SimpleDateFormat("HH:mm", Locale("bg"))
private val dm = SimpleDateFormat("d MMMM", Locale("bg"))
private val dmy = SimpleDateFormat("d MMMM yyyy", Locale("bg"))
private val wd = SimpleDateFormat("EEEE", Locale("bg"))

fun fmtTime(ms: Long): String = hm.format(Date(ms))
fun fmtDate(ms: Long): String = dm.format(Date(ms))
fun fmtDateYear(ms: Long): String = dmy.format(Date(ms))
fun fmtWeekday(ms: Long): String = wd.format(Date(ms)).replaceFirstChar { it.uppercase() }

fun dayLabel(ms: Long): String {
    val c = Calendar.getInstance(); val today = c.get(Calendar.DAY_OF_YEAR); val y = c.get(Calendar.YEAR)
    c.timeInMillis = ms
    val d = c.get(Calendar.DAY_OF_YEAR)
    return when {
        c.get(Calendar.YEAR) == y && d == today -> "Днес"
        c.get(Calendar.YEAR) == y && d == today + 1 -> "Утре"
        c.get(Calendar.YEAR) == y && d == today - 1 -> "Вчера"
        else -> fmtDate(ms)
    }
}

fun compassBg(az: Double): String {
    val names = listOf("С", "ССИ", "СИ", "ИСИ", "И", "ИЮИ", "ЮИ", "ЮЮИ", "Ю", "ЮЮЗ", "ЮЗ", "ЗЮЗ", "З", "ЗСЗ", "СЗ", "ССЗ")
    return names[((az / 22.5) + 0.5).toInt().mod(16)]
}

fun fmtDeg(v: Double) = "${v.roundToInt()}°"

fun fmtWeight(g: Double): String = when {
    g >= 1_000_000 -> String.format(Locale("bg"), "%.1f т", g / 1_000_000)
    g >= 1000 -> String.format(Locale("bg"), "%.2f кг", g / 1000)
    g >= 10 -> String.format(Locale("bg"), "%.0f г", g)
    else -> String.format(Locale("bg"), "%.1f г", g)
}

/** Simple section heading with an optional action on the right. */
@Composable
fun SectionHead(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val pal = LocalPalette.current
    Row(modifier.fillMaxWidth().padding(top = 26.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(title, T.display(18.sp, FontWeight.Normal, pal.text), Modifier.weight(1f))
        action?.invoke()
    }
}

/** A planet drawn as a lit sphere (optionally with rings). */
@Composable
fun PlanetOrb(color: Color, size: Dp, rings: Boolean = false, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension * (if (rings) 0.28f else 0.36f)
        drawPlanet(center, r, if (pal.isRed) pal.accent else color, rings, pal.isRed)
    }
}

fun DrawScope.drawPlanet(c: Offset, r: Float, color: Color, rings: Boolean, red: Boolean) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), c, r * 2.6f), r * 2.6f, c)
    if (rings) {
        drawOval(color.copy(alpha = 0.45f), Offset(c.x - r * 2.1f, c.y - r * 0.55f), androidx.compose.ui.geometry.Size(r * 4.2f, r * 1.1f),
            style = Stroke(r * 0.22f))
    }
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = if (red) 0.3f else 0.95f), color, color.copy(red = color.red * 0.3f, green = color.green * 0.3f, blue = color.blue * 0.35f)),
        c - Offset(r * 0.4f, r * 0.45f), r * 1.7f), r, c)
    if (rings) {
        val front = Path().apply {
            addArc(androidx.compose.ui.geometry.Rect(c.x - r * 2.1f, c.y - r * 0.55f, c.x + r * 2.1f, c.y + r * 0.55f), 0f, 180f)
        }
        drawPath(front, color.copy(alpha = 0.8f), style = Stroke(r * 0.22f))
    }
}

/** Moon disc drawn directly in a DrawScope (shared by sky map). */
fun DrawScope.drawMoon(c: Offset, r: Float, illum: Double, waxing: Boolean, lit: Color, dark: Color) {
    drawCircle(Brush.radialGradient(listOf(lit.copy(alpha = 0.3f * illum.toFloat()), Color.Transparent), c, r * 3f), r * 3f, c)
    drawCircle(dark, r, c)
    val k = (1 - 2 * illum).toFloat()
    val sgn = if (waxing) 1f else -1f
    val path = Path()
    val steps = 40
    for (i in 0..steps) {
        val a = -PI / 2 + PI * i / steps
        val x = cos(a).toFloat() * r * sgn; val y = sin(a).toFloat() * r
        if (i == 0) path.moveTo(c.x + x, c.y + y) else path.lineTo(c.x + x, c.y + y)
    }
    for (i in 0..steps) {
        val a = PI / 2 - PI * i / steps
        path.lineTo(c.x + cos(a).toFloat() * r * k * sgn, c.y + sin(a).toFloat() * r)
    }
    path.close()
    drawPath(path, lit)
    clipPath(path) { drawCircle(Color(0x22504860), r * 0.25f, c + Offset(-r * 0.2f, -r * 0.2f)) }
}

/** Altitude-through-the-night line chart. */
@Composable
fun AltitudeChart(points: List<Pair<Long, Double>>, modifier: Modifier = Modifier, color: Color? = null, showAxis: Boolean = true, now: Long? = null) {
    val pal = LocalPalette.current
    val c = color ?: pal.accent
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val t0 = points.first().first; val t1 = points.last().first
        val maxA = 90.0
        fun px(t: Long) = ((t - t0).toFloat() / (t1 - t0)) * size.width
        fun py(a: Double) = size.height * (1f - (a.coerceIn(-10.0, maxA) + 10).toFloat() / (maxA + 10).toFloat())
        if (showAxis) {
            for (a in listOf(0.0, 30.0, 60.0)) {
                drawLine(pal.glassEdge, Offset(0f, py(a)), Offset(size.width, py(a)), 1f,
                    pathEffect = if (a == 0.0) null else PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
            }
        }
        val path = Path(); val fill = Path()
        points.forEachIndexed { i, (t, a) ->
            val x = px(t); val y = py(a)
            if (i == 0) { path.moveTo(x, y); fill.moveTo(x, py(-10.0)); fill.lineTo(x, y) } else { path.lineTo(x, y); fill.lineTo(x, y) }
        }
        fill.lineTo(size.width, py(-10.0)); fill.close()
        drawPath(fill, Brush.verticalGradient(listOf(c.copy(alpha = 0.35f), Color.Transparent)))
        drawPath(path, Brush.horizontalGradient(listOf(c.copy(alpha = 0.6f), c, pal.accent2)), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        val best = points.maxByOrNull { it.second }!!
        val bp = Offset(px(best.first), py(best.second))
        drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), bp, 14.dp.toPx()), 14.dp.toPx(), bp)
        drawCircle(Color.White, 3.dp.toPx(), bp)
        if (now != null && now in t0..t1) {
            val x = px(now)
            drawLine(pal.text.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, size.height), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
        }
    }
}

/** Stars rating (1..5), tappable. */
@Composable
fun StarRating(value: Int, onChange: ((Int) -> Unit)?, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val pal = LocalPalette.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..5) {
            val on = i <= value
            Glyph(Ico.SPARK, if (on) pal.accent else pal.glassEdge, size,
                if (onChange != null) Modifier.pressable({ onChange(i) }) else Modifier)
        }
    }
}
