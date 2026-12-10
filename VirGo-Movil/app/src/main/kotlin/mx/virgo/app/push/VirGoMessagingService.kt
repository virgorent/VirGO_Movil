package mx.virgo.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import mx.virgo.app.session.SessionRepository
import javax.inject.Inject

/**
 * `055`: recibe los push de FCM. Con la app en segundo plano Android muestra la notificación solo y, al
 * tocarla, abre la app con `type`/`id` en los extras; con la app abierta se muestra aquí.
 */
@AndroidEntryPoint
class VirGoMessagingService : FirebaseMessagingService() {
    @Inject
    lateinit var registry: PushDeviceRegistry

    @Inject
    lateinit var session: SessionRepository

    @Inject
    lateinit var pushEvents: PushEvents

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        // Sin sesión no se registra; al iniciar sesión se pide el token de nuevo.
        if (session.state.value.session == null) return
        scope.launch { registry.sync(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        pushEvents.emit()
        PushNotifications.show(
            context = this,
            title = message.notification?.title,
            type = message.data[PushLinks.EXTRA_TYPE],
            id = message.data[PushLinks.EXTRA_ID],
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
