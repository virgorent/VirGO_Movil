package mx.virgo.core.common

sealed interface AppError {
    data object Network : AppError

    data object Timeout : AppError

    data object Unauthorized : AppError

    /** 403: la cuenta no tiene el rol necesario. */
    data object Forbidden : AppError

    data object NotFound : AppError

    data object Conflict : AppError

    /**
     * 409 con un motivo para la persona (p. ej. «Tienes reservas activas…» al borrar la cuenta).
     * `title` es el `title` de Problem Details que manda el servidor.
     */
    data class Refused(
        val title: String?,
    ) : AppError

    /** 429 de la IA (`012`, `013`): demasiadas peticiones; se reintenta más tarde. */
    data object RateLimited : AppError

    data class Validation(
        val fields: Map<String, List<String>>,
    ) : AppError

    /** 5xx. `title` es el `title` de Problem Details (`061`: p. ej. el 503 de la moderación de fotos). */
    data class Server(
        val traceId: String?,
        val title: String? = null,
    ) : AppError

    data object Unknown : AppError
}
