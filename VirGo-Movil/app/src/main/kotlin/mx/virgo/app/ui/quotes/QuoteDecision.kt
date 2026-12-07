package mx.virgo.app.ui.quotes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.domain.Quote

/** `050`: aceptar o rechazar una cotización respondida; rechazar pide confirmación. */
@Composable
internal fun QuoteDecision(
    quote: Quote,
    detail: QuoteDetailState,
    onDecide: (Quote, Boolean) -> Unit,
) {
    var confirmReject by rememberSaveable(quote.id) { mutableStateOf(false) }
    VirGoOutlinedButton(
        onClick = { onDecide(quote, true) },
        enabled = !detail.deciding,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (detail.deciding) R.string.quote_deciding else R.string.quote_accept))
    }
    TextButton(onClick = { confirmReject = true }, enabled = !detail.deciding, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.quote_reject), color = MaterialTheme.colorScheme.error)
    }
    if (detail.decideFailed) {
        Text(
            stringResource(R.string.quote_decide_failed),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (confirmReject) {
        AlertDialog(
            onDismissRequest = { confirmReject = false },
            title = { Text(stringResource(R.string.quote_reject_title)) },
            text = { Text(stringResource(R.string.quote_reject_text, quote.venueName)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReject = false
                    onDecide(quote, false)
                }) { Text(stringResource(R.string.quote_reject)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReject = false }) { Text(stringResource(R.string.quote_reject_keep)) }
            },
        )
    }
}
