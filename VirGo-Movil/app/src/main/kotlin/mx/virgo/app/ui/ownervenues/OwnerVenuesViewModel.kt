package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.OwnerVenue

/** Resultado del asistente que «Mis salones» confirma al volver. */
enum class VenueWizardOutcome {
    SAVED,
    PUBLISHED,

    /** `057`: pausado o eliminado desde «Estado del salón». */
    PAUSED,
    DELETED,
}

data class OwnerVenuesUiState(
    val loading: Boolean = true,
    val venues: List<OwnerVenue> = emptyList(),
    val error: AppError? = null,
    val outcome: VenueWizardOutcome? = null,
    /** Nombre del salón para el aviso de `057` («Eliminamos «…».»). */
    val outcomeName: String = "",
)

@HiltViewModel
class OwnerVenuesViewModel
    @javax.inject.Inject
    constructor(
        private val getMyVenues: GetMyVenuesUseCase,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(OwnerVenuesUiState())
        val state: StateFlow<OwnerVenuesUiState> = mutableState.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)
        private var loaded = false

        init {
            refresh()
        }

        /** Recarga la lista; `outcome` se muestra una vez arriba de la lista. */
        fun refresh(
            outcome: VenueWizardOutcome? = null,
            name: String = "",
        ) {
            mutableState.value = mutableState.value.copy(outcome = outcome, outcomeName = name)
            refreshController.launch {
                mutableState.value = mutableState.value.copy(loading = !loaded, error = null)
                val result = getMyVenues()
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success -> {
                        loaded = true
                        mutableState.value = mutableState.value.copy(loading = false, venues = result.value)
                    }
                    is AppResult.Failure -> reject(result.error)
                }
            }
        }

        private suspend fun reject(error: AppError) {
            if (error == AppError.Unauthorized) {
                session.invalidate(SessionEndReason.REVOKED)
            } else {
                refreshController.ensureCurrent()
                mutableState.value = mutableState.value.copy(loading = false, error = error)
            }
        }
    }
