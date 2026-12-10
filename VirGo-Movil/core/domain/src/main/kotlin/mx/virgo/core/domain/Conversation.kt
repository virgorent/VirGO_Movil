package mx.virgo.core.domain

import mx.virgo.core.common.AppResult
import java.time.Instant

/**
 * Conversación entre un cliente y un salón o proveedor (`020`, contrato §3). [venueId] y [venueName] son el
 * destino, sea salón o proveedor; [otherUserId] es la otra persona, para bloquearla o denunciarla (`063`).
 */
data class Conversation(
    val id: String,
    val venueId: String,
    val venueName: String,
    val clientName: String,
    val lastMessage: String,
    val lastAt: Instant?,
    val unread: Int,
    val target: ConversationTarget = ConversationTarget.VENUE,
    val otherUserId: String? = null,
)

data class Message(
    val id: String,
    val text: String,
    val sentAt: Instant?,
    val mine: Boolean,
)

object MessageRules {
    const val MAX_LENGTH = 1000

    fun clean(text: String): String? = text.trim().takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH }
}

/** Con quién se abre la conversación; [wire] es el `target.type` del contrato. */
enum class ConversationTarget(
    val wire: String,
) {
    VENUE("venue"),
    PROVIDER("provider"),
}

interface ConversationsRepository {
    suspend fun list(): AppResult<List<Conversation>>

    suspend fun messages(conversationId: String): AppResult<List<Message>>

    /** Crea o recupera la conversación con el salón o proveedor y manda el primer mensaje (`085`). */
    suspend fun start(
        venueId: String,
        text: String,
        target: ConversationTarget = ConversationTarget.VENUE,
    ): AppResult<Conversation>

    /** Marca la conversación como leída al abrirla; si falla no bloquea el chat. */
    suspend fun markRead(conversationId: String): AppResult<Unit>

    suspend fun send(
        conversationId: String,
        text: String,
    ): AppResult<Message>
}
