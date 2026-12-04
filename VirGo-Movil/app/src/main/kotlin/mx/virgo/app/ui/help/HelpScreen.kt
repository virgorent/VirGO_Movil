package mx.virgo.app.ui.help

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.domain.ContactMessage

/** `047`: preguntas frecuentes locales y formulario de contacto. */
@Composable
fun HelpCenter(
    name: String,
    email: String,
    viewModel: HelpViewModel = hiltViewModel(),
) {
    LaunchedEffect(name, email) { viewModel.prefill(name, email) }
    val state by viewModel.state.collectAsState()
    HelpContent(
        state,
        HelpActions(viewModel::onName, viewModel::onEmail, viewModel::onMessage, viewModel::send),
    )
}

internal data class HelpActions(
    val onName: (String) -> Unit = {},
    val onEmail: (String) -> Unit = {},
    val onMessage: (String) -> Unit = {},
    val onSend: () -> Unit = {},
)

@Composable
internal fun HelpContent(
    state: HelpUiState,
    actions: HelpActions,
) {
    VirGoPageBody {
        VirGoSection(title = stringResource(R.string.help_faq_title)) {
            FaqList(stringArrayResource(R.array.help_questions), stringArrayResource(R.array.help_answers))
        }
        VirGoSection(title = stringResource(R.string.help_contact_title)) {
            ContactForm(state, actions)
        }
    }
}

@Composable
private fun FaqList(
    questions: Array<String>,
    answers: Array<String>,
) {
    var open by rememberSaveable { mutableStateOf(-1) }
    VirGoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp).animateContentSize()) {
            questions.forEachIndexed { index, question ->
                if (index > 0) VirGoRowDivider()
                val expanded = open == index
                VirGoRow(
                    title = question,
                    subtitle = answers.getOrNull(index)?.takeIf { expanded },
                    icon = Icons.Outlined.HelpOutline,
                    standalone = false,
                    subtitleMaxLines = Int.MAX_VALUE,
                    onClick = { open = if (expanded) -1 else index },
                    trailing = {
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                    },
                )
            }
        }
    }
}

@Composable
private fun ContactForm(
    state: HelpUiState,
    actions: HelpActions,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.help_contact_lead),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = state.name,
            onValueChange = actions.onName,
            label = { Text(stringResource(R.string.help_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        OutlinedTextField(
            value = state.email,
            onValueChange = actions.onEmail,
            label = { Text(stringResource(R.string.help_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        OutlinedTextField(
            value = state.message,
            onValueChange = actions.onMessage,
            label = { Text(stringResource(R.string.help_message)) },
            supportingText = {
                Text(
                    stringResource(
                        R.string.help_message_count,
                        state.message.trim().length,
                        ContactMessage.MESSAGE_MAX,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).padding(top = 8.dp),
        )
        val feedback =
            when {
                state.sent -> stringResource(R.string.help_sent)
                state.problem != null -> stringResource(state.problem.message())
                else -> null
            }
        feedback?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = if (state.sent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        VirGoButton(
            onClick = actions.onSend,
            enabled = state.canSend,
            text = stringResource(if (state.sending) R.string.help_sending else R.string.help_send),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

private fun HelpProblem.message(): Int =
    when (this) {
        HelpProblem.UNAVAILABLE -> R.string.help_unavailable
        HelpProblem.NETWORK -> R.string.help_network
        HelpProblem.INVALID -> R.string.help_invalid
        HelpProblem.RATE_LIMITED -> R.string.help_rate_limited
        HelpProblem.SERVER -> R.string.tools_error
    }
