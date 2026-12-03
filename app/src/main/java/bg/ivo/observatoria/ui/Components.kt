package bg.ivo.observatoria.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*
import kotlin.random.Random

/* ---------- tilt (gravity sensor) for parallax ---------- */

val LocalTilt = staticCompositionLocalOf<State<Offset>> { mutableStateOf(Offset.Zero) }

@Composable
fun rememberTilt(): State<Offset> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var sx = 0f; var sy = 0f
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val tx = (-e.values[0] / 9.81f).coerceIn(-1f, 1f)
                val ty = ((e.values[1] - 6.5f) / 9.81f).coerceIn(-1f, 1f)
                sx += (tx - sx) * 0.08f; sy += (ty - sy) * 0.08f
                state.value = Offset(sx, sy)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(l) }
    }
    return state
}

/* ---------- living space background ---------- */

private class BgStar(val x: Float, val y: Float, val r: Float, val depth: Float, val phase: Float, val speed: Float, val warm: Boolean)

@Composable
fun SpaceBackground(modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val tilt = LocalTilt.current
    val stars = remember {
        val rnd = Random(42)
        List(260) {
            BgStar(rnd.nextFloat(), rnd.nextFloat(), 0.4f + rnd.nextFloat().pow(3) * 2.2f, 0.2f + rnd.nextFloat() * 0.8f,
                rnd.nextFloat() * 6.28f, 0.6f + rnd.nextFloat() * 1.8f, rnd.nextFloat() < 0.18f)
        }
    }
    val inf = rememberInfiniteTransition(label = "bg")
    val time by inf.animateFloat(0f, 1000f, infiniteRepeatable(tween(1_000_000, easing = LinearEasing)), label = "t")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(pal.bg1, pal.bg0, pal.bg0)))
        val tx = tilt.value.x; val ty = tilt.value.y
        // nebula clouds
        val n1 = Offset(w * (0.18f + 0.04f * sin(time * 0.05f)) + tx * 30f, h * (0.22f + 0.03f * cos(time * 0.04f)) + ty * 30f)
        drawCircle(Brush.radialGradient(listOf(pal.nebulaA.copy(alpha = 0.55f), pal.nebulaA.copy(alpha = 0.12f), Color.Transparent), n1, w * 0.85f), w * 0.85f, n1)
        val n2 = Offset(w * (0.92f + 0.05f * cos(time * 0.03f)) + tx * 45f, h * (0.62f + 0.04f * sin(time * 0.035f)) + ty * 45f)
        drawCircle(Brush.radialGradient(listOf(pal.nebulaB.copy(alpha = 0.45f), pal.nebulaB.copy(alpha = 0.08f), Color.Transparent), n2, w * 0.9f), w * 0.9f, n2)
        val n3 = Offset(w * 0.4f + tx * 20f, h * (1.02f + 0.02f * sin(time * 0.06f)))
        drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.16f), Color.Transparent), n3, w * 0.7f), w * 0.7f, n3)
        // stars
        for (s in stars) {
            val tw = 0.55f + 0.45f * sin(time * s.speed + s.phase)
            val px = (s.x * w + tx * 60f * s.depth + w) % w
            val py = (s.y * h + ty * 60f * s.depth + h) % h
            val c = if (pal.isRed) pal.star else if (s.warm) Color(0xFFFFE2C0) else pal.star
            drawCircle(c.copy(alpha = (0.25f + 0.75f * tw) * s.depth), s.r * density * 0.75f, Offset(px, py))
            if (s.r > 2.0f) {
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.35f * tw), Color.Transparent), Offset(px, py), s.r * density * 4f),
                    s.r * density * 4f, Offset(px, py))
            }
        }
    }
}

/* ---------- press animation ---------- */

@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, pressedScale: Float = 0.94f): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) pressedScale else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "p")
    val haptic = LocalHapticFeedback.current
    return this
        .scale(sc)
        .clickable(src, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/* ---------- glass panel ---------- */

@Composable
fun Glass(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    glow: Color? = null,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .drawBehind {
                if (glow != null) {
                    drawRoundRect(
                        Brush.radialGradient(listOf(glow.copy(alpha = 0.28f), Color.Transparent), Offset(size.width * 0.2f, 0f), size.maxDimension),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner.toPx())
                    )
                }
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(pal.glass.copy(alpha = pal.glass.alpha * 1.6f), pal.glass.copy(alpha = pal.glass.alpha * 0.5f)),
                Offset.Zero, Offset(900f, 1400f)))
            .border(1.dp, Brush.linearGradient(listOf(pal.glassEdge, pal.glassEdge.copy(alpha = 0.04f), pal.accent.copy(alpha = 0.18f)),
                Offset.Zero, Offset(1000f, 1000f)), shape)
            .padding(padding),
        content = content
    )
}

