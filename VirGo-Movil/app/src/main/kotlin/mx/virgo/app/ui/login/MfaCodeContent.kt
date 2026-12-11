package mx.virgo.app.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.ui.auth.AuthTextField
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.domain.MfaRules

/** `066` RF-03 y RF-04. */
enum class MfaError {
    CODE_INVALID,
    TOO_MANY_ATTEMPTS,
    EXPIRED,
    RESEND_LIMIT,
    NETWORK,
    FAILED,
}

/** Acciones del paso del código (`066` RF-01 a RF-05). */
internal class MfaActions(
    val onCodeChange: (String) -> Unit,
    val onVerify: () -> Unit,
    val onResend: () -> Unit,
    val onCancel: () -> Unit,
)

/** `066` RF-01 a RF-05 y RF-13: «Verifica que eres tú» con el código de 6 dígitos que llegó al correo. */
@Composable
internal fun MfaCodeContent(
    email: String,
    step: MfaStep,
    actions: MfaActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.mfa_lead, maskEmail(email)),
            style = MaterialTheme.typography.bodyLarge,
        )
        AuthTextField(
            value = step.code,
            onValueChange = actions.onCodeChange,
            label = stringResource(R.string.mfa_code_label),
            modifier = Modifier.semantics { contentType = ContentType.SmsOtpCode },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
        )
        Text(
            text = stringResource(R.string.mfa_code_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val message = mfaMessage(step)
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (step.error ==
                        null
                    ) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        VirGoButton(
            onClick = actions.onVerify,
            text = stringResource(R.string.mfa_verify),
            enabled = !step.busy && MfaRules.complete(step.code),
        )
        MfaLinks(step, actions)
    }
}

/** «Reenviar código» con cuenta regresiva (RF-05) y «Volver a iniciar sesión». */
@Composable
private fun MfaLinks(
    step: MfaStep,
    actions: MfaActions,
) {
    TextButton(
        onClick = actions.onResend,
        enabled = !step.busy && step.resendIn == 0,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(
            if (step.resendIn > 0) {
                stringResource(R.string.mfa_resend_in, step.resendIn)
            } else {
                stringResource(R.string.mfa_resend)
            },
        )
    }
    TextButton(
        onClick = actions.onCancel,
        enabled = !step.busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(stringResource(R.string.mfa_back)) }
}

@Composable
private fun mfaMessage(step: MfaStep): String? =
    when (step.error) {
        null -> if (step.resent) stringResource(R.string.mfa_resent) else null
        else -> stringResource(step.error.message())
    }

/** Texto de cada [MfaError]; también se usa al regresar al formulario (RF-04). */
internal fun MfaError.message(): Int =
    when (this) {
        MfaError.CODE_INVALID -> R.string.mfa_error_code
        MfaError.TOO_MANY_ATTEMPTS -> R.string.mfa_error_attempts
        MfaError.EXPIRED -> R.string.mfa_error_expired
        MfaError.RESEND_LIMIT -> R.string.mfa_error_resend
        MfaError.NETWORK -> R.string.login_error_network
        MfaError.FAILED -> R.string.login_error_server
    }

/** `066` RF-01: `cesar@gmail.com` → `ce•••@gmail.com`. */
internal fun maskEmail(email: String): String {
    val at = email.indexOf('@')
    if (at <= 0) return email
    val visible = email.take(minOf(VISIBLE_CHARS, at))
    return visible + "•••" + email.substring(at)
}

private const val VISIBLE_CHARS = 2
