package bg.ivo.observatoria.data

import bg.ivo.observatoria.astro.*
import kotlin.math.*

class Night(val sunset: Long, val darkStart: Long, val darkEnd: Long, val sunrise: Long) {
    fun contains(t: Long) = t in sunset..sunrise
}

class HourScore(val time: Long, val quality: Float, val cloud: Int?, val dark: Boolean, val moonUp: Boolean)

class TargetPick(val dso: Dso, val maxAlt: Double, val bestTime: Long, val score: Double,
                 val difficulty: String, val margin: Double, val magnification: Int?)

class PlanetPick(val name: String, val color: Long, val maxAlt: Double, val bestTime: Long, val mag: Double, val note: String)

class Tonight(
    val night: Night,
    val hours: List<HourScore>,
    val score: Int?,
    val verdict: String,
    val bestFrom: Long?, val bestTo: Long?,
    val moonIllum: Double, val moonWaxing: Boolean, val moonAge: Double,
    val moonRise: Long?, val moonSet: Long?,
    val planets: List<PlanetPick>,
    val targets: List<TargetPick>,
    val seeing: Int?, val transparency: Int?,
    val tempMin: Double?, val humidityMax: Int?, val dewRisk: Boolean
)

object Planner {

    fun night(o: Observer, now: Long): Night {
        val from = now - 18 * 3600_000L
        val to = now + 32 * 3600_000L
        val set = Astro.crossings(from, to, 10, -0.833) { Astro.sunAlt(it, o) }
        val sets = set.filter { !it.second }.map { it.first }
        val rises = set.filter { it.second }.map { it.first }
        var s = sets.lastOrNull { it <= now && (rises.firstOrNull { r -> r > it } ?: Long.MAX_VALUE) > now }
            ?: sets.firstOrNull { it > now } ?: (now + 3600_000L)
        val r = rises.firstOrNull { it > s } ?: (s + 12 * 3600_000L)
        val dark = Astro.crossings(s, r, 10, -18.0) { Astro.sunAlt(it, o) }
        val ds = dark.firstOrNull { !it.second }?.first ?: (s + 90 * 60_000L)
        val de = dark.lastOrNull { it.second }?.first ?: (r - 90 * 60_000L)
        if (s > r) s = r - 10 * 3600_000L
        return Night(s, ds, de, r)
    }

    fun limitingMag(aperture: Int) = 2.1 + 5 * log10(aperture.toDouble().coerceAtLeast(20.0))

    fun magnifications(focal: Int, eyepieces: List<Int>) = eyepieces.filter { it > 0 }.map { focal / it }.sorted()

    private fun difficultyOf(d: Dso, aperture: Int): Pair<String, Double> {
        val extended = d.type in setOf(DsoType.GALAXY, DsoType.NEBULA, DsoType.SNR, DsoType.PLANETARY)
        val eff = d.mag + if (extended) 1.3 * log10(max(d.sizeArcmin, 1.0)) else 0.4 * log10(max(d.sizeArcmin, 1.0))
        val margin = limitingMag(aperture) - eff
        val label = when {
            d.type == DsoType.DOUBLE -> "Лесно"
            margin > 5 -> "Лесно"
            margin > 3 -> "Средно"
            margin > 1.5 -> "Трудно"
            else -> "На ръба"
        }
        return label to margin
    }

    fun altitudeCurve(raH: Double, dec: Double, o: Observer, from: Long, to: Long, steps: Int = 48): List<Pair<Long, Double>> {
        val equ = Astro.precess(raH * 15, dec, from)
        return List(steps + 1) { i ->
            val t = from + (to - from) * i / steps
            t to Astro.toHoriz(equ, t, o).alt
        }
    }

