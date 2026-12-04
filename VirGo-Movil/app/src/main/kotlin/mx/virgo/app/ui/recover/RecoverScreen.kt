package mx.virgo.app.ui.recover

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import mx.virgo.app.LocalSnackbarHost
import mx.virgo.app.R
import mx.virgo.app.ui.auth.AuthHero
import mx.virgo.app.ui.auth.AuthSheet
import mx.virgo.app.ui.auth.AuthTextField
import mx.virgo.app.ui.auth.PasswordField
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.designsystem.theme.pageBackground
import mx.virgo.core.domain.CODE_MINUTES
import mx.virgo.core.domain.ForgotPasswordUseCase
import mx.virgo.core.domain.RecoveryError
import mx.virgo.core.domain.RecoveryRepository
import mx.virgo.core.domain.ResetPasswordUseCase
import mx.virgo.core.domain.ValidateEmailUseCase
import mx.virgo.core.domain.ValidateRecoveryUseCase

private val SectionGap = 20.dp
private val FieldGap = 14.dp

/**
 * 004: «¿Olvidaste tu contraseña?». Paso 1 pide el correo y el servidor manda un código de 6 dígitos;
 * paso 2 recibe el código y la contraseña nueva. Al terminar vuelve al login (T405).
 */
@Composable
fun RecoverScreen(
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
    onBackClick: () -> Unit = {},
    viewModel: RecoverViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val sentMessage = stringResource(R.string.recover_sent, state.email.trim())
    val successTitle = stringResource(R.string.recover_success_title)
    val successBody = stringResource(R.string.recover_success_body)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                RecoverEvent.Sent -> scope.launch { snackbarHost.showSnackbar(sentMessage) }
                RecoverEvent.Done -> {
                    scope.launch { snackbarHost.showSnackbar("$successTitle — $successBody") }
                    onDone()
                }
            }
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(pageBackground())
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        AuthHero(
            title = stringResource(if (state.codeSent) R.string.recover_title_step2 else R.string.recover_title),
            body =
                if (state.codeSent) {
                    stringResource(R.string.recover_code_lead, state.email.trim())
                } else {
                    stringResource(R.string.recover_lead)
                },
            onBack = onBackClick,
            showLogo = false,
            steps = (if (state.codeSent) 2 else 1) to 2,
        )
        AuthSheet {
            if (!state.codeSent) {
                RecoverEmailStep(state, viewModel)
            } else {
                RecoverCodeStep(state, viewModel)
            }
        }
    }
}

@Composable
private fun RecoverEmailStep(
    state: RecoverUiState,
    viewModel: RecoverViewModel,
) {
    AuthTextField(
        value = state.email,
        onValueChange = viewModel::onEmailChange,
        label = stringResource(R.string.field_email),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
            ),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.recover_code_hint, CODE_MINUTES),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    RecoverErrorText(state.stepError)
    Spacer(modifier = Modifier.height(SectionGap))
    VirGoButton(
        onClick = viewModel::sendCode,
        enabled = state.emailValid && !state.sending,
        text = stringResource(if (state.sending) R.string.recover_sending else R.string.recover_send),
    )
}

@Composable
private fun RecoverCodeStep(
    state: RecoverUiState,
    viewModel: RecoverViewModel,
) {
    AuthTextField(
        value = state.code,
        onValueChange = viewModel::onCodeChange,
        label = stringResource(R.string.field_code),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Next,
            ),
    )
    Spacer(modifier = Modifier.height(FieldGap))
    PasswordField(
        value = state.password,
        onValueChange = viewModel::onPasswordChange,
        label = stringResource(R.string.field_new_password),
        imeAction = ImeAction.Next,
    )
    Spacer(modifier = Modifier.height(FieldGap))
    PasswordField(
        value = state.confirm,
        onValueChange = viewModel::onConfirmChange,
        label = stringResource(R.string.field_confirm_password),
        imeAction = ImeAction.Done,
    )
    RecoverErrorText(state.stepError)
    TextButton(
        onClick = viewModel::sendCode,
        enabled = !state.sending,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(
            text = stringResource(R.string.recover_resend),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    VirGoButton(
        onClick = viewModel::save,
        enabled = !state.saving,
        text = stringResource(if (state.saving) R.string.recover_saving else R.string.recover_save),
    )
}

@Composable
private fun RecoverErrorText(error: RecoveryError?) {
    val text =
        when (error) {
            RecoveryError.EXPIRED -> stringResource(R.string.recover_error_expired)
            RecoveryError.WRONG_CODE -> stringResource(R.string.recover_error_wrong_code)
            RecoveryError.SHORT_PASSWORD -> stringResource(R.string.recover_error_password)
            RecoveryError.MISMATCH -> stringResource(R.string.recover_error_mismatch)
            RecoveryError.NETWORK -> stringResource(R.string.recover_error_network)
            RecoveryError.RATE_LIMITED -> stringResource(R.string.recover_error_rate)
            RecoveryError.SERVER -> stringResource(R.string.recover_error_server)
            null -> return
        }
    Spacer(modifier = Modifier.height(FieldGap))
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

private object PreviewRecoveryRepository : RecoveryRepository {
    override suspend fun forgotPassword(email: String): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun resetPassword(
        email: String,
        code: String,
        password: String,
    ): AppResult<Unit> = AppResult.Success(Unit)
}

@SuppressLint("ViewModelConstructorInComposable")
@Preview(showBackground = true)
@Composable
fun RecoverScreenPreview() {
    VirGoTheme {
        RecoverScreen(
            viewModel =
                RecoverViewModel(
                    ValidateEmailUseCase(),
                    ForgotPasswordUseCase(PreviewRecoveryRepository),
                    ResetPasswordUseCase(PreviewRecoveryRepository),
                    ValidateRecoveryUseCase(),
                ),
        )
    }
}
