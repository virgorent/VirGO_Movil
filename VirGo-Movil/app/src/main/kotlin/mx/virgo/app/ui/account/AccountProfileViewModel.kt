package mx.virgo.app.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.SessionRole
import mx.virgo.app.session.sessionRole
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.DeleteAccountUseCase
import mx.virgo.core.domain.GetProfileUseCase
import mx.virgo.core.domain.UserProfile
import javax.inject.Inject

/**
 * `profile` solo existe tras validar con el servidor; mientras tanto la pantalla usa la
 * identidad de la sesión. `phone` e `isVerified` nunca se inventan ni se persisten.
 * El borrado de cuenta (`021`) se ofrece a todos los roles con sesión (`053` RF-15, requisito de Google Play).
 */
data class AccountProfileUiState(
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val outdated: Boolean = false,
    val canDeleteAccount: Boolean = false,
    val confirmingDelete: Boolean = false,
    val deleting: Boolean = false,
    val deleteFailed: Boolean = false,
    /** Motivo del servidor cuando no se puede borrar (`409`, p. ej. reservas activas). */
    val deleteRefusal: String? = null,
    /** `053` RF-14: el aviso de borrado dice qué se pierde según el rol. */
    val role: SessionRole? = null,
)

@HiltViewModel
class AccountProfileViewModel
    @Inject
    constructor(
        private val getProfile: GetProfileUseCase,
        private val deleteAccount: DeleteAccountUseCase,
        private val session: SessionRepository,
    ) : ViewModel() {
        val refreshController = RefreshController(viewModelScope, session)
        private val mutableState =
            MutableStateFlow(
                AccountProfileUiState(
                    role =
                        session.state.value.session
                            ?.role,
                    // `053` RF-15: cualquier cuenta creada en la app se puede borrar desde ella.
                    canDeleteAccount = session.state.value.session != null,
                ),
            )
        val state: StateFlow<AccountProfileUiState> = mutableState.asStateFlow()

        init {
            load()
        }

        fun refresh() = load()

        fun retry() = refresh()

        /** `021` RF-02: abre la confirmación; no envía nada todavía. */
        fun requestDelete() {
            val current = mutableState.value
            if (!current.canDeleteAccount || current.deleting) return
            mutableState.value = current.copy(confirmingDelete = true, deleteFailed = false, deleteRefusal = null)
        }

        fun cancelDelete() {
            if (mutableState.value.deleting) return
            mutableState.value = mutableState.value.copy(confirmingDelete = false)
        }

        /** `021` RF-03–RF-06: un solo envío; la sesión solo se cierra con 204 o 401. */
        fun confirmDelete() {
            val current = mutableState.value
            if (!current.confirmingDelete || current.deleting) return
            mutableState.value = current.copy(deleting = true)
            viewModelScope.launch {
                when (val result = deleteAccount()) {
                    is AppResult.Success -> session.invalidate(SessionEndReason.ACCOUNT_DELETED)
                    is AppResult.Failure ->
                        if (result.error == AppError.Unauthorized) {
                            session.invalidate(SessionEndReason.DELETE_EXPIRED)
                        } else {
                            mutableState.value =
                                mutableState.value.copy(
                                    confirmingDelete = false,
                                    deleting = false,
                                    deleteFailed = true,
                                    deleteRefusal = (result.error as? AppError.Refused)?.title,
                                )
                        }
                }
            }
        }

        private fun load() {
            refreshController.launch {
                mutableState.value = mutableState.value.copy(outdated = false)
                val result = getProfile()
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success -> accept(result.value)
                    is AppResult.Failure -> reject(result.error)
                }
            }
        }

        private suspend fun accept(profile: UserProfile) {
            val active = session.state.value.session
            val expected = active?.role
            if (expected == null || sessionRole(profile.role) != expected) {
                session.invalidate(SessionEndReason.ROLE_MISMATCH)
                return
            }
            mutableState.value = mutableState.value.copy(loading = false, profile = profile, outdated = false)
        }

        private suspend fun reject(error: AppError) {
            when (error) {
                AppError.Unauthorized -> session.invalidate(SessionEndReason.REVOKED)
                AppError.NotFound -> session.invalidate(SessionEndReason.ACCOUNT_UNAVAILABLE)
                else -> mutableState.value = mutableState.value.copy(loading = false, outdated = true)
            }
        }
    }
