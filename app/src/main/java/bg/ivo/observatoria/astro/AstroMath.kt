package bg.ivo.observatoria.astro

import kotlin.math.*

/** Basic angle helpers (degrees). */
const val DEG = PI / 180.0
const val RAD = 180.0 / PI

fun sind(x: Double) = sin(x * DEG)
fun cosd(x: Double) = cos(x * DEG)
fun tand(x: Double) = tan(x * DEG)
fun asind(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * RAD
fun acosd(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * RAD
fun atan2d(y: Double, x: Double) = atan2(y, x) * RAD
fun norm360(x: Double): Double { val r = x % 360.0; return if (r < 0) r + 360.0 else r }
fun norm180(x: Double): Double { val r = norm360(x); return if (r > 180) r - 360 else r }

data class Observer(val lat: Double, val lon: Double, val name: String = "")

/** Equatorial coordinates of date: RA in degrees, Dec in degrees. */
data class Equ(val ra: Double, val dec: Double, val dist: Double = 1.0)
data class Horiz(val alt: Double, val az: Double)

object Astro {
    fun julian(ms: Long): Double = ms / 86400000.0 + 2440587.5
    /** Schlyter day number (days since 2000 Jan 0.0 UT). */
    fun dayNum(ms: Long): Double = julian(ms) - 2451543.5

    fun gmst(ms: Long): Double = norm360(280.46061837 + 360.98564736629 * (julian(ms) - 2451545.0))
    fun lst(ms: Long, lon: Double): Double = norm360(gmst(ms) + lon)

    fun obliquity(d: Double) = 23.4393 - 3.563E-7 * d

    fun toHoriz(e: Equ, ms: Long, o: Observer): Horiz {
        val h = lst(ms, o.lon) - e.ra
        val sinAlt = sind(o.lat) * sind(e.dec) + cosd(o.lat) * cosd(e.dec) * cosd(h)
        val alt = asind(sinAlt)
        val az = atan2d(-sind(h) * cosd(e.dec), sind(e.dec) * cosd(o.lat) - cosd(e.dec) * sind(o.lat) * cosd(h))
        return Horiz(alt, norm360(az))
    }

    /** Precess J2000 RA/Dec (degrees) to the date (good to a few arcsec for decades). */
    fun precess(raDeg: Double, decDeg: Double, ms: Long): Equ {
        val years = (julian(ms) - 2451545.0) / 365.25
        val dec = decDeg.coerceIn(-89.9, 89.9)
        val dRaSec = (3.075 + 1.336 * sind(raDeg) * tand(dec)) * years
        val dDecArc = 20.04 * cosd(raDeg) * years
        return Equ(norm360(raDeg + dRaSec * 15.0 / 3600.0), decDeg + dDecArc / 3600.0)
    }

    private fun kepler(mDeg: Double, e: Double): Double {
        var ee = mDeg + RAD * e * sind(mDeg) * (1.0 + e * cosd(mDeg))
        repeat(8) { ee -= (ee - RAD * e * sind(ee) - mDeg) / (1 - e * cosd(ee)) }
        return ee
    }

    private fun eclToEqu(x: Double, y: Double, z: Double, d: Double): Equ {
        val ecl = obliquity(d)
        val xe = x
        val ye = y * cosd(ecl) - z * sind(ecl)
        val ze = y * sind(ecl) + z * cosd(ecl)
        return Equ(norm360(atan2d(ye, xe)), atan2d(ze, sqrt(xe * xe + ye * ye)), sqrt(xe * xe + ye * ye + ze * ze))
    }

    class SunState(val lon: Double, val r: Double, val x: Double, val y: Double, val M: Double, val w: Double)

    fun sunState(d: Double): SunState {
        val w = 282.9404 + 4.70935E-5 * d
        val e = 0.016709 - 1.151E-9 * d
        val m = norm360(356.0470 + 0.9856002585 * d)
        val ee = kepler(m, e)
        val xv = cosd(ee) - e
        val yv = sqrt(1 - e * e) * sind(ee)
        val v = atan2d(yv, xv)
        val r = sqrt(xv * xv + yv * yv)
        val lon = norm360(v + w)
        return SunState(lon, r, r * cosd(lon), r * sind(lon), m, w)
    }

    fun sun(ms: Long): Equ {
        val d = dayNum(ms)
        val s = sunState(d)
        return eclToEqu(s.x, s.y, 0.0, d)
    }

    class MoonInfo(val equ: Equ, val lonEcl: Double, val latEcl: Double, val distEarthRadii: Double,
                   val illum: Double, val waxing: Boolean, val ageDays: Double, val phaseAngle: Double)

    fun moon(ms: Long): MoonInfo {
        val d = dayNum(ms)
        val nn = norm360(125.1228 - 0.0529538083 * d)
        val i = 5.1454
        val w = norm360(318.0634 + 0.1643573223 * d)
        val a = 60.2666
        val e = 0.054900
        val m = norm360(115.3654 + 13.0649929509 * d)
        val ee = kepler(m, e)
        val xv = a * (cosd(ee) - e)
        val yv = a * sqrt(1 - e * e) * sind(ee)
        val v = atan2d(yv, xv)
        var r = sqrt(xv * xv + yv * yv)
        val xh = r * (cosd(nn) * cosd(v + w) - sind(nn) * sind(v + w) * cosd(i))
        val yh = r * (sind(nn) * cosd(v + w) + cosd(nn) * sind(v + w) * cosd(i))
        val zh = r * sind(v + w) * sind(i)
        var lon = atan2d(yh, xh)
        var lat = atan2d(zh, sqrt(xh * xh + yh * yh))
        val s = sunState(d)
        val ms_ = s.M
        val ls = s.M + s.w
        val lm = m + w + nn
        val dd = lm - ls
        val f = lm - nn
        lon += -1.274 * sind(m - 2 * dd) + 0.658 * sind(2 * dd) - 0.186 * sind(ms_) -
                0.059 * sind(2 * m - 2 * dd) - 0.057 * sind(m - 2 * dd + ms_) + 0.053 * sind(m + 2 * dd) +
                0.046 * sind(2 * dd - ms_) + 0.041 * sind(m - ms_) - 0.035 * sind(dd) -
                0.031 * sind(m + ms_) - 0.015 * sind(2 * f - 2 * dd) + 0.011 * sind(m - 4 * dd)
        lat += -0.173 * sind(f - 2 * dd) - 0.055 * sind(m - f - 2 * dd) - 0.046 * sind(m + f - 2 * dd) +
                0.033 * sind(f + 2 * dd) + 0.017 * sind(2 * m + f)
        r += -0.58 * cosd(m - 2 * dd) - 0.46 * cosd(2 * dd)
        lon = norm360(lon)
        val x = r * cosd(lon) * cosd(lat)
        val y = r * sind(lon) * cosd(lat)
        val z = r * sind(lat)
        val equ = eclToEqu(x, y, z, d)
        val elong = acosd(cosd(s.lon - lon) * cosd(lat))
        val phaseAngle = 180.0 - elong
        val illum = (1 + cosd(phaseAngle)) / 2
        val diff = norm360(lon - s.lon)
        val waxing = diff < 180
        val age = diff / 360.0 * 29.530588
        return MoonInfo(Equ(equ.ra, equ.dec, r), lon, lat, r, illum, waxing, age, phaseAngle)
    }

    /** Topocentric moon altitude correction (parallax). */
    fun moonHoriz(ms: Long, o: Observer): Horiz {
        val mi = moon(ms)
        val h = toHoriz(mi.equ, ms, o)
        val par = asind(1.0 / mi.distEarthRadii)
        return Horiz(h.alt - par * cosd(h.alt), h.az)
    }

    enum class Planet(val bg: String, val color: Long) {
        MERCURY("Меркурий", 0xFFC9B8A6), VENUS("Венера", 0xFFFFF1C7), MARS("Марс", 0xFFFF7A4D),
        JUPITER("Юпитер", 0xFFF2CFA0), SATURN("Сатурн", 0xFFEBD58C), URANUS("Уран", 0xFF9FE3E8), NEPTUNE("Нептун", 0xFF7C9CFF)
    }

    class PlanetPos(val planet: Planet, val equ: Equ, val mag: Double, val distAU: Double, val elong: Double)

    private fun elements(p: Planet, d: Double): DoubleArray = when (p) {
        Planet.MERCURY -> doubleArrayOf(48.3313 + 3.24587E-5 * d, 7.0047 + 5.00E-8 * d, 29.1241 + 1.01444E-5 * d, 0.387098, 0.205635 + 5.59E-10 * d, 168.6562 + 4.0923344368 * d)
        Planet.VENUS -> doubleArrayOf(76.6799 + 2.46590E-5 * d, 3.3946 + 2.75E-8 * d, 54.8910 + 1.38374E-5 * d, 0.723330, 0.006773 - 1.302E-9 * d, 48.0052 + 1.6021302244 * d)
        Planet.MARS -> doubleArrayOf(49.5574 + 2.11081E-5 * d, 1.8497 - 1.78E-8 * d, 286.5016 + 2.92961E-5 * d, 1.523688, 0.093405 + 2.516E-9 * d, 18.6021 + 0.5240207766 * d)
        Planet.JUPITER -> doubleArrayOf(100.4542 + 2.76854E-5 * d, 1.3030 - 1.557E-7 * d, 273.8777 + 1.64505E-5 * d, 5.20256, 0.048498 + 4.469E-9 * d, 19.8950 + 0.0830853001 * d)
        Planet.SATURN -> doubleArrayOf(113.6634 + 2.38980E-5 * d, 2.4886 - 1.081E-7 * d, 339.3939 + 2.97661E-5 * d, 9.55475, 0.055546 - 9.499E-9 * d, 316.9670 + 0.0334442282 * d)
        Planet.URANUS -> doubleArrayOf(74.0005 + 1.3978E-5 * d, 0.7733 + 1.9E-8 * d, 96.6612 + 3.0565E-5 * d, 19.18171 - 1.55E-8 * d, 0.047318 + 7.45E-9 * d, 142.5905 + 0.011725806 * d)
        Planet.NEPTUNE -> doubleArrayOf(131.7806 + 3.0173E-5 * d, 1.7700 - 2.55E-7 * d, 272.8461 - 6.027E-6 * d, 30.05826 + 3.313E-8 * d, 0.008606 + 2.15E-9 * d, 260.2471 + 0.005995147 * d)
    }

    fun planet(p: Planet, ms: Long): PlanetPos {
        val d = dayNum(ms)
        val el = elements(p, d)
        val nn = el[0]; val i = el[1]; val w = el[2]; val a = el[3]; val e = el[4]; val m = norm360(el[5])
        val ee = kepler(m, e)
        val xv = a * (cosd(ee) - e)
        val yv = a * sqrt(1 - e * e) * sind(ee)
        val v = atan2d(yv, xv)
        val r = sqrt(xv * xv + yv * yv)
        var xh = r * (cosd(nn) * cosd(v + w) - sind(nn) * sind(v + w) * cosd(i))
        var yh = r * (sind(nn) * cosd(v + w) + cosd(nn) * sind(v + w) * cosd(i))
        var zh = r * sind(v + w) * sind(i)
        if (p == Planet.JUPITER || p == Planet.SATURN) {
            val mj = norm360(19.8950 + 0.0830853001 * d)
            val msa = norm360(316.9670 + 0.0334442282 * d)
            var lon = atan2d(yh, xh)
            var lat = atan2d(zh, sqrt(xh * xh + yh * yh))
            if (p == Planet.JUPITER) {
                lon += -0.332 * sind(2 * mj - 5 * msa - 67.6) - 0.056 * sind(2 * mj - 2 * msa + 21) +
                        0.042 * sind(3 * mj - 5 * msa + 21) - 0.036 * sind(mj - 2 * msa) +
                        0.022 * cosd(mj - msa) + 0.023 * sind(2 * mj - 3 * msa + 52) - 0.016 * sind(mj - 5 * msa - 69)
            } else {
                lon += 0.812 * sind(2 * mj - 5 * msa - 67.6) - 0.229 * cosd(2 * mj - 4 * msa - 2) +
                        0.119 * sind(mj - 2 * msa - 3) + 0.046 * sind(2 * mj - 6 * msa - 69) + 0.014 * sind(mj - 3 * msa + 32)
                lat += -0.020 * cosd(2 * mj - 4 * msa - 2) + 0.018 * sind(2 * mj - 6 * msa - 49)
            }
            xh = r * cosd(lon) * cosd(lat); yh = r * sind(lon) * cosd(lat); zh = r * sind(lat)
        }
        val s = sunState(d)
        val xg = xh + s.x
        val yg = yh + s.y
        val zg = zh
        val equ = eclToEqu(xg, yg, zg, d)
        val R = equ.dist
        val fv = acosd((r * r + R * R - s.r * s.r) / (2 * r * R))
        val lg = 5 * log10(r * R)
        val mag = when (p) {
            Planet.MERCURY -> -0.36 + lg + 0.027 * fv + 2.2E-13 * fv.pow(6)
            Planet.VENUS -> -4.34 + lg + 0.013 * fv + 4.2E-7 * fv.pow(3)
            Planet.MARS -> -1.51 + lg + 0.016 * fv
            Planet.JUPITER -> -9.25 + lg + 0.014 * fv
            Planet.SATURN -> -9.0 + lg + 0.044 * fv
            Planet.URANUS -> -7.15 + lg + 0.001 * fv
            Planet.NEPTUNE -> -6.90 + lg + 0.001 * fv
        }
        val sunEqu = eclToEqu(s.x, s.y, 0.0, d)
        val elong = angularSep(equ, sunEqu)
        return PlanetPos(p, equ, mag, R, elong)
    }

    fun angularSep(a: Equ, b: Equ): Double =
        acosd(sind(a.dec) * sind(b.dec) + cosd(a.dec) * cosd(b.dec) * cosd(a.ra - b.ra))

    fun sunAlt(ms: Long, o: Observer) = toHoriz(sun(ms), ms, o).alt

    /** Find times in [from, to) where f crosses `level`. Returns list of (time, rising). */
    fun crossings(from: Long, to: Long, stepMin: Int = 5, level: Double, f: (Long) -> Double): List<Pair<Long, Boolean>> {
        val out = ArrayList<Pair<Long, Boolean>>()
        val step = stepMin * 60000L
        var t0 = from
        var v0 = f(t0) - level
        while (t0 < to) {
            val t1 = t0 + step
            val v1 = f(t1) - level
            if (v0 == 0.0 || (v0 < 0) != (v1 < 0)) {
                // refine by bisection
                var a = t0; var b = t1; var va = v0
                repeat(12) {
                    val mid = (a + b) / 2
                    val vm = f(mid) - level
                    if ((va < 0) == (vm < 0)) { a = mid; va = vm } else b = mid
                }
                out.add(Pair((a + b) / 2, v1 > v0))
            }
            t0 = t1; v0 = v1
        }
        return out
    }
}
