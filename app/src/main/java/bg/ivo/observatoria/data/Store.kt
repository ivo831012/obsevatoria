package bg.ivo.observatoria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class Settings(
    val themeId: String = "nebula",
    val customHue: Float = 265f,
    val redMode: Boolean = false,
    val aperture: Int = 130,
    val focal: Int = 650,
    val eyepieces: List<Int> = listOf(25, 10),
    val useGps: Boolean = true,
    val lat: Double = 42.6977,
    val lon: Double = 23.3219,
    val place: String = "София",
    val ownerName: String = "",
    val notify: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("themeId", themeId); put("customHue", customHue.toDouble()); put("redMode", redMode)
        put("aperture", aperture); put("focal", focal); put("eyepieces", JSONArray(eyepieces))
        put("useGps", useGps); put("lat", lat); put("lon", lon); put("place", place); put("ownerName", ownerName); put("notify", notify)
    }

    companion object {
        fun from(o: JSONObject): Settings {
            val d = Settings()
            val ep = o.optJSONArray("eyepieces")
            return Settings(
                o.optString("themeId", d.themeId), o.optDouble("customHue", d.customHue.toDouble()).toFloat(),
                o.optBoolean("redMode", false), o.optInt("aperture", d.aperture), o.optInt("focal", d.focal),
                if (ep != null) List(ep.length()) { ep.getInt(it) } else d.eyepieces,
                o.optBoolean("useGps", true), o.optDouble("lat", d.lat), o.optDouble("lon", d.lon),
                o.optString("place", d.place), o.optString("ownerName", ""), o.optBoolean("notify", true)
            )
        }
    }
}

data class Meteorite(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val type: String = "Обикновен хондрит",
    val weight: Double = 0.0,
    val origin: String = "",
    val date: String = "",
    val fall: Boolean = false,
    val notes: String = "",
    val photo: String? = null,
    val created: Long = System.currentTimeMillis(),
    val cls: String = "",
    val photos: List<String> = emptyList(),
    val lat: Double? = null,
    val lon: Double? = null,
    val catName: String = "",
    val catMass: Double = 0.0,
    val price: Double = 0.0,
    val seller: String = "",
    val bought: String = "",
    val certificate: Boolean = false,
    val certPhoto: String? = null
) {
    /** Main photo first, then the rest. */
    val allPhotos: List<String> get() = listOfNotNull(photo) + photos.filter { it != photo }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("type", type); put("weight", weight); put("origin", origin)
        put("date", date); put("fall", fall); put("notes", notes); put("photo", photo ?: ""); put("created", created)
        put("cls", cls); put("photos", JSONArray(photos)); lat?.let { put("lat", it) }; lon?.let { put("lon", it) }
        put("catName", catName); put("catMass", catMass); put("price", price); put("seller", seller); put("bought", bought)
        put("certificate", certificate); put("certPhoto", certPhoto ?: "")
    }

    companion object {
        fun from(o: JSONObject): Meteorite {
            val ph = o.optJSONArray("photos")
            return Meteorite(
                o.optString("id", UUID.randomUUID().toString()), o.optString("name"), o.optString("type", "Обикновен хондрит"),
                o.optDouble("weight", 0.0), o.optString("origin"), o.optString("date"), o.optBoolean("fall"),
                o.optString("notes"), o.optString("photo").ifBlank { null }, o.optLong("created", System.currentTimeMillis()),
                o.optString("cls"), if (ph != null) List(ph.length()) { ph.getString(it) } else emptyList(),
                if (o.has("lat")) o.optDouble("lat") else null, if (o.has("lon")) o.optDouble("lon") else null,
                o.optString("catName"), o.optDouble("catMass", 0.0), o.optDouble("price", 0.0), o.optString("seller"),
                o.optString("bought"), o.optBoolean("certificate"), o.optString("certPhoto").ifBlank { null }
            )
        }

        val TYPES get() = MetClasses.groups.map { it.title }
    }
}

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val time: Long = System.currentTimeMillis(),
    val target: String = "",
    val seeing: Int = 3,
    val transparency: Int = 3,
    val eyepiece: String = "",
    val notes: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("time", time); put("target", target); put("seeing", seeing)
        put("transparency", transparency); put("eyepiece", eyepiece); put("notes", notes)
    }

    companion object {
        fun from(o: JSONObject) = LogEntry(
            o.optString("id", UUID.randomUUID().toString()), o.optLong("time"), o.optString("target"),
            o.optInt("seeing", 3), o.optInt("transparency", 3), o.optString("eyepiece"), o.optString("notes")
        )
    }
}

