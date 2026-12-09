package mx.virgo.app.ui.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
import mx.virgo.core.domain.Booking
import mx.virgo.core.domain.BookingFolio
import mx.virgo.core.domain.FindBookingByFolioUseCase
import mx.virgo.core.domain.GetBookingUseCase
import mx.virgo.core.domain.GetBookingsUseCase
import javax.inject.Inject

/** Comprobante abierto desde la lista: se lee de nuevo del servidor (009 RF-09). */
data class ReceiptState(
    val bookingId: String,
    val loading: Boolean = true,
    val booking: Booking? = null,
    val failed: Boolean = false,
)

/** Por qué no se abrió un folio (`010` RF-02 y RF-04). */
enum class FolioError {
    FORMAT,
    NOT_FOUND,
    FAILED,
}

data class BookingsUiState(
    val loading: Boolean = true,
    val bookings: List<Booking> = emptyList(),
    val failed: Boolean = false,
    val receipt: ReceiptState? = null,
    val folioQuery: String = "",
    val searching: Boolean = false,
    val folioError: FolioError? = null,
)

@HiltViewModel
class BookingsViewModel
    @Inject
    constructor(
        private val getBookings: GetBookingsUseCase,
        private val getBooking: GetBookingUseCase,
        private val findByFolio: FindBookingByFolioUseCase,
        private val session: SessionRepository,
        private val pushEvents: PushEvents = PushEvents(),
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(BookingsUiState())
        val state: StateFlow<BookingsUiState> = mutableState.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)

        init {
            // `059` RF-07: un aviso nuevo recarga sin pantalla de carga.
            viewModelScope.launch { pushEvents.events.collect { refresh() } }
            refresh()
        }

        fun refresh() {
            val receipt = mutableState.value.receipt
            if (receipt != null) {
                loadReceipt(receipt.bookingId)
                return
            }
            // An explicit folio lookup is never repeated by polling.
            if (mutableState.value.searching) {
                if (refreshController.isRequestInFlight.value) return
                mutableState.value = mutableState.value.copy(searching = false)
            }
            refreshController.launch("inbox") {
                mutableState.value = mutableState.value.copy(failed = false)
                val result = getBookings()
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success ->
                        mutableState.value = mutableState.value.copy(loading = false, bookings = result.value)
                    is AppResult.Failure ->
                        if (!endsSession(result.error)) {
                            refreshController.ensureCurrent()
                            mutableState.value = mutableState.value.copy(loading = false, failed = true)
                        }
                }
            }
        }

        fun open(bookingId: String) {
            if (mutableState.value.receipt?.bookingId != bookingId) {
                mutableState.value = mutableState.value.copy(receipt = ReceiptState(bookingId), searching = false)
            }
            loadReceipt(bookingId)
        }

        private fun loadReceipt(bookingId: String) {
            refreshController.launch(bookingId) {
                val result = getBooking(bookingId)
                refreshController.ensureCurrent()
                val receipt =
                    when (result) {
                        is AppResult.Success -> ReceiptState(bookingId, loading = false, booking = result.value)
                        is AppResult.Failure ->
                            if (endsSession(
                                    result.error,
                                )
                            ) {
                                return@launch
                            } else {
                                refreshController.ensureCurrent()
                                (mutableState.value.receipt ?: ReceiptState(bookingId)).copy(
                                    loading = false,
                                    failed = true,
                                )
                            }
                    }
                if (mutableState.value.receipt?.bookingId == bookingId) {
                    mutableState.value = mutableState.value.copy(receipt = receipt)
                }
            }
        }

        /** `010` RF-05: borrar el campo quita el error y deja la lista como estaba. */
        fun onFolioChange(value: String) {
            if (mutableState.value.searching) {
                refreshController.launch("folio-input:$value") {}
            }
            mutableState.value = mutableState.value.copy(folioQuery = value, folioError = null, searching = false)
        }

        /** `010` RF-02–RF-05: valida antes de llamar; un 200 abre el mismo comprobante que la lista. */
        fun searchFolio() {
            val current = mutableState.value
            if (current.searching && refreshController.isRequestInFlight.value) return
            val folio = BookingFolio.normalize(current.folioQuery)
            if (folio == null) {
                mutableState.value = current.copy(folioError = FolioError.FORMAT)
                return
            }
            mutableState.value = current.copy(searching = true, folioError = null)
            refreshController.launch("folio:$folio") {
                val result = findByFolio(folio)
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success -> {
                        val booking = result.value
                        mutableState.value =
                            mutableState.value.copy(
                                searching = false,
                                receipt = ReceiptState(booking.id, loading = false, booking = booking),
                            )
                    }
                    is AppResult.Failure -> onFolioFailure(result.error)
                }
            }
        }

        private suspend fun onFolioFailure(error: AppError) {
            if (endsSession(error)) return
            refreshController.ensureCurrent()
            val reason = if (error == AppError.NotFound) FolioError.NOT_FOUND else FolioError.FAILED
            mutableState.value = mutableState.value.copy(searching = false, folioError = reason)
        }

        fun closeReceipt() {
            mutableState.value = mutableState.value.copy(receipt = null, searching = false)
            refresh()
        }

        private suspend fun endsSession(error: AppError): Boolean {
            if (error != AppError.Unauthorized) return false
            session.invalidate(SessionEndReason.REVOKED)
            return true
        }
    }
