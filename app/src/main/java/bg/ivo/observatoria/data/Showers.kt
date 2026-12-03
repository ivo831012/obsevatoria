package bg.ivo.observatoria.data

import bg.ivo.observatoria.astro.Astro
import bg.ivo.observatoria.astro.Equ
import bg.ivo.observatoria.astro.Observer
import java.util.Calendar
import java.util.TimeZone

/** Annual meteor showers (IMO working list values). Peak = night of (month/day) going into the next morning. */
class Shower(
    val name: String, val peakMonth: Int, val peakDay: Int,
    val startMonth: Int, val startDay: Int, val endMonth: Int, val endDay: Int,
    val zhr: Int, val raDeg: Double, val dec: Double, val speed: Int, val parent: String, val about: String
)

class ShowerNight(val shower: Shower, val peakNight: Long, val daysTo: Int, val moonIllum: Double, val radiantAltAt2: Double, val active: Boolean)

object Showers {
    val all = listOf(
        Shower("Квадрантиди", 1, 3, 12, 28, 1, 12, 110, 230.0, 49.0, 41, "астероид 2003 EH1",
            "Кратък, но силен пик — само няколко часа. Радиантът е до дръжката на Голямата мечка."),
        Shower("Лириди", 4, 22, 4, 14, 4, 30, 18, 271.0, 34.0, 49, "кометата Тачър",
            "Най-старият записан поток — наблюдаван в Китай преди 2700 години. Понякога дава ярки болиди."),
        Shower("Ета Аквариди", 5, 6, 4, 19, 5, 28, 50, 338.0, -1.0, 66, "кометата Халей",
            "Прашинки от кометата Халей. От България се виждат ниско преди зазоряване."),
        Shower("Делта Аквариди", 7, 30, 7, 12, 8, 23, 25, 340.0, -16.0, 41, "кометата 96P/Машолц",
            "Бледи бавни метеори ниско на юг, смесват се с ранните Персеиди."),
        Shower("Персеиди", 8, 12, 7, 17, 8, 24, 100, 48.0, 58.0, 59, "кометата Суифт–Тътъл",
            "Летният любимец — топли нощи и много ярки метеори с дири."),
        Shower("Дракониди", 10, 8, 10, 6, 10, 10, 10, 262.0, 54.0, 20, "кометата Джакобини–Цинер",
            "Обикновено слаб, но понякога избухва в метеорна буря. Гледай рано вечерта."),
        Shower("Ориониди", 10, 21, 10, 2, 11, 7, 20, 95.0, 16.0, 66, "кометата Халей",
            "Втората среща с прашинките на Халей — бързи метеори след полунощ."),
        Shower("Северни Тавриди", 11, 12, 10, 20, 12, 10, 5, 58.0, 22.0, 29, "кометата Енке",
            "Малко на брой, но известни с бавни огнени топки."),
        Shower("Леониди", 11, 17, 11, 6, 11, 30, 15, 152.0, 22.0, 71, "кометата Темпел–Тътъл",
            "Най-бързите метеори. През 1833 и 1966 г. валяха хиляди в минута."),
        Shower("Геминиди", 12, 14, 12, 4, 12, 20, 150, 112.0, 33.0, 35, "астероида 3200 Фаетон",
            "Най-силният поток в годината и един от малкото от астероид. Метеорите са бавни и често цветни."),
        Shower("Урсиди", 12, 22, 12, 17, 12, 26, 10, 217.0, 76.0, 33, "кометата Тътъл",
            "Скромен поток около зимното слънцестоене, радиантът е до Малката мечка.")
    )

    private fun nightOf(year: Int, month: Int, day: Int, tz: TimeZone): Long =
        Calendar.getInstance(tz).apply { clear(); set(year, month - 1, day, 22, 0, 0) }.timeInMillis

    /** Next peak (or current one if it was within the last day) for every shower, sorted by date. */
    fun upcoming(now: Long, o: Observer): List<ShowerNight> {
        val tz = TimeZone.getDefault()
        val year = Calendar.getInstance(tz).apply { timeInMillis = now }.get(Calendar.YEAR)
        return all.map { s ->
            var peak = nightOf(year, s.peakMonth, s.peakDay, tz)
            if (peak < now - 30 * 3600_000L) peak = nightOf(year + 1, s.peakMonth, s.peakDay, tz)
            night(s, peak, now, o)
        }.sortedBy { it.peakNight }
    }

    private fun night(s: Shower, peak: Long, now: Long, o: Observer): ShowerNight {
        val twoAm = peak + 4 * 3600_000L
        val moon = Astro.moon(twoAm)
        val equ = Astro.precess(s.raDeg, s.dec, twoAm)
        val alt = Astro.toHoriz(Equ(equ.ra, equ.dec), twoAm, o).alt
        val days = ((peak - now) / 86400_000.0).let { if (it < 0) 0 else Math.ceil(it).toInt() }
        val tz = TimeZone.getDefault()
        val c = Calendar.getInstance(tz).apply { timeInMillis = now }
        val y = c.get(Calendar.YEAR)
        val start = Calendar.getInstance(tz).apply { clear(); set(if (s.startMonth > s.endMonth && c.get(Calendar.MONTH) + 1 <= s.endMonth) y - 1 else y, s.startMonth - 1, s.startDay) }.timeInMillis
        val end = Calendar.getInstance(tz).apply { clear(); set(if (s.startMonth > s.endMonth && c.get(Calendar.MONTH) + 1 >= s.startMonth) y + 1 else y, s.endMonth - 1, s.endDay, 23, 59) }.timeInMillis
        return ShowerNight(s, peak, days, moon.illum, alt, now in start..end)
    }

    /** Expected meteors per hour you could really see: ZHR × radiant height × moonlight. */
    fun realRate(n: ShowerNight): Int {
        val altF = Math.sin(Math.toRadians(n.radiantAltAt2.coerceIn(0.0, 90.0)))
        val moonF = 1 - 0.6 * n.moonIllum
        return (n.shower.zhr * altF * moonF * 0.6).toInt()
    }

    /** A shower whose peak night is tonight (for the evening notification). */
    fun peakTonight(now: Long, o: Observer): ShowerNight? = upcoming(now, o).firstOrNull { it.peakNight - now in -6 * 3600_000L..14 * 3600_000L }
}
