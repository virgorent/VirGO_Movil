package mx.virgo.app.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import mx.virgo.app.push.PushEvents
import mx.virgo.app.refresh.RefreshController
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.SessionRole
import mx.virgo.app.session.endsSession
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.Conversation
import mx.virgo.core.domain.ConversationTarget
import mx.virgo.core.domain.ConversationsRepository
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.Message
import mx.virgo.core.domain.MessageRules
import javax.inject.Inject

enum class InboxStatus {
    LOADING,
    READY,
    FAILED,
}

/** Conversación abierta (`020` RF-02 y RF-03). */
data class ThreadState(
    val conversation: Conversation,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
)

/**
 * «Nuevo mensaje» del cliente (`020` RF-04): salones a los que ya pidió cotización. Si viene de «Enviar mensaje»
 * en un detalle (`062` RF-01), [fixed] deja un solo destino y [target] dice si es salón o proveedor.
 */
data class NewConversation(
    val venues: List<Pair<String, String>> = emptyList(),
    val venueId: String? = null,
    val target: ConversationTarget = ConversationTarget.VENUE,
    val fixed: Boolean = false,
)

data class MessagesUiState(
    val status: InboxStatus = InboxStatus.LOADING,
    val conversations: List<Conversation> = emptyList(),
    /** Dueño de salón o proveedor: recibe mensajes de clientes y no inicia conversaciones (`062` RF-02). */
    val isOwner: Boolean = false,
    val isProvider: Boolean = false,
    val thread: ThreadState? = null,
    val composing: NewConversation? = null,
    val input: String = "",
    val sending: Boolean = false,
    val sendFailed: Boolean = false,
    /** `063`: el servidor respondió 403 porque hay un bloqueo entre los dos. */
    val blocked: Boolean = false,
) {
    val canSend: Boolean get() =
        !sending &&
            MessageRules.clean(input) != null &&
            (thread != null || composing?.venueId != null)
}

/**
 * Bandeja y conversaciones con salones y proveedores (`020`, `062`). Bandeja, conversación y nuevo mensaje
 * comparten estado; separarlos duplicaría la recarga.
 */
