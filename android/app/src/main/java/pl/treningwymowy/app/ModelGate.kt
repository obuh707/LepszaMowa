package pl.treningwymowy.app

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AlertDialog
import java.util.concurrent.Executors

/** Upewnia się, że model mowy offline jest pobrany i wczytany, zanim ruszy ćwiczenie. */
object ModelGate {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun ensure(activity: Activity, status: (String) -> Unit, then: () -> Unit) {
        when {
            VoskEngine.isLoaded -> then()
            VoskEngine.isInstalled(activity) -> load(activity, status, then)
            else -> AlertDialog.Builder(activity)
                .setTitle(tr("Pobrać model mowy?", "Download the speech model?"))
                .setMessage(tr("To ćwiczenie rozpoznaje mowę w telefonie. Potrzebny jest polski model mowy (ok. 50 MB) – pobiera się tylko raz.", "This exercise recognises speech on the phone. It needs an English speech model (about 40 MB) – it downloads only once."))
                .setPositiveButton(tr("Pobierz", "Download")) { _, _ -> download(activity, status, then) }
                .setNegativeButton(tr("Anuluj", "Cancel"), null)
                .show()
        }
    }

    private fun download(activity: Activity, status: (String) -> Unit, then: () -> Unit) {
        status(tr("Pobieranie modelu…", "Downloading model…"))
        executor.execute {
            try {
                VoskEngine.download(activity) { pct ->
                    main.post { status(if (pct in 0..99) tr("Pobieranie modelu… $pct%", "Downloading model… $pct%") else tr("Rozpakowywanie…", "Unpacking…")) }
                }
                main.post { load(activity, status, then) }
            } catch (e: Exception) {
                main.post { status(tr("Nie udało się pobrać modelu: ${e.message}", "Could not download the model: ${e.message}")) }
            }
        }
    }

    private fun load(activity: Activity, status: (String) -> Unit, then: () -> Unit) {
        status(tr("Wczytywanie modelu mowy…", "Loading speech model…"))
        executor.execute {
            try {
                VoskEngine.load(activity)
                main.post { status(""); if (!activity.isFinishing) then() }
            } catch (e: Throwable) {
                main.post { status(tr("Nie udało się wczytać modelu: ${e.message}", "Could not load the model: ${e.message}")) }
            }
        }
    }
}
