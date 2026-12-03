package bg.ivo.observatoria.astro

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

class Tle(val name: String, val epochMs: Long, val ndot2: Double, val inc: Double, val raan: Double,
          val ecc: Double, val argp: Double, val m0: Double, val nRevDay: Double)

class SatPass(val start: Long, val peak: Long, val end: Long, val maxAlt: Double,
              val startAz: Double, val endAz: Double, val visible: Boolean)

object Satellite {
    private const val MU = 398600.4418
    private const val RE = 6378.137
    private const val J2 = 1.08262668e-3

    fun parse(text: String): Tle? {
        val lines = text.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        val i1 = lines.indexOfFirst { it.startsWith("1 ") }
        if (i1 < 0 || i1 + 1 >= lines.size) return null
        val l1 = lines[i1]; val l2 = lines[i1 + 1]
        if (!l2.startsWith("2 ") || l1.length < 63 || l2.length < 63) return null
        return try {
            val yy = l1.substring(18, 20).trim().toInt()
            val year = if (yy < 57) 2000 + yy else 1900 + yy
            val day = l1.substring(20, 32).trim().toDouble()
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.clear(); cal.set(year, 0, 1, 0, 0, 0)
            val epoch = cal.timeInMillis + ((day - 1.0) * 86400000.0).toLong()
            val ndot2 = l1.substring(33, 43).trim().replace(" ", "").toDouble()
            Tle(
                if (i1 > 0) lines[i1 - 1].trim() else "ISS",
                epoch, ndot2,
                l2.substring(8, 16).trim().toDouble(), l2.substring(17, 25).trim().toDouble(),
                ("0." + l2.substring(26, 33).trim()).toDouble(), l2.substring(34, 42).trim().toDouble(),
                l2.substring(43, 51).trim().toDouble(), l2.substring(52, 63).trim().toDouble()
            )
        } catch (e: Exception) { null }
    }

    /** ECI position (km) at time ms (J2 secular theory). */
    fun position(t: Tle, ms: Long): DoubleArray {
        val dt = (ms - t.epochMs) / 1000.0
        val n0 = t.nRevDay * 2 * PI / 86400.0
        val a = (MU / (n0 * n0)).pow(1.0 / 3.0)
        val e = t.ecc
        val p = a * (1 - e * e)
        val i = t.inc * DEG
        val k = 1.5 * J2 * (RE / p).pow(2) * n0
        val raan = t.raan * DEG - k * cos(i) * dt
        val argp = t.argp * DEG + 0.5 * k * (5 * cos(i).pow(2) - 1) * dt
        val dayFrac = dt / 86400.0
        val m = t.m0 * DEG + n0 * dt + 0.5 * k * sqrt(1 - e * e) * (3 * cos(i).pow(2) - 1) * dt +
                2 * PI * t.ndot2 * dayFrac * dayFrac
        var ee = m
        repeat(10) { ee -= (ee - e * sin(ee) - m) / (1 - e * cos(ee)) }
        val nu = 2 * atan2(sqrt(1 + e) * sin(ee / 2), sqrt(1 - e) * cos(ee / 2))
        val r = a * (1 - e * cos(ee))
        val u = nu + argp
        return doubleArrayOf(
            r * (cos(raan) * cos(u) - sin(raan) * sin(u) * cos(i)),
            r * (sin(raan) * cos(u) + cos(raan) * sin(u) * cos(i)),
            r * sin(u) * sin(i)
        )
    }

    class Look(val alt: Double, val az: Double, val sunlit: Boolean)

    fun look(t: Tle, ms: Long, o: Observer): Look {
        val s = position(t, ms)
        val th = (Astro.gmst(ms) + o.lon) * DEG
        val ph = o.lat * DEG
        val ox = RE * cos(ph) * cos(th); val oy = RE * cos(ph) * sin(th); val oz = RE * sin(ph)
        val rx = s[0] - ox; val ry = s[1] - oy; val rz = s[2] - oz
        val rng = sqrt(rx * rx + ry * ry + rz * rz)
        val south = sin(ph) * cos(th) * rx + sin(ph) * sin(th) * ry - cos(ph) * rz
        val east = -sin(th) * rx + cos(th) * ry
        val up = cos(ph) * cos(th) * rx + cos(ph) * sin(th) * ry + sin(ph) * rz
        val alt = asin(up / rng) * RAD
        val az = norm360(atan2(east, -south) * RAD)
        val sun = Astro.sun(ms)
        val sx = cosd(sun.dec) * cosd(sun.ra); val sy = cosd(sun.dec) * sind(sun.ra); val sz = sind(sun.dec)
        val dot = s[0] * sx + s[1] * sy + s[2] * sz
        val px = s[0] - dot * sx; val py = s[1] - dot * sy; val pz = s[2] - dot * sz
        val sunlit = dot > 0 || sqrt(px * px + py * py + pz * pz) > RE
        return Look(alt, az, sunlit)
    }

    fun passes(t: Tle, from: Long, hours: Int, o: Observer, minAlt: Double = 10.0): List<SatPass> {
        val out = ArrayList<SatPass>()
        val step = 30_000L
        var tm = from
        val end = from + hours * 3600_000L
        var inPass = false
        var pStart = 0L; var pPeak = 0L; var pMax = -90.0; var pStartAz = 0.0; var lastAz = 0.0; var vis = false
        while (tm < end) {
            val l = look(t, tm, o)
            if (l.alt >= minAlt) {
                if (!inPass) { inPass = true; pStart = tm; pMax = l.alt; pPeak = tm; pStartAz = l.az; vis = false }
                if (l.alt > pMax) { pMax = l.alt; pPeak = tm }
                if (l.sunlit && Astro.sunAlt(tm, o) < -6) vis = true
                lastAz = l.az
            } else if (inPass) {
                inPass = false
                out.add(SatPass(pStart, pPeak, tm, pMax, pStartAz, lastAz, vis))
            }
            tm += if (inPass || l.alt > -20) step else step * 6
        }
        return out
    }
}