@Suppress("TooManyFunctions")
@HiltViewModel
class MessagesViewModel
    @Inject
    constructor(
        private val repository: ConversationsRepository,
        private val getQuotes: GetQuotesUseCase,
        private val session: SessionRepository,
        private val pushEvents: PushEvents = PushEvents(),
        private val chatRequests: ChatRequests = ChatRequests(),
    ) : ViewModel() {
        private val role =
            session.state.value.session
                ?.role
        private val ui =
            MutableStateFlow(
                MessagesUiState(
                    isOwner = role == SessionRole.OWNER || role == SessionRole.PROVIDER,
                    isProvider = role == SessionRole.PROVIDER,
                ),
            )
        val state: StateFlow<MessagesUiState> = ui.asStateFlow()
        val refreshController = RefreshController(viewModelScope, session)
        private var readVersion = 0

        init {
            // `059` RF-07: un aviso nuevo recarga sin pantalla de carga.
            viewModelScope.launch { pushEvents.events.collect { refresh() } }
            viewModelScope.launch {
                chatRequests.requests.filterNotNull().collect { chatRequests.consume()?.let(::composeTo) }
            }
            refresh()
        }

        /** «Enviar mensaje» desde el detalle de un salón o proveedor: abre el chat con ese destino (`062` RF-01). */
        fun composeTo(request: ChatRequest) {
            if (ui.value.isOwner) return
            ui.value =
                ui.value.copy(
                    thread = null,
                    composing =
                        NewConversation(
                            venues = listOf(request.id to request.name),
                            venueId = request.id,
                            target = request.target,
                            fixed = true,
                        ),
                    input = "",
                    sending = false,
                    sendFailed = false,
                )
        }

        fun refresh() {
            val current = ui.value
            when {
                current.thread != null -> loadThread(current.thread.conversation)
                current.composing?.fixed == true -> Unit
                current.composing != null ->
                    refreshController.launch("compose" to readVersion) {
                        val result = getQuotes()
                        refreshController.ensureCurrent()
                        if (result is AppResult.Failure && session.endsSession(result.error)) return@launch
                        refreshController.ensureCurrent()
                        if (result !is AppResult.Success) return@launch
                        val venues =
                            result.value
                                .mapNotNull { quote -> quote.venueId?.let { it to quote.venueName } }
                                .distinctBy { it.first }
                        ui.value = ui.value.copy(composing = ui.value.composing?.copy(venues = venues))
                    }
                else ->
                    refreshController.launch("inbox" to readVersion) {
                        val result = repository.list()
                        refreshController.ensureCurrent()
                        when (result) {
                            is AppResult.Success ->
                                ui.value = ui.value.copy(status = InboxStatus.READY, conversations = result.value)
                            is AppResult.Failure -> {
                                if (session.endsSession(result.error)) return@launch
                                refreshController.ensureCurrent()
                                // `059` RF-02: un 404 es un error de carga más, con «Reintentar».
                                ui.value = ui.value.copy(status = InboxStatus.FAILED)
                            }
                        }
                    }
            }
        }

        fun open(conversation: Conversation) {
            if (ui.value.thread
                    ?.conversation
                    ?.id != conversation.id
            ) {
                ui.value =
                    ui.value.copy(
                        thread = ThreadState(conversation),
                        composing = null,
                        input = "",
                        sendFailed = false,
                        sending = false,
                    )
            }
            // Marcar leído no bloquea el chat: si falla, la conversación abre igual.
            viewModelScope.launch { repository.markRead(conversation.id) }
            loadThread(conversation)
        }

        private fun loadThread(conversation: Conversation) {
            refreshController.launch(conversation.id to readVersion) {
                val result = repository.messages(conversation.id)
                refreshController.ensureCurrent()
                val loaded =
                    when (result) {
                        is AppResult.Success -> ThreadState(conversation, result.value, loading = false)
                        is AppResult.Failure ->
                            if (session.endsSession(
                                    result.error,
                                )
                            ) {
                                return@launch
                            } else {
                                refreshController.ensureCurrent()
                                (ui.value.thread ?: ThreadState(conversation)).copy(loading = false, failed = true)
                            }
                    }
                if (ui.value.thread
                        ?.conversation
                        ?.id == conversation.id
                ) {
                    ui.value = ui.value.copy(thread = loaded)
                }
            }
        }

        /** Cierra la conversación o el nuevo mensaje y vuelve a la bandeja. */
        fun close() {
            ui.value = ui.value.copy(thread = null, composing = null, input = "", sendFailed = false, sending = false)
            refresh()
        }

        fun compose(venueId: String? = null) {
            val current = ui.value.composing
            if (current != null) {
                ui.value = ui.value.copy(composing = current.copy(venueId = venueId))
                return
            }
            ui.value = ui.value.copy(composing = NewConversation(), thread = null, input = "", sending = false)
            refresh()
        }

        fun changeInput(text: String) {
            ui.value = ui.value.copy(input = text.take(MessageRules.MAX_LENGTH), sendFailed = false, blocked = false)
        }

        fun send() {
            val current = ui.value
            val text = MessageRules.clean(current.input) ?: return
            if (!current.canSend) return
            ui.value = current.copy(sending = true, sendFailed = false)
            viewModelScope.launch {
                val thread = current.thread
                if (thread != null) {
                    deliver(thread, text, current.input)
                } else {
                    val composing = requireNotNull(current.composing)
                    start(requireNotNull(composing.venueId), text, composing.target)
                }
            }
        }

        private suspend fun deliver(
            thread: ThreadState,
            text: String,
            originalInput: String,
        ) {
            when (val result = repository.send(thread.conversation.id, text)) {
                is AppResult.Success -> {
                    val current = ui.value
                    val active = current.thread?.takeIf { it.conversation.id == thread.conversation.id } ?: return
                    readVersion++
                    ui.value =
                        current.copy(
                            sending = false,
                            input = current.input.takeUnless { it == originalInput }.orEmpty(),
                            thread =
                                active.copy(
                                    messages = (active.messages + result.value).distinctBy { it.id },
                                ),
                        )
                    refresh()
                }
                is AppResult.Failure ->
                    if (ui.value.thread
                            ?.conversation
                            ?.id == thread.conversation.id
                    ) {
                        sendFailed(result.error)
                    }
            }
        }

        private suspend fun start(
            venueId: String,
            text: String,
            target: ConversationTarget,
        ) {
            when (val result = repository.start(venueId, text, target)) {
                is AppResult.Success -> {
                    ui.value = ui.value.copy(sending = false, input = "")
                    open(result.value)
                }
                is AppResult.Failure -> sendFailed(result.error)
            }
        }

        private suspend fun sendFailed(error: AppError) {
            if (session.endsSession(error)) return
            ui.value = ui.value.copy(sending = false, sendFailed = true, blocked = error == AppError.Forbidden)
        }
    }
