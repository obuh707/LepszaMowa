package android.content

import java.io.File
import java.util.Properties

/**
 * Zastępnik androidowego Context na komputerze – tylko to, czego używa wspólny kod:
 * folder danych aplikacji i proste ustawienia (zapisywane w plikach .properties).
 */
open class Context(val filesDir: File) {
    companion object { const val MODE_PRIVATE = 0 }

    private val prefs = HashMap<String, SharedPreferences>()

    fun getSharedPreferences(name: String, @Suppress("UNUSED_PARAMETER") mode: Int): SharedPreferences =
        synchronized(prefs) { prefs.getOrPut(name) { FilePreferences(File(filesDir, "prefs_$name.properties")) } }
}

interface SharedPreferences {
    fun getString(key: String, def: String?): String?
    fun getInt(key: String, def: Int): Int
    fun getFloat(key: String, def: Float): Float
    fun getBoolean(key: String, def: Boolean): Boolean
    fun contains(key: String): Boolean
    fun edit(): Editor

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun apply()
        fun commit(): Boolean
    }
}

private class FilePreferences(private val file: File) : SharedPreferences {
    private val p = Properties().apply { if (file.exists()) runCatching { file.reader(Charsets.UTF_8).use { load(it) } } }

    override fun getString(key: String, def: String?): String? = synchronized(p) { p.getProperty(key) ?: def }
    override fun getInt(key: String, def: Int) = getString(key, null)?.toIntOrNull() ?: def
    override fun getFloat(key: String, def: Float) = getString(key, null)?.toFloatOrNull() ?: def
    override fun getBoolean(key: String, def: Boolean) = getString(key, null)?.toBooleanStrictOrNull() ?: def
    override fun contains(key: String) = synchronized(p) { p.containsKey(key) }

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, String?>()
        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putInt(key: String, value: Int) = apply { changes[key] = value.toString() }
        override fun putFloat(key: String, value: Float) = apply { changes[key] = value.toString() }
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value.toString() }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun apply() { commit() }
        override fun commit(): Boolean = synchronized(p) {
            for ((k, v) in changes) if (v == null) p.remove(k) else p.setProperty(k, v)
            runCatching {
                file.parentFile?.mkdirs()
                file.writer(Charsets.UTF_8).use { p.store(it, "LepszaMowa") }
            }.isSuccess
        }
    }
}
