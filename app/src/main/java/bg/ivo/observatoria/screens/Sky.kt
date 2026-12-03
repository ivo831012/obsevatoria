package bg.ivo.observatoria.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.astro.*
import bg.ivo.observatoria.ui.*
import kotlinx.coroutines.delay
import kotlin.math.*

private class SkyObj(val kind: Int, val name: String, val alt: Double, val az: Double, val mag: Double, val color: Color,
                     val ref: String? = null, val sub: String = "")

private const val K_STAR = 0
private const val K_PLANET = 1
private const val K_MOON = 2
private const val K_SUN = 3
private const val K_DSO = 4

@Composable
fun SkyScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    var az0 by remember { mutableStateOf(180.0) }
    var alt0 by remember { mutableStateOf(35.0) }
    var fov by remember { mutableStateOf(110.0) }
    var follow by remember { mutableStateOf(false) }
    var offsetH by remember { mutableStateOf(0f) }
    var selected by remember { mutableStateOf<SkyObj?>(null) }
    var targetKey by remember { mutableStateOf<String?>(null) }
    var journey by remember { mutableStateOf<JourneyTarget?>(null) }
    var foundOnce by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    DisposableEffect(journey) { app.immersive = journey != null; onDispose { app.immersive = false } }
    var clock by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); clock = System.currentTimeMillis() } }

    // device orientation → view direction
    DisposableEffect(follow) {
        if (!follow) return@DisposableEffect onDispose { }
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rv = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val m = FloatArray(9)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(m, e.values)
                val x = -m[2].toDouble(); val y = -m[5].toDouble(); val z = -m[8].toDouble()
                val a = norm360(atan2(x, y) * RAD)
                val h = asin(z.coerceIn(-1.0, 1.0)) * RAD
                val da = norm180(a - az0)
                az0 = norm360(az0 + da * 0.18)
                alt0 = (alt0 + (h - alt0) * 0.18).coerceIn(-20.0, 89.5)
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (rv != null) sm.registerListener(l, rv, SensorManager.SENSOR_DELAY_GAME)
        else app.say("Телефонът няма нужния сензор за ориентация")
        onDispose { sm.unregisterListener(l) }
    }

    val time = clock + (offsetH * 3600_000L).toLong()
    val o = app.observer
    val objs = remember(time / 60_000L, o.lat, o.lon) { buildSky(time, o) }
    val sunAlt = remember(time / 60_000L, o.lat, o.lon) { Astro.sunAlt(time, o) }
    val moonInfo = remember(time / 600_000L) { Astro.moon(time) }
    val starPos = remember(time / 60_000L, o.lat, o.lon) {
        Catalog.stars.associate { s -> s.id to Astro.toHoriz(Astro.precess(s.raH * 15, s.dec, time), time, o) }
    }
    val objsNow by rememberUpdatedState(objs)
    val selNow by rememberUpdatedState(selected)
    val target = targetKey?.let { k -> objs.firstOrNull { keyOf(it) == k } }
    val centerObj = remember(objs, az0.toInt(), alt0.toInt()) {
        objs.filter { it.kind != K_STAR || it.name.isNotEmpty() }
            .minByOrNull { sep(it.alt, it.az, alt0, az0) }?.takeIf { sep(it.alt, it.az, alt0, az0) < 7.0 }
    }
    val tSep = target?.let { sep(it.alt, it.az, alt0, az0) }
    LaunchedEffect(tSep != null && tSep < 2.5) {
        if (tSep != null && tSep < 2.5 && !foundOnce) {
            foundOnce = true
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            app.say("Намерено: ${target?.name ?: ""}")
        }
    }
    val tf = remember {
        android.graphics.Paint().apply { isAntiAlias = true; textSize = 34f }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(follow) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val before = fov
                        fov = (fov / zoom).coerceIn(15.0, 170.0)
                        val sel = selNow
                        if (zoom > 1.02f && before <= 15.5 && sel != null) {
                            journey = toJourney(sel); fov = 40.0
                        }
                        if (!follow) {
                            val scale = (size.width / 2f) / (2 * tan(fov * DEG / 4)).toFloat()
                            az0 = norm360(az0 - pan.x / scale * RAD / max(0.35, cos(alt0 * DEG)))
                            alt0 = (alt0 + pan.y / scale * RAD).coerceIn(-15.0, 89.0)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val proj = Projector(az0, alt0, fov, size.width.toFloat(), size.height.toFloat())
                        var best: SkyObj? = null; var bd = 70f * density
                        for (ob in objsNow) {
                            val p = proj.project(ob.alt, ob.az) ?: continue
                            val dd = (p - pos).getDistance()
                            if (dd < bd) { bd = dd; best = ob }
                        }
                        selected = best
                    }
                }
        ) {
            val proj = Projector(az0, alt0, fov, size.width, size.height)
            val red = pal.isRed
            // sky colour by sun altitude
            val dayF = ((sunAlt + 12) / 18).coerceIn(0.0, 1.0).toFloat()
            val skyTop = if (red) Color.Black else androidx.compose.ui.graphics.lerp(pal.bg0, Color(0xFF2E5C9A), dayF)
            val skyBot = if (red) Color(0xFF120000) else androidx.compose.ui.graphics.lerp(pal.bg1, Color(0xFF8FB8E0), dayF)
            drawRect(Brush.verticalGradient(listOf(skyTop, skyBot)))

            // alt-az grid
            val gridC = pal.textFaint.copy(alpha = 0.18f)
            for (alt in listOf(30.0, 60.0)) {
                var prev: Offset? = null
                var a = 0.0
                while (a <= 360.0) {
                    val p = proj.project(alt, a)
                    if (p != null && prev != null && (p - prev).getDistance() < size.width) drawLine(gridC, prev, p, 1f)
                    prev = p; a += 4.0
                }
            }

            // constellation lines + names
            val lineC = pal.accent.copy(alpha = if (red) 0.35f else 0.28f)
            for (cst in Catalog.constellations) {
                for ((a, b) in cst.lines) {
                    val ha = starPos[a] ?: continue; val hb = starPos[b] ?: continue
                    val pa = proj.project(ha.alt, ha.az) ?: continue
                    val pb = proj.project(hb.alt, hb.az) ?: continue
                    if ((pa - pb).getDistance() > size.width) continue
                    drawLine(lineC, pa, pb, 1.4f * density)
                }
                if (fov < 120) {
                    val hl = starPos[cst.labelStar] ?: continue
                    val pl = proj.project(hl.alt, hl.az) ?: continue
                    tf.color = pal.accent.copy(alpha = 0.55f).toArgb(); tf.textSize = 11f * density; tf.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.ITALIC)
                    drawContext.canvas.nativeCanvas.drawText(cst.name, pl.x + 10 * density, pl.y + 18 * density, tf)
                }
            }

            val zoomBoost = (110.0 / fov).pow(0.35).toFloat()
            tf.typeface = android.graphics.Typeface.DEFAULT_BOLD
            for (ob in objs) {
                val p = proj.project(ob.alt, ob.az) ?: continue
                if (p.x < -50 || p.y < -50 || p.x > size.width + 50 || p.y > size.height + 50) continue
                val col = if (red) pal.star else ob.color
                when (ob.kind) {
                    K_STAR -> {
                        val r = (max(0.6, (5.2 - ob.mag) * 0.9) * zoomBoost).toFloat() * density
                        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.55f), Color.Transparent), p, r * 3.2f), r * 3.2f, p)
                        drawCircle(col, r * 0.7f, p)
                        if (ob.name.isNotEmpty() && (ob.mag < 1.6 || fov < 60)) {
                            tf.color = pal.text.copy(alpha = 0.75f).toArgb(); tf.textSize = 12f * density
                            drawContext.canvas.nativeCanvas.drawText(ob.name, p.x + r + 6 * density, p.y - r, tf)
                        }
                    }
                    K_DSO -> {
                        if (fov < 140) {
                            val c2 = if (red) pal.accent else pal.accent2
                            drawCircle(c2.copy(alpha = 0.75f), 6f * density, p, style = Stroke(1.4f * density))
                            if (fov < 80) {
                                tf.color = c2.copy(alpha = 0.85f).toArgb(); tf.textSize = 11f * density
                                drawContext.canvas.nativeCanvas.drawText(ob.ref ?: ob.name, p.x + 9 * density, p.y + 4 * density, tf)
                            }
                        }
                    }
                    K_PLANET -> {
                        drawPlanet(p, 5.5f * density * zoomBoost, col, ob.name == "Сатурн", red)
                        tf.color = col.toArgb(); tf.textSize = 13f * density
                        drawContext.canvas.nativeCanvas.drawText(ob.name, p.x + 12 * density, p.y + 5 * density, tf)
                    }
                    K_MOON -> {
                        drawMoon(p, 12f * density * zoomBoost, moonInfo.illum, moonInfo.waxing, if (red) pal.accent else Color(0xFFF3EEDF), if (red) Color(0xFF1A0000) else Color(0xFF2A2840))
                        tf.color = pal.text.toArgb(); tf.textSize = 13f * density
                        drawContext.canvas.nativeCanvas.drawText("Луната", p.x + 18 * density * zoomBoost, p.y + 5 * density, tf)
                    }
                    K_SUN -> {
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D0), Color(0x55FFC94A), Color.Transparent), p, 60f * density), 60f * density, p)
                        drawCircle(if (red) pal.accent else Color(0xFFFFF3C0), 14f * density, p)
                    }
                }
            }

            // ground (horizon is a circle in stereographic projection)
            val h1 = proj.projectRaw(0.0, az0 + 90); val h2 = proj.projectRaw(0.0, az0 - 90); val h3 = proj.projectRaw(0.0, az0)
            val circ = circleThrough(h1, h2, h3)
            val ground = if (red) Color(0xFF0A0000) else androidx.compose.ui.graphics.lerp(Color(0xFF07080E), Color(0xFF1C2A22), dayF)
            if (circ != null) {
                val (cc, rr) = circ
                val nadir = proj.projectRaw(-89.9, az0)
                val inside = (nadir - cc).getDistance() < rr
                val path = Path()
                if (inside) {
                    path.addOval(androidx.compose.ui.geometry.Rect(cc.x - rr, cc.y - rr, cc.x + rr, cc.y + rr))
                } else {
                    path.fillType = PathFillType.EvenOdd
                    path.addRect(androidx.compose.ui.geometry.Rect(-5000f, -5000f, size.width + 5000f, size.height + 5000f))
                    path.addOval(androidx.compose.ui.geometry.Rect(cc.x - rr, cc.y - rr, cc.x + rr, cc.y + rr))
                }
                drawPath(path, ground.copy(alpha = 0.94f))
                drawCircle(pal.accent.copy(alpha = 0.5f), rr, cc, style = Stroke(1.5f * density))
            }
            // compass points
            val names = listOf("С", "СИ", "И", "ЮИ", "Ю", "ЮЗ", "З", "СЗ")
            tf.typeface = android.graphics.Typeface.DEFAULT_BOLD
            names.forEachIndexed { i, n ->
                val p = proj.project(0.0, i * 45.0) ?: return@forEachIndexed
                tf.color = (if (i == 0) pal.accent2 else pal.text).copy(alpha = 0.85f).toArgb(); tf.textSize = (if (i % 2 == 0) 16f else 12f) * density
                val w = tf.measureText(n)
                drawContext.canvas.nativeCanvas.drawText(n, p.x - w / 2, p.y + 24 * density, tf)
            }

            // selection reticle
            selected?.let { s ->
                val p = proj.project(s.alt, s.az) ?: return@let
                val rr = 22f * density
                drawCircle(pal.accent, rr, p, style = Stroke(1.6f * density))
                for (k in 0 until 4) {
                    val a = k * PI / 2 + PI / 4
                    drawLine(pal.accent, p + Offset((cos(a) * rr * 1.15f).toFloat(), (sin(a) * rr * 1.15f).toFloat()),
                        p + Offset((cos(a) * rr * 1.6f).toFloat(), (sin(a) * rr * 1.6f).toFloat()), 2f * density)
                }
            }
        }

        // target arrow / ring and centre reticle (drawn on top)
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2; val cy = size.height * 0.46f
            if (follow) {
                val rr = 30f * density
                drawCircle(pal.text.copy(alpha = 0.7f), rr, Offset(cx, cy), style = Stroke(1.4f * density))
                for (k in 0 until 4) {
                    val a = k * PI / 2
                    drawLine(pal.text.copy(alpha = 0.7f), Offset(cx + (cos(a) * rr * 0.55f).toFloat(), cy + (sin(a) * rr * 0.55f).toFloat()),
                        Offset(cx + (cos(a) * rr * 1.35f).toFloat(), cy + (sin(a) * rr * 1.35f).toFloat()), 1.4f * density)
                }
            }
            val tg = target ?: return@Canvas
            val dAz = norm180(tg.az - az0) * cos(alt0 * DEG)
            val dAlt = tg.alt - alt0
            val ang = atan2(-dAlt, dAz)
            val dist = sqrt(dAz * dAz + dAlt * dAlt)
            val near = dist < fov * 0.35
            val col = pal.accent2
            if (near) {
                val proj = Projector(az0, alt0, fov, size.width, size.height)
                val p = proj.project(tg.alt, tg.az) ?: return@Canvas
                val pulse = (System.currentTimeMillis() % 1200) / 1200f
                drawCircle(col.copy(alpha = 1 - pulse), (24f + 30f * pulse) * density, p, style = Stroke(2f * density))
                drawCircle(col, 24f * density, p, style = Stroke(2.5f * density))
            } else {
                val rr = min(size.width, size.height) * 0.36f
                val p = Offset(cx + (cos(ang) * rr).toFloat(), cy + (sin(ang) * rr).toFloat())
                val path = Path().apply {
                    moveTo(p.x + (cos(ang) * 26 * density).toFloat(), p.y + (sin(ang) * 26 * density).toFloat())
                    lineTo(p.x + (cos(ang + 2.5) * 18 * density).toFloat(), p.y + (sin(ang + 2.5) * 18 * density).toFloat())
                    lineTo(p.x + (cos(ang - 2.5) * 18 * density).toFloat(), p.y + (sin(ang - 2.5) * 18 * density).toFloat())
                    close()
                }
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.5f), Color.Transparent), p, 50f * density), 50f * density, p)
                drawPath(path, col)
            }
        }

        // top overlay
        Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt(if (offsetH == 0f) "Сега" else "${dayLabel(time)}, ${fmtTime(time)}", T.display(22.sp, FontWeight.SemiBold, pal.text))
                    Txt("гледаш към ${compassBg(az0)}, на ${fmtDeg(alt0)} над хоризонта", T.body(12.sp, FontWeight.Medium, pal.textDim))
                    if (follow && centerObj != null) {
                        Spacer(Modifier.height(4.dp))
                        Txt("В центъра: ${centerObj.name.ifEmpty { "звезда" }}", T.body(14.sp, FontWeight.Bold, pal.accent))
                    }
                    if (target != null) {
                        Spacer(Modifier.height(4.dp))
                        Txt(
                            if (tSep != null && tSep < 2.5) "Пред теб е ${target.name}!"
                            else "Търсиш ${target.name}: още ${fmtDeg(tSep ?: 0.0)}" + if (target.alt < 0) " (под хоризонта)" else "",
                            T.body(14.sp, FontWeight.Bold, pal.accent2), Modifier.pressable({ targetKey = null })
                        )
                    }
                }
                LensButton(Ico.PHONE, {
                    follow = !follow
                    app.say(if (follow) "Насочи телефона към небето" else "Местиш картата с пръст")
                }, size = 44.dp, filled = follow)
                Spacer(Modifier.width(10.dp))
                LensButton(Ico.EYE, { app.update(app.settings.copy(redMode = !app.settings.redMode)) }, size = 44.dp, tint = Color(0xFFFF4A3A), filled = app.settings.redMode)
            }
        }

        // bottom: time slider + selection card
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 92.dp)) {
            AnimatedVisibility(selected != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
                var last by remember { mutableStateOf<SkyObj?>(null) }
                if (selected != null) last = selected
                val s = last
                if (s != null) Glass(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt(s.name.ifEmpty { "Звезда" }, T.display(18.sp, FontWeight.SemiBold, pal.text))
                            Txt("Компасът води до нея, ракетата лети натам. Можеш и да приближиш докрай с два пръста.", T.body(11.sp, FontWeight.Medium, pal.textFaint))
                            Txt(
                                listOfNotNull(s.sub.ifEmpty { null }, "${fmtDeg(s.alt)} височина", "посока ${compassBg(s.az)}",
                                    if (s.kind != K_DSO && s.kind != K_SUN && s.kind != K_MOON) "величина " + String.format(java.util.Locale("bg"), "%.1f", s.mag) else null
                                ).joinToString(", "),
                                T.body(12.sp, FontWeight.Medium, pal.textDim)
                            )
                        }
                        LensButton(Ico.COMPASS, {
                            targetKey = keyOf(s); foundOnce = false; selected = null
                            if (!follow) { follow = true; app.say("Насочи телефона — стрелката води към ${s.name.ifEmpty { "звездата" }}") }
                        }, size = 44.dp)
                        Spacer(Modifier.width(8.dp))
                        LensButton(Ico.ROCKET, { journey = toJourney(s) }, size = 44.dp, filled = true)
                        Spacer(Modifier.width(8.dp))
                        LensButton(Ico.CLOSE, { selected = null }, size = 44.dp)
                    }
                }
            }
            Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), corner = 30.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Ico.CLOCK, pal.accent, 20.dp)
                    Spacer(Modifier.width(10.dp))
                    StarSlider(offsetH, -6f..12f, { offsetH = (it * 4).roundToInt() / 4f }, Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    StarChip("Сега", offsetH == 0f, { offsetH = 0f })
                }
            }
        }
        journey?.let { j -> JourneyView(j) { journey = null } }
    }
}