/* ---------- lens button: round, glowing rim that "focuses" on press ---------- */

@Composable
fun LensButton(
    ico: Ico, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 52.dp,
    tint: Color? = null, filled: Boolean = false, enabled: Boolean = true
) {
    val pal = LocalPalette.current
    val c = tint ?: pal.accent
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val focus by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "f")
    val inf = rememberInfiniteTransition(label = "lens")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "r")
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .size(size)
            .scale(1f - 0.07f * focus)
            .clickable(src, null, enabled = enabled) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .drawBehind {
                val r = this.size.minDimension / 2
                val ctr = center
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.30f + 0.25f * focus), Color.Transparent), ctr, r * 1.6f), r * 1.6f, ctr)
                drawCircle(
                    if (filled) Brush.radialGradient(listOf(c.copy(alpha = 0.95f), c.copy(alpha = 0.55f), pal.bg0), ctr - Offset(r * .3f, r * .3f), r * 1.5f)
                    else Brush.radialGradient(listOf(pal.bg1.copy(alpha = 0.9f), pal.bg0.copy(alpha = 0.95f)), ctr - Offset(r * .3f, r * .3f), r * 1.4f),
                    r, ctr
                )
                rotate(rot + focus * 120f, ctr) {
                    drawCircle(
                        Brush.sweepGradient(listOf(c.copy(alpha = 0.05f), c, pal.accent2, c.copy(alpha = 0.05f), c.copy(alpha = 0.6f), c.copy(alpha = 0.05f)), ctr),
                        r - 1.2.dp.toPx(), ctr, style = Stroke(1.6.dp.toPx() + 1.4.dp.toPx() * focus)
                    )
                }
                // inner focus ring
                drawCircle(c.copy(alpha = 0.18f + 0.5f * focus), r * (0.78f - 0.1f * focus), ctr, style = Stroke(1.dp.toPx()))
                // glint
                drawCircle(Color.White.copy(alpha = if (pal.isRed) 0.08f else 0.22f), r * 0.16f, ctr - Offset(r * 0.42f, r * 0.42f))
            },
        contentAlignment = Alignment.Center
    ) {
        Glyph(ico, if (filled) pal.bg0 else c, size * 0.42f)
    }
}

/* ---------- capsule button with orbiting light on its border ---------- */

@Composable
fun OrbitButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, ico: Ico? = null, primary: Boolean = true, enabled: Boolean = true) {
    val pal = LocalPalette.current
    val inf = rememberInfiniteTransition(label = "orb")
    val phase by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "ph")
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .height(54.dp)
            .pressable(onClick, enabled)
            .drawBehind {
                val cr = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                if (primary) {
                    drawRoundRect(Brush.horizontalGradient(listOf(pal.accent, pal.accent2)), cornerRadius = cr, alpha = if (enabled) 1f else 0.35f)
                    // moving sheen
                    val x = (phase * 1.6f - 0.3f) * size.width
                    drawRoundRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                        Offset(x - 120f, 0f), Offset(x + 120f, size.height)), cornerRadius = cr)
                } else {
                    drawRoundRect(pal.glass, cornerRadius = cr)
                    drawRoundRect(
                        Brush.sweepGradient(
                            listOf(pal.accent.copy(alpha = 0.15f), pal.accent, pal.accent2, pal.accent.copy(alpha = 0.15f)),
                            Offset(size.width * (0.5f + 0.5f * cos(phase * 6.283f)), size.height * (0.5f + 0.5f * sin(phase * 6.283f)))
                        ),
                        cornerRadius = cr, style = Stroke(1.5.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (ico != null) { Glyph(ico, if (primary) pal.bg0 else pal.accent, 18.dp); Spacer(Modifier.width(10.dp)) }
            BasicText(text, style = T.body(15.sp, FontWeight.ExtraBold, if (primary) pal.bg0 else pal.text))
        }
    }
}

