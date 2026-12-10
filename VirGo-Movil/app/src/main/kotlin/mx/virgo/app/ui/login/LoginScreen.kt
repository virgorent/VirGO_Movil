package mx.virgo.app.ui.login

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import mx.virgo.app.R
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.auth.AuthHero
import mx.virgo.app.ui.auth.AuthSheet
import mx.virgo.app.ui.auth.AuthTextField
import mx.virgo.app.ui.auth.PasswordField
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.datastore.StoredSession
import mx.virgo.core.datastore.TokenStore
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.designsystem.theme.pageBackground
import mx.virgo.core.domain.AuthRepository
import mx.virgo.core.domain.LoginUseCase
import mx.virgo.core.domain.ValidateEmailUseCase
import mx.virgo.core.domain.ValidateLoginFormUseCase

private val SectionGap = 20.dp
private val FieldGap = 14.dp

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    onLoginClick: (String, String) -> Unit = { _, _ -> },
    onForgotPasswordClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    val errorText = loginErrorText(state)
    val mfa = state.mfa
    // `066`: el botón atrás del sistema regresa del código al formulario, no sale del login.
    BackHandler(enabled = mfa != null, onBack = viewModel::cancelMfa)

    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) onLoginClick(state.email, state.password)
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
            title = stringResource(if (mfa == null) R.string.login_title else R.string.mfa_title),
            body = stringResource(R.string.login_hero_body),
            onBack = if (mfa == null) onBackClick else viewModel::cancelMfa,
        )
        AuthSheet {
            if (mfa != null) {
                MfaCodeContent(
                    email = state.email,
                    step = mfa,
                    actions =
                        MfaActions(
                            onCodeChange = viewModel::onMfaCodeChange,
                            onVerify = viewModel::verifyMfa,
                            onResend = viewModel::resendMfa,
                            onCancel = viewModel::cancelMfa,
                        ),
                )
                return@AuthSheet
            }
            Column(verticalArrangement = Arrangement.spacedBy(SectionGap)) {
                LoginContent(
                    email = state.email,
                    onEmailChange = viewModel::onEmailChange,
                    password = state.password,
                    onPasswordChange = viewModel::onPasswordChange,
                    emailError = state.submitted && !state.emailValid,
                    passwordError = state.submitted && !state.passwordValid,
                    error = errorText,
                    loading = state.isLoading,
                    onSubmit = viewModel::submit,
                    onForgotPasswordClick = onForgotPasswordClick,
                )
                LoginFooter(onRegisterClick = onRegisterClick)
            }
        }
    }
}

/** Error del formulario, o por qué se regresó del paso del código (`066` RF-04). */
@Composable
private fun loginErrorText(state: LoginUiState): String? =
    state.error?.let { error ->
        stringResource(
            when (error) {
                AppError.Unauthorized -> R.string.login_error_generic
                AppError.Network -> R.string.login_error_network
                AppError.Timeout -> R.string.login_error_timeout
                else -> R.string.login_error_server
            },
        )
    } ?: state.mfaNotice?.let { stringResource(it.message()) }

@Composable
private fun LoginContent(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    emailError: Boolean,
    passwordError: Boolean,
    error: String?,
    loading: Boolean,
    onSubmit: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AuthTextField(
            value = email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            error = stringResource(R.string.error_email),
            showError = emailError,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
        )
        Spacer(modifier = Modifier.height(FieldGap))
        PasswordField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.field_password),
            error = stringResource(R.string.error_password_min),
            showError = passwordError,
            imeAction = ImeAction.Done,
        )
        ForgotPasswordAction(onClick = onForgotPasswordClick)
        if (error != null) {
            Spacer(modifier = Modifier.height(4.dp))
            LoginErrorText(error = error)
        }
        Spacer(modifier = Modifier.height(12.dp))
        VirGoButton(
            onClick = onSubmit,
            text = stringResource(R.string.login_submit),
            enabled = !loading,
        )
    }
}

@Composable
private fun ForgotPasswordAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        TextButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.login_forgot),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun LoginErrorText(
    error: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = error,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun LoginFooter(
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.register_no_account),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(
            onClick = onRegisterClick,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.register_switch_register),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@SuppressLint("ViewModelConstructorInComposable")
@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    VirGoTheme {
        LoginScreen(
            viewModel =
                LoginViewModel(
                    ValidateLoginFormUseCase(ValidateEmailUseCase()),
                    LoginUseCase(
                        object : AuthRepository {
                            override suspend fun login(
                                email: String,
                                password: String,
                                device: String?,
                            ) = AppResult.Failure(AppError.Unknown)

                            override suspend fun register(
                                name: String,
                                email: String,
                                phone: String,
                                password: String,
                                role: mx.virgo.core.domain.AccountRole,
                            ) = AppResult.Failure(AppError.Unknown)
                        },
                    ),
                    SessionRepository(PreviewTokenStore(), java.time.Clock.systemUTC()),
                ),
        )
    }
}

/** Preview explícitamente incapaz de persistir o autorizar una sesión. */
private class PreviewTokenStore : TokenStore {
    override val session: Flow<StoredSession?> = flowOf(null)
    override val token: Flow<String?> = flowOf(null)

    override suspend fun saveSession(session: StoredSession) = error("Preview storage unavailable")

    override suspend fun save(token: String) = error("Preview storage unavailable")

    override suspend fun clear() = error("Preview storage unavailable")
}