private fun keyOf(o: SkyObj) = "${o.kind}:${o.ref ?: o.name}"

private fun sep(alt1: Double, az1: Double, alt2: Double, az2: Double): Double =
    acosd(sind(alt1) * sind(alt2) + cosd(alt1) * cosd(alt2) * cosd(az1 - az2))

private fun toJourney(o: SkyObj): JourneyTarget = JourneyTarget(
    when (o.kind) { K_PLANET -> 1; K_MOON -> 2; K_SUN -> 3; K_DSO -> 4; else -> 0 },
    o.name.ifEmpty { "Звезда" }, o.ref, o.color, o.sub
)

private fun buildSky(time: Long, o: Observer): List<SkyObj> {
    val out = ArrayList<SkyObj>(220)
    for (s in Catalog.stars) {
        val h = Astro.toHoriz(Astro.precess(s.raH * 15, s.dec, time), time, o)
        out.add(SkyObj(K_STAR, s.name, h.alt, h.az, s.mag, Color(s.color), s.id, if (s.name.isEmpty()) "" else "звезда"))
    }
    for (d in Catalog.dsos) {
        val h = Astro.toHoriz(Astro.precess(d.raH * 15, d.dec, time), time, o)
        out.add(SkyObj(K_DSO, d.name, h.alt, h.az, d.mag, Color.White, d.id, d.type.bg))
    }
    for (p in Astro.Planet.values()) {
        val pp = Astro.planet(p, time)
        val h = Astro.toHoriz(pp.equ, time, o)
        out.add(SkyObj(K_PLANET, p.bg, h.alt, h.az, pp.mag, Color(p.color), p.name, "планета"))
    }
    val mh = Astro.moonHoriz(time, o)
    out.add(SkyObj(K_MOON, "Луната", mh.alt, mh.az, -12.0, Color.White))
    val sh = Astro.toHoriz(Astro.sun(time), time, o)
    out.add(SkyObj(K_SUN, "Слънцето", sh.alt, sh.az, -26.0, Color.White, sub = "не гледай в телескопа!"))
    return out
}

