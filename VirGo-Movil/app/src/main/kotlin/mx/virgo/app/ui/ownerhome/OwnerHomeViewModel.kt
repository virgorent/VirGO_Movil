package mx.virgo.app.ui.ownerhome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.push.PushEvents
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GetBookingsUseCase
import mx.virgo.core.domain.GetMyVenuesUseCase
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.OwnerDashboard
import java.time.LocalDate
import javax.inject.Inject

data class OwnerHomeUiState(
    val loading: Boolean = true,
    val dashboard: OwnerDashboard? = null,
    val failed: Boolean = false,
)

/** «Inicio» del propietario (`023` RF-01–RF-04): salones, solicitudes y reservaciones reales. */
@HiltViewModel
class OwnerHomeViewModel
    @Inject
    constructor(
        private val getVenues: GetMyVenuesUseCase,
        private val getQuotes: GetQuotesUseCase,
        private val getBookings: GetBookingsUseCase,
        private val session: SessionRepository,
        private val pushEvents: PushEvents = PushEvents(),
    ) : ViewModel() {
        internal var today: () -> LocalDate = { LocalDate.now() }

        private val mutableState = MutableStateFlow(OwnerHomeUiState())
        val state: StateFlow<OwnerHomeUiState> = mutableState.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)

        init {
            // `059` RF-07: un aviso nuevo recarga sin pantalla de carga.
            viewModelScope.launch { pushEvents.events.collect { refresh() } }
            refresh()
        }

        fun refresh() {
            refreshController.launch {
                mutableState.value =
                    mutableState.value.copy(loading = mutableState.value.dashboard == null, failed = false)
                coroutineScope {
                    val venues = async { getVenues() }
                    val quotes = async { getQuotes() }
                    val bookings = async { getBookings() }
                    val results = listOf(venues.await(), quotes.await(), bookings.await())
                    refreshController.ensureCurrent()
                    val failure = results.filterIsInstance<AppResult.Failure>().firstOrNull()
                    if (failure != null) {
                        onFailure(failure.error)
                        return@coroutineScope
                    }
                    val dashboard =
                        OwnerDashboard.from(
                            venues = (venues.await() as AppResult.Success).value,
                            quotes = (quotes.await() as AppResult.Success).value,
                            bookings = (bookings.await() as AppResult.Success).value,
                            today = today(),
                        )
                    mutableState.value = OwnerHomeUiState(loading = false, dashboard = dashboard)
                }
            }
        }

        private suspend fun onFailure(error: AppError) {
            if (error == AppError.Unauthorized) {
                session.invalidate(SessionEndReason.REVOKED)
            } else {
                refreshController.ensureCurrent()
                mutableState.value = mutableState.value.copy(loading = false, failed = true)
            }
        }
    }
