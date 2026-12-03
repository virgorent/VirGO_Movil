package mx.virgo.core.domain

enum class RecoveryError {
    EXPIRED,
    WRONG_CODE,
    SHORT_PASSWORD,
    MISMATCH,

    /** Sin conexión o el servidor tardó. */
    NETWORK,

    /** Demasiados intentos (429). */
    RATE_LIMITED,

    /** Cualquier otra falla del servidor. */
    SERVER,
}
