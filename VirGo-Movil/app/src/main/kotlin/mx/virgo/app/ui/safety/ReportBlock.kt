package mx.virgo.app.ui.safety

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.R
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.endsSession
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.components.VirGoTextField
import mx.virgo.core.domain.AccountRules
import mx.virgo.core.domain.ReportReason
import mx.virgo.core.domain.ReportTarget
import mx.virgo.core.domain.SafetyRepository
import javax.inject.Inject

/**
 * La app pone aquí [ReportBlockActions]; en pruebas y vistas previas es `null` y no se muestra nada, así el
 * contenido se prueba sin Hilt (`063`).
 */
val LocalSafetyActions = staticCompositionLocalOf<(@Composable (SafetySubject) -> Unit)?> { null }

/** Qué se puede denunciar o bloquear desde una pantalla (`063` RF-01 a RF-04). */
data class SafetySubject(
    val target: ReportTarget,
    val targetId: String,
    /** Persona a bloquear; `null` si la pantalla no ofrece bloquear. */
    val blockUserId: String? = null,
)

enum class SafetyDialog {
    REPORT,
    BLOCK,
}

enum class SafetyResult {
    REPORTED,
    BLOCKED,
    FAILED,
}

data class SafetyUiState(
    val dialog: SafetyDialog? = null,
    val reason: ReportReason? = null,
    val details: String = "",
    val busy: Boolean = false,
    val result: SafetyResult? = null,
)

@HiltViewModel
class SafetyViewModel
    @Inject
    constructor(
        private val repository: SafetyRepository,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(SafetyUiState())
        val state: StateFlow<SafetyUiState> = ui.asStateFlow()

        fun open(dialog: SafetyDialog) {
            if (ui.value.busy) return
            ui.value = SafetyUiState(dialog = dialog)
        }

        fun close() {
            if (!ui.value.busy) ui.value = ui.value.copy(dialog = null)
        }

        fun reason(reason: ReportReason) {
            ui.value = ui.value.copy(reason = reason)
        }

        fun details(text: String) {
            ui.value = ui.value.copy(details = text.take(AccountRules.REPORT_DETAILS_MAX))
        }

        fun report(subject: SafetySubject) {
            val current = ui.value
            val reason = current.reason ?: return
            if (current.busy) return
            run(SafetyResult.REPORTED) { repository.report(subject.target, subject.targetId, reason, current.details) }
        }

        /** `063` RF-03: bloquear no denuncia; solo impide los mensajes entre los dos. */
        fun block(subject: SafetySubject) {
            val userId = subject.blockUserId ?: return
            if (ui.value.busy) return
            run(SafetyResult.BLOCKED) { repository.block(userId) }
        }

        private fun run(
            success: SafetyResult,
            call: suspend () -> AppResult<Unit>,
        ) {
            ui.value = ui.value.copy(busy = true)
            viewModelScope.launch {
                when (val result = call()) {
                    is AppResult.Success -> ui.value = SafetyUiState(result = success)
                    is AppResult.Failure -> {
                        if (session.endsSession(result.error)) return@launch
                        ui.value = ui.value.copy(busy = false, dialog = null, result = SafetyResult.FAILED)
                    }
                }
            }
        }
    }

/**
 * Botones «Denunciar» y, si hay persona, «Bloquear», con sus diálogos (`063`). [key] separa el estado cuando la
 * misma pantalla muestra varios objetivos (p. ej. una reseña por fila).
 */
@Composable
fun ReportBlockActions(
    subject: SafetySubject,
    modifier: Modifier = Modifier,
    viewModel: SafetyViewModel = hiltViewModel(key = "safety-${subject.target.wire}-${subject.targetId}"),
) {
    val state by viewModel.state.collectAsState()
    Column(modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { viewModel.open(SafetyDialog.REPORT) }) {
                Text(stringResource(R.string.safety_report), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (subject.blockUserId != null) {
                TextButton(onClick = { viewModel.open(SafetyDialog.BLOCK) }) {
                    Text(stringResource(R.string.safety_block), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        state.result?.let { result ->
            Text(
                stringResource(
                    when (result) {
                        SafetyResult.REPORTED -> R.string.safety_reported
                        SafetyResult.BLOCKED -> R.string.safety_blocked
                        SafetyResult.FAILED -> R.string.safety_failed
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (result ==
                        SafetyResult.FAILED
                    ) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    when (state.dialog) {
        SafetyDialog.REPORT -> ReportDialog(state, subject, viewModel)
        SafetyDialog.BLOCK -> BlockDialog(state, subject, viewModel)
        null -> Unit
    }
}

@Composable
private fun ReportDialog(
    state: SafetyUiState,
    subject: SafetySubject,
    viewModel: SafetyViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.safety_report_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ReportReason.entries.forEach { reason ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = state.reason == reason,
                                onClick = { viewModel.reason(reason) },
                                role = Role.RadioButton,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = state.reason == reason, onClick = null)
                        Text(stringResource(reason.label()))
                    }
                }
                VirGoTextField(
                    value = state.details,
                    onValueChange = viewModel::details,
                    placeholder = stringResource(R.string.safety_details),
                    singleLine = false,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.report(subject) }, enabled = !state.busy && state.reason != null) {
                Text(stringResource(R.string.safety_send))
            }
        },
        dismissButton = {
            TextButton(
                onClick = viewModel::close,
                enabled = !state.busy,
            ) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

@Composable
private fun BlockDialog(
    state: SafetyUiState,
    subject: SafetySubject,
    viewModel: SafetyViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.safety_block_title)) },
        text = { Text(stringResource(R.string.safety_block_body)) },
        confirmButton = {
            TextButton(onClick = { viewModel.block(subject) }, enabled = !state.busy) {
                Text(stringResource(R.string.safety_block), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = viewModel::close,
                enabled = !state.busy,
            ) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

private fun ReportReason.label(): Int =
    when (this) {
        ReportReason.SPAM -> R.string.safety_reason_spam
        ReportReason.INAPPROPRIATE -> R.string.safety_reason_inappropriate
        ReportReason.HARASSMENT -> R.string.safety_reason_harassment
        ReportReason.FRAUD -> R.string.safety_reason_fraud
        ReportReason.OTHER -> R.string.safety_reason_other
    }
