package mx.virgo.core.domain

import mx.virgo.core.common.AppResult
import javax.inject.Inject

class LoginUseCase
    @Inject
    constructor(
        private val repository: AuthRepository,
    ) {
        suspend operator fun invoke(
            email: String,
            password: String,
            device: String? = null,
        ): AppResult<LoginOutcome> = repository.signIn(email, password, device)

        /** `066` RF-02. */
        suspend fun verify(
            challengeToken: String,
            code: String,
        ): AppResult<AuthSession> = repository.verifyMfa(challengeToken, code)

        /** `066` RF-05. */
        suspend fun resend(challengeToken: String): AppResult<Unit> = repository.resendMfa(challengeToken)
    }
