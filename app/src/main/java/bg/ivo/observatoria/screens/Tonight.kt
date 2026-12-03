package bg.ivo.observatoria.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.Tab
import bg.ivo.observatoria.data.Planner
import bg.ivo.observatoria.data.ShowerNight
import bg.ivo.observatoria.data.Showers
import bg.ivo.observatoria.data.Tonight
import bg.ivo.observatoria.ui.*
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun TonightScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val t = app.tonight
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }
    val inf = rememberInfiniteTransition(label = "spin")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "sp")

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 120.dp)
    ) {
        // top bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).pressable({ app.push(Route.Settings) }), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Ico.PIN, pal.accent, 18.dp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Txt(app.settings.place, T.body(16.sp, FontWeight.Bold, pal.text))
                    Txt(fmtWeekday(System.currentTimeMillis()) + ", " + fmtDate(System.currentTimeMillis()), T.body(12.sp, FontWeight.Medium, pal.textDim))
                }
            }
            LensButton(Ico.REFRESH, { app.refresh() }, size = 44.dp, modifier = Modifier.rotate(if (app.loading) spin else 0f))
            Spacer(Modifier.width(10.dp))
            LensButton(Ico.EYE, { app.update(app.settings.copy(redMode = !app.settings.redMode)) }, size = 44.dp, tint = Color(0xFFFF4A3A), filled = app.settings.redMode)
            Spacer(Modifier.width(10.dp))
            LensButton(Ico.GEAR, { app.push(Route.Settings) }, size = 44.dp)
        }

        UpdateBanner()

        if (t == null) {
            Box(Modifier.fillMaxWidth().height(420.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Glyph(Ico.SPARK, pal.accent, 34.dp, Modifier.rotate(spin))
                    Spacer(Modifier.height(16.dp))
                    Txt("Изчислявам небето над теб…", T.body(15.sp, FontWeight.Medium, pal.textDim))
                }
            }
        } else {

        // hero
        Spacer(Modifier.height(22.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScoreRing(t.score, size = 220.dp)
            Spacer(Modifier.height(6.dp))
            Txt(t.verdict, T.display(30.sp, FontWeight.SemiBold, pal.text))
            Spacer(Modifier.height(8.dp))
            val sub = when {
                t.score == null -> "Натисни обнови, когато имаш интернет"
                t.bestFrom != null && t.bestTo != null -> "Най-добре между ${fmtTime(t.bestFrom)} и ${fmtTime(t.bestTo)}"
                else -> "Облаците няма да се разкъсат тази нощ"
            }
            Txt(sub, T.body(15.sp, FontWeight.Medium, pal.textDim))
        }

        Spacer(Modifier.height(22.dp))
        NightStrip(t, Modifier.fillMaxWidth().height(118.dp))

        // facts
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Glass(Modifier.weight(1f), padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoonDisc(t.moonIllum, t.moonWaxing, size = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Txt("${(t.moonIllum * 100).roundToInt()}%", T.display(22.sp, FontWeight.Normal, pal.text))
                        Txt(moonPhaseName(t.moonIllum, t.moonWaxing), T.body(12.sp, FontWeight.Medium, pal.textDim))
                    }
                }
            }
            Glass(Modifier.weight(1f), padding = PaddingValues(16.dp)) {
                Column {
                    Txt("Истински тъмно", T.body(12.sp, FontWeight.Medium, pal.textDim))
                    Spacer(Modifier.height(4.dp))
                    Txt("от ${fmtTime(t.night.darkStart)}", T.display(18.sp, FontWeight.Normal, pal.text))
                    Txt("до ${fmtTime(t.night.darkEnd)}", T.display(18.sp, FontWeight.Normal, pal.text))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Glass(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    Stat("Спокойствие на въздуха", Planner.seeingLabel(t.seeing), Modifier.weight(1f))
                    Stat("Прозрачност", Planner.seeingLabel(t.transparency), Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth()) {
                    Stat("Най-ниска температура", t.tempMin?.let { "${it.roundToInt()}°C" } ?: "—", Modifier.weight(1f))
                    Stat("Роса", if (t.tempMin == null) "—" else if (t.dewRisk) "Вероятна" else "Няма", Modifier.weight(1f),
                        color = if (t.dewRisk) pal.warn else null)
                }
            }
        }
        if (t.dewRisk) {
            Spacer(Modifier.height(8.dp))
            Txt("Въздухът ще е близо до точката на оросяване — покрий обектива, когато не гледаш.", T.body(13.sp, FontWeight.Medium, pal.warn))
        }

        // meteor shower
        val shower = remember(t) { Showers.upcoming(System.currentTimeMillis(), app.observer).firstOrNull() }
        if (shower != null && (shower.daysTo <= 21 || shower.active)) {
            SectionHead("Метеорен поток") {
                Txt("Календар", T.body(14.sp, FontWeight.Bold, pal.accent), Modifier.pressable({ app.push(Route.Showers) }))
            }
            ShowerCard(shower, highlight = true) { app.push(Route.Showers) }
        }

        // planets
        if (t.planets.isNotEmpty()) {
            SectionHead("Планетите тази нощ")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                t.planets.forEach { p ->
                    Glass(Modifier.width(150.dp), padding = PaddingValues(14.dp)) {
                        Column {
                            PlanetOrb(Color(p.color), 54.dp, rings = p.name == "Сатурн")
                            Spacer(Modifier.height(8.dp))
                            Txt(p.name, T.display(16.sp, FontWeight.SemiBold, pal.text))
                            Txt("${fmtTime(p.bestTime)}, на ${fmtDeg(p.maxAlt)}", T.body(12.sp, FontWeight.Medium, pal.textDim))
                            Spacer(Modifier.height(6.dp))
                            Txt(p.note, T.body(12.sp, FontWeight.Normal, pal.textFaint))
                        }
                    }
                }
            }
        }

        // targets
        SectionHead("Какво да гледаш") {
            Txt("Всички", T.body(14.sp, FontWeight.Bold, pal.accent), Modifier.pressable({ app.tab = Tab.TARGETS }))
        }
        if (t.targets.isEmpty()) {
            Txt("Нищо подходящо не е достатъчно високо тази нощ.", T.body(14.sp, FontWeight.Medium, pal.textDim))
        }
        t.targets.take(4).forEachIndexed { i, tp ->
            Glass(Modifier.fillMaxWidth().padding(bottom = 10.dp).pressable({ app.push(Route.Target(tp.dso.id)) }, pressedScale = 0.98f),
                padding = PaddingValues(16.dp), glow = if (i == 0) pal.accent else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EyepieceThumb(tp.dso, 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(tp.dso.name, T.display(15.sp, FontWeight.SemiBold, pal.text))
                        Spacer(Modifier.height(2.dp))
                        Txt("${tp.dso.type.bg}, ${tp.difficulty.lowercase()}", T.body(12.sp, FontWeight.Medium, pal.textDim))
                        Txt("най-високо в ${fmtTime(tp.bestTime)}" + (tp.magnification?.let { ", ${it}×" } ?: ""), T.body(12.sp, FontWeight.Medium, pal.textFaint))
                    }
                    Txt(fmtDeg(tp.maxAlt), T.display(18.sp, FontWeight.Light, pal.accent))
                }
            }
        }

        // ISS
        if (app.passes.isNotEmpty()) {
            SectionHead("Космическата станция")
            app.passes.take(3).forEach { p ->
                Glass(Modifier.fillMaxWidth().padding(bottom = 10.dp), padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph(Ico.SAT, pal.accent2, 28.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Txt("${dayLabel(p.start)}, ${fmtTime(p.start)}", T.display(15.sp, FontWeight.SemiBold, pal.text))
                            Txt("от ${compassBg(p.startAz)} към ${compassBg(p.endAz)}, ${((p.end - p.start) / 60000).toInt()} мин", T.body(12.sp, FontWeight.Medium, pal.textDim))
                        }
                        Txt(fmtDeg(p.maxAlt), T.display(18.sp, FontWeight.Light, pal.accent2))
                    }
                }
            }
            Txt("Изглежда като ярка звезда, която пресича небето без да мига.", T.body(12.sp, FontWeight.Medium, pal.textFaint))
        }

        Spacer(Modifier.height(40.dp))
        Column(Modifier.fillMaxWidth().alpha(0.7f), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt("Разработено от Ивайло Анастасов", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
            Txt("версия $version", T.body(11.sp, FontWeight.Medium, pal.textFaint))
            Spacer(Modifier.height(4.dp))
            Txt("Прогноза: Open-Meteo и 7Timer. Орбити: CelesTrak.", T.body(10.sp, FontWeight.Medium, pal.textFaint))
        }
        }
    }
}

