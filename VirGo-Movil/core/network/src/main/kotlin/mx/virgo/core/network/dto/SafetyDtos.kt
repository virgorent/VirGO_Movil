package mx.virgo.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ReportRequestDto(
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String? = null,
)

@Serializable
data class BlockUserDto(
    val userId: String,
)

@Serializable
data class BlockedUserDto(
    val userId: String,
    val name: String? = null,
    val blockedAt: String? = null,
)

@Serializable
data class BlocksResponseDto(
    val data: List<BlockedUserDto> = emptyList(),
)

@Serializable
data class UpdateMeDto(
    val name: String? = null,
    val phone: String? = null,
)

@Serializable
data class PasswordChangeDto(
    val currentPassword: String,
    val newPassword: String,
)
