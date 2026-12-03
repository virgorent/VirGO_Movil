package mx.virgo.app.ui.notices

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
import mx.virgo.core.domain.Notice
import mx.virgo.core.domain.NoticesRepository
import javax.inject.Inject

enum class NoticesStatus {
    LOADING,
    READY,
    UNAVAILABLE,
    FAILED,
}

data class NoticesUiState(
    val status: NoticesStatus = NoticesStatus.LOADING,
    val notices: List<Notice> = emptyList(),
) {
    val unread: Int get() = notices.count { !it.isRead }
}

/** `046`: lista de avisos; abrir uno lo marca leído (`091`) y «Marcar todo» usa `092`. */
@HiltViewModel
class NoticesViewModel
    @Inject
    constructor(
        private val repository: NoticesRepository,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(NoticesUiState())
        val state: StateFlow<NoticesUiState> = ui.asStateFlow()

        init {
            refresh()
        }

        fun refresh() {
            ui.value = ui.value.copy(status = NoticesStatus.LOADING)
            viewModelScope.launch {
                ui.value =
                    when (val result = repository.getNotices()) {
                        is AppResult.Success ->
                            NoticesUiState(NoticesStatus.READY, result.value.sortedByDescending { it.createdAt })
                        is AppResult.Failure -> {
                            if (session.endsSession(result.error)) return@launch
                            val status =
                                if (result.error ==
                                    AppError.NotFound
                                ) {
                                    NoticesStatus.UNAVAILABLE
                                } else {
                                    NoticesStatus.FAILED
                                }
                            ui.value.copy(status = status)
                        }
                    }
            }
        }

        /** Se marca leído en pantalla aunque el servidor falle: el aviso ya se abrió. */
        fun open(notice: Notice) {
            if (notice.isRead) return
            markLocally { it.id == notice.id }
            viewModelScope.launch { repository.markRead(notice.id) }
        }

        fun markAllRead() {
            if (ui.value.unread == 0) return
            markLocally { true }
            viewModelScope.launch { repository.markAllRead() }
        }

        private fun markLocally(match: (Notice) -> Boolean) {
            ui.value = ui.value.copy(notices = ui.value.notices.map { if (match(it)) it.copy(isRead = true) else it })
        }
    }
