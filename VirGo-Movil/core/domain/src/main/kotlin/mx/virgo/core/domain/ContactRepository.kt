package mx.virgo.core.domain

import mx.virgo.core.common.AppResult

/** `047`: mensaje de ayuda (`POST /contact`, backend `096`). */
interface ContactRepository {
    suspend fun send(message: ContactMessage): AppResult<Unit>
}

data class ContactMessage(
    val name: String,
    val email: String,
    val message: String,
) {
    val isValid: Boolean
        get() = name.isNotBlank() && EMAIL.matches(email.trim()) && message.trim().length in MESSAGE_RANGE

    companion object {
        const val MESSAGE_MIN = 10
        const val MESSAGE_MAX = 1000
        val MESSAGE_RANGE = MESSAGE_MIN..MESSAGE_MAX
        private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
    }
}
