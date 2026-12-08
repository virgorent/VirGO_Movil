package mx.virgo.app.ui.recover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.CODE_LENGTH
import mx.virgo.core.domain.ForgotPasswordUseCase
import mx.virgo.core.domain.RecoveryError
import mx.virgo.core.domain.ResetPasswordUseCase
import mx.virgo.core.domain.ValidateEmailUseCase
import mx.virgo.core.domain.ValidateRecoveryUseCase
import javax.inject.Inject

sealed interface RecoverEvent {
    /** El servidor aceptó la solicitud; el código llega por correo (nunca se muestra en la app). */
    data object Sent : RecoverEvent

    data object Done : RecoverEvent
}

data class RecoverUiState(
    val email: String = "",
    val emailValid: Boolean = false,
    val codeSent: Boolean = false,
    val code: String = "",
    val password: String = "",
    val confirm: String = "",
    val sending: Boolean = false,
    val saving: Boolean = false,
    val stepError: RecoveryError? = null,
)

/**
 * 004 T405: recuperación con el backend real. `forgot` pide el código (el servidor responde igual exista
 * o no la cuenta) y `reset` lo valida junto con el correo; aquí solo se revisa la forma antes de enviar.
 */
@HiltViewModel
class RecoverViewModel
    @Inject
    constructor(
        private val validateEmail: ValidateEmailUseCase,
        private val forgotPassword: ForgotPasswordUseCase,
        private val resetPassword: ResetPasswordUseCase,
        private val validateRecovery: ValidateRecoveryUseCase,
    ) : ViewModel() {
        private val _state = MutableStateFlow(RecoverUiState())
        val state: StateFlow<RecoverUiState> = _state.asStateFlow()

        private val _events = MutableSharedFlow<RecoverEvent>(extraBufferCapacity = 1)
        val events: SharedFlow<RecoverEvent> = _events.asSharedFlow()

        fun onEmailChange(email: String) {
            update { it.copy(email = email, emailValid = validateEmail(email.trim()), stepError = null) }
        }

        fun sendCode() {
            val current = _state.value
            if (!current.emailValid || current.sending) return
            update { it.copy(sending = true, stepError = null) }
            viewModelScope.launch {
                when (val result = forgotPassword(current.email.trim())) {
                    is AppResult.Success -> {
                        update { it.copy(sending = false, codeSent = true, code = "") }
                        _events.tryEmit(RecoverEvent.Sent)
                    }
                    is AppResult.Failure -> update { it.copy(sending = false, stepError = result.error.toSendError()) }
                }
            }
        }

        fun onCodeChange(code: String) {
            update { it.copy(code = code.filter(Char::isDigit).take(CODE_LENGTH)) }
        }

        fun onPasswordChange(password: String) {
            update { it.copy(password = password) }
        }

        fun onConfirmChange(confirm: String) {
            update { it.copy(confirm = confirm) }
        }

        fun save() {
            val current = _state.value
            if (current.saving) return
            val error = validateRecovery(current.code, current.password, current.confirm)
            if (error != null) {
                update { it.copy(stepError = error) }
                return
            }
            update { it.copy(saving = true, stepError = null) }
            viewModelScope.launch {
                when (val result = resetPassword(current.email.trim(), current.code, current.password)) {
                    is AppResult.Success -> {
                        update { it.copy(saving = false, password = "", confirm = "") }
                        _events.tryEmit(RecoverEvent.Done)
                    }
                    is AppResult.Failure ->
                        update {
                            it.copy(
                                saving = false,
                                stepError = result.error.toRecoveryError(),
                            )
                        }
                }
            }
        }

        private fun update(block: (RecoverUiState) -> RecoverUiState) {
            _state.value = block(_state.value)
        }
    }

/**
 * El 400 de `reset` llega por campo (`errors.email`, `errors.code`, `errors.password`): si solo falla la
 * contraseña (8 a 128 caracteres) se dice eso; cualquier otro es «código no válido o vencido».
 */
internal fun AppError.toRecoveryError(): RecoveryError =
    when (this) {
        is AppError.Validation ->
            if (fields.keys.any { it.equals("password", ignoreCase = true) } &&
                fields.keys.none { it.equals("code", ignoreCase = true) }
            ) {
                RecoveryError.SHORT_PASSWORD
            } else {
                RecoveryError.WRONG_CODE
            }
        AppError.Network, AppError.Timeout -> RecoveryError.NETWORK
        AppError.RateLimited -> RecoveryError.RATE_LIMITED
        else -> RecoveryError.SERVER
    }

/** Al pedir el código no hay código que culpar: un 400 aquí es una falla del servidor para el usuario. */
private fun AppError.toSendError(): RecoveryError =
    toRecoveryError().let { if (it == RecoveryError.WRONG_CODE) RecoveryError.SERVER else it }
