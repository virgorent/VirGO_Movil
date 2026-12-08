package mx.virgo.app.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.virgo.app.push.PushDeviceRegistry
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.LogoutUseCase
import javax.inject.Inject

/** Límite del logout remoto antes de cerrar localmente (030 §6.3). */
internal const val LOGOUT_TIMEOUT_MILLIS = 10_000L

/** `055`: retirar el dispositivo de push no debe retrasar el cierre de sesión. */
internal const val PUSH_UNREGISTER_TIMEOUT_MILLIS = 5_000L

/** `058`: margen para renovar antes de que venza el token de acceso. */
internal const val RENEW_AHEAD_MILLIS = 60_000L

@HiltViewModel
class SessionViewModel
    @Inject
    constructor(
        private val repository: SessionRepository,
        private val logoutUseCase: LogoutUseCase,
        private val push: PushDeviceRegistry,
    ) : ViewModel() {
        val state: StateFlow<SessionUiState> = repository.state

        init {
            refresh()
            // 055: con sesión se registra el token de push; si la sesión termina sin logout (vencida,
            // revocada o cuenta borrada) solo se olvida el dispositivo en el teléfono.
            viewModelScope.launch {
                var hadSession = false
                repository.state.map { it.session?.accountId }.distinctUntilChanged().collect { accountId ->
                    if (accountId != null) {
                        hadSession = true
                        push.sync()
                    } else if (hadSession) {
                        hadSession = false
                        push.forget()
                    }
                }
            }
            viewModelScope.launch {
                repository.expiration.collectLatest { expiresAt ->
                    if (expiresAt > 0) {
                        // `058` RF-02: se renueva un minuto antes; sin refresh token o sin endpoint vence como antes.
                        delay((repository.remainingMillis - RENEW_AHEAD_MILLIS).coerceAtLeast(0L))
                        if (repository.renewAhead() == Renewal.UNAVAILABLE) {
                            delay(repository.remainingMillis)
                            viewModelScope.launch { repository.expire() }
                        }
                    }
                }
            }
        }

        fun refresh() {
            viewModelScope.launch { repository.refresh() }
        }

        /**
         * Revoca en el servidor y luego borra el token local, aunque la revocación falle.
         * Un segundo toque mientras está en curso se ignora.
         */
        fun logout() {
            if (!repository.markLoggingOut()) return
            viewModelScope.launch {
                // 055: primero se retira el dispositivo, mientras el token de sesión sigue vigente.
                withTimeoutOrNull(PUSH_UNREGISTER_TIMEOUT_MILLIS) { push.unregister() }
                val result = withTimeoutOrNull(LOGOUT_TIMEOUT_MILLIS) { logoutUseCase() }
                val confirmed =
                    result is AppResult.Success ||
                        (result is AppResult.Failure && result.error == AppError.Unauthorized)
                if (confirmed) {
                    repository.logout()
                } else {
                    repository.invalidate(SessionEndReason.LOGOUT_UNCONFIRMED)
                }
            }
        }

        fun invalidate(reason: SessionEndReason) {
            viewModelScope.launch { repository.invalidate(reason) }
        }

        fun consumeEndReason() = repository.consumeEndReason()
    }