/** Stereographic projection centred on (az0, alt0). */
private class Projector(az0: Double, alt0In: Double, fov: Double, val w: Float, val h: Float) {
    private val f: DoubleArray
    private val r: DoubleArray
    private val u: DoubleArray
    private val scale = (w / 2.0) / (2 * tan(fov * DEG / 4))
    private val cx = w / 2.0
    private val cy = h * 0.46

    init {
        val alt0 = if (abs(alt0In) < 0.05) 0.05 else alt0In
        f = vec(alt0, az0)
        val rr = doubleArrayOf(f[1], -f[0], 0.0) // f × Z
        val n = sqrt(rr[0] * rr[0] + rr[1] * rr[1]).coerceAtLeast(1e-9)
        r = doubleArrayOf(rr[0] / n, rr[1] / n, 0.0)
        u = doubleArrayOf(r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0])
    }

    private fun vec(alt: Double, az: Double) = doubleArrayOf(cosd(alt) * sind(az), cosd(alt) * cosd(az), sind(alt))

    fun projectRaw(alt: Double, az: Double): Offset {
        val v = vec(alt, az)
        val x = v[0] * r[0] + v[1] * r[1] + v[2] * r[2]
        val y = v[0] * u[0] + v[1] * u[1] + v[2] * u[2]
        val z = v[0] * f[0] + v[1] * f[1] + v[2] * f[2]
        val k = 2.0 / (1.0 + z).coerceAtLeast(1e-6)
        return Offset((cx + x * k * scale).toFloat(), (cy - y * k * scale).toFloat())
    }

    fun project(alt: Double, az: Double): Offset? {
        val v = vec(alt, az)
        val z = v[0] * f[0] + v[1] * f[1] + v[2] * f[2]
        if (z < -0.25) return null
        return projectRaw(alt, az)
    }
}

private fun circleThrough(a: Offset, b: Offset, c: Offset): Pair<Offset, Float>? {
    val d = 2 * (a.x * (b.y - c.y) + b.x * (c.y - a.y) + c.x * (a.y - b.y)).toDouble()
    if (abs(d) < 1e-6) return null
    val a2 = (a.x * a.x + a.y * a.y).toDouble(); val b2 = (b.x * b.x + b.y * b.y).toDouble(); val c2 = (c.x * c.x + c.y * c.y).toDouble()
    val ux = (a2 * (b.y - c.y) + b2 * (c.y - a.y) + c2 * (a.y - b.y)) / d
    val uy = (a2 * (c.x - b.x) + b2 * (a.x - c.x) + c2 * (b.x - a.x)) / d
    val r = sqrt((a.x - ux).pow(2) + (a.y - uy).pow(2))
    if (r > 2e6) return null
    return Offset(ux.toFloat(), uy.toFloat()) to r.toFloat()
}
