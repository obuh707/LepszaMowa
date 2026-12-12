package pl.treningwymowy.app

import java.util.Locale

/**
 * Język aplikacji – wybierany przy budowaniu (warianty „pl” i „en”, plik AppLanguage.kt w src/pl i src/en).
 * Wersja na Windows korzysta z wariantu polskiego.
 *
 * Teksty w kodzie: tr("po polsku", "in English") – obie wersje obok siebie, łatwo dopisać i poprawić.
 */
object Lang {
    val EN: Boolean = AppLanguage.CODE == "en"

    /** Język mowy (synteza, rozpoznawanie, małe litery, daty). */
    val locale: Locale = if (EN) Locale.US else Locale("pl", "PL")

    /** Znacznik BCP-47 dla rozpoznawania Google. */
    val tag: String = if (EN) "en-US" else "pl-PL"

    /** Nazwa aplikacji (do raportów, plików, powiadomień). */
    val appName: String get() = if (EN) "Better Speech" else "Trening wymowy"

    /** Folder nagrań w Muzyce. */
    val recordingsFolder: String get() = if (EN) "BetterSpeech" else "TreningWymowy"
}

/** Tekst w języku aplikacji: tr("po polsku", "in English"). */
fun tr(pl: String, en: String): String = if (Lang.EN) en else pl

/** Wybór dowolnej wartości wg języka (listy treści, słowniki). */
fun <T> byLang(pl: T, en: T): T = if (Lang.EN) en else pl
