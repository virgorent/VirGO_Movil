package mx.virgo.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.designsystem.components.VirGoTextField
import mx.virgo.core.domain.AccountRules
import mx.virgo.core.domain.MfaRules
import mx.virgo.core.domain.MfaSettingsRepository
import javax.inject.Inject

/** Diálogo abierto de la verificación en dos pasos (`066` RF-10 y RF-11). */
enum class MfaDialog {
    ENABLE,
    DISABLE,
}

enum class MfaNotice {
    ENABLED,
    DISABLED,
    CODE_INVALID,
    TOO_MANY_ATTEMPTS,
    WAIT,
    PASSWORD_WRONG,
    FAILED,
}

/** El código y la contraseña solo viven en memoria; [toString] no los muestra (`066` RF-07). */
class MfaSettingsUiState(
    val dialog: MfaDialog? = null,
    val code: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val notice: MfaNotice? = null,
) {
    fun copy(
        dialog: MfaDialog? = this.dialog,
        code: String = this.code,
        password: String = this.password,
        busy: Boolean = this.busy,
        notice: MfaNotice? = this.notice,
    ) = MfaSettingsUiState(dialog, code, password, busy, notice)

    override fun toString(): String = "MfaSettingsUiState(dialog=$dialog, busy=$busy, notice=$notice)"
}

/** `066` RF-08 a RF-12: activar con el código del correo y desactivar con la contraseña. */
@HiltViewModel
class MfaSettingsViewModel
    @Inject
    constructor(
        private val repository: MfaSettingsRepository,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(MfaSettingsUiState())
        val state: StateFlow<MfaSettingsUiState> = ui.asStateFlow()

        /** RF-10: manda el código al correo y abre el diálogo para escribirlo. */
        fun startEnable() {
            if (ui.value.busy) return
            ui.value = MfaSettingsUiState(busy = true)
            viewModelScope.launch {
                when (val result = repository.enable()) {
                    is AppResult.Success -> ui.value = MfaSettingsUiState(dialog = MfaDialog.ENABLE)
                    is AppResult.Failure ->
                        if (result.error == AppError.RateLimited) {
                            ui.value = MfaSettingsUiState(notice = MfaNotice.WAIT)
                        } else {
                            fail(result.error)
                        }
                }
            }
        }

        fun startDisable() {
            if (ui.value.busy) return
            ui.value = MfaSettingsUiState(dialog = MfaDialog.DISABLE)
        }

        fun code(value: String) = edit { copy(code = MfaRules.sanitize(value)) }

        fun password(value: String) = edit { copy(password = value.take(AccountRules.PASSWORD_MAX + 1)) }

        fun close() {
            if (ui.value.busy) return
            ui.value = MfaSettingsUiState()
        }

        /** RF-10: `204` activa; `400` código incorrecto; `429` al quinto fallo hay que pedir otro código. */
        fun confirm(onChanged: () -> Unit) {
            val current = ui.value
            if (current.busy || current.dialog != MfaDialog.ENABLE) return
            if (!MfaRules.complete(current.code)) {
                ui.value = current.copy(notice = MfaNotice.CODE_INVALID)
                return
            }
            ui.value = current.copy(busy = true, notice = null)
            viewModelScope.launch {
                when (val result = repository.confirm(current.code)) {
                    is AppResult.Success -> {
                        ui.value = MfaSettingsUiState(notice = MfaNotice.ENABLED)
                        onChanged()
                    }
                    is AppResult.Failure ->
                        when (result.error) {
                            is AppError.Validation ->
                                ui.value = ui.value.copy(busy = false, code = "", notice = MfaNotice.CODE_INVALID)
                            AppError.RateLimited -> ui.value = MfaSettingsUiState(notice = MfaNotice.TOO_MANY_ATTEMPTS)
                            else -> fail(result.error)
                        }
                }
            }
        }

        /** RF-11: `204` desactiva; `400` contraseña incorrecta. */
        fun disable(onChanged: () -> Unit) {
            val current = ui.value
            if (current.busy || current.dialog != MfaDialog.DISABLE) return
            if (current.password.isEmpty()) {
                ui.value = current.copy(notice = MfaNotice.PASSWORD_WRONG)
                return
            }
            ui.value = current.copy(busy = true, notice = null)
            viewModelScope.launch {
                when (val result = repository.disable(current.password)) {
                    is AppResult.Success -> {
                        ui.value = MfaSettingsUiState(notice = MfaNotice.DISABLED)
                        onChanged()
                    }
                    is AppResult.Failure ->
                        if (result.error is AppError.Validation) {
                            ui.value = ui.value.copy(busy = false, password = "", notice = MfaNotice.PASSWORD_WRONG)
                        } else {
                            fail(result.error)
                        }
                }
            }
        }

        private suspend fun fail(error: AppError) {
            if (session.endsSession(error)) return
            ui.value = ui.value.copy(busy = false, notice = MfaNotice.FAILED)
        }

        private fun edit(change: MfaSettingsUiState.() -> MfaSettingsUiState) {
            ui.value = ui.value.change().copy(notice = null)
        }
    }

