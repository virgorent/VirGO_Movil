package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.endsSession
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.DeleteVenueUseCase
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.UnpublishVenueUseCase
import javax.inject.Inject

/** `057`: lo que el dueño pidió hacer con el salón. */
enum class VenueStateAction {
    PAUSE,
    DELETE,
}

/** `057` RF-06 a RF-08: por qué no se pudo. */
enum class VenueStateError {
    /** 409: reservaciones activas a futuro; `refusal` trae el texto del servidor si vino. */
    ACTIVE_BOOKINGS,

    /** 404 y el salón ya no está en «Mis salones». */
    GONE,

    /** 404 y el salón sigue: el servidor aún no tiene el endpoint. */
    UNAVAILABLE,
    NETWORK,
    FAILED,
}

data class VenueStateUiState(
    val asking: VenueStateAction? = null,
    val busy: Boolean = false,
    val error: VenueStateError? = null,
    val refusal: String? = null,
    /** Al terminar, «Mis salones» lo confirma y recarga. */
    val done: VenueWizardOutcome? = null,
)

/** Callbacks de «Estado del salón», para probar la sección sin `ViewModel`. */
data class VenueStateActions(
    val onAsk: (VenueStateAction?) -> Unit = {},
    val onConfirm: () -> Unit = {},
)

/** Pausar y eliminar viven aparte del asistente para no mezclar su estado con el de edición. */
@HiltViewModel
class VenueStateViewModel
    @Inject
    constructor(
        private val unpublishVenue: UnpublishVenueUseCase,
        private val deleteVenue: DeleteVenueUseCase,
        private val getMyVenues: GetMyVenuesUseCase,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(VenueStateUiState())
        val state: StateFlow<VenueStateUiState> = mutableState.asStateFlow()

        /** Al abrir otro salón no se arrastran avisos del anterior. */
        fun reset() {
            mutableState.value = VenueStateUiState()
        }

        /** Abre o cierra el diálogo de confirmación; `null` es «Volver» (CA-05). */
        fun ask(action: VenueStateAction?) {
            if (mutableState.value.busy) return
            mutableState.value = mutableState.value.copy(asking = action, error = null, refusal = null)
        }

        fun apply(venueId: String) {
            val current = mutableState.value
            val action = current.asking ?: return
            if (current.busy) return
            mutableState.value = current.copy(busy = true, error = null, refusal = null)
            viewModelScope.launch {
                val result =
                    when (action) {
                        VenueStateAction.PAUSE -> unpublishVenue(venueId)
                        VenueStateAction.DELETE -> deleteVenue(venueId)
                    }
                when {
                    result is AppResult.Success -> mutableState.value = VenueStateUiState(done = action.outcome())
                    // 409 al pausar = ya no estaba publicado (otro teléfono lo pausó): el fin es el mismo.
                    action == VenueStateAction.PAUSE && (result as AppResult.Failure).error.isConflict() ->
                        mutableState.value = VenueStateUiState(done = VenueWizardOutcome.PAUSED)
                    else -> fail(venueId, (result as AppResult.Failure).error)
                }
            }
        }

        private suspend fun fail(
            venueId: String,
            error: AppError,
        ) {
            if (session.endsSession(error)) return
            val reason =
                when (error) {
                    is AppError.Refused, AppError.Conflict -> VenueStateError.ACTIVE_BOOKINGS
                    AppError.NotFound -> if (stillMine(venueId)) VenueStateError.UNAVAILABLE else VenueStateError.GONE
                    AppError.Network, AppError.Timeout -> VenueStateError.NETWORK
                    else -> VenueStateError.FAILED
                }
            mutableState.value =
                VenueStateUiState(error = reason, refusal = (error as? AppError.Refused)?.title)
        }

        /**
         * Un 404 puede ser «el salón ya no existe» o «el servidor aún no tiene la ruta» (RF-07 y RF-08).
         * Si el salón sigue en «Mis salones», es lo segundo.
         */
        private suspend fun stillMine(venueId: String): Boolean =
            (getMyVenues() as? AppResult.Success)?.value?.any { it.id == venueId } ?: true
    }

private fun AppError.isConflict(): Boolean = this == AppError.Conflict || this is AppError.Refused

private fun VenueStateAction.outcome(): VenueWizardOutcome =
    when (this) {
        VenueStateAction.PAUSE -> VenueWizardOutcome.PAUSED
        VenueStateAction.DELETE -> VenueWizardOutcome.DELETED
    }