fun moonPhaseName(illum: Double, waxing: Boolean): String = when {
    illum < 0.03 -> "Новолуние"
    illum > 0.97 -> "Пълнолуние"
    illum < 0.45 -> if (waxing) "Млад сърп" else "Стар сърп"
    illum < 0.55 -> if (waxing) "Първа четвърт" else "Последна четвърт"
    else -> if (waxing) "Нараства" else "Намалява"
}

/** The night as a strip: dusk → dawn, bars = observing quality per hour, moon-up line, "now" marker. */
@Composable
fun NightStrip(t: Tonight, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val grow = remember { Animatable(0f) }
    LaunchedEffect(t) { grow.snapTo(0f); grow.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val hs = t.hours
            if (hs.isEmpty()) return@Canvas
            val t0 = t.night.sunset; val t1 = t.night.sunrise
            fun x(ms: Long) = ((ms - t0).toFloat() / (t1 - t0)).coerceIn(0f, 1f) * size.width
            val h = size.height
            // twilight band
            drawRoundRect(
                Brush.horizontalGradient(
                    listOf(pal.accent2.copy(alpha = 0.25f), pal.bg1.copy(alpha = 0.6f), pal.bg0.copy(alpha = 0.6f), pal.bg1.copy(alpha = 0.6f), pal.accent.copy(alpha = 0.25f)),
                    0f, size.width
                ), Offset(0f, h * 0.15f), Size(size.width, h * 0.85f), CornerRadius(18f)
            )
            val dx0 = x(t.night.darkStart); val dx1 = x(t.night.darkEnd)
            drawRect(pal.bg0.copy(alpha = 0.5f), Offset(dx0, h * 0.15f), Size(dx1 - dx0, h * 0.85f))
            val bw = size.width / hs.size
            hs.forEachIndexed { i, hr ->
                val q = hr.quality * grow.value
                val bh = (h * 0.72f) * q.coerceAtLeast(0.04f)
                val col = when {
                    hr.quality > 0.65f -> pal.good
                    hr.quality > 0.35f -> pal.warn
                    else -> pal.bad
                }
                val left = x(hr.time) + bw * 0.18f
                drawRoundRect(Brush.verticalGradient(listOf(col, col.copy(alpha = 0.25f)), h - bh, h), Offset(left, h - bh - 4f),
                    Size(bw * 0.64f, bh), CornerRadius(bw * 0.32f))
                if (hr.moonUp) drawCircle(Color(0xFFF3EEDF).copy(alpha = if (pal.isRed) 0f else 0.55f), 2.2f * density, Offset(left + bw * 0.32f, h * 0.08f))
            }
            if (pal.isRed) hs.forEachIndexed { _, hr -> if (hr.moonUp) drawCircle(pal.accent.copy(alpha = 0.6f), 2.2f * density, Offset(x(hr.time) + bw * 0.5f, h * 0.08f)) }
            val now = System.currentTimeMillis()
            if (now in t0..t1) {
                val nx = x(now)
                drawLine(pal.text, Offset(nx, h * 0.12f), Offset(nx, h), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 6f)))
                drawCircle(pal.text, 4f * density, Offset(nx, h * 0.12f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Txt("залез ${fmtTime(t.night.sunset)}", T.body(11.sp, FontWeight.SemiBold, pal.textFaint), Modifier.weight(1f))
            Txt("точките са Луната над хоризонта", T.body(11.sp, FontWeight.Medium, pal.textFaint))
            Txt("изгрев ${fmtTime(t.night.sunrise)}", T.body(11.sp, FontWeight.SemiBold, pal.textFaint), Modifier.weight(1f),
                align = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}

@Composable
fun UpdateBanner() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val u = app.update ?: return
    Spacer(Modifier.height(14.dp))
    Glass(Modifier.fillMaxWidth(), glow = pal.good, padding = PaddingValues(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Ico.DOWN, pal.good, 24.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("Има нова версия ${u.version}", T.display(15.sp, FontWeight.SemiBold, pal.text))
                    Txt("Данните ти остават. Отнема около минута.", T.body(12.sp, FontWeight.Medium, pal.textDim))
                }
            }
            Spacer(Modifier.height(12.dp))
            val pr = app.updProgress
            if (pr != null) {
                Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                    val cr = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                    drawRoundRect(pal.glassEdge, cornerRadius = cr)
                    drawRoundRect(Brush.horizontalGradient(listOf(pal.good, pal.accent)), size = Size(size.width * pr, size.height), cornerRadius = cr)
                }
                Spacer(Modifier.height(6.dp))
                Txt("Свалям… ${(pr * 100).roundToInt()}%", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
            } else {
                OrbitButton("Обнови сега", { app.installUpdate() }, Modifier.fillMaxWidth(), ico = Ico.DOWN)
            }
        }
    }
}

