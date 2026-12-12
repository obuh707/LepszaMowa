package pl.treningwymowy.app

import android.content.Context
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Losowe zdjęcia scen z życia z Unsplash – do zadania „Opis obrazka”.
 * Zgodnie z wytycznymi API: zdjęcia wyświetlane prosto z adresów Unsplash (bez kopiowania),
 * podpis autora i Unsplash z linkami, zgłoszenie użycia zdjęcia (download_location),
 * klucz tylko w telefonie użytkownika.
 */
object Unsplash {

    private const val PREFS = "unsplash"
    private const val API = "https://api.unsplash.com"
    const val UTM = "utm_source=trening_wymowy&utm_medium=referral"

    class Photo(
        val imageUrl: String,
        val author: String,
        val authorUrl: String,
        val photoUrl: String,
        val downloadLocation: String,
        val query: String
    )

    class ApiError(val code: Int, message: String) : IOException(message)

    /** Wyszukiwania scen, na których coś się dzieje (po angielsku – tak Unsplash znajduje najwięcej). */
    val QUERIES = listOf(
        "family cooking kitchen", "farmers market", "children playing park", "people in cafe",
        "train station people", "street market", "picnic family", "birthday party", "fishing lake",
        "busy street city", "grandparents grandchildren", "gardening", "family beach", "grocery shopping",
        "classroom", "carpenter workshop", "bakery", "wedding dance", "street musician", "hiking group",
        "dog walk park", "christmas family dinner", "harvest field", "people playing chess",
        "market stall vegetables", "kids riding bikes", "village life", "people dancing", "boat harbor",
        "football match amateur", "people reading library", "family dinner table", "cooking barbecue"
    )

    fun key(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("key", "")?.trim() ?: ""

    fun enabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on", false) && key(ctx).isNotEmpty()

    fun save(ctx: Context, key: String, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("key", key.trim()).putBoolean("on", on).apply()
    }

    private fun get(url: String, key: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 15000
        c.setRequestProperty("Authorization", "Client-ID $key")
        c.setRequestProperty("Accept-Version", "v1")
        try {
            val code = c.responseCode
            if (code != 200) {
                throw ApiError(code, when (code) {
                    401 -> tr("Nieprawidłowy klucz Unsplash (Access Key).", "Invalid Unsplash key (Access Key).")
                    403 -> tr("Wyczerpany limit zdjęć na tę godzinę – spróbuj później.", "Hourly photo limit reached – try again later.")
                    else -> tr("Unsplash odpowiedział kodem $code.", "Unsplash responded with code $code.")
                })
            }
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Losowe zdjęcie z losowego wyszukiwania (bezpieczne treści, poziome). Wywoływać w tle. */
    @Throws(IOException::class)
    fun randomScene(key: String): Photo {
        val q = QUERIES.random()
        val page = (1..3).random()
        val url = "$API/search/photos?query=${URLEncoder.encode(q, "UTF-8")}&per_page=30&page=$page" +
            "&orientation=landscape&content_filter=high"
        val results = JSONObject(get(url, key)).optJSONArray("results")
        if (results == null || results.length() == 0) throw IOException(tr("Brak zdjęć dla „$q”.", "No photos for “$q”."))
        val p = results.getJSONObject((0 until results.length()).random())
        val urls = p.getJSONObject("urls")
        val user = p.getJSONObject("user")
        val links = p.getJSONObject("links")
        return Photo(
            imageUrl = urls.optString("regular"),
            author = user.optString("name", tr("autor nieznany", "unknown author")),
            authorUrl = user.getJSONObject("links").optString("html") + "?" + UTM,
            photoUrl = links.optString("html") + "?" + UTM,
            // w wynikach wyszukiwania pola download_location może nie być – wtedy adres z id zdjęcia
            downloadLocation = links.optString("download_location").ifEmpty {
                p.optString("id").takeIf { it.isNotEmpty() }?.let { "$API/photos/$it/download" } ?: ""
            },
            query = q
        )
    }

    /** Zgłoszenie użycia zdjęcia (wymóg wytycznych API). Błędy pomijamy – nie blokują ćwiczenia. */
    fun trackDownload(key: String, photo: Photo) {
        if (photo.downloadLocation.isEmpty()) return
        runCatching { get(photo.downloadLocation, key) }
    }

    /** Pobiera zdjęcie prosto z adresu Unsplash (hotlinking). */
    @Throws(IOException::class)
    fun loadBytes(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 20000
        return try { c.inputStream.use { it.readBytes() } } finally { c.disconnect() }
    }
}
