package mx.virgo.core.domain

import mx.virgo.core.common.AppResult
import java.time.Instant

/** Qué se denuncia (`063`, backend `113`); [wire] es el `targetType` del contrato. */
enum class ReportTarget(
    val wire: String,
) {
    USER("user"),
    MESSAGE("message"),
    REVIEW("review"),
    VENUE("venue"),
    PROVIDER("provider"),
}

/** Motivo de la denuncia; [wire] es el `reason` del contrato. */
enum class ReportReason(
    val wire: String,
) {
    SPAM("spam"),
    INAPPROPRIATE("inappropriate"),
    HARASSMENT("harassment"),
    FRAUD("fraud"),
    OTHER("other"),
}

data class BlockedUser(
    val userId: String,
    val name: String,
    val blockedAt: Instant?,
)

object AccountRules {
    const val NAME_MAX = 100
    const val PHONE_MAX = 16
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 128
    const val REPORT_DETAILS_MAX = 500
}

/** Denunciar, bloquear y ajustes de la cuenta (`063`, backend `113`). */
interface SafetyRepository {
    suspend fun report(
        target: ReportTarget,
        targetId: String,
        reason: ReportReason,
        details: String?,
    ): AppResult<Unit>

    suspend fun block(userId: String): AppResult<Unit>

    suspend fun unblock(userId: String): AppResult<Unit>

    suspend fun blocked(): AppResult<List<BlockedUser>>

    /** `PATCH /users/me`: solo cambia lo que no es `null`. */
    suspend fun updateProfile(
        name: String?,
        phone: String?,
    ): AppResult<UserProfile>

    /** `POST /auth/password/change`: el servidor cierra todas las sesiones al cambiarla. */
    suspend fun changePassword(
        current: String,
        new: String,
    ): AppResult<Unit>
}
