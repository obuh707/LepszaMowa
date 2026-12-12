package pl.treningwymowy.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.IOException

/** Zdjęcie z Unsplash jako obraz na telefonie, pomniejszone do [maxDim] (część tylko dla Androida). */
@Throws(IOException::class)
fun Unsplash.loadBitmap(url: String, maxDim: Int = 1400): Bitmap {
    val bytes = loadBytes(url)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: throw IOException(tr("Nie udało się odczytać zdjęcia.", "Could not read the photo."))
}
