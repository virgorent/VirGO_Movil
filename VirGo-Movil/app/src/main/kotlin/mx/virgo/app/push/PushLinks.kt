package mx.virgo.app.push

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * `055`: enlace pendiente al tocar una notificación. Los datos del push (`type`, `id`) se traducen al
 * mismo formato de `link` que usan los avisos (`/quotes/{id}`), así el espacio de trabajo abre la pantalla
 * del rol con `noticeRoute`. Cualquier otro valor abre «Avisos».
 */
object PushLinks {
    const val EXTRA_TYPE = "type"
    const val EXTRA_ID = "id"
    const val NOTICES_LINK = "/notices"

    private val sections = mapOf("quote" to "quotes", "booking" to "bookings", "message" to "conversations")
    private val safeId = Regex("^[A-Za-z0-9-]{1,64}$")
    private val pending = MutableStateFlow<String?>(null)

    val link: StateFlow<String?> = pending.asStateFlow()

    /** `null` si no viene de un push (sin `type`). */
    fun linkFor(
        type: String?,
        id: String?,
    ): String? {
        val section = if (type.isNullOrBlank()) null else sections[type]
        val cleanId = id?.takeIf(safeId::matches)
        return when {
            type.isNullOrBlank() -> null
            section == null -> NOTICES_LINK
            cleanId == null -> "/$section"
            else -> "/$section/$cleanId"
        }
    }

    fun offer(
        type: String?,
        id: String?,
    ) {
        linkFor(type, id)?.let { pending.value = it }
    }

    /** Solo borra si sigue siendo el mismo enlace (otro push pudo llegar mientras tanto). */
    fun consume(link: String) {
        pending.compareAndSet(link, null)
    }
}
