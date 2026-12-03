package mx.virgo.app.ui.verify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.CODE_LENGTH
import mx.virgo.core.domain.EmailVerificationRepository
import javax.inject.Inject

enum class VerifyProblem {
    WRONG_CODE,
    NETWORK,
    SERVER,

    /** `POST /auth/email/verify/request` todavía no existe en el backend. */
    RESEND_UNAVAILABLE,
}

data class VerifyEmailUiState(
    val email: String = "",
    val code: String = "",
    val verifying: Boolean = false,
    val resending: Boolean = false,
    val resent: Boolean = false,
    val verified: Boolean = false,
    /** `true` si ya se mandó un código: el del registro o uno pedido aquí. */
    val codeSent: Boolean = true,
    val problem: VerifyProblem? = null,
) {
    val canVerify: Boolean get() = code.length == CODE_LENGTH && !verifying && !verified
}

/** `045`: confirma el correo con el código que mandó el registro. */
@HiltViewModel
class VerifyEmailViewModel
    @Inject
    constructor(
        private val repository: EmailVerificationRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(VerifyEmailUiState())
        val state: StateFlow<VerifyEmailUiState> = ui.asStateFlow()

        /**
         * Después del registro el código ya va en camino. Desde Perfil se pide uno nuevo al abrir
         * ([requestCode]); si el backend aún no lo permite, la pantalla lo dice en vez de esperar un correo.
         */
        fun start(
            email: String,
            requestCode: Boolean = false,
        ) {
            if (ui.value.email == email) return
            ui.value = VerifyEmailUiState(email = email, codeSent = !requestCode)
            if (requestCode) resend()
        }

        fun onCodeChange(value: String) {
            ui.value = ui.value.copy(code = value.filter(Char::isDigit).take(CODE_LENGTH), problem = null)
        }

        fun verify() {
            val current = ui.value
            if (!current.canVerify) return
            ui.value = current.copy(verifying = true, problem = null)
            viewModelScope.launch {
                ui.value =
                    when (val result = repository.verify(current.email, current.code)) {
                        is AppResult.Success -> ui.value.copy(verifying = false, verified = true)
                        is AppResult.Failure -> ui.value.copy(verifying = false, problem = result.error.toProblem())
                    }
            }
        }

        fun resend() {
            val current = ui.value
            if (current.resending) return
            ui.value = current.copy(resending = true, resent = false, problem = null)
            viewModelScope.launch {
                ui.value =
                    when (val result = repository.requestCode(current.email)) {
                        is AppResult.Success ->
                            ui.value.copy(
                                resending = false,
                                resent = true,
                                codeSent = true,
                                code = "",
                            )
                        is AppResult.Failure ->
                            ui.value.copy(
                                resending = false,
                                problem =
                                    if (result.error == AppError.NotFound) {
                                        VerifyProblem.RESEND_UNAVAILABLE
                                    } else {
                                        result.error.toProblem()
                                    },
                            )
                    }
            }
        }

        private fun AppError.toProblem(): VerifyProblem =
            when (this) {
                is AppError.Validation -> VerifyProblem.WRONG_CODE
                AppError.Network, AppError.Timeout -> VerifyProblem.NETWORK
                else -> VerifyProblem.SERVER
            }
    }
