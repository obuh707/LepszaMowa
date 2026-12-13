package pl.lepszamowa.desktop

import pl.treningwymowy.app.VoiceContent.Exercise
import java.awt.Component
import javax.swing.JOptionPane

/**
 * Typ głosu (jak w telefonie, ten sam klucz ustawień): decyduje, czy polecane jest pchanie dłoni
 * (głos słaby, z przydechem) czy miękki początek (głos napięty, twardy).
 */
object VoiceTypeDesktop {
    private const val WEAK = "weak"
    private const val TENSE = "tense"
    private const val UNKNOWN = "unknown"
    private val prefs get() = App.getSharedPreferences("voice", 0)

    private val OPTIONS = listOf(
        WEAK to "Słaby, cichy, z przydechem – polecane: pchanie dłoni",
        TENSE to "Napięty, twardy, „ściśnięty” – polecane: miękki początek",
        UNKNOWN to "Nie wiem – zapytam logopedę"
    )

    fun get(): String? = prefs.getString("voiceType", null)

    fun label() = when (get()) {
        WEAK -> "słaby, z przydechem"
        TENSE -> "napięty, twardy"
        UNKNOWN -> "nie wiem"
        else -> "nie wybrany"
    }

    /** Okno wyboru typu głosu; true, gdy wybrano. */
    fun choose(parent: Component, then: () -> Unit = {}): Boolean {
        val labels = OPTIONS.map { it.second }.toTypedArray()
        val cur = OPTIONS.indexOfFirst { it.first == get() }.coerceAtLeast(0)
        val r = JOptionPane.showInputDialog(parent, "Jaki jest Twój głos?", "Typ głosu",
            JOptionPane.QUESTION_MESSAGE, null, labels, labels[cur]) ?: return false
        val i = labels.indexOf(r)
        if (i < 0) return false
        prefs.edit().putString("voiceType", OPTIONS[i].first).apply()
        then()
        return true
    }

    /** Przed pchaniem / miękkim początkiem: pyta o typ głosu i ostrzega, gdy ćwiczenie nie pasuje. Zwraca, czy ćwiczyć. */
    fun check(parent: Component, e: Exercise): Boolean {
        if (get() == null && !choose(parent)) return false
        val t = get()
        val conflict = (e == Exercise.PUSH && t == TENSE) || (e == Exercise.SOFT_ONSET && t == WEAK)
        val msg = when {
            conflict && e == Exercise.PUSH -> "Zaznaczono głos napięty, twardy. Pchanie dłoni zwiększa napięcie krtani i może je nasilić.\n" +
                "Polecane jest ćwiczenie „Miękki początek głosu”."
            conflict -> "Zaznaczono głos słaby, z przydechem. Miękki początek może jeszcze bardziej osłabić głos.\n" +
                "Polecane jest ćwiczenie „Głos z oparciem – pchanie dłoni”."
            e == Exercise.PUSH && t == UNKNOWN -> "To ćwiczenie jest dla głosu słabego, cichego, z przydechem. Nie wykonuj go przy nadciśnieniu,\n" +
                "po operacjach serca ani przy głosie napiętym. Jeśli nie wiesz, czy jest dla Ciebie – zapytaj logopedę."
            else -> return true
        }
        val opts = arrayOf(if (conflict) "Mimo to ćwicz" else "Rozumiem, ćwiczę", "Zmień typ głosu", "Anuluj")
        return when (JOptionPane.showOptionDialog(parent, msg, if (conflict) "To ćwiczenie raczej nie dla Ciebie" else "Pchanie dłoni – dla kogo?",
            JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, opts, opts[0])) {
            0 -> true
            1 -> choose(parent) && check(parent, e)
            else -> false
        }
    }
}
