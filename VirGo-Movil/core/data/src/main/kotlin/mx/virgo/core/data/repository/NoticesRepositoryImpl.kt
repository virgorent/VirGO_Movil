package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.Notice
import mx.virgo.core.domain.NoticesRepository
import mx.virgo.core.network.api.NoticesApi
import mx.virgo.core.network.dto.NoticeDto
import javax.inject.Inject

class NoticesRepositoryImpl
    @Inject
    constructor(
        private val noticesApi: NoticesApi,
    ) : NoticesRepository {
        override suspend fun getNotices(): AppResult<List<Notice>> =
            contractCall { AppResult.Success(noticesApi.notices().data.map { it.toNotice() }) }

        override suspend fun markRead(id: String): AppResult<Unit> = contractCall { noticesApi.markRead(id).unit() }

        override suspend fun markAllRead(): AppResult<Unit> = contractCall { noticesApi.markAllRead().unit() }
    }

internal fun NoticeDto.toNotice(): Notice =
    Notice(
        id = id,
        type = kind ?: type,
        title = title,
        body = body,
        isRead = readAt != null,
        createdAt = createdAt,
        link = link?.takeIf { it.startsWith("/") },
    )
