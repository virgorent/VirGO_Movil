package mx.virgo.app.ui.ownervenues

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.components.VirGoSection
import mx.virgo.core.designsystem.theme.VirGoTone

/**
 * `057` RF-01 y RF-03: «Estado del salón» al final de «Editar salón». Pausar solo aparece si está
 * publicado; un salón pausado se vuelve a publicar con el botón «Publicar» que ya tiene la pantalla.
 */
@Composable
internal fun VenueStateSection(
    name: String,
    published: Boolean,
    state: VenueStateUiState,
    actions: VenueStateActions,
) {
    VirGoSection(title = stringResource(R.string.venue_state_title)) {
        state.error?.let { ErrorBanner(message = errorText(it, state.refusal)) }
        VirGoCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                if (published) {
                    VirGoRow(
                        title = stringResource(R.string.venue_state_pause),
                        subtitle = stringResource(R.string.venue_state_pause_hint),
                        icon = Icons.Outlined.PauseCircle,
                        tone = VirGoTone.AMBER,
                        standalone = false,
                        onClick = { actions.onAsk(VenueStateAction.PAUSE) }.takeUnless { state.busy },
                    )
                    VirGoRowDivider()
                }
                VirGoRow(
                    title = stringResource(R.string.venue_state_delete),
                    subtitle = stringResource(R.string.venue_state_delete_hint),
                    icon = Icons.Outlined.DeleteOutline,
                    tone = VirGoTone.RED,
                    standalone = false,
                    onClick = { actions.onAsk(VenueStateAction.DELETE) }.takeUnless { state.busy },
                )
            }
        }
    }
    state.asking?.let { VenueStateDialog(it, name, state.busy, actions) }
}

/** RF-02 y RF-04: confirmación; «Volver» es la salida segura y eliminar dice que no se deshace. */
@Composable
private fun VenueStateDialog(
    action: VenueStateAction,
    name: String,
    busy: Boolean,
    actions: VenueStateActions,
) {
    val deleting = action == VenueStateAction.DELETE
    AlertDialog(
        onDismissRequest = { if (!busy) actions.onAsk(null) },
        title = {
            Text(
                stringResource(
                    if (deleting) R.string.venue_state_delete_title else R.string.venue_state_pause_title,
                    name,
                ),
            )
        },
        text = {
            Text(stringResource(if (deleting) R.string.venue_state_delete_body else R.string.venue_state_pause_body))
        },
        confirmButton = {
            TextButton(onClick = actions.onConfirm, enabled = !busy) {
                Text(
                    stringResource(
                        when {
                            busy -> R.string.venue_state_saving
                            deleting -> R.string.venue_state_yes_delete
                            else -> R.string.venue_state_yes_pause
                        },
                    ),
                    color = if (deleting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { actions.onAsk(null) }, enabled = !busy) {
                Text(stringResource(R.string.venue_state_back))
            }
        },
    )
}

@Composable
private fun errorText(
    error: VenueStateError,
    refusal: String?,
): String =
    when (error) {
        VenueStateError.ACTIVE_BOOKINGS -> refusal ?: stringResource(R.string.venue_state_error_bookings)
        VenueStateError.GONE -> stringResource(R.string.venue_state_error_gone)
        VenueStateError.UNAVAILABLE -> stringResource(R.string.venue_state_error_unavailable)
        VenueStateError.NETWORK -> stringResource(R.string.venue_error_network)
        VenueStateError.FAILED -> stringResource(R.string.venue_state_error_failed)
    }
