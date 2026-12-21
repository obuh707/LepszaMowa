package pl.treningwymowy.app

/**
 * Trening bez patrzenia na ekran (w samochodzie, na spacerze): lektor czyta, Ty powtarzasz,
 * a wynik słyszysz – krótkie komunikaty głosowe, wspólne dla telefonu i komputera.
 */
object HandsFree {
    private val GOOD = listOf("Dobrze.", "Świetnie.", "Bardzo dobrze.", "Tak jest.", "Wyraźnie.")

    fun good(): String = GOOD.random()

    /** Prośba o powtórzenie (lektor zaraz przeczyta pozycję jeszcze raz). */
    fun again(attempt: Int): String = if (attempt <= 1) "Jeszcze raz, spokojnie." else "Ostatnia próba. Wolniej."

    fun skip(): String = "Nic nie szkodzi. Idziemy dalej."

    fun start(count: Int, sentences: Boolean): String =
        "Zaczynamy. ${if (sentences) "Zdań" else "Słów"}: $count. Powtarzaj po mnie."

    fun summary(passed: Int, all: Int): String = when {
        all == 0 -> "Koniec."
        passed == all -> "Koniec. Wszystko dobrze – $passed z $all. Brawo!"
        else -> "Koniec. Dobrze: $passed z $all. Trudniejsze słowa możesz powtórzyć."
    }
}