/* ---------- chip ---------- */

@Composable
fun StarChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color? = null) {
    val pal = LocalPalette.current
    val c = color ?: pal.accent
    val a by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "chip")
    Box(
        modifier
            .pressable(onClick)
            .clip(RoundedCornerShape(50))
            .background(lerp(pal.glass, c.copy(alpha = 0.9f), a))
            .border(1.dp, lerp(pal.glassEdge, c, a), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        BasicText(text, style = T.body(13.sp, FontWeight.Bold, lerp(pal.textDim, pal.bg0, a)))
    }
}

/* ---------- text helpers ---------- */

@Composable
fun Txt(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, align: TextAlign? = null) {
    BasicText(text, modifier, style = if (align != null) style.copy(textAlign = align) else style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    val pal = LocalPalette.current
    Txt(text, T.body(13.sp, FontWeight.SemiBold, color ?: pal.accent), modifier)
}

@Composable
fun ScreenTitle(eyebrow: String, title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val pal = LocalPalette.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Eyebrow(eyebrow)
            Spacer(Modifier.height(6.dp))
            Txt(title, T.display(28.sp, FontWeight.SemiBold, pal.text))
        }
        trailing()
    }
}

/* ---------- glass text field ---------- */

@Composable
fun Field(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    numeric: Boolean = false, singleLine: Boolean = true, minHeight: Dp = 54.dp, placeholder: String = ""
) {
    val pal = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val a by animateFloatAsState(if (focused) 1f else 0f, tween(220), label = "fld")
    Column(modifier) {
        Txt(label, T.body(12.sp, FontWeight.SemiBold, lerp(pal.textDim, pal.accent, a)))
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value, onChange,
            Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .onFocusChangedCompat { focused = it }
                .clip(RoundedCornerShape(18.dp))
                .background(pal.glass)
                .border(1.dp, lerp(pal.glassEdge, pal.accent, a), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 15.dp),
            textStyle = T.body(16.sp, FontWeight.Medium, pal.text),
            singleLine = singleLine,
            cursorBrush = SolidColor(pal.accent),
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) Txt(placeholder, T.body(16.sp, FontWeight.Medium, pal.textFaint))
                    inner()
                }
            }
        )
    }
}

fun Modifier.onFocusChangedCompat(cb: (Boolean) -> Unit): Modifier =
    this.onFocusChanged { cb(it.isFocused) }

/* ---------- score ring ---------- */

@Composable
fun ScoreRing(score: Int?, modifier: Modifier = Modifier, size: Dp = 190.dp) {
    val pal = LocalPalette.current
    val target = (score ?: 0) / 10f
    val prog = remember { Animatable(0f) }
    LaunchedEffect(score) { prog.animateTo(target, spring(dampingRatio = 0.7f, stiffness = 30f)) }
    val inf = rememberInfiniteTransition(label = "ring")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "s")
    val col = when {
        score == null -> pal.textFaint
        score >= 7 -> pal.good
        score >= 4 -> pal.warn
        else -> pal.bad
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 10.dp.toPx()
            val r = this.size.minDimension / 2 - sw * 1.6f
            val tl = center - Offset(r, r)
            val sz = Size(r * 2, r * 2)
            // ticks like a focuser dial
            rotate(spin, center) {
                for (i in 0 until 72) {
                    val ang = i * 5f * PI.toFloat() / 180f
                    val long = i % 6 == 0
                    val r1 = r + sw * 1.0f; val r2 = r + sw * (if (long) 1.6f else 1.3f)
                    drawLine(pal.textFaint.copy(alpha = if (long) 0.7f else 0.35f),
                        center + Offset(cos(ang) * r1, sin(ang) * r1), center + Offset(cos(ang) * r2, sin(ang) * r2), 1.2.dp.toPx())
                }
            }
            drawArc(pal.glassEdge, 135f, 270f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            val sweep = 270f * prog.value
            if (sweep > 0.5f) {
                drawArc(
                    Brush.sweepGradient(listOf(pal.accent2, col, pal.accent, pal.accent2), center),
                    135f, sweep, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round)
                )
                val endA = (135f + sweep) * PI.toFloat() / 180f
                val e = center + Offset(cos(endA) * r, sin(endA) * r)
                drawCircle(Brush.radialGradient(listOf(Color.White, col.copy(alpha = 0.7f), Color.Transparent), e, sw * 2.2f), sw * 2.2f, e)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(if (score == null) "—" else ((prog.value * 10f).roundToInt()).toString(), T.display(64.sp, FontWeight.Light, pal.text))
            Txt("от 10", T.body(12.sp, FontWeight.Medium, pal.textFaint))
        }
    }
}

