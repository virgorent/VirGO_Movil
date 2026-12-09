package mx.virgo.core.data.repository

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.BlockedUser
import mx.virgo.core.domain.ReportReason
import mx.virgo.core.domain.ReportTarget
import mx.virgo.core.domain.SafetyRepository
import mx.virgo.core.domain.UserProfile
import mx.virgo.core.network.api.SafetyApi
import mx.virgo.core.network.dto.BlockUserDto
import mx.virgo.core.network.dto.PasswordChangeDto
import mx.virgo.core.network.dto.ReportRequestDto
import mx.virgo.core.network.dto.UpdateMeDto
import java.time.Instant
import javax.inject.Inject

class SafetyRepositoryImpl
    @Inject
    constructor(
        private val api: SafetyApi,
    ) : SafetyRepository {
        override suspend fun report(
            target: ReportTarget,
            targetId: String,
            reason: ReportReason,
            details: String?,
        ): AppResult<Unit> =
            contractCall {
                api
                    .report(
                        ReportRequestDto(
                            target.wire,
                            targetId,
                            reason.wire,
                            details?.trim()?.takeIf { it.isNotEmpty() },
                        ),
                    ).unit()
            }

        override suspend fun block(userId: String): AppResult<Unit> =
            contractCall { api.block(BlockUserDto(userId)).unit() }

        override suspend fun unblock(userId: String): AppResult<Unit> = contractCall { api.unblock(userId).unit() }

        override suspend fun blocked(): AppResult<List<BlockedUser>> =
            contractCall {
                AppResult.Success(
                    api.blocks().data.map { dto ->
                        BlockedUser(
                            userId = dto.userId,
                            name = dto.name.orEmpty(),
                            blockedAt = dto.blockedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
                        )
                    },
                )
            }

        override suspend fun updateProfile(
            name: String?,
            phone: String?,
        ): AppResult<UserProfile> =
            contractCall { AppResult.Success(api.updateMe(UpdateMeDto(name, phone)).toUserProfile()) }

        override suspend fun changePassword(
            current: String,
            new: String,
        ): AppResult<Unit> = contractCall { api.changePassword(PasswordChangeDto(current, new)).unit() }
    }
