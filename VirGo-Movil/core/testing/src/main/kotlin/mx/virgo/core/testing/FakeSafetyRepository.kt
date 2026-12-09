package mx.virgo.core.testing

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.BlockedUser
import mx.virgo.core.domain.ReportReason
import mx.virgo.core.domain.ReportTarget
import mx.virgo.core.domain.SafetyRepository
import mx.virgo.core.domain.UserProfile

/** Denuncias, bloqueos y ajustes de cuenta en memoria (`063`). */
class FakeSafetyRepository : SafetyRepository {
    val reports = mutableListOf<Triple<ReportTarget, String, ReportReason>>()
    val blockedIds = mutableListOf<String>()
    val passwordChanges = mutableListOf<Pair<String, String>>()
    var failure: AppResult.Failure? = null
    var profile: UserProfile = sampleUserProfile()

    override suspend fun report(
        target: ReportTarget,
        targetId: String,
        reason: ReportReason,
        details: String?,
    ): AppResult<Unit> {
        failure?.let { return it }
        reports += Triple(target, targetId, reason)
        return AppResult.Success(Unit)
    }

    override suspend fun block(userId: String): AppResult<Unit> {
        failure?.let { return it }
        if (userId !in blockedIds) blockedIds += userId
        return AppResult.Success(Unit)
    }

    override suspend fun unblock(userId: String): AppResult<Unit> {
        failure?.let { return it }
        blockedIds -= userId
        return AppResult.Success(Unit)
    }

    override suspend fun blocked(): AppResult<List<BlockedUser>> =
        failure ?: AppResult.Success(blockedIds.map { BlockedUser(it, "Persona $it", null) })

    override suspend fun updateProfile(
        name: String?,
        phone: String?,
    ): AppResult<UserProfile> {
        failure?.let { return it }
        profile = profile.copy(name = name ?: profile.name, phone = phone ?: profile.phone)
        return AppResult.Success(profile)
    }

    override suspend fun changePassword(
        current: String,
        new: String,
    ): AppResult<Unit> {
        failure?.let { return it }
        passwordChanges += current to new
        return AppResult.Success(Unit)
    }
}
