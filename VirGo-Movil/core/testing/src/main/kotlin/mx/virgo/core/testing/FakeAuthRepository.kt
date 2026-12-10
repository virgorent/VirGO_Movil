package mx.virgo.core.testing

import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AuthRepository
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.LoggedInUser
import mx.virgo.core.domain.LoginOutcome
import mx.virgo.core.domain.RegisteredUser

class FakeAuthRepository : AuthRepository {
    var result: AppResult<AuthSession> = AppResult.Success(sampleAuthSession())

    var registerResult: AppResult<RegisteredUser> = AppResult.Success(sampleRegisteredUser())

    var calls: Int = 0
        private set

    var registerCalls: Int = 0
        private set

    var lastRegisterRole: mx.virgo.core.domain.AccountRole? = null
        private set

    var lastRegisterName: String = ""
        private set

    var lastRegisterEmail: String = ""
        private set

    var lastRegisterPhone: String = ""
        private set

    var lastRegisterPassword: String = ""
        private set

    override suspend fun login(
        email: String,
        password: String,
        device: String?,
    ): AppResult<AuthSession> {
        calls += 1
        return result
    }

    /** `066`: si no es `null`, [signIn] responde este reto en lugar de la sesión. */
    var challenge: LoginOutcome.MfaChallenge? = null

    var verifyResult: AppResult<AuthSession> = AppResult.Success(sampleAuthSession())

    var resendResult: AppResult<Unit> = AppResult.Success(Unit)

    var lastVerifyToken: String? = null
        private set

    var lastVerifyCode: String? = null
        private set

    var verifyCalls: Int = 0
        private set

    var resendCalls: Int = 0
        private set

    override suspend fun signIn(
        email: String,
        password: String,
        device: String?,
    ): AppResult<LoginOutcome> {
        val pending = challenge ?: return super.signIn(email, password, device)
        calls += 1
        return AppResult.Success(pending)
    }

    override suspend fun verifyMfa(
        challengeToken: String,
        code: String,
    ): AppResult<AuthSession> {
        verifyCalls += 1
        lastVerifyToken = challengeToken
        lastVerifyCode = code
        return verifyResult
    }

    override suspend fun resendMfa(challengeToken: String): AppResult<Unit> {
        resendCalls += 1
        return resendResult
    }

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: mx.virgo.core.domain.AccountRole,
    ): AppResult<RegisteredUser> {
        registerCalls += 1
        lastRegisterName = name
        lastRegisterEmail = email
        lastRegisterPhone = phone
        lastRegisterPassword = password
        lastRegisterRole = role
        return registerResult
    }
}

private const val SAMPLE_EXPIRES_IN = 900L

fun sampleAuthSession(): AuthSession =
    AuthSession(
        accessToken = "sample-access-token",
        tokenType = "Bearer",
        expiresIn = SAMPLE_EXPIRES_IN,
        refreshToken = "sample-refresh-token",
        refreshTokenExpiresAt = "2026-12-03T18:00:00Z",
        user =
            LoggedInUser(
                id = "00000000-0000-0000-0000-000000000001",
                name = "Ana Lopez",
                email = "ana@mail.com",
                role = "client",
            ),
    )

fun sampleRegisteredUser(): RegisteredUser =
    RegisteredUser(
        id = "00000000-0000-0000-0000-000000000002",
        name = "Ana Lopez",
        email = "ana@mail.com",
        phone = "+525512345678",
        role = "client",
        isVerified = false,
    )