/** `066` RF-08: «Verificación en dos pasos» en Perfil; solo se muestra si el backend la conoce (RF-09). */
@Composable
internal fun MfaSettingsSection(
    enabled: Boolean,
    onChanged: () -> Unit,
    viewModel: MfaSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    VirGoSection(kicker = stringResource(R.string.mfa_settings_section)) {
        VirGoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                VirGoRow(
                    title = stringResource(R.string.mfa_settings_title),
                    subtitle =
                        stringResource(
                            if (enabled) R.string.mfa_settings_on else R.string.mfa_settings_off,
                        ),
                    icon = Icons.Outlined.VerifiedUser,
                    standalone = false,
                    onClick =
                        if (state.busy) {
                            null
                        } else if (enabled) {
                            viewModel::startDisable
                        } else {
                            viewModel::startEnable
                        },
                )
            }
        }
        Text(
            stringResource(R.string.mfa_settings_explain),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.dialog == null) state.notice?.let { MfaNoticeText(it) }
    }
    when (state.dialog) {
        MfaDialog.ENABLE -> EnableDialog(state, viewModel, onChanged)
        MfaDialog.DISABLE -> DisableDialog(state, viewModel, onChanged)
        null -> Unit
    }
}

@Composable
private fun EnableDialog(
    state: MfaSettingsUiState,
    viewModel: MfaSettingsViewModel,
    onChanged: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.mfa_enable_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.mfa_enable_lead), style = MaterialTheme.typography.bodyMedium)
                VirGoTextField(
                    value = state.code,
                    onValueChange = viewModel::code,
                    modifier = Modifier.semantics { contentType = ContentType.SmsOtpCode },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
                state.notice?.let { MfaNoticeText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.confirm(onChanged) }, enabled = !state.busy) {
                Text(stringResource(R.string.mfa_enable_confirm))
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
private fun DisableDialog(
    state: MfaSettingsUiState,
    viewModel: MfaSettingsViewModel,
    onChanged: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.mfa_disable_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.mfa_disable_lead), style = MaterialTheme.typography.bodyMedium)
                VirGoTextField(
                    value = state.password,
                    onValueChange = viewModel::password,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                state.notice?.let { MfaNoticeText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.disable(onChanged) }, enabled = !state.busy) {
                Text(stringResource(R.string.mfa_disable_confirm))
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
private fun MfaNoticeText(notice: MfaNotice) {
    val text =
        when (notice) {
            MfaNotice.ENABLED -> R.string.mfa_settings_enabled
            MfaNotice.DISABLED -> R.string.mfa_settings_disabled
            MfaNotice.CODE_INVALID -> R.string.mfa_error_code
            MfaNotice.TOO_MANY_ATTEMPTS -> R.string.mfa_settings_attempts
            MfaNotice.WAIT -> R.string.mfa_error_resend
            MfaNotice.PASSWORD_WRONG -> R.string.account_password_wrong
            MfaNotice.FAILED -> R.string.account_action_failed
        }
    val ok = notice == MfaNotice.ENABLED || notice == MfaNotice.DISABLED
    Text(
        stringResource(text),
        color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
