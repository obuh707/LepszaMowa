package pl.treningwymowy.app

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/** Wyniki dla aplikacji Lepszy Trener (tylko odczyt): wiersze czas, klucz, wartość, jednostka. */
class TrenerProvider : ContentProvider() {

    private fun fill(from: Long, out: MatrixCursor) {
        for (e in SpontaneousHistory.load(context!!)) {
            if (e.time < from) continue
            out.addRow(arrayOf<Any?>(e.time, "cwiczenie:" + e.task, null, ""))
            e.value("loudness")?.let { out.addRow(arrayOf<Any?>(e.time, "loudness", it, "dB")) }
        }
    }

    /** Dostęp ma tylko Lepszy Trener – sprawdzamy nazwę pakietu i podpis wywołującego. */
    private fun callerAllowed(): Boolean {
        val pm = context?.packageManager ?: return false
        if (callingPackage != TRAINER) return false
        return pm.hasSigningCertificate(TRAINER, TRAINER_CERT.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), PackageManager.CERT_INPUT_SHA256)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        if (!callerAllowed()) throw SecurityException("Brak dostępu")
        val out = MatrixCursor(arrayOf("time", "key", "value", "unit"))
        fill(uri.getQueryParameter("from")?.toLongOrNull() ?: 0L, out)
        return out
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    private companion object {
        const val TRAINER = "pl.lepszytrener"
        const val TRAINER_CERT = "979671343136557fcee35f3a11105acdee02f444fb0a2bee3827e2e7c668ef74"
    }
}
