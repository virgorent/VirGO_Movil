package mx.virgo.core.domain

import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult

/** Avisos dentro de la app (backend `090`–`092`). */
interface NoticesRepository {
    suspend fun getNotices(): AppResult<List<Notice>>

    /** `PATCH /notices/{id}/read` (`091`). */
    suspend fun markRead(id: String): AppResult<Unit> = AppResult.Failure(AppError.NotFound)

    /** `POST /notices/read-all` (`092`). */
    suspend fun markAllRead(): AppResult<Unit> = AppResult.Failure(AppError.NotFound)
}
