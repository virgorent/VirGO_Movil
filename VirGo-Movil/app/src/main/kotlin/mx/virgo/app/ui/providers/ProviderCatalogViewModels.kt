package mx.virgo.app.ui.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.endsSession
import mx.virgo.app.ui.messages.ChatRequest
import mx.virgo.app.ui.messages.ChatRequests
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ConversationTarget
import mx.virgo.core.domain.Provider
import mx.virgo.core.domain.ProviderCategory
import mx.virgo.core.domain.ProvidersRepository
import mx.virgo.core.domain.VenueReviews
import javax.inject.Inject

/**
 * Estado de carga de las pantallas de proveedores. `059`: `GONE` = el servidor respondió 404 (ya no existe);
 * las listas lo muestran como error con «Reintentar» y la ficha de un proveedor como «ya no está disponible».
 */
enum class Load {
    LOADING,
    READY,
    GONE,
    FAILED,
}

/** `null` si la sesión terminó (401): la app ya volvió al inicio. */
internal suspend fun SessionRepository.loadFor(error: AppError): Load? =
    when {
        endsSession(error) -> null
        error == AppError.NotFound -> Load.GONE
        else -> Load.FAILED
    }

const val MAX_COMPARE = 3
const val MIN_COMPARE = 2

data class ProvidersUiState(
    val load: Load = Load.LOADING,
    val providers: List<Provider> = emptyList(),
    val category: ProviderCategory? = null,
    val query: String = "",
    val compare: List<String> = emptyList(),
    val comparing: Boolean = false,
    val refreshFailed: Boolean = false,
) {
    /** Solo publicados de la categoría y con el nombre buscado (`011` RF-01). */
    val visible: List<Provider>
        get() =
            providers.filter { provider ->
                provider.published &&
                    (category == null || provider.category == category) &&
                    (query.isBlank() || provider.businessName.contains(query.trim(), ignoreCase = true))
            }

    val compared: List<Provider> get() = compare.mapNotNull { id -> providers.firstOrNull { it.id == id } }
}

/** Catálogo y comparación de proveedores del cliente (`011` RF-01–RF-03). */
@HiltViewModel
class ProvidersViewModel
    @Inject
    constructor(
        private val repository: ProvidersRepository,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(ProvidersUiState())
        val state: StateFlow<ProvidersUiState> = ui.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)
        private var loaded = false

        init {
            refresh()
        }

        fun refresh() {
            refreshController.launch {
                ui.value = ui.value.copy(refreshFailed = false)
                val result = repository.catalog()
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success -> {
                        loaded = true
                        ui.value = ui.value.copy(load = Load.READY, providers = result.value)
                    }
                    is AppResult.Failure ->
                        session.loadFor(result.error)?.let {
                            refreshController.ensureCurrent()
                            ui.value = ui.value.copy(load = if (loaded) Load.READY else it, refreshFailed = loaded)
                        }
                }
            }
        }

        fun selectCategory(category: ProviderCategory?) {
            ui.value = ui.value.copy(category = category)
        }

        fun search(query: String) {
            ui.value = ui.value.copy(query = query)
        }

        /** Marca o desmarca; no deja pasar de [MAX_COMPARE]. */
        fun toggleCompare(id: String) {
            val current = ui.value.compare
            val next =
                when {
                    id in current -> current - id
                    current.size >= MAX_COMPARE -> current
                    else -> current + id
                }
            ui.value = ui.value.copy(compare = next, comparing = ui.value.comparing && next.size >= MIN_COMPARE)
        }

        fun showCompare(show: Boolean) {
            ui.value = ui.value.copy(comparing = show && ui.value.compare.size >= MIN_COMPARE)
        }
    }

data class ProviderDetailUiState(
    val load: Load = Load.LOADING,
    val provider: Provider? = null,
    val reviews: VenueReviews? = null,
    val refreshFailed: Boolean = false,
)

/** Detalle del proveedor con sus reseñas (`011` RF-03). */
@HiltViewModel
class ProviderDetailViewModel
    @Inject
    constructor(
        private val repository: ProvidersRepository,
        private val session: SessionRepository,
        private val chatRequests: ChatRequests = ChatRequests(),
    ) : ViewModel() {
        private val ui = MutableStateFlow(ProviderDetailUiState())

        /** «Enviar mensaje» abre el chat con este proveedor (`062` RF-01). */
        fun requestChat() {
            val provider = ui.value.provider ?: return
            chatRequests.request(ChatRequest(ConversationTarget.PROVIDER, provider.id, provider.businessName))
        }

        val state: StateFlow<ProviderDetailUiState> = ui.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)
        private var providerId: String? = null

        fun open(id: String) {
            val changed = id != providerId
            providerId = id
            if (changed) ui.value = ProviderDetailUiState()
            refreshController.launch(id) {
                ui.value = ui.value.copy(refreshFailed = false)
                val result = repository.provider(id)
                refreshController.ensureCurrent()
                when (result) {
                    is AppResult.Success -> {
                        ui.value = ui.value.copy(load = Load.READY, provider = result.value)
                        // Las reseñas son opcionales: si fallan, el detalle sigue.
                        val reviews = repository.reviews(id)
                        refreshController.ensureCurrent()
                        when (reviews) {
                            is AppResult.Success -> ui.value = ui.value.copy(reviews = reviews.value)
                            is AppResult.Failure ->
                                session.loadFor(reviews.error)?.let {
                                    refreshController.ensureCurrent()
                                    ui.value = ui.value.copy(refreshFailed = true)
                                }
                        }
                    }
                    is AppResult.Failure ->
                        session.loadFor(result.error)?.let {
                            refreshController.ensureCurrent()
                            ui.value =
                                ui.value.copy(
                                    load = if (ui.value.provider != null) Load.READY else it,
                                    refreshFailed = ui.value.provider != null,
                                )
                        }
                }
            }
        }

        fun retry() {
            val id = providerId ?: return
            open(id)
        }
    }
