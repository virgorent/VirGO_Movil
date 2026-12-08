package mx.virgo.app.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import mx.virgo.app.BuildConfig

/**
 * `055`: inicia Firebase solo si la compilación trae los datos del proyecto (local.properties o CI).
 * Sin ellos no hay push y la app sigue funcionando; nunca se incluye `google-services.json` en el repositorio.
 */
object FirebaseSetup {
    fun isConfigured(
        appId: String = BuildConfig.FIREBASE_APP_ID,
        apiKey: String = BuildConfig.FIREBASE_API_KEY,
        projectId: String = BuildConfig.FIREBASE_PROJECT_ID,
        senderId: String = BuildConfig.FIREBASE_SENDER_ID,
    ): Boolean = listOf(appId, apiKey, projectId, senderId).all { it.isNotBlank() }

    fun initialize(context: Context): Boolean {
        val ready = FirebaseApp.getApps(context).isNotEmpty()
        if (ready || !isConfigured()) return ready
        val options =
            FirebaseOptions
                .Builder()
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                .build()
        FirebaseApp.initializeApp(context, options)
        return true
    }
}
