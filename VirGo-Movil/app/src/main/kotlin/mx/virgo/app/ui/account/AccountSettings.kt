package mx.virgo.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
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
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.session.endsSession
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.designsystem.components.VirGoTextField
import mx.virgo.core.domain.AccountRules
import mx.virgo.core.domain.BlockedUser
import mx.virgo.core.domain.SafetyRepository
import javax.inject.Inject

/** Diálogo abierto en «Tu cuenta» (`063` RF-05 a RF-07). */
enum class AccountDialog {
    PROFILE,
    PASSWORD,
    BLOCKED,
}

/** Mensaje bajo el diálogo; `null` si no hay. */
enum class AccountNotice {
    SAVED,
    NAME_INVALID,
    PHONE_INVALID,
    PASSWORD_WRONG,
    PASSWORD_INVALID,
    PASSWORD_LOCKED,
    FAILED,
}

data class AccountSettingsUiState(
    val dialog: AccountDialog? = null,
    val name: String = "",
    val phone: String = "",
    val currentPassword: String = "",
    val newPassword: String = "",
    val blocked: List<BlockedUser> = emptyList(),
    val busy: Boolean = false,
    val notice: AccountNotice? = null,
)

/**
 * Editar perfil, cambiar contraseña y ver bloqueos (`063`, backend `113`). Un setter por campo de los tres
 * diálogos; separarlos duplicaría el manejo de errores.
 */
