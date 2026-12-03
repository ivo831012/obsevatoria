package bg.ivo.observatoria.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class Ico { MOON, SKY, TARGET, ROCK, BOOK, GEAR, EYE, PLUS, CAMERA, IMAGE, CLOSE, BACK, PIN, SCOPE, REFRESH,
    CHECK, TRASH, SPARK, CLOUD, COMPASS, CLOCK, SAT, EDIT, FLIP, DOWN, UP, PALETTE, PHONE, GLOBE, LABEL, ROCKET, SHOWER, GRID, LINK }

@Composable
fun Glyph(ico: Ico, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawGlyph(ico, color) }
}

fun DrawScope.drawGlyph(ico: Ico, color: Color) {
    val w = size.minDimension
    val sw = w * 0.085f
    val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * w, y * w)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, p(x1, y1), p(x2, y2), sw, StrokeCap.Round)
    fun circle(x: Float, y: Float, r: Float, fill: Boolean = false) =
        if (fill) drawCircle(color, r * w, p(x, y)) else drawCircle(color, r * w, p(x, y), style = st)
    fun path(block: Path.() -> Unit, fill: Boolean = false) {
        val path = Path().apply(block)
        if (fill) drawPath(path, color) else drawPath(path, color, style = st)
    }
    when (ico) {
        Ico.MOON -> path({
            moveTo(0.62f * w, 0.12f * w)
            cubicTo(0.30f * w, 0.14f * w, 0.14f * w, 0.42f * w, 0.20f * w, 0.62f * w)
            cubicTo(0.28f * w, 0.88f * w, 0.62f * w, 0.96f * w, 0.84f * w, 0.70f * w)
            cubicTo(0.56f * w, 0.74f * w, 0.40f * w, 0.42f * w, 0.62f * w, 0.12f * w)
            close()
        })
        Ico.SKY -> {
            line(0.16f, 0.70f, 0.38f, 0.42f); line(0.38f, 0.42f, 0.62f, 0.56f); line(0.62f, 0.56f, 0.82f, 0.24f)
            circle(0.16f, 0.70f, 0.07f, true); circle(0.38f, 0.42f, 0.06f, true); circle(0.62f, 0.56f, 0.07f, true); circle(0.82f, 0.24f, 0.09f, true)
        }
        Ico.TARGET -> {
            circle(0.5f, 0.5f, 0.30f); circle(0.5f, 0.5f, 0.06f, true)
            line(0.5f, 0.06f, 0.5f, 0.22f); line(0.5f, 0.78f, 0.5f, 0.94f); line(0.06f, 0.5f, 0.22f, 0.5f); line(0.78f, 0.5f, 0.94f, 0.5f)
        }
        Ico.ROCK -> {
            path({
                moveTo(0.40f * w, 0.30f * w); lineTo(0.66f * w, 0.26f * w); lineTo(0.86f * w, 0.44f * w); lineTo(0.82f * w, 0.70f * w)
                lineTo(0.58f * w, 0.84f * w); lineTo(0.34f * w, 0.78f * w); lineTo(0.26f * w, 0.54f * w); close()
            })
            circle(0.56f, 0.52f, 0.07f); circle(0.68f, 0.66f, 0.04f)
            line(0.08f, 0.16f, 0.26f, 0.34f); line(0.06f, 0.36f, 0.18f, 0.46f)
        }
        Ico.BOOK -> {
            path({ moveTo(0.22f * w, 0.14f * w); lineTo(0.74f * w, 0.14f * w); lineTo(0.74f * w, 0.88f * w); lineTo(0.22f * w, 0.88f * w); close() })
            line(0.34f, 0.14f, 0.34f, 0.88f); line(0.46f, 0.34f, 0.64f, 0.34f); line(0.46f, 0.48f, 0.60f, 0.48f)
            circle(0.84f, 0.24f, 0.035f, true)
        }
        Ico.GEAR -> {
            circle(0.5f, 0.5f, 0.15f)
            for (i in 0 until 8) {
                val a = i * Math.PI / 4
                line(0.5f + 0.27f * cos(a).toFloat(), 0.5f + 0.27f * sin(a).toFloat(), 0.5f + 0.40f * cos(a).toFloat(), 0.5f + 0.40f * sin(a).toFloat())
            }
            circle(0.5f, 0.5f, 0.28f)
        }
        Ico.EYE -> {
            path({
                moveTo(0.06f * w, 0.5f * w); quadraticBezierTo(0.5f * w, 0.08f * w, 0.94f * w, 0.5f * w)
                quadraticBezierTo(0.5f * w, 0.92f * w, 0.06f * w, 0.5f * w); close()
            })
            circle(0.5f, 0.5f, 0.12f, true)
        }
        Ico.PLUS -> { line(0.5f, 0.18f, 0.5f, 0.82f); line(0.18f, 0.5f, 0.82f, 0.5f) }
        Ico.CAMERA -> {
            path({
                moveTo(0.10f * w, 0.32f * w); lineTo(0.32f * w, 0.32f * w); lineTo(0.40f * w, 0.20f * w); lineTo(0.60f * w, 0.20f * w)
                lineTo(0.68f * w, 0.32f * w); lineTo(0.90f * w, 0.32f * w); lineTo(0.90f * w, 0.80f * w); lineTo(0.10f * w, 0.80f * w); close()
            })
            circle(0.5f, 0.55f, 0.14f)
        }
        Ico.IMAGE -> {
            drawRoundRect(color, p(0.10f, 0.18f), Size(0.80f * w, 0.64f * w), androidx.compose.ui.geometry.CornerRadius(0.1f * w), style = st)
            path({ moveTo(0.16f * w, 0.74f * w); lineTo(0.40f * w, 0.48f * w); lineTo(0.56f * w, 0.62f * w); lineTo(0.66f * w, 0.54f * w); lineTo(0.84f * w, 0.74f * w) })
            circle(0.68f, 0.34f, 0.06f, true)
        }
        Ico.CLOSE -> { line(0.24f, 0.24f, 0.76f, 0.76f); line(0.76f, 0.24f, 0.24f, 0.76f) }
        Ico.BACK -> { line(0.66f, 0.18f, 0.32f, 0.5f); line(0.32f, 0.5f, 0.66f, 0.82f) }
        Ico.PIN -> {
            path({
                moveTo(0.5f * w, 0.92f * w); cubicTo(0.30f * w, 0.66f * w, 0.18f * w, 0.52f * w, 0.18f * w, 0.38f * w)
                cubicTo(0.18f * w, 0.18f * w, 0.34f * w, 0.06f * w, 0.5f * w, 0.06f * w)
                cubicTo(0.66f * w, 0.06f * w, 0.82f * w, 0.18f * w, 0.82f * w, 0.38f * w)
                cubicTo(0.82f * w, 0.52f * w, 0.70f * w, 0.66f * w, 0.5f * w, 0.92f * w); close()
            })
            circle(0.5f, 0.38f, 0.1f, true)
        }
        Ico.SCOPE -> {
            path({ moveTo(0.14f * w, 0.52f * w); lineTo(0.74f * w, 0.18f * w); lineTo(0.84f * w, 0.36f * w); lineTo(0.24f * w, 0.70f * w); close() })
            line(0.48f, 0.52f, 0.30f, 0.92f); line(0.48f, 0.52f, 0.66f, 0.92f); line(0.08f, 0.56f, 0.16f, 0.70f)
        }
        Ico.REFRESH -> {
            drawArc(color, 30f, 280f, false, p(0.18f, 0.18f), Size(0.64f * w, 0.64f * w), style = st)
            path({ moveTo(0.80f * w, 0.20f * w); lineTo(0.82f * w, 0.40f * w); lineTo(0.62f * w, 0.38f * w) })
        }
        Ico.CHECK -> path({ moveTo(0.18f * w, 0.52f * w); lineTo(0.42f * w, 0.74f * w); lineTo(0.84f * w, 0.26f * w) })
        Ico.TRASH -> {
            line(0.16f, 0.26f, 0.84f, 0.26f); line(0.40f, 0.26f, 0.42f, 0.14f); line(0.42f, 0.14f, 0.58f, 0.14f); line(0.58f, 0.14f, 0.60f, 0.26f)
            path({ moveTo(0.24f * w, 0.26f * w); lineTo(0.30f * w, 0.88f * w); lineTo(0.70f * w, 0.88f * w); lineTo(0.76f * w, 0.26f * w) })
        }
        Ico.SPARK -> path({
            moveTo(0.5f * w, 0.06f * w); lineTo(0.60f * w, 0.40f * w); lineTo(0.94f * w, 0.5f * w); lineTo(0.60f * w, 0.60f * w)
            lineTo(0.5f * w, 0.94f * w); lineTo(0.40f * w, 0.60f * w); lineTo(0.06f * w, 0.5f * w); lineTo(0.40f * w, 0.40f * w); close()
        }, fill = true)
        Ico.CLOUD -> path({
            moveTo(0.26f * w, 0.76f * w); cubicTo(0.06f * w, 0.76f * w, 0.06f * w, 0.48f * w, 0.26f * w, 0.48f * w)
            cubicTo(0.28f * w, 0.24f * w, 0.60f * w, 0.20f * w, 0.66f * w, 0.42f * w)
            cubicTo(0.92f * w, 0.40f * w, 0.96f * w, 0.76f * w, 0.72f * w, 0.76f * w); close()
        })
        Ico.COMPASS -> {
            circle(0.5f, 0.5f, 0.40f)
            path({ moveTo(0.5f * w, 0.18f * w); lineTo(0.60f * w, 0.5f * w); lineTo(0.5f * w, 0.82f * w); lineTo(0.40f * w, 0.5f * w); close() }, fill = true)
        }
        Ico.CLOCK -> { circle(0.5f, 0.5f, 0.38f); line(0.5f, 0.5f, 0.5f, 0.26f); line(0.5f, 0.5f, 0.66f, 0.60f) }
        Ico.SAT -> {
            drawRect(color, p(0.40f, 0.40f), Size(0.20f * w, 0.20f * w))
            path({ moveTo(0.08f * w, 0.30f * w); lineTo(0.34f * w, 0.30f * w); lineTo(0.34f * w, 0.70f * w); lineTo(0.08f * w, 0.70f * w); close() })
            path({ moveTo(0.66f * w, 0.30f * w); lineTo(0.92f * w, 0.30f * w); lineTo(0.92f * w, 0.70f * w); lineTo(0.66f * w, 0.70f * w); close() })
            line(0.5f, 0.40f, 0.5f, 0.18f)
        }
        Ico.EDIT -> {
            path({ moveTo(0.20f * w, 0.80f * w); lineTo(0.24f * w, 0.62f * w); lineTo(0.66f * w, 0.20f * w); lineTo(0.80f * w, 0.34f * w); lineTo(0.38f * w, 0.76f * w); close() })
            line(0.58f, 0.28f, 0.72f, 0.42f)
        }
        Ico.FLIP -> {
            drawArc(color, 200f, 140f, false, p(0.14f, 0.20f), Size(0.72f * w, 0.60f * w), style = st)
            drawArc(color, 20f, 140f, false, p(0.14f, 0.20f), Size(0.72f * w, 0.60f * w), style = st)
            path({ moveTo(0.78f * w, 0.30f * w); lineTo(0.86f * w, 0.44f * w); lineTo(0.70f * w, 0.44f * w) })
        }
        Ico.DOWN -> { line(0.5f, 0.14f, 0.5f, 0.64f); path({ moveTo(0.30f * w, 0.46f * w); lineTo(0.5f * w, 0.66f * w); lineTo(0.70f * w, 0.46f * w) }); line(0.18f, 0.86f, 0.82f, 0.86f) }
        Ico.UP -> { line(0.5f, 0.68f, 0.5f, 0.18f); path({ moveTo(0.30f * w, 0.36f * w); lineTo(0.5f * w, 0.16f * w); lineTo(0.70f * w, 0.36f * w) }); line(0.18f, 0.86f, 0.82f, 0.86f) }
        Ico.PALETTE -> {
            circle(0.5f, 0.5f, 0.38f)
            circle(0.36f, 0.36f, 0.06f, true); circle(0.56f, 0.30f, 0.06f, true); circle(0.68f, 0.48f, 0.06f, true); circle(0.40f, 0.62f, 0.08f, true)
        }
        Ico.GLOBE -> {
            circle(0.5f, 0.5f, 0.38f)
            drawOval(color, p(0.32f, 0.12f), Size(0.36f * w, 0.76f * w), style = st)
            line(0.12f, 0.5f, 0.88f, 0.5f)
        }
        Ico.LABEL -> {
            path({ moveTo(0.12f * w, 0.30f * w); lineTo(0.62f * w, 0.30f * w); lineTo(0.88f * w, 0.5f * w); lineTo(0.62f * w, 0.70f * w); lineTo(0.12f * w, 0.70f * w); close() })
            circle(0.62f, 0.5f, 0.05f, true)
        }
        Ico.ROCKET -> {
            path({ moveTo(0.5f * w, 0.08f * w); cubicTo(0.70f * w, 0.24f * w, 0.70f * w, 0.52f * w, 0.62f * w, 0.70f * w)
                lineTo(0.38f * w, 0.70f * w); cubicTo(0.30f * w, 0.52f * w, 0.30f * w, 0.24f * w, 0.5f * w, 0.08f * w); close() })
            circle(0.5f, 0.38f, 0.06f, true)
            line(0.44f, 0.80f, 0.42f, 0.92f); line(0.56f, 0.80f, 0.58f, 0.92f)
        }
        Ico.SHOWER -> {
            line(0.20f, 0.14f, 0.52f, 0.46f); line(0.46f, 0.10f, 0.86f, 0.50f); line(0.14f, 0.44f, 0.40f, 0.70f)
            circle(0.56f, 0.50f, 0.06f, true); circle(0.90f, 0.54f, 0.06f, true); circle(0.44f, 0.74f, 0.06f, true)
        }
        Ico.GRID -> {
            for (i in 0..1) for (j in 0..1) drawRoundRect(color, p(0.14f + i * 0.40f, 0.14f + j * 0.40f), Size(0.32f * w, 0.32f * w),
                androidx.compose.ui.geometry.CornerRadius(0.06f * w), style = st)
        }
        Ico.LINK -> {
            drawRoundRect(color, p(0.10f, 0.36f), Size(0.44f * w, 0.28f * w), androidx.compose.ui.geometry.CornerRadius(0.14f * w), style = st)
            drawRoundRect(color, p(0.46f, 0.36f), Size(0.44f * w, 0.28f * w), androidx.compose.ui.geometry.CornerRadius(0.14f * w), style = st)
        }
        Ico.PHONE -> {
            drawRoundRect(color, p(0.28f, 0.08f), Size(0.44f * w, 0.84f * w), androidx.compose.ui.geometry.CornerRadius(0.1f * w), style = st)
            circle(0.5f, 0.78f, 0.035f, true)
        }
    }
}
