package mx.virgo.app.ui.place

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.AddressSearch
import mx.virgo.core.domain.AddressSuggestion

enum class AddressProblem {
    NO_RESULTS,
    UNAVAILABLE,
    FAILED,
}

/** Lo que se ve bajo el campo de dirección mientras se busca. */
data class AddressSearchUi(
    val suggestions: List<AddressSuggestion> = emptyList(),
    val searching: Boolean = false,
    val problem: AddressProblem? = null,
)

/**
 * `051` RF-02 y RNF-04: busca después de [debounceMillis] sin teclear y con al menos [MIN_QUERY] letras; cada
 * tecla cancela la búsqueda anterior.
 */
class AddressSearcher(
    private val scope: CoroutineScope,
    private val lookup: AddressLookup,
    private val debounceMillis: Long = DEBOUNCE_MILLIS,
) {
    private val ui = MutableStateFlow(AddressSearchUi())
    val state: StateFlow<AddressSearchUi> = ui.asStateFlow()
    private var job: Job? = null

    fun onQuery(query: String) {
        job?.cancel()
        if (query.trim().length < MIN_QUERY) {
            ui.value = AddressSearchUi()
            return
        }
        ui.value = AddressSearchUi(searching = true)
        job =
            scope.launch {
                delay(debounceMillis)
                ui.value =
                    when (val result = lookup.search(query)) {
                        is AddressSearch.Found ->
                            if (result.results.isEmpty()) {
                                AddressSearchUi(problem = AddressProblem.NO_RESULTS)
                            } else {
                                AddressSearchUi(suggestions = result.results)
                            }
                        AddressSearch.Unavailable -> AddressSearchUi(problem = AddressProblem.UNAVAILABLE)
                        AddressSearch.Failed -> AddressSearchUi(problem = AddressProblem.FAILED)
                    }
            }
    }

    fun clear() {
        job?.cancel()
        ui.value = AddressSearchUi()
    }

    companion object {
        const val MIN_QUERY = 5
        const val DEBOUNCE_MILLIS = 600L
    }
}

/** Sugerencias, carga o aviso bajo el campo de dirección. */
@Composable
fun AddressSuggestions(
    ui: AddressSearchUi,
    onPick: (AddressSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            ui.searching ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        stringResource(R.string.place_searching),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            ui.problem != null ->
                Text(
                    stringResource(
                        when (ui.problem) {
                            AddressProblem.NO_RESULTS -> R.string.place_no_results
                            AddressProblem.UNAVAILABLE -> R.string.place_unavailable
                            AddressProblem.FAILED -> R.string.place_failed
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            ui.suggestions.isNotEmpty() ->
                VirGoCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        ui.suggestions.forEachIndexed { index, suggestion ->
                            VirGoRow(
                                title = suggestion.line,
                                icon = Icons.Outlined.Place,
                                tone = VirGoTone.VIOLET,
                                standalone = false,
                                onClick = { onPick(suggestion) },
                            )
                            if (index < ui.suggestions.lastIndex) VirGoRowDivider()
                        }
                    }
                }
        }
    }
}
