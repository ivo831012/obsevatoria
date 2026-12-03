package bg.ivo.observatoria.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

class HourWx(val time: Long, val cloud: Int, val low: Int, val mid: Int, val high: Int,
             val humidity: Int, val temp: Double, val wind: Double, val dew: Double)

class AstroWx(val time: Long, val seeing: Int, val transparency: Int, val cloud: Int)

class Forecast(val fetched: Long, val hours: List<HourWx>, val astro: List<AstroWx>)

object Net {
    private fun get(url: String): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 12000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "Observatoria-Android/1.0")
        try {
            if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally { c.disconnect() }
    } catch (e: Exception) { null }

    private val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    private val ymdh = SimpleDateFormat("yyyyMMddHH", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun parseMeteo(text: String): List<HourWx> = try {
        val h = JSONObject(text).getJSONObject("hourly")
        val t = h.getJSONArray("time")
        fun arr(k: String) = h.optJSONArray(k)
        val cc = arr("cloud_cover"); val cl = arr("cloud_cover_low"); val cm = arr("cloud_cover_mid"); val ch = arr("cloud_cover_high")
        val rh = arr("relative_humidity_2m"); val tp = arr("temperature_2m"); val ws = arr("wind_speed_10m"); val dp = arr("dew_point_2m")
        List(t.length()) { i ->
            HourWx(
                iso.parse(t.getString(i))!!.time,
                cc?.optInt(i) ?: 0, cl?.optInt(i) ?: 0, cm?.optInt(i) ?: 0, ch?.optInt(i) ?: 0,
                rh?.optInt(i) ?: 0, tp?.optDouble(i) ?: 0.0, ws?.optDouble(i) ?: 0.0, dp?.optDouble(i) ?: 0.0
            )
        }
    } catch (e: Exception) { emptyList() }

    fun parse7Timer(text: String): List<AstroWx> = try {
        val o = JSONObject(text)
        val init = ymdh.parse(o.getString("init"))!!.time
        val ds = o.getJSONArray("dataseries")
        List(ds.length()) { i ->
            val p = ds.getJSONObject(i)
            AstroWx(init + p.getInt("timepoint") * 3600_000L, p.optInt("seeing", 4), p.optInt("transparency", 4), p.optInt("cloudcover", 5))
        }
    } catch (e: Exception) { emptyList() }

    suspend fun forecast(lat: Double, lon: Double, store: Store): Forecast? = withContext(Dispatchers.IO) {
        val la = "%.3f".format(Locale.US, lat); val lo = "%.3f".format(Locale.US, lon)
        val meteo = get("https://api.open-meteo.com/v1/forecast?latitude=$la&longitude=$lo" +
                "&hourly=cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,relative_humidity_2m,temperature_2m,wind_speed_10m,dew_point_2m" +
                "&timezone=GMT&forecast_days=3&wind_speed_unit=ms")
        val astro = get("http://www.7timer.info/bin/api.pl?lon=$lo&lat=$la&product=astro&output=json")
        if (meteo == null && astro == null) return@withContext null
        val now = System.currentTimeMillis()
        val cache = JSONObject().apply {
            put("fetched", now); put("lat", lat); put("lon", lon)
            put("meteo", meteo ?: ""); put("astro", astro ?: "")
        }
        store.writeText("forecast.json", cache.toString())
        Forecast(now, meteo?.let { parseMeteo(it) } ?: emptyList(), astro?.let { parse7Timer(it) } ?: emptyList())
    }

    fun cachedForecast(store: Store): Forecast? = store.readText("forecast.json")?.let { t ->
        runCatching {
            val o = JSONObject(t)
            Forecast(o.getLong("fetched"), parseMeteo(o.optString("meteo")), parse7Timer(o.optString("astro")))
        }.getOrNull()
    }

    /** ISS TLE, cached for 12 hours (CelesTrak asks not to poll often). */
    suspend fun issTle(store: Store): String? = withContext(Dispatchers.IO) {
        val cached = store.readText("iss.json")?.let { runCatching { JSONObject(it) }.getOrNull() }
        val age = System.currentTimeMillis() - (cached?.optLong("fetched") ?: 0L)
        if (cached != null && age < 12 * 3600_000L) return@withContext cached.optString("tle")
        val fresh = get("https://celestrak.org/NORAD/elements/gp.php?CATNR=25544&FORMAT=TLE")
        if (fresh != null && fresh.contains("\n1 ")) {
            store.writeText("iss.json", JSONObject().put("fetched", System.currentTimeMillis()).put("tle", fresh).toString())
            fresh
        } else cached?.optString("tle")
    }
}

object Geo {
    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ctx.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun locate(ctx: Context): Location? {
        if (!hasPermission(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = lm.getProviders(true)
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 6 * 3600_000L) return last
        val provider = when {
            providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return last
        }
        val fresh = withTimeoutOrNull(15000) {
            suspendCancellableCoroutine<Location?> { cont ->
                if (Build.VERSION.SDK_INT >= 30) {
                    lm.getCurrentLocation(provider, null, ctx.mainExecutor) { loc -> if (cont.isActive) cont.resume(loc) }
                } else {
                    val l = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this); if (cont.isActive) cont.resume(location)
                        }
                    }
                    lm.requestLocationUpdates(provider, 0L, 0f, l, Looper.getMainLooper())
                    cont.invokeOnCancellation { lm.removeUpdates(l) }
                }
            }
        }
        return fresh ?: last
    }
}
