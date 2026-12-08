package pl.treningwymowy.app

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Dodaje odstęp od dolnego paska nawigacji (i wycięć ekranu po bokach), gdy system
 * rysuje aplikację „od krawędzi do krawędzi”. Gdy nie rysuje – odstępy są zerowe.
 */
object SystemBars {
    fun apply(activity: Activity) {
        val root = activity.findViewById<View>(android.R.id.content) ?: return
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, 0, b.right, b.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