/* ---------- moon disc ---------- */

@Composable
fun MoonDisc(illum: Double, waxing: Boolean, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val pal = LocalPalette.current
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2 * 0.86f
        val c = center
        val lit = if (pal.isRed) pal.accent else Color(0xFFF3EEDF)
        val dark = if (pal.isRed) Color(0xFF1A0000) else Color(0xFF22213A)
        drawCircle(Brush.radialGradient(listOf(lit.copy(alpha = 0.25f * illum.toFloat()), Color.Transparent), c, r * 1.8f), r * 1.8f, c)
        drawCircle(dark, r, c)
        // lit part: half disc + terminator ellipse
        val k = (1 - 2 * illum).toFloat() // +1 new, -1 full
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val a = -PI / 2 + PI * i / steps
            val x = cos(a).toFloat() * r * (if (waxing) 1f else -1f)
            val y = sin(a).toFloat() * r
            if (i == 0) path.moveTo(c.x + x, c.y + y) else path.lineTo(c.x + x, c.y + y)
        }
        for (i in 0..steps) {
            val a = PI / 2 - PI * i / steps
            val x = cos(a).toFloat() * r * k * (if (waxing) 1f else -1f)
            val y = sin(a).toFloat() * r
            path.lineTo(c.x + x, c.y + y)
        }
        path.close()
        drawPath(path, Brush.radialGradient(listOf(Color.White.copy(alpha = if (pal.isRed) 0.4f else 1f), lit), c - Offset(r * 0.3f, r * 0.3f), r * 1.6f))
        // maria
        clipPath(path) {
            val m = if (pal.isRed) Color(0x33000000) else Color(0x22605A70)
            drawCircle(m, r * 0.22f, c + Offset(-r * 0.2f, -r * 0.25f))
            drawCircle(m, r * 0.16f, c + Offset(r * 0.25f, -r * 0.05f))
            drawCircle(m, r * 0.12f, c + Offset(-r * 0.05f, r * 0.3f))
            drawCircle(m, r * 0.09f, c + Offset(r * 0.35f, r * 0.35f))
        }
        drawCircle(lit.copy(alpha = 0.18f), r, c, style = Stroke(1.dp.toPx()))
    }
}

/* ---------- small stat ---------- */

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, color: Color? = null) {
    val pal = LocalPalette.current
    Column(modifier) {
        Txt(label, T.body(11.sp, FontWeight.Medium, pal.textFaint))
        Spacer(Modifier.height(4.dp))
        Txt(value, T.display(17.sp, FontWeight.Normal, color ?: pal.text), maxLines = 1)
    }
}

/* ---------- custom slider ---------- */

@Composable
fun StarSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    var widthPx by remember { mutableStateOf(1f) }
    val onCh by rememberUpdatedState(onChange)
    val rng by rememberUpdatedState(range)
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChangedCompat { widthPx = it.toFloat() }
            .pointerDragCompat { x -> onCh(rng.start + (x / widthPx).coerceIn(0f, 1f) * (rng.endInclusive - rng.start)) }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2
            drawLine(pal.glassEdge, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(Brush.horizontalGradient(listOf(pal.accent2, pal.accent)), Offset(0f, y), Offset(size.width * frac, y), 4.dp.toPx(), StrokeCap.Round)
            val k = Offset(size.width * frac, y)
            drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.6f), Color.Transparent), k, 22.dp.toPx()), 22.dp.toPx(), k)
            drawCircle(pal.text, 9.dp.toPx(), k)
            drawCircle(pal.accent, 4.dp.toPx(), k)
        }
    }
}

fun Modifier.onSizeChangedCompat(cb: (Int) -> Unit): Modifier =
    this.onSizeChanged { cb(it.width) }

fun Modifier.pointerDragCompat(cb: (Float) -> Unit): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        cb(down.position.x)
        drag(down.id) { change -> cb(change.position.x); change.consume() }
    }
}