@Composable
fun ShowerCard(n: ShowerNight, highlight: Boolean = false, onClick: (() -> Unit)? = null) {
    val pal = LocalPalette.current
    val rate = Showers.realRate(n)
    val inf = rememberInfiniteTransition(label = "met")
    val ph by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "m")
    Glass(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).then(if (onClick != null) Modifier.pressable(onClick, pressedScale = 0.98f) else Modifier),
        glow = if (highlight) pal.accent2 else null, padding = PaddingValues(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(56.dp)) {
                    // little meteors falling from a radiant
                    val c = Offset(size.width * 0.8f, size.height * 0.15f)
                    for (k in 0 until 3) {
                        val f = (ph + k / 3f) % 1f
                        val a = 2.2f + k * 0.35f
                        val d0 = f * size.width * 0.9f
                        val p0 = c + Offset(cos(a) * d0, sin(a) * d0)
                        val p1 = c + Offset(cos(a) * (d0 - size.width * 0.35f).coerceAtLeast(0f), sin(a) * (d0 - size.width * 0.35f).coerceAtLeast(0f))
                        drawLine(Brush.linearGradient(listOf(Color.Transparent, pal.accent2.copy(alpha = 1 - f)), p1, p0), p1, p0, 2.5f * density, StrokeCap.Round)
                        drawCircle(Color.White.copy(alpha = 1 - f), 2f * density, p0)
                    }
                    drawCircle(pal.accent.copy(alpha = 0.6f), 3f * density, c)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt(n.shower.name, T.display(17.sp, FontWeight.SemiBold, pal.text))
                    Txt(
                        when {
                            n.daysTo == 0 -> "Пикът е тази нощ"
                            n.daysTo == 1 -> "Пикът е утре вечер"
                            else -> "Пик в нощта на ${fmtDate(n.peakNight)}, след ${n.daysTo} дни"
                        } + if (n.active) ", вече е активен" else "",
                        T.body(13.sp, FontWeight.Medium, pal.textDim)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row {
                Stat("Метеора в час тук", if (rate > 0) "до $rate" else "радиантът е нисък", Modifier.weight(1f))
                Stat("Луната в пика", "${(n.moonIllum * 100).roundToInt()}%", Modifier.weight(1f),
                    color = if (n.moonIllum < 0.35) pal.good else if (n.moonIllum < 0.7) pal.warn else pal.bad)
            }
        }
    }
}

@Composable
fun ShowersScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val list = remember { Showers.upcoming(System.currentTimeMillis(), app.observer) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 60.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.BACK, { app.pop() }, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Eyebrow("Следващите 12 месеца")
                Txt("Метеорни потоци", T.display(24.sp, FontWeight.SemiBold, pal.text))
            }
        }
        Spacer(Modifier.height(10.dp))
        Txt("Метеорите идват от прашинките на комети и астероиди. Не трябва телескоп — легни, гледай към цялото небе и дай на очите 20 минути да свикнат с тъмното.",
            T.body(14.sp, FontWeight.Medium, pal.textDim))
        Spacer(Modifier.height(16.dp))
        list.forEachIndexed { i, n ->
            ShowerCard(n, highlight = i == 0)
            Txt("${n.shower.about} Източник: ${n.shower.parent}. Скорост ${n.shower.speed} км/с.", T.body(13.sp, FontWeight.Normal, pal.textFaint),
                Modifier.padding(start = 6.dp, end = 6.dp, bottom = 18.dp))
        }
    }
}
