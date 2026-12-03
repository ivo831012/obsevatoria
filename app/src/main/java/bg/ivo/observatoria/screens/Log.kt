package bg.ivo.observatoria.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.LocalApp
import bg.ivo.observatoria.Route
import bg.ivo.observatoria.data.LogEntry
import bg.ivo.observatoria.data.Planner
import bg.ivo.observatoria.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun LogScreen() {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val list = app.log
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp)
    ) {
        item {
            ScreenTitle("Наблюдения", "Дневник") {
                LensButton(Ico.PLUS, { app.push(Route.EditLog(null)) }, size = 52.dp, filled = true)
            }
            Spacer(Modifier.height(18.dp))
        }
        if (list.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(top = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Glyph(Ico.SCOPE, pal.accent, 90.dp)
                Spacer(Modifier.height(20.dp))
                Txt("Още няма записани нощи", T.display(19.sp, FontWeight.SemiBold, pal.text))
                Spacer(Modifier.height(8.dp))
                Txt("След всяко гледане запиши какво видя и с какво увеличение.", T.body(14.sp, FontWeight.Medium, pal.textDim),
                    align = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                OrbitButton("Запиши първото наблюдение", { app.push(Route.EditLog(null)) }, ico = Ico.BOOK)
            }
        }
        itemsIndexed(list, key = { _, e -> e.id }) { i, e ->
            val newDay = i == 0 || dayKey(list[i - 1].time) != dayKey(e.time)
            val lastOfDay = i == list.lastIndex || dayKey(list[i + 1].time) != dayKey(e.time)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                // timeline rail
                Canvas(Modifier.width(26.dp).fillMaxHeight()) {
                    val x = size.width / 2
                    val y = 30.dp.toPx()
                    drawLine(Brush.verticalGradient(listOf(pal.accent.copy(alpha = 0.6f), pal.accent2.copy(alpha = 0.25f))),
                        Offset(x, if (newDay) y else 0f), Offset(x, if (lastOfDay) y else size.height), 2.dp.toPx())
                    drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.6f), Color.Transparent), Offset(x, y), 12.dp.toPx()), 12.dp.toPx(), Offset(x, y))
                    drawCircle(pal.text, 4.dp.toPx(), Offset(x, y))
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                    if (newDay) {
                        Txt("${fmtWeekday(e.time)}, ${fmtDateYear(e.time)}", T.body(12.sp, FontWeight.Bold, pal.accent), Modifier.padding(top = 22.dp, bottom = 8.dp))
                    }
                    Glass(Modifier.fillMaxWidth().pressable({ app.push(Route.EditLog(e.id)) }, pressedScale = 0.98f), padding = PaddingValues(16.dp)) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Txt(e.target.ifBlank { "Наблюдение" }, T.display(16.sp, FontWeight.SemiBold, pal.text), Modifier.weight(1f), maxLines = 1)
                                Txt(fmtTime(e.time), T.body(13.sp, FontWeight.Bold, pal.textDim))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StarRating(e.seeing, null, size = 14.dp)
                                if (e.eyepiece.isNotBlank()) {
                                    Spacer(Modifier.width(12.dp))
                                    Txt(e.eyepiece, T.body(12.sp, FontWeight.Bold, pal.accent2))
                                }
                            }
                            if (e.notes.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Txt(e.notes, T.body(14.sp, FontWeight.Normal, pal.textDim), maxLines = 4)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun dayKey(ms: Long): Int {
    // observing nights run past midnight: shift by 12h so one night stays together
    val c = Calendar.getInstance(); c.timeInMillis = ms - 12 * 3600_000L
    return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditLogScreen(id: String?, presetTarget: String?) {
    val app = LocalApp.current
    val pal = LocalPalette.current
    val original = remember(id) { app.log.firstOrNull { it.id == id } }
    var e by remember(id) { mutableStateOf(original ?: LogEntry(target = presetTarget ?: "")) }
    var armed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val mags = Planner.magnifications(app.settings.focal, app.settings.eyepieces)
    val suggestions = remember(app.tonight) {
        buildList {
            add("Луната")
            app.tonight?.planets?.forEach { add(it.name) }
            app.tonight?.targets?.take(8)?.forEach { add(it.dso.name) }
        }.distinct()
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LensButton(Ico.CLOSE, { app.pop() }, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Eyebrow("${dayLabel(e.time)}, ${fmtTime(e.time)}")
                Txt(if (original == null) "Ново наблюдение" else "Наблюдение", T.display(22.sp, FontWeight.SemiBold, pal.text))
            }
            if (original != null) LensButton(Ico.TRASH, {
                if (armed) { app.deleteLog(original.id); app.say("Изтрито"); app.pop() }
                else { armed = true; app.say("Натисни пак, за да изтриеш"); scope.launch { delay(3000); armed = false } }
            }, size = 44.dp, tint = if (armed) pal.bad else null, filled = armed)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp)) {
            Field("Какво гледа", e.target, { e = e.copy(target = it) }, placeholder = "напр. M13")
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { s -> StarChip(s, e.target == s, { e = e.copy(target = s) }) }
            }
            Spacer(Modifier.height(24.dp))
            Txt("Спокойствие на въздуха", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
            Spacer(Modifier.height(8.dp))
            StarRating(e.seeing, { e = e.copy(seeing = it) }, size = 34.dp)
            Spacer(Modifier.height(18.dp))
            Txt("Прозрачност", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
            Spacer(Modifier.height(8.dp))
            StarRating(e.transparency, { e = e.copy(transparency = it) }, size = 34.dp)
            if (mags.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Txt("Увеличение", T.body(12.sp, FontWeight.SemiBold, pal.textDim))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val eps = app.settings.eyepieces.filter { it > 0 }.sortedDescending()
                    eps.forEach { ep ->
                        val label = "${app.settings.focal / ep}× (${ep} мм)"
                        StarChip(label, e.eyepiece == label, { e = e.copy(eyepiece = if (e.eyepiece == label) "" else label) })
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Field("Какво видя", e.notes, { e = e.copy(notes = it) }, singleLine = false, minHeight = 140.dp,
                placeholder = "Детайли, цветове, кой беше с теб…")
        }
        Spacer(Modifier.height(12.dp))
        OrbitButton("Запази в дневника", {
            app.saveLog(e)
            app.say(if (original == null) "Записано в дневника" else "Запазено")
            app.pop()
        }, Modifier.fillMaxWidth(), ico = Ico.CHECK)
    }
}
