package mx.virgo.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AuthSession
import mx.virgo.core.domain.LoginOutcome
import mx.virgo.core.domain.LoginUseCase
import mx.virgo.core.domain.MfaRules
import mx.virgo.core.domain.ValidateLoginFormUseCase
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val submitted: Boolean = false,
    val emailValid: Boolean = true,
    val passwordValid: Boolean = true,
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val loggedIn: Boolean = false,
    /** `066`: paso «Verifica que eres tú»; `null` mientras se muestra el formulario. */
    val mfa: MfaStep? = null,
    /** `066` RF-04: por qué se regresó del paso del código al formulario. */
    val mfaNotice: MfaError? = null,
)

/**
 * `066` RF-01 a RF-07: el reto vive solo en memoria. [toString] no muestra el token ni el código para que
 * nunca terminen en un log.
 */
class MfaStep(
    val token: String,
    val code: String = "",
    val busy: Boolean = false,
    val error: MfaError? = null,
    /** Segundos para poder reenviar el código; 0 = ya se puede. */
    val resendIn: Int = MfaRules.RESEND_SECONDS,
    val resent: Boolean = false,
) {
    fun copy(
        code: String = this.code,
        busy: Boolean = this.busy,
        error: MfaError? = this.error,
        resendIn: Int = this.resendIn,
        resent: Boolean = this.resent,
    ) = MfaStep(token, code, busy, error, resendIn, resent)

    override fun equals(other: Any?): Boolean =
        other is MfaStep &&
            other.token == token &&
            other.code == code &&
            other.busy == busy &&
            other.error == error &&
            other.resendIn == resendIn &&
            other.resent == resent

    override fun hashCode(): Int = listOf(token, code, busy, error, resendIn, resent).hashCode()

    override fun toString(): String = "MfaStep(busy=$busy, error=$error, resendIn=$resendIn)"
}

/** Formulario y paso del código de MFA (`066`): comparten el correo y la sesión que se guarda. */
@Suppress("TooManyFunctions")
@HiltViewModel
class LoginViewModel
    @Inject
    constructor(
        private val validateLogin: ValidateLoginFormUseCase,
        private val login: LoginUseCase,
        private val sessionRepository: SessionRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(LoginUiState())
        val state: StateFlow<LoginUiState> = _state.asStateFlow()

        private var countdown: Job? = null

        fun onEmailChange(email: String) =
            update { it.copy(email = email, error = null, loggedIn = false, mfaNotice = null) }

        fun onPasswordChange(password: String) =
            update { it.copy(password = password, error = null, loggedIn = false, mfaNotice = null) }

        fun submit() {
            update { it.copy(submitted = true, error = null, loggedIn = false, mfaNotice = null) }
            val current = _state.value
            if (!current.emailValid || !current.passwordValid || current.isLoading) return
            viewModelScope.launch {
                update { it.copy(isLoading = true) }
                when (val result = login(current.email, current.password)) {
                    is AppResult.Success ->
                        when (val outcome = result.value) {
                            is LoginOutcome.Authenticated -> establish(outcome.session)
                            is LoginOutcome.MfaChallenge -> startMfa(outcome.token)
                        }
                    is AppResult.Failure -> update { it.copy(isLoading = false, error = result.error) }
                }
            }
        }

        /** `066` RF-13: admite pegar el código; al completar los 6 dígitos se envía solo. */
        fun onMfaCodeChange(value: String) {
            val step = _state.value.mfa ?: return
            if (step.busy) return
            val code = MfaRules.sanitize(value)
            update { it.copy(mfa = step.copy(code = code, error = null, resent = false)) }
            if (MfaRules.complete(code)) verifyMfa()
        }

        /** `066` RF-02 a RF-04. */
        fun verifyMfa() {
            val step = _state.value.mfa ?: return
            if (step.busy || !MfaRules.complete(step.code)) return
            update { it.copy(mfa = step.copy(busy = true, error = null)) }
            viewModelScope.launch {
                when (val result = login.verify(step.token, step.code)) {
                    is AppResult.Success -> {
                        countdown?.cancel()
                        establish(result.value)
                    }
                    is AppResult.Failure ->
                        when (result.error) {
                            AppError.RateLimited -> leaveMfa(MfaError.TOO_MANY_ATTEMPTS)
                            AppError.Unauthorized -> leaveMfa(MfaError.EXPIRED)
                            else -> mfaFailed(result.error.toMfaError())
                        }
                }
            }
        }

        /** `066` RF-05: un código nuevo cada 60 s; con `429` se espera de nuevo. */
        fun resendMfa() {
            val step = _state.value.mfa ?: return
            if (step.busy || step.resendIn > 0) return
            update { it.copy(mfa = step.copy(busy = true, error = null, resent = false)) }
            viewModelScope.launch {
                when (val result = login.resend(step.token)) {
                    is AppResult.Success -> {
                        update { state -> state.copy(mfa = state.mfa?.copy(busy = false, code = "", resent = true)) }
                        startCountdown()
                    }
                    is AppResult.Failure ->
                        when (result.error) {
                            AppError.Unauthorized -> leaveMfa(MfaError.EXPIRED)
                            AppError.RateLimited -> {
                                mfaFailed(MfaError.RESEND_LIMIT)
                                startCountdown()
                            }
                            else -> mfaFailed(result.error.toMfaError())
                        }
                }
            }
        }

        /** Regresa al formulario y olvida el reto (RF-07). */
        fun cancelMfa() = leaveMfa(null)

        private fun startMfa(token: String) {
            update { it.copy(isLoading = false, mfa = MfaStep(token = token), mfaNotice = null) }
            startCountdown()
        }

        private fun startCountdown() {
            countdown?.cancel()
            countdown =
                viewModelScope.launch {
                    for (left in MfaRules.RESEND_SECONDS downTo 0) {
                        update { state -> state.copy(mfa = state.mfa?.copy(resendIn = left)) }
                        if (left > 0) delay(ONE_SECOND)
                    }
                }
        }

        private fun mfaFailed(error: MfaError) =
            update { state -> state.copy(mfa = state.mfa?.copy(busy = false, error = error, code = "")) }

        private fun leaveMfa(notice: MfaError?) {
            countdown?.cancel()
            update { it.copy(mfa = null, mfaNotice = notice, password = "", submitted = false) }
        }

        private suspend fun establish(session: AuthSession) {
            val persisted = sessionRepository.establish(session)
            // Se borra la contraseña y se reinicia `submitted`: si no, el campo vacío
            // se marca «Mínimo 8 caracteres» el instante antes de cambiar de pantalla.
            update {
                it.copy(
                    isLoading = false,
                    loggedIn = persisted,
                    password = "",
                    submitted = false,
                    mfa = null,
                    error = if (persisted) null else AppError.Unauthorized,
                )
            }
        }

        private fun update(block: (LoginUiState) -> LoginUiState) {
            val next = block(_state.value)
            _state.value =
                next.copy(
                    emailValid = validateLogin.emailValid(next.email),
                    passwordValid = validateLogin.passwordValid(next.password),
                )
        }
    }

private const val ONE_SECOND = 1_000L

private fun AppError.toMfaError(): MfaError =
    when (this) {
        is AppError.Validation -> MfaError.CODE_INVALID
        AppError.Network, AppError.Timeout -> MfaError.NETWORK
        else -> MfaError.FAILED
    }
