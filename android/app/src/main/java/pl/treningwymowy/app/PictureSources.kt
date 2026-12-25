package pl.treningwymowy.app

import android.content.Context
import java.io.IOException

/** Skąd brać obrazki do zadania „Opis obrazka” – wspólne dla telefonu i Windows. */
object PictureSources {

    private const val PREFS = "pictures"

    enum class Source(val label: String) {
        MUSEUM("Obrazy z muzeum (bez klucza)"),
        UNSPLASH("Zdjęcia z Unsplash (potrzebny klucz)"),
        PICSUM("Zdjęcia z Picsum (bez klucza, przypadkowe tematy)"),
        OWN("Moje zdjęcia"),
        MIXED("Mieszane – za każdym razem losowo")
    }

    /** Pobrany obrazek z podpisem. [note] – informacja, gdy trzeba było użyć innego źródła. */
    class Picture(
        val bytes: ByteArray,
        val kind: String,          // „Obraz” / „Zdjęcie”
        val author: String,
        val authorUrl: String,
        val sourceName: String,
        val sourceUrl: String,
        val summary: String,       // do historii wyników
        val note: String?
    )

    /** Wybór użytkownika; bez wyboru – dotychczasowe ustawienia, a gdy ich nie ma: muzeum (działa bez klucza). */
    fun selected(ctx: Context, hasOwn: Boolean): Source {
        val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("source", "") ?: ""
        val s = Source.values().firstOrNull { it.name == saved }
        return when {
            s == Source.UNSPLASH && Unsplash.key(ctx).isEmpty() -> Source.MUSEUM
            s != null -> s
            Unsplash.enabled(ctx) -> Source.UNSPLASH
            hasOwn -> Source.OWN
            else -> Source.MUSEUM
        }
    }

    fun save(ctx: Context, source: Source, unsplashKey: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("source", source.name).apply()
        Unsplash.save(ctx, unsplashKey, source == Source.UNSPLASH || source == Source.MIXED)
    }

    /** Źródło następnego obrazka (dla „Mieszane” losowe spośród dostępnych). Nigdy nie zwraca MIXED. */
    fun next(ctx: Context, hasOwn: Boolean): Source {
        val s = selected(ctx, hasOwn)
        if (s != Source.MIXED) return s
        return listOfNotNull(Source.MUSEUM, Source.PICSUM, Source.UNSPLASH.takeIf { Unsplash.key(ctx).isNotEmpty() },
            Source.OWN.takeIf { hasOwn }).random()
    }

    /** Pobiera obrazek z internetu; gdy [first] zawiedzie (także samo pobranie pliku) – z kolejnych źródeł. W tle. */
    @Throws(IOException::class)
    fun fetch(ctx: Context, first: Source): Picture {
        val key = Unsplash.key(ctx)
        // Picsum na końcu: działa bez klucza, ale zdjęcia są przypadkowe
        val order = (listOf(first) + listOf(Source.MUSEUM, Source.UNSPLASH, Source.PICSUM)).distinct()
            .filter { it != Source.UNSPLASH || key.isNotEmpty() }
        val errors = ArrayList<String>()
        for (s in order) {
            try {
                val note = errors.firstOrNull()?.let { "$it Pokazuję obrazek z innego źródła." }
                return when (s) {
                    Source.UNSPLASH -> unsplash(key, note)
                    Source.PICSUM -> picsum(note)
                    else -> museum(note)
                }
            } catch (e: Exception) {
                errors.add(if (e is Unsplash.ApiError || e is ArtInstitute.ApiError || e is Picsum.ApiError) e.message!!
                    else when (s) { Source.UNSPLASH -> "Unsplash"; Source.PICSUM -> "Picsum"; else -> "Muzeum" } + ": brak połączenia.")
            }
        }
        throw IOException(errors.joinToString(" "))
    }

    private fun picsum(note: String?): Picture {
        val p = Picsum.randomPhoto()
        return Picture(p.bytes, "Zdjęcie", p.author, p.pageUrl, "Picsum", Picsum.HOME, "Picsum: ${p.author} (nr ${p.id})", note)
    }

    private fun museum(note: String?): Picture {
        val a = ArtInstitute.randomScene()
        return Picture(ArtInstitute.loadBytes(a.imageUrl), "Obraz", "${a.artist}, „${a.title}”", a.pageUrl,
            ArtInstitute.NAME, ArtInstitute.HOME, "${ArtInstitute.NAME}: ${a.artist}, „${a.title}”", note)
    }

    private fun unsplash(key: String, note: String?): Picture {
        val p = Unsplash.randomScene(key)
        val bytes = Unsplash.loadBytes(p.imageUrl)
        Unsplash.trackDownload(key, p)
        return Picture(bytes, "Zdjęcie", p.author, p.authorUrl, "Unsplash", "https://unsplash.com/?" + Unsplash.UTM,
            "Unsplash: ${p.author} (${p.query})", note)
    }
}
