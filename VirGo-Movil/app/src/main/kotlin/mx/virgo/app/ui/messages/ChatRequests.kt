package mx.virgo.app.ui.messages

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.virgo.core.domain.ConversationTarget
import javax.inject.Inject
import javax.inject.Singleton

/** A quién quiere escribir el cliente al tocar «Enviar mensaje» en un detalle (`062` RF-01). */
data class ChatRequest(
    val target: ConversationTarget,
    val id: String,
    val name: String,
)

/** Lleva la petición del detalle a «Mensajes», que la consume una sola vez. */
@Singleton
class ChatRequests
    @Inject
    constructor() {
        private val pending = MutableStateFlow<ChatRequest?>(null)
        val requests: StateFlow<ChatRequest?> = pending.asStateFlow()

        fun request(request: ChatRequest) {
            pending.value = request
        }

        fun consume(): ChatRequest? = pending.value.also { pending.value = null }
    }
