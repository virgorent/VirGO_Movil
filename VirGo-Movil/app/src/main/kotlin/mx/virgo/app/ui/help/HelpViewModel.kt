package mx.virgo.app.ui.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ContactMessage
import mx.virgo.core.domain.ContactRepository
import javax.inject.Inject

enum class HelpProblem {
    UNAVAILABLE,
    NETWORK,
    INVALID,
    RATE_LIMITED,
    SERVER,
}

data class HelpUiState(
    val name: String = "",
    val email: String = "",
    val message: String = "",
    val sending: Boolean = false,
    val sent: Boolean = false,
    val problem: HelpProblem? = null,
) {
    val canSend: Boolean get() = !sending && ContactMessage(name, email, message).isValid
}

/** `047`: formulario de contacto (`POST /contact`). */
@HiltViewModel
class HelpViewModel
    @Inject
    constructor(
        private val repository: ContactRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(HelpUiState())
        val state: StateFlow<HelpUiState> = ui.asStateFlow()

        /** Rellena con la cuenta solo si la persona no ha escrito nada. */
        fun prefill(
            name: String,
            email: String,
        ) {
            val current = ui.value
            ui.value =
                current.copy(
                    name = current.name.ifEmpty { name },
                    email = current.email.ifEmpty { email },
                )
        }

        fun onName(value: String) = edit { copy(name = value.take(NAME_MAX)) }

        fun onEmail(value: String) = edit { copy(email = value.trim().take(EMAIL_MAX)) }

        fun onMessage(value: String) = edit { copy(message = value.take(ContactMessage.MESSAGE_MAX)) }

        fun send() {
            val current = ui.value
            if (!current.canSend) return
            ui.value = current.copy(sending = true, problem = null)
            viewModelScope.launch {
                val result = repository.send(ContactMessage(current.name, current.email, current.message))
                ui.value =
                    when (result) {
                        is AppResult.Success -> HelpUiState(name = current.name, email = current.email, sent = true)
                        is AppResult.Failure -> ui.value.copy(sending = false, problem = result.error.toProblem())
                    }
            }
        }

        private fun edit(change: HelpUiState.() -> HelpUiState) {
            ui.value = ui.value.change().copy(problem = null, sent = false)
        }

        private fun AppError.toProblem(): HelpProblem =
            when (this) {
                AppError.NotFound -> HelpProblem.UNAVAILABLE
                AppError.Network, AppError.Timeout -> HelpProblem.NETWORK
                AppError.RateLimited -> HelpProblem.RATE_LIMITED
                is AppError.Validation -> HelpProblem.INVALID
                else -> HelpProblem.SERVER
            }

        private companion object {
            const val NAME_MAX = 100
            const val EMAIL_MAX = 254
        }
    }
