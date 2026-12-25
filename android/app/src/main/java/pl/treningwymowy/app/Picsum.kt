package pl.treningwymowy.app

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Losowe zdjęcia z Lorem Picsum (https://picsum.photos) – do zadania „Opis obrazka”. Bez klucza.
 * Zdjęcia pochodzą z Unsplash. Nie da się wybrać tematu: często są to krajobrazy i przedmioty, bez ludzi.
 */
object Picsum {

    const val HOME = "https://picsum.photos"

    class Photo(val bytes: ByteArray, val id: String, val author: String, val pageUrl: String)

    class ApiError(val code: Int, message: String) : IOException(message)

    /** Losowe zdjęcie z autorem. Wywoływać w tle. */
    @Throws(IOException::class)
    fun randomPhoto(): Photo {
        // parametr random – żeby nie dostać drugi raz tego samego zdjęcia z pamięci podręcznej
        val (bytes, id) = get("$HOME/1080/720.jpg?random=${(1..1_000_000).random()}")
        // autor jest w osobnym zapytaniu; bez niego zdjęcie i tak nadaje się do ćwiczenia
        val info = if (id.isEmpty()) null
            else runCatching { JSONObject(get("$HOME/id/$id/info").first.toString(Charsets.UTF_8)) }.getOrNull()
        return Photo(bytes, id, info?.optString("author").orEmpty().ifEmpty { "autor nieznany" },
            info?.optString("url")?.takeIf { it.startsWith("https://") } ?: HOME)
    }

    /** Treść odpowiedzi i numer zdjęcia z nagłówka Picsum-ID (jest po przekierowaniu na serwer obrazów). */
    private fun get(url: String): Pair<ByteArray, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 20000
        try {
            val code = c.responseCode
            if (code != 200) throw ApiError(code, "Picsum odpowiedział kodem $code.")
            val id = c.getHeaderField("Picsum-ID").orEmpty().filter { it.isDigit() }
            return c.inputStream.use { it.readBytes() } to id
        } finally {
            c.disconnect()
        }
    }
}
