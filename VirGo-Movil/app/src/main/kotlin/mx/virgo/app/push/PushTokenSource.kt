package mx.virgo.app.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import kotlin.coroutines.resume

/** Token FCM de este teléfono; `null` si Firebase no está configurado en esta compilación o falla. */
fun interface PushTokenSource {
    suspend fun token(): String?
}

class FirebasePushTokenSource
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : PushTokenSource {
        override suspend fun token(): String? {
            if (FirebaseApp.getApps(context).isEmpty()) return null
            return suspendCancellableCoroutine { continuation ->
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (!task.isSuccessful) Timber.w("No se obtuvo el token de push")
                    if (continuation.isActive) continuation.resume(task.result.takeIf { task.isSuccessful })
                }
            }
        }
    }