    fun pickMagnification(d: Dso, mags: List<Int>, aperture: Int): Int? {
        if (mags.isEmpty()) return null
        val maxUseful = aperture * 2
        val usable = mags.filter { it <= maxUseful }.ifEmpty { listOf(mags.first()) }
        return when {
            d.type == DsoType.PLANETARY || d.sizeArcmin < 3 -> usable.last()
            d.type == DsoType.DOUBLE -> usable.last()
            d.sizeArcmin > 30 -> usable.first()
            else -> usable[usable.size / 2]
        }
    }

    fun compute(o: Observer, now: Long, fc: Forecast?, aperture: Int, focal: Int, eyepieces: List<Int>): Tonight {
        val n = night(o, now)
        val moonMid = Astro.moon((n.darkStart + n.darkEnd) / 2)

        // hours
        val startHour = (n.sunset / 3600_000L) * 3600_000L
        val hours = ArrayList<HourScore>()
        var t = startHour
        while (t <= n.sunrise) {
            val sunAlt = Astro.sunAlt(t, o)
            val mh = Astro.moonHoriz(t, o)
            val moonUp = mh.alt > 0
            val illum = Astro.moon(t).illum
            val wx = fc?.hours?.minByOrNull { abs(it.time - t) }?.takeIf { abs(it.time - t) <= 90 * 60_000L }
            val aw = fc?.astro?.minByOrNull { abs(it.time - t) }?.takeIf { abs(it.time - t) <= 3 * 3600_000L }
            val clear = wx?.let { 1f - it.cloud / 100f } ?: aw?.let { 1f - (it.cloud - 1) / 8f }
            val seeQ = aw?.let { (8 - it.seeing) / 7f } ?: 0.5f
            val traQ = aw?.let { (8 - it.transparency) / 7f } ?: 0.5f
            val darkF = when {
                sunAlt < -18 -> 1f
                sunAlt < -6 -> 0.35f + 0.65f * ((-6 - sunAlt) / 12f).toFloat()
                else -> 0.1f
            }
            val moonF = if (moonUp) (1f - 0.4f * illum.toFloat()) else 1f
            val q = (clear ?: 0.6f) * (0.6f + 0.2f * seeQ + 0.2f * traQ) * moonF * darkF
            hours.add(HourScore(t, q.coerceIn(0f, 1f), wx?.cloud, sunAlt < -18, moonUp))
            t += 3600_000L
        }
        val dark = hours.filter { it.dark }.ifEmpty { hours }
        val hasWx = fc != null && (fc.hours.isNotEmpty() || fc.astro.isNotEmpty())
        val top = dark.map { it.quality }.sortedDescending().take(3)
        val score = if (hasWx && top.isNotEmpty()) (top.average() * 10).roundToInt().coerceIn(0, 10) else null
        val verdict = when {
            score == null -> "Няма прогноза"
            score >= 9 -> "Отлична нощ"
            score >= 7 -> "Добра нощ"
            score >= 5 -> "Става за гледане"
            score >= 3 -> "Слаба нощ"
            else -> "Облачно"
        }
        val best = dark.maxByOrNull { it.quality }
        var bf: Long? = null; var bt: Long? = null
        if (best != null && best.quality > 0.25f) {
            val idx = hours.indexOf(best)
            var a = idx; var b = idx
            while (a > 0 && hours[a - 1].quality >= best.quality * 0.8f) a--
            while (b < hours.size - 1 && hours[b + 1].quality >= best.quality * 0.8f) b++
            bf = hours[a].time; bt = hours[b].time + 3600_000L
        }

        // moon rise/set within the night
        val mc = Astro.crossings(n.sunset - 6 * 3600_000L, n.sunrise + 6 * 3600_000L, 10, 0.125) { Astro.moonHoriz(it, o).alt }
        val moonRise = mc.firstOrNull { it.second && it.first > n.sunset - 6 * 3600_000L }?.first
        val moonSet = mc.firstOrNull { !it.second && it.first > n.sunset - 6 * 3600_000L }?.first

        // planets
        val planets = ArrayList<PlanetPick>()
        for (p in Astro.Planet.values()) {
            var maxAlt = -90.0; var bestT = n.sunset; var mag = 0.0
            var tt = n.sunset
            while (tt <= n.sunrise) {
                val pp = Astro.planet(p, tt)
                val sunAlt = Astro.sunAlt(tt, o)
                if (sunAlt < -6) {
                    val h = Astro.toHoriz(pp.equ, tt, o)
                    if (h.alt > maxAlt) { maxAlt = h.alt; bestT = tt; mag = pp.mag }
                }
                tt += 20 * 60_000L
            }
            if (maxAlt > 5) {
                val note = when (p) {
                    Astro.Planet.JUPITER -> "Ивиците и четирите луни на Галилей"
                    Astro.Planet.SATURN -> "Пръстените и луната Титан"
                    Astro.Planet.MARS -> "Полярната шапка при близко противостояние"
                    Astro.Planet.VENUS -> "Фазите — като малка Луна"
                    Astro.Planet.MERCURY -> "Рядко се вижда — ниско над хоризонта"
                    Astro.Planet.URANUS -> "Малък зеленикав диск"
                    Astro.Planet.NEPTUNE -> "Синя точица — трябва карта"
                }
                planets.add(PlanetPick(p.bg, p.color, maxAlt, bestT, mag, note))
            }
        }
        planets.sortBy { it.mag }

        // deep sky targets
        val mags = magnifications(focal, eyepieces)
        val moonBright = moonMid.illum
        val targets = Catalog.dsos.mapNotNull { d ->
            val curve = altitudeCurve(d.raH, d.dec, o, n.darkStart, n.darkEnd, 36)
            val bestP = curve.maxByOrNull { it.second } ?: return@mapNotNull null
            if (bestP.second < 20) return@mapNotNull null
            val (label, margin) = difficultyOf(d, aperture)
            if (margin < 0.5 && d.type != DsoType.DOUBLE) return@mapNotNull null
            val diffuse = d.type in setOf(DsoType.GALAXY, DsoType.NEBULA, DsoType.SNR)
            val moonPenalty = if (diffuse) 1 - 0.6 * moonBright else 1 - 0.15 * moonBright
            val altF = ((bestP.second - 15) / 50).coerceIn(0.0, 1.0)
            val score = altF * (margin / 6).coerceIn(0.15, 1.0) * moonPenalty
            TargetPick(d, bestP.second, bestP.first, score, label, margin, pickMagnification(d, mags, aperture))
        }.sortedByDescending { it.score }

        val darkWx = fc?.hours?.filter { it.time in n.darkStart..n.darkEnd }.orEmpty()
        val darkAstro = fc?.astro?.filter { it.time in n.darkStart..n.darkEnd }.orEmpty()
        val tMin = darkWx.minOfOrNull { it.temp }
        val hMax = darkWx.maxOfOrNull { it.humidity }
        val dewRisk = darkWx.any { it.temp - it.dew < 2.5 }

        return Tonight(
            n, hours, score, verdict, bf, bt,
            moonMid.illum, moonMid.waxing, moonMid.ageDays, moonRise, moonSet,
            planets, targets,
            darkAstro.map { it.seeing }.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            darkAstro.map { it.transparency }.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            tMin, hMax, dewRisk
        )
    }

    fun issPasses(tleText: String?, o: Observer, now: Long): List<SatPass> {
        val tle = tleText?.let { Satellite.parse(it) } ?: return emptyList()
        if (abs(now - tle.epochMs) > 10 * 86400_000L) return emptyList()
        return Satellite.passes(tle, now - 10 * 60_000L, 72, o).filter { it.visible && it.end > now }
    }

    fun seeingLabel(s: Int?) = when (s) {
        null -> "—"; 1, 2 -> "Отлично"; 3, 4 -> "Добро"; 5, 6 -> "Средно"; else -> "Лошо"
    }
}
