package pl.treningwymowy.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Losowe obrazy ze zbiorów Art Institute of Chicago – do zadania „Opis obrazka”. Bez klucza.
 * Tylko dzieła z domeny publicznej. Zgodnie z dokumentacją API (https://api.artic.edu/docs/):
 * obrazy wyświetlane prosto z serwera muzeum w zalecanej szerokości 843 px, nagłówek AIC-User-Agent,
 * najwyżej 60 zapytań na minutę (wyniki wyszukiwania są pamiętane do zamknięcia aplikacji).
 */
object ArtInstitute {

    const val NAME = "Art Institute of Chicago"
    const val HOME = "https://www.artic.edu"
    private const val SEARCH = "https://api.artic.edu/api/v1/artworks/search"
    private const val IIIF = "https://www.artic.edu/iiif/2"
    private const val AGENT = "LepszaMowa (https://github.com/obuh707/LepszaMowa)"
    private const val FIELDS = "id,title,artist_title,image_id,is_public_domain,artwork_type_title,subject_titles,thumbnail"

    class Artwork(val id: Long, val title: String, val artist: String, val imageUrl: String) {
        val pageUrl get() = "$HOME/artworks/$id"
    }

    class ApiError(val code: Int, message: String) : IOException(message)

    /** Sceny, o których da się opowiadać (po angielsku – w tym języku są opisy muzeum). */
    val QUERIES = listOf(
        "market scene", "street scene", "cafe", "restaurant", "family at table", "children playing", "harvest",
        "harbor boats", "train station", "picnic", "dancing", "musicians", "kitchen interior", "fishermen",
        "ice skating", "beach people", "garden party", "circus", "woman reading", "blacksmith workshop",
        "farmer animals", "card players", "theater audience", "park people", "boating river", "laundry women",
        "village street", "horse carriage", "school children", "rain umbrella street", "shop", "wedding"
    )

    /** Obrazy płaskie; pomijamy m.in. wazony, monety, tkaniny i meble. */
    private val TYPES = setOf("painting", "photograph", "print", "drawing and watercolor")

    /**
     * API nie ma filtra treści, więc odrzucamy akty i sceny przemocy po słowach z tytułu, opisu i tematów.
     * To tylko przybliżenie – opisy muzeum nie zawsze o tym wspominają.
     */
    private val BLOCKED = Regex(
        "\\b(nudes?|nudity|naked|bathers?|bathing|venus|odalisque|erotic\\w*|brothel|prostitut\\w*|leda|susanna|" +
            "crucifi\\w*|martyr\\w*|death|dead|dying|corpses?|skulls?|skeletons?|murder\\w*|kill\\w*|massacre|" +
            "execution\\w*|behead\\w*|tortur\\w*|suicide|lynch\\w*|rape|slaughter\\w*|wounded|battles?|war|" +
            "slaves?|slavery|funeral|hell|demons?|devils?)\\b", RegexOption.IGNORE_CASE)

    private val cache = HashMap<String, List<Artwork>>()
    private val recent = ArrayDeque<Long>()

    fun searchUrl(query: String): String {
        fun e(s: String) = URLEncoder.encode(s, "UTF-8")
        return "$SEARCH?q=${e(query)}&${e("query[term][is_public_domain]")}=true&fields=${e(FIELDS)}&limit=100"
    }

    /** Pole tekstowe; w Androidzie optString zamienia null z JSON na napis „null”. */
    private fun JSONObject.text(name: String) = if (isNull(name)) "" else optString(name).trim()

    /** Odpowiedź wyszukiwania → dzieła nadające się do opisu. */
    fun parse(json: String): List<Artwork> {
        val root = JSONObject(json)
        val base = root.optJSONObject("config")?.text("iiif_url")?.takeIf { it.startsWith("https://") } ?: IIIF
        val data = root.optJSONArray("data") ?: JSONArray()
        return (0 until data.length()).mapNotNull { i ->
            val a = data.optJSONObject(i) ?: return@mapNotNull null
            val image = a.text("image_id")
            if (image.isEmpty() || !a.optBoolean("is_public_domain")) return@mapNotNull null
            if (a.text("artwork_type_title").lowercase() !in TYPES) return@mapNotNull null
            val thumb = a.optJSONObject("thumbnail")
            val w = thumb?.optInt("width") ?: 0
            val h = thumb?.optInt("height") ?: 0
            // bardzo wąskie i bardzo szerokie obrazy są na ekranie nieczytelne
            if (w > 0 && h > 0 && w.toDouble() / h !in 0.6..2.4) return@mapNotNull null
            val subjects = a.optJSONArray("subject_titles")
            val about = a.text("title") + " " + (thumb?.text("alt_text") ?: "") + " " + (subjects?.join(" ") ?: "")
            if (BLOCKED.containsMatchIn(about)) return@mapNotNull null
            Artwork(a.optLong("id"), a.text("title").ifEmpty { "bez tytułu" },
                a.text("artist_title").ifEmpty { "autor nieznany" }, "$base/$image/full/843,/0/default.jpg")
        }
    }

    /** Losowe dzieło z losowego wyszukiwania. Wywoływać w tle. */
    @Throws(IOException::class)
    @Synchronized
    fun randomScene(): Artwork {
        for (q in QUERIES.shuffled().take(3)) {
            val found = cache[q] ?: parse(get(searchUrl(q)).toString(Charsets.UTF_8)).also { cache[q] = it }
            val a = found.filter { it.id !in recent }.ifEmpty { found }.randomOrNull() ?: continue
            recent.addLast(a.id)
            if (recent.size > 50) recent.removeFirst()
            return a
        }
        throw ApiError(200, "Muzeum: nie znalazłem pasującego obrazu.")
    }

    /** Pobiera obraz prosto z serwera muzeum. */
    @Throws(IOException::class)
    fun loadBytes(url: String): ByteArray = get(url)

    private fun get(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 20000
        c.setRequestProperty("AIC-User-Agent", AGENT)
        try {
            val code = c.responseCode
            if (code != 200) throw ApiError(code, when (code) {
                403 -> "Muzeum odrzuciło połączenie (403)."
                429 -> "Za dużo zapytań do muzeum – odczekaj minutę."
                else -> "Muzeum odpowiedziało kodem $code."
            })
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }
}
