package mx.virgo.app.ui.quotes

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
import mx.virgo.core.domain.GetQuoteUseCase
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.Quote
import mx.virgo.core.domain.QuotesRepository
import javax.inject.Inject

/** Callbacks de C22/C7, agrupados para probar el contenido sin `ViewModel`. */
data class QuotesActions(
    val onOpen: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRetryDetail: (String) -> Unit = {},
    val onCatalog: () -> Unit = {},
    val onBook: (Quote) -> Unit = {},
    /** `050`: aceptar (`true`) o rechazar (`false`) la cotización abierta. */
    val onDecide: (Quote, Boolean) -> Unit = { _, _ -> },
)

/** Detalle abierto desde la lista: se lee de nuevo del servidor (008 RF-10). */
data class QuoteDetailState(
    val quoteId: String,
    val loading: Boolean = true,
    val quote: Quote? = null,
    val failed: Boolean = false,
    val deciding: Boolean = false,
    val decideFailed: Boolean = false,
)

data class QuotesUiState(
    val loading: Boolean = true,
    val quotes: List<Quote> = emptyList(),
    val failed: Boolean = false,
    val detail: QuoteDetailState? = null,
)

@HiltViewModel
class QuotesViewModel
    @Inject
    constructor(
        private val getQuotes: GetQuotesUseCase,
        private val getQuote: GetQuoteUseCase,
        private val session: SessionRepository,
        private val repository: QuotesRepository,
        private val pushEvents: PushEvents = PushEvents(),
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(QuotesUiState())
        val state: StateFlow<QuotesUiState> = mutableState.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)

        init {
            // `059` RF-07: un aviso nuevo recarga sin pantalla de carga.
            viewModelScope.launch { pushEvents.events.collect { refresh() } }
            refresh()
        }

        /** También lo usa «tirar para actualizar» (008 RF-09). */
        fun refresh() {
            val detail = mutableState.value.detail
            if (detail != null) {
                loadDetail(detail.quoteId)
                return
            }
            refreshController.launch("inbox") {
                mutableState.value = mutableState.value.copy(failed = false)
                val result = getQuotes()
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success ->
                        mutableState.value = mutableState.value.copy(loading = false, quotes = result.value)
                    is AppResult.Failure ->
                        if (!endsSession(result.error)) {
                            refreshController.ensureCurrent()
                            mutableState.value = mutableState.value.copy(loading = false, failed = true)
                        }
                }
            }
        }

        fun open(quoteId: String) {
            if (mutableState.value.detail?.quoteId != quoteId) {
                mutableState.value = mutableState.value.copy(detail = QuoteDetailState(quoteId))
            }
            loadDetail(quoteId)
        }

        private fun loadDetail(quoteId: String) {
            refreshController.launch(quoteId) {
                val result = getQuote(quoteId)
                refreshController.ensureCurrent()
                if (result is AppResult.Failure && endsSession(result.error)) return@launch
                refreshController.ensureCurrent()
                val detail =
                    when (result) {
                        is AppResult.Success -> QuoteDetailState(quoteId, loading = false, quote = result.value)
                        is AppResult.Failure ->
                            (mutableState.value.detail ?: QuoteDetailState(quoteId)).copy(
                                loading = false,
                                failed = true,
                            )
                    }
                if (mutableState.value.detail?.quoteId == quoteId) {
                    mutableState.value = mutableState.value.copy(detail = detail)
                }
            }
        }

        fun decide(
            quote: Quote,
            accept: Boolean,
        ) {
            val detail = mutableState.value.detail
            if (detail?.quoteId != quote.id || detail.deciding || !quote.canDecide) return
            mutableState.value = mutableState.value.copy(detail = detail.copy(deciding = true, decideFailed = false))
            viewModelScope.launch {
                val result = repository.decide(quote.id, accept)
                if (result is AppResult.Failure && endsSession(result.error)) return@launch
                val current = mutableState.value.detail?.takeIf { it.quoteId == quote.id } ?: return@launch
                mutableState.value =
                    when (result) {
                        is AppResult.Success ->
                            mutableState.value.copy(
                                detail = current.copy(deciding = false, quote = result.value),
                                quotes = mutableState.value.quotes.map { if (it.id == quote.id) result.value else it },
                            )
                        is AppResult.Failure ->
                            mutableState.value.copy(detail = current.copy(deciding = false, decideFailed = true))
                    }
            }
        }

        fun closeDetail() {
            mutableState.value = mutableState.value.copy(detail = null)
            refresh()
        }

        private suspend fun endsSession(error: AppError): Boolean {
            if (error != AppError.Unauthorized) return false
            session.invalidate(SessionEndReason.REVOKED)
            return true
        }
    }
