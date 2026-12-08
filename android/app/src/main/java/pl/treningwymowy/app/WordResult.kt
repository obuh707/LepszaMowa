package pl.treningwymowy.app

/** Wynik dla jednego słowa w sesji. heard[i] i recordings[i] dotyczą i-tej próby. */
data class WordResult(
    val index: Int,
    val word: String,
    val attempts: Int,
    val passed: Boolean,
    val skipped: Boolean,
    val heard: List<String>,
    val recordings: List<String> = emptyList() // URI nagrania lub "" gdy brak
) {
    companion object {
        private const val FIELD = "\u001F"
        private const val LIST = "\u001E"

        private fun joinList(l: List<String>) = l.joinToString(LIST)
        private fun splitList(s: String?) = if (s.isNullOrEmpty()) emptyList() else s.split(LIST)

        fun encode(list: List<WordResult>): ArrayList<String> =
            ArrayList(list.map {
                listOf(it.index, it.word, it.attempts, it.passed, it.skipped,
                    joinList(it.heard), joinList(it.recordings)).joinToString(FIELD)
            })

        fun decode(list: List<String>?): List<WordResult> =
            list.orEmpty().mapNotNull { line ->
                val f = line.split(FIELD)
                if (f.size < 6) return@mapNotNull null
                WordResult(
                    f[0].toIntOrNull() ?: 0, f[1], f[2].toIntOrNull() ?: 0,
                    f[3].toBoolean(), f[4].toBoolean(),
                    splitList(f[5]), splitList(f.getOrNull(6))
                )
            }
    }
}