@Suppress("TooManyFunctions")
@HiltViewModel
class AccountSettingsViewModel
    @Inject
    constructor(
        private val repository: SafetyRepository,
        private val session: SessionRepository,
    ) : ViewModel() {
        private val ui = MutableStateFlow(AccountSettingsUiState())
        val state: StateFlow<AccountSettingsUiState> = ui.asStateFlow()

        fun openProfile(
            name: String,
            phone: String?,
        ) {
            ui.value = AccountSettingsUiState(dialog = AccountDialog.PROFILE, name = name, phone = phone.orEmpty())
        }

        fun openPassword() {
            ui.value = AccountSettingsUiState(dialog = AccountDialog.PASSWORD)
        }

        fun openBlocked() {
            ui.value = AccountSettingsUiState(dialog = AccountDialog.BLOCKED, busy = true)
            viewModelScope.launch {
                when (val result = repository.blocked()) {
                    is AppResult.Success -> ui.value = ui.value.copy(blocked = result.value, busy = false)
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }

        fun close() {
            if (ui.value.busy && ui.value.dialog != AccountDialog.BLOCKED) return
            ui.value = AccountSettingsUiState()
        }

        fun name(value: String) = edit { copy(name = value.take(AccountRules.NAME_MAX + 1)) }

        fun phone(value: String) = edit { copy(phone = value.take(AccountRules.PHONE_MAX + 1)) }

        fun currentPassword(value: String) = edit { copy(currentPassword = value.take(AccountRules.PASSWORD_MAX + 1)) }

        fun newPassword(value: String) = edit { copy(newPassword = value.take(AccountRules.PASSWORD_MAX + 1)) }

        /** `063` RF-05: guarda nombre y teléfono; [onSaved] recarga el perfil. */
        fun saveProfile(onSaved: () -> Unit) {
            val current = ui.value
            if (current.busy) return
            val name = current.name.trim()
            val phone = current.phone.trim()
            val invalid =
                when {
                    name.isEmpty() || name.length > AccountRules.NAME_MAX -> AccountNotice.NAME_INVALID
                    phone.isEmpty() || phone.length > AccountRules.PHONE_MAX -> AccountNotice.PHONE_INVALID
                    else -> null
                }
            if (invalid != null) {
                ui.value = current.copy(notice = invalid)
                return
            }
            ui.value = current.copy(busy = true, notice = null)
            viewModelScope.launch {
                when (val result = repository.updateProfile(name, phone)) {
                    is AppResult.Success -> {
                        ui.value = AccountSettingsUiState(notice = AccountNotice.SAVED)
                        onSaved()
                    }
                    is AppResult.Failure -> {
                        val fields = (result.error as? AppError.Validation)?.fields.orEmpty()
                        when {
                            "name" in fields ->
                                ui.value =
                                    ui.value.copy(busy = false, notice = AccountNotice.NAME_INVALID)
                            "phone" in fields ->
                                ui.value =
                                    ui.value.copy(busy = false, notice = AccountNotice.PHONE_INVALID)
                            else -> fail(result.error)
                        }
                    }
                }
            }
        }

        /** `063` RF-06: el servidor cierra todas las sesiones; aquí se cierra la local con su aviso. */
        fun changePassword() {
            val current = ui.value
            if (current.busy) return
            val next = current.newPassword
            val problem =
                when {
                    current.currentPassword.isEmpty() -> AccountNotice.PASSWORD_WRONG
                    next.length !in AccountRules.PASSWORD_MIN..AccountRules.PASSWORD_MAX ||
                        next == current.currentPassword -> AccountNotice.PASSWORD_INVALID
                    else -> null
                }
            ui.value = current.copy(busy = problem == null, notice = problem)
            if (problem != null) return
            viewModelScope.launch {
                when (val result = repository.changePassword(current.currentPassword, next)) {
                    is AppResult.Success -> {
                        ui.value = AccountSettingsUiState()
                        session.invalidate(SessionEndReason.PASSWORD_CHANGED)
                    }
                    is AppResult.Failure -> {
                        val fields = (result.error as? AppError.Validation)?.fields.orEmpty()
                        val notice =
                            when {
                                result.error == AppError.RateLimited -> AccountNotice.PASSWORD_LOCKED
                                "currentPassword" in fields -> AccountNotice.PASSWORD_WRONG
                                "newPassword" in fields -> AccountNotice.PASSWORD_INVALID
                                else -> null
                            }
                        if (notice !=
                            null
                        ) {
                            ui.value = ui.value.copy(busy = false, notice = notice)
                        } else {
                            fail(result.error)
                        }
                    }
                }
            }
        }

        fun unblock(userId: String) {
            if (ui.value.busy) return
            ui.value = ui.value.copy(busy = true, notice = null)
            viewModelScope.launch {
                when (val result = repository.unblock(userId)) {
                    is AppResult.Success ->
                        ui.value =
                            ui.value.copy(busy = false, blocked = ui.value.blocked.filterNot { it.userId == userId })
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }

        private suspend fun fail(error: AppError) {
            if (session.endsSession(error)) return
            ui.value = ui.value.copy(busy = false, notice = AccountNotice.FAILED)
        }

        private fun edit(change: AccountSettingsUiState.() -> AccountSettingsUiState) {
            ui.value = ui.value.change().copy(notice = null)
        }
    }

/** «Tu cuenta» en Perfil: editar perfil, cambiar contraseña y personas bloqueadas. */
@Composable
internal fun AccountSettingsSection(
    name: String,
    phone: String?,
    onProfileSaved: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    VirGoSection(kicker = stringResource(R.string.account_settings)) {
        VirGoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                VirGoRow(
                    title = stringResource(R.string.account_edit_profile),
                    subtitle = stringResource(R.string.account_edit_profile_hint),
                    icon = Icons.Outlined.Edit,
                    standalone = false,
                    onClick = { viewModel.openProfile(name, phone) },
                )
                VirGoRowDivider()
                VirGoRow(
                    title = stringResource(R.string.account_change_password),
                    subtitle = stringResource(R.string.account_change_password_hint),
                    icon = Icons.Outlined.Lock,
                    standalone = false,
                    onClick = viewModel::openPassword,
                )
                VirGoRowDivider()
                VirGoRow(
                    title = stringResource(R.string.account_blocked),
                    subtitle = stringResource(R.string.account_blocked_hint),
                    icon = Icons.Outlined.Block,
                    standalone = false,
                    onClick = viewModel::openBlocked,
                )
            }
        }
        if (state.dialog == null && state.notice == AccountNotice.SAVED) NoticeText(AccountNotice.SAVED)
    }
    when (state.dialog) {
        AccountDialog.PROFILE -> ProfileDialog(state, viewModel, onProfileSaved)
        AccountDialog.PASSWORD -> PasswordDialog(state, viewModel)
        AccountDialog.BLOCKED -> BlockedDialog(state, viewModel)
        null -> Unit
    }
}

@Composable
private fun ProfileDialog(
    state: AccountSettingsUiState,
    viewModel: AccountSettingsViewModel,
    onSaved: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.account_edit_profile)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.account_name), style = MaterialTheme.typography.labelLarge)
                VirGoTextField(value = state.name, onValueChange = viewModel::name)
                Text(stringResource(R.string.account_phone_field), style = MaterialTheme.typography.labelLarge)
                VirGoTextField(
                    value = state.phone,
                    onValueChange = viewModel::phone,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                state.notice?.let { NoticeText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.saveProfile(onSaved) }, enabled = !state.busy) {
                Text(stringResource(R.string.account_save))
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
private fun PasswordDialog(
    state: AccountSettingsUiState,
    viewModel: AccountSettingsViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.account_change_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.account_change_password_hint), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.account_current_password), style = MaterialTheme.typography.labelLarge)
                VirGoTextField(
                    value = state.currentPassword,
                    onValueChange = viewModel::currentPassword,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Text(stringResource(R.string.account_new_password), style = MaterialTheme.typography.labelLarge)
                VirGoTextField(
                    value = state.newPassword,
                    onValueChange = viewModel::newPassword,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                state.notice?.let { NoticeText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::changePassword, enabled = !state.busy) {
                Text(stringResource(R.string.account_change_password))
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
private fun BlockedDialog(
    state: AccountSettingsUiState,
    viewModel: AccountSettingsViewModel,
) {
    AlertDialog(
        onDismissRequest = viewModel::close,
        title = { Text(stringResource(R.string.account_blocked)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!state.busy && state.blocked.isEmpty()) Text(stringResource(R.string.account_blocked_empty))
                state.blocked.forEach { person ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(person.name, Modifier.weight(1f))
                        TextButton(onClick = { viewModel.unblock(person.userId) }, enabled = !state.busy) {
                            Text(stringResource(R.string.account_unblock))
                        }
                    }
                }
                state.notice?.let { NoticeText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::close) { Text(stringResource(R.string.account_close)) }
        },
    )
}

@Composable
private fun NoticeText(notice: AccountNotice) {
    val text =
        when (notice) {
            AccountNotice.SAVED -> R.string.account_saved
            AccountNotice.NAME_INVALID -> R.string.account_name_invalid
            AccountNotice.PHONE_INVALID -> R.string.account_phone_invalid
            AccountNotice.PASSWORD_WRONG -> R.string.account_password_wrong
            AccountNotice.PASSWORD_INVALID -> R.string.account_password_invalid
            AccountNotice.PASSWORD_LOCKED -> R.string.account_password_locked
            AccountNotice.FAILED -> R.string.account_action_failed
        }
    Text(
        stringResource(text),
        color =
            if (notice ==
                AccountNotice.SAVED
            ) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
