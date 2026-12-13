package pl.treningwymowy.app

import android.Manifest
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * „Lusterko” – podgląd z przedniej kamery, żeby widzieć pracę warg, języka i żuchwy podczas ćwiczeń.
 * Tylko podgląd na żywo: obraz nie jest nagrywany ani nigdzie zapisywany.
 * Aktywność przekazuje wynik prośby o uprawnienie do [onPermissionResult].
 */
class MirrorView(private val activity: AppCompatActivity) : FrameLayout(activity) {

    companion object {
        const val REQ_CAMERA = 4711
    }

    private val preview = PreviewView(activity).apply {
        scaleType = PreviewView.ScaleType.FILL_CENTER
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
    private val info = TextView(activity).apply {
        gravity = Gravity.CENTER
        textSize = 15f
        setTextColor(ContextCompat.getColor(activity, R.color.text_secondary))
        visibility = View.GONE
    }
    private var provider: ProcessCameraProvider? = null
    private var wanted = false

    val isOn: Boolean get() = wanted

    init {
        setBackgroundResource(R.drawable.bg_card)
        addView(preview, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(info, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        visibility = View.GONE
    }

    fun toggle() = if (wanted) stop() else start()

    fun start() {
        wanted = true
        visibility = View.VISIBLE
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.CAMERA), REQ_CAMERA)
            return
        }
        bind()
    }

    fun stop() {
        wanted = false
        runCatching { provider?.unbindAll() }
        visibility = View.GONE
    }

    /** Wywołaj z onRequestPermissionsResult aktywności. */
    fun onPermissionResult(requestCode: Int, granted: Boolean) {
        if (requestCode != REQ_CAMERA || !wanted) return
        if (granted) bind() else showInfo("Bez dostępu do kamery lusterko nie działa.\nMożesz go włączyć w ustawieniach telefonu.")
    }

    private fun showInfo(t: String) {
        info.text = t
        info.visibility = View.VISIBLE
    }

    private fun bind() {
        info.visibility = View.GONE
        val future = ProcessCameraProvider.getInstance(activity)
        future.addListener({
            if (!wanted) return@addListener
            try {
                val p = future.get()
                provider = p
                val pr = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
                p.unbindAll()
                val selector = if (p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) CameraSelector.DEFAULT_FRONT_CAMERA
                    else CameraSelector.DEFAULT_BACK_CAMERA
                p.bindToLifecycle(activity, selector, pr)
            } catch (t: Throwable) {
                showInfo("Nie udało się włączyć kamery.\n(${t.javaClass.simpleName})")
            }
        }, ContextCompat.getMainExecutor(activity))
    }
}
