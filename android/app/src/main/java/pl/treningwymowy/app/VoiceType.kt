package pl.treningwymowy.app

import android.content.Context
import androidx.appcompat.app.AlertDialog
import pl.treningwymowy.app.VoiceContent.Exercise

/**
 * Typ głosu wskazany przez użytkownika lub logopedę – decyduje, które z dwóch „przeciwnych” ćwiczeń
 * jest polecane: pchanie dłoni (głos słaby, z przydechem) czy miękki początek (głos napięty, twardy).
 */
object VoiceType {

    const val WEAK = "weak"
    const val TENSE = "tense"
    const val UNKNOWN = "unknown"
    private const val PREFS = "voice"
    private const val KEY = "voiceType"

    private val OPTIONS = listOf(
        WEAK to "Słaby, cichy, z przydechem – polecane: pchanie dłoni",
        TENSE to "Napięty, twardy, „ściśnięty” – polecane: miękki początek",
        UNKNOWN to "Nie wiem – zapytam logopedę"
    )

    fun get(ctx: Context): String? = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun set(ctx: Context, v: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, v).apply()
    }

    fun label(v: String?) = when (v) {
        WEAK -> "głos słaby, z przydechem"
        TENSE -> "głos napięty, twardy"
        UNKNOWN -> "typ głosu nieznany"
        else -> "typ głosu nie wybrany"
    }

    /** Wybór typu głosu (np. z ustawień); po wyborze – [then]. */
    fun choose(ctx: Context, then: () -> Unit = {}) {
        val cur = OPTIONS.indexOfFirst { it.first == get(ctx) }
        AlertDialog.Builder(ctx)
            .setTitle("Jaki jest Twój głos?")
            .setSingleChoiceItems(OPTIONS.map { it.second }.toTypedArray(), cur) { d, which ->
                set(ctx, OPTIONS[which].first)
                d.dismiss()
                then()
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    /** Przed ćwiczeniem pchania lub miękkiego początku: pyta o typ głosu i ostrzega, gdy ćwiczenie nie pasuje. */
    fun check(ctx: Context, e: Exercise, go: () -> Unit) {
        val t = get(ctx) ?: return choose(ctx) { check(ctx, e, go) }
        val conflict = (e == Exercise.PUSH && t == TENSE) || (e == Exercise.SOFT_ONSET && t == WEAK)
        when {
            conflict -> AlertDialog.Builder(ctx)
                .setTitle("To ćwiczenie raczej nie dla Ciebie")
                .setMessage(if (e == Exercise.PUSH)
                    "Zaznaczono głos napięty, twardy. Pchanie dłoni zwiększa napięcie krtani i może je nasilić. " +
                        "Polecane jest ćwiczenie „Miękki początek głosu”."
                else
                    "Zaznaczono głos słaby, z przydechem. Miękki początek może jeszcze bardziej osłabić głos. " +
                        "Polecane jest ćwiczenie „Głos z oparciem – pchanie dłoni”.")
                .setPositiveButton("Mimo to ćwicz") { _, _ -> go() }
                .setNeutralButton("Zmień typ głosu") { _, _ -> choose(ctx) { check(ctx, e, go) } }
                .setNegativeButton("Anuluj", null)
                .show()
            e == Exercise.PUSH && t == UNKNOWN -> AlertDialog.Builder(ctx)
                .setTitle("Pchanie dłoni – dla kogo?")
                .setMessage("To ćwiczenie jest dla głosu słabego, cichego, z przydechem. Nie wykonuj go przy nadciśnieniu, " +
                    "po operacjach serca ani przy głosie napiętym. Jeśli nie wiesz, czy jest dla Ciebie – zapytaj logopedę.")
                .setPositiveButton("Rozumiem, ćwiczę") { _, _ -> go() }
                .setNeutralButton("Wybierz typ głosu") { _, _ -> choose(ctx) { check(ctx, e, go) } }
                .setNegativeButton("Anuluj", null)
                .show()
            else -> go()
        }
    }
}
