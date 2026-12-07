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
        get() =
            name.trim().length in 1..NAME_MAX &&
                email.trim().let { it.length <= EMAIL_MAX && EMAIL.matches(it) } &&
                message.trim().length in MESSAGE_RANGE

    companion object {
        /** Mismos límites que el backend (`096`). */
        const val NAME_MAX = 100
        const val EMAIL_MAX = 150
        const val MESSAGE_MIN = 10
        const val MESSAGE_MAX = 1000
        val MESSAGE_RANGE = MESSAGE_MIN..MESSAGE_MAX
        private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
    }
}
