package bg.ivo.observatoria.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One entry of the Meteoritical Society list (via NASA open data), bundled offline. */
class MetRec(val name: String, val cls: String, val mass: Double, val fell: Boolean, val year: Int, val lat: Double?, val lon: Double?) {
    val key: String = MetCatalog.norm(name)
    val lkey: String = MetCatalog.loose(key)
}

object MetCatalog {
    @Volatile private var cache: List<MetRec>? = null
    @Volatile private var land: List<FloatArray>? = null

    suspend fun all(ctx: Context): List<MetRec> = cache ?: withContext(Dispatchers.IO) {
        cache ?: runCatching {
            ctx.assets.open("meteorites.tsv").bufferedReader().useLines { lines ->
                lines.mapNotNull { l ->
                    val p = l.split('\t')
                    if (p.size < 7) null else MetRec(
                        p[0], p[1], p[2].toDoubleOrNull() ?: 0.0, p[3] == "F", p[4].toIntOrNull() ?: 0,
                        p[5].toDoubleOrNull(), p[6].toDoubleOrNull()
                    )
                }.toList()
            }
        }.getOrDefault(emptyList()).also { cache = it }
    }

    /** Land rings: each FloatArray is lon,lat,lon,lat… */
    suspend fun land(ctx: Context): List<FloatArray> = land ?: withContext(Dispatchers.IO) {
        land ?: runCatching {
            ctx.assets.open("land.txt").bufferedReader().readLines().filter { it.isNotBlank() }.map { line ->
                val pts = line.split(' ')
                FloatArray(pts.size * 2).also { a ->
                    pts.forEachIndexed { i, s ->
                        val c = s.indexOf(',')
                        a[i * 2] = s.substring(0, c).toFloat(); a[i * 2 + 1] = s.substring(c + 1).toFloat()
                    }
                }
            }
        }.getOrDefault(emptyList()).also { land = it }
    }

    private val tr = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ж' to "zh", 'з' to "z", 'и' to "i",
        'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s",
        'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sht", 'ъ' to "a",
        'ь' to "", 'ю' to "yu", 'я' to "ya"
    )

    fun norm(s: String): String = buildString {
        for (ch in s.lowercase()) {
            val t = tr[ch]
            when {
                t != null -> append(t)
                ch.isLetterOrDigit() -> append(ch)
            }
        }
    }

    /** Looser key: vowels collapsed, so "Чинге" finds "Chinga", "Сеймчан" finds "Seymchan". */
    fun loose(s: String) = s.replace(Regex("[aeiouy]+"), "a").replace("ts", "c").replace("kh", "h")

    fun search(list: List<MetRec>, query: String, limit: Int = 8): List<MetRec> {
        val q = norm(query)
        if (q.length < 2) return emptyList()
        val lq = loose(q)
        val starts = ArrayList<MetRec>(); val contains = ArrayList<MetRec>(); val fuzzy = ArrayList<MetRec>()
        for (r in list) {
            when {
                r.key.startsWith(q) -> starts.add(r)
                r.key.contains(q) -> contains.add(r)
                q.length >= 3 && r.lkey.startsWith(lq) -> fuzzy.add(r)
            }
            if (starts.size > 400) break
        }
        val byMass = compareByDescending<MetRec> { it.mass }
        return (starts.sortedWith(compareBy<MetRec> { it.key.length }.then(byMass)) +
                contains.sortedWith(byMass) + fuzzy.sortedWith(byMass)).distinctBy { it.name }.take(limit)
    }

    fun metBullUrl(name: String) =
        "https://www.lpi.usra.edu/meteor/metbull.php?sea=" + java.net.URLEncoder.encode(name, "UTF-8") + "&sfor=names&stype=exact"
}
