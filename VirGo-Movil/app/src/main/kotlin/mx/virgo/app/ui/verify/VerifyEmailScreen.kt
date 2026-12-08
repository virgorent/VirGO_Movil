@file:Suppress("MatchingDeclarationName")

package mx.virgo.app.ui.verify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.ui.auth.AuthTextField
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.theme.pageBackground
import mx.virgo.core.domain.CODE_MINUTES

/** Acciones de la pantalla; `onLater` es `null` cuando no se ofrece «Hacerlo después». */
data class VerifyEmailActions(
    val onBack: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onLater: (() -> Unit)? = null,
)

/** Cómo se abrió la pantalla: después del registro pregunta primero; desde Perfil pide el código. */
enum class VerifyEntry { AFTER_REGISTER, FROM_PROFILE }

/** `045`: «Verifica tu correo», después del registro o desde Perfil. */
@Composable
fun VerifyEmailScreen(
    email: String,
    actions: VerifyEmailActions,
    modifier: Modifier = Modifier,
    entry: VerifyEntry = VerifyEntry.AFTER_REGISTER,
    viewModel: VerifyEmailViewModel = hiltViewModel(),
) {
    LaunchedEffect(email) { viewModel.start(email, requestCode = entry == VerifyEntry.FROM_PROFILE) }
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.verified) { if (state.verified) actions.onDone() }
    var asking by rememberSaveable { mutableStateOf(entry == VerifyEntry.AFTER_REGISTER && actions.onLater != null) }
    VerifyEmailContent(state, actions, viewModel::onCodeChange, viewModel::verify, viewModel::resend, modifier)
    if (asking) {
        VerifyNowDialog(state.email, onNow = { asking = false }, onLater = { actions.onLater?.invoke() })
    }
}

/** Después del registro: el código ya se mandó; la persona decide si lo escribe ahora o después desde Perfil. */
@Composable
private fun VerifyNowDialog(
    email: String,
    onNow: () -> Unit,
    onLater: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onNow,
        title = { Text(stringResource(R.string.verify_ask_title)) },
        text = { Text(stringResource(R.string.verify_ask_body, email)) },
        confirmButton = { TextButton(onClick = onNow) { Text(stringResource(R.string.verify_ask_now)) } },
        dismissButton = { TextButton(onClick = onLater) { Text(stringResource(R.string.verify_later)) } },
    )
}

@Suppress("LongParameterList")
@Composable
internal fun VerifyEmailContent(
    state: VerifyEmailUiState,
    actions: VerifyEmailActions,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(pageBackground())
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        IconButton(onClick = actions.onBack, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.verify_back))
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.verify_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(if (state.codeSent) R.string.verify_lead else R.string.verify_lead_unsent, state.email),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            AuthTextField(
                value = state.code,
                onValueChange = onCodeChange,
                label = stringResource(R.string.field_code),
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.recover_code_hint, CODE_MINUTES),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            VerifyMessage(state)
            Spacer(Modifier.height(20.dp))
            VirGoButton(
                onClick = onVerify,
                enabled = state.canVerify,
                text = stringResource(if (state.verifying) R.string.verify_checking else R.string.verify_action),
            )
            TextButton(
                onClick = onResend,
                enabled = !state.resending,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(if (state.resending) R.string.verify_sending else R.string.recover_resend))
            }
            actions.onLater?.let { later ->
                TextButton(onClick = later, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.verify_later), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun VerifyMessage(state: VerifyEmailUiState) {
    val (text, isError) =
        when (state.problem) {
            VerifyProblem.WRONG_CODE -> stringResource(R.string.recover_error_wrong_code) to true
            VerifyProblem.NETWORK -> stringResource(R.string.verify_error_network) to true
            VerifyProblem.SERVER -> stringResource(R.string.verify_error_server) to true
            VerifyProblem.RESEND_UNAVAILABLE -> stringResource(R.string.verify_resend_unavailable) to true
            null -> if (state.resent) stringResource(R.string.verify_resent, state.email) to false else return
        }
    Spacer(Modifier.height(14.dp))
    Text(
        text,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
}
