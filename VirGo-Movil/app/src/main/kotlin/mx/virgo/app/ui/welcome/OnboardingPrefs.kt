package mx.virgo.app.ui.welcome

import android.content.Context
import androidx.core.content.edit

/**
 * 042 RF-24/RF-25: recuerda si el visitante ya pasó por la bienvenida y el recorrido. No guarda datos
 * personales; solo una marca local.
 */
internal object OnboardingPrefs {
    private const val FILE = "virgo_onboarding"
    private const val KEY_SEEN = "seen"

    fun seen(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SEEN, false)

    fun markSeen(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean(KEY_SEEN, true) }
    }
}