/** Plain JSON files in the app's private storage. */
class Store(private val ctx: Context) {
    private fun f(name: String) = File(ctx.filesDir, name)
    val photoDir: File get() = File(ctx.filesDir, "photos").apply { mkdirs() }

    fun readText(name: String): String? = try { f(name).takeIf { it.exists() }?.readText() } catch (e: Exception) { null }
    fun writeText(name: String, text: String) {
        try {
            val tmp = f("$name.tmp"); tmp.writeText(text); tmp.renameTo(f(name))
        } catch (_: Exception) { }
    }

    fun loadSettings(): Settings = readText("settings.json")?.let { runCatching { Settings.from(JSONObject(it)) }.getOrNull() } ?: Settings()
    fun saveSettings(s: Settings) = writeText("settings.json", s.toJson().toString())

    fun loadCollection(): List<Meteorite> = readText("collection.json")?.let { t ->
        runCatching { val a = JSONArray(t); List(a.length()) { Meteorite.from(a.getJSONObject(it)) } }.getOrNull()
    } ?: emptyList()

    fun saveCollection(list: List<Meteorite>) = writeText("collection.json", JSONArray(list.map { it.toJson() }).toString())

    fun loadLog(): List<LogEntry> = readText("log.json")?.let { t ->
        runCatching { val a = JSONArray(t); List(a.length()) { LogEntry.from(a.getJSONObject(it)) } }.getOrNull()
    } ?: emptyList()

    fun saveLog(list: List<LogEntry>) = writeText("log.json", JSONArray(list.map { it.toJson() }).toString())

    /** Copy a picked/captured image into private storage, downscaled, rotated upright. Returns file name. */
    fun importPhoto(uri: Uri): String? = try {
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val rot = runCatching {
            when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        val maxSide = 1600f
        val scale = minOf(1f, maxSide / maxOf(bmp.width, bmp.height))
        if (rot != 0f || scale < 1f) {
            val m = Matrix().apply { postScale(scale, scale); postRotate(rot) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        val name = "m_" + UUID.randomUUID().toString().take(12) + ".jpg"
        File(photoDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        name
    } catch (e: Exception) { null }

    fun photoFile(name: String) = File(photoDir, name)

    fun deletePhoto(name: String?) { if (name != null) runCatching { photoFile(name).delete() } }

    /** One JSON file with everything, photos inlined as base64. */
    fun exportAll(settings: Settings, col: List<Meteorite>, log: List<LogEntry>): String {
        val photos = JSONObject()
        col.flatMap { it.allPhotos + listOfNotNull(it.certPhoto) }.distinct().forEach { p ->
            val file = photoFile(p)
            if (file.exists()) photos.put(p, Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
        }
        return JSONObject().apply {
            put("app", "observatoria"); put("version", 1); put("exported", System.currentTimeMillis())
            put("settings", settings.toJson())
            put("collection", JSONArray(col.map { it.toJson() }))
            put("log", JSONArray(log.map { it.toJson() }))
            put("photos", photos)
        }.toString()
    }

    class Imported(val settings: Settings, val collection: List<Meteorite>, val log: List<LogEntry>)

    fun importAll(text: String): Imported? = try {
        val o = JSONObject(text)
        if (o.optString("app") != "observatoria") null else {
            val photos = o.optJSONObject("photos")
            photos?.keys()?.forEach { k ->
                val safe = File(k).name
                File(photoDir, safe).writeBytes(Base64.decode(photos.getString(k), Base64.DEFAULT))
            }
            val c = o.getJSONArray("collection"); val l = o.getJSONArray("log")
            Imported(
                Settings.from(o.getJSONObject("settings")),
                List(c.length()) { Meteorite.from(c.getJSONObject(it)) },
                List(l.length()) { LogEntry.from(l.getJSONObject(it)) }
            )
        }
    } catch (e: Exception) { null }

    @Suppress("unused")
    fun bytesOf(bmp: Bitmap): ByteArray = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
}
