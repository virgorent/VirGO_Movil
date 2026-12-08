@file:Suppress("MatchingDeclarationName")

package mx.virgo.app.ui.beta

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.ui.place.AddressSearchUi
import mx.virgo.app.ui.place.AddressSuggestions
import mx.virgo.core.designsystem.components.VirGoTextField
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.NearbyQuery

/** Acciones de «Cerca de mí» (`043`); la pantalla resuelve el permiso antes de [onNearMe]. */
data class NearbyActions(
    val onNearMe: () -> Unit = {},
    val onRadius: (Double) -> Unit = {},
    val onClear: () -> Unit = {},
    /** `051` RF-08 y RF-09. */
    val onSortNearest: () -> Unit = {},
    val onStartPointQuery: (String) -> Unit = {},
    val onPickStartPoint: (AddressSuggestion) -> Unit = {},
    val onClearStartPoint: () -> Unit = {},
)

@Composable
internal fun NearbySection(
    state: BetaCatalogState,
    actions: NearbyActions,
    onOpenVenue: ((String) -> Unit)?,
    startSearch: AddressSearchUi = AddressSearchUi(),
) {
    var choosingStart by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NearbyChips(state, actions, onChooseStart = { choosingStart = true })
        OriginLine(state)
        when (state.nearby) {
            NearbyStatus.LOCATING ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Hint(stringResource(R.string.nearby_locating))
                }
            NearbyStatus.UNAVAILABLE -> Hint(stringResource(R.string.nearby_unavailable))
            NearbyStatus.ACTIVE -> {
                val pins = remember(state.venues) { mapPins(state.venues) }
                if (pins.isNotEmpty() && !state.loading) {
                    val description = stringResource(R.string.nearby_map_description, pins.size)
                    LocalNearbyMap.current(
                        pins,
                        state.userLocation,
                        onOpenVenue,
                        Modifier
                            .fillMaxWidth()
                            .height(MAP_HEIGHT)
                            .clip(RoundedCornerShape(20.dp))
                            .semantics { contentDescription = description },
                    )
                }
            }
            NearbyStatus.OFF -> Unit
        }
    }
    if (choosingStart) {
        StartPointDialog(
            hasStartPoint = state.startPoint != null,
            search = startSearch,
            actions = actions,
            onDone = { choosingStart = false },
        )
    }
}

/** `051` RF-07: desde dónde se mide la distancia. */
@Composable
private fun OriginLine(state: BetaCatalogState) {
    if (state.origin == null) return
    val from = state.userLocation?.let { stringResource(R.string.distance_from_here) } ?: state.startPoint?.label
    from?.let { Hint(stringResource(R.string.distance_from_label, it)) }
}

/** `051` RF-09: el cliente escribe su colonia o una dirección como punto de partida. */
@Composable
private fun StartPointDialog(
    hasStartPoint: Boolean,
    search: AddressSearchUi,
    actions: NearbyActions,
    onDone: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.distance_start_point_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VirGoTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        actions.onStartPointQuery(it)
                    },
                    placeholder = stringResource(R.string.distance_start_point_hint),
                )
                AddressSuggestions(
                    search,
                    onPick = {
                        actions.onPickStartPoint(it)
                        onDone()
                    },
                )
                Hint(stringResource(R.string.distance_start_point_note))
            }
        },
        confirmButton = {
            if (hasStartPoint) {
                TextButton(onClick = {
                    actions.onClearStartPoint()
                    onDone()
                }) { Text(stringResource(R.string.distance_start_point_clear)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDone) { Text(stringResource(R.string.distance_start_point_cancel)) }
        },
    )
}

@Composable
private fun NearbyChips(
    state: BetaCatalogState,
    actions: NearbyActions,
    onChooseStart: () -> Unit,
) {
    val active = state.nearby == NearbyStatus.ACTIVE
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = active,
            onClick = { if (active) actions.onClear() else actions.onNearMe() },
            label = { Text(stringResource(R.string.nearby_toggle)) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
            modifier = Modifier.height(CHIP_HEIGHT),
        )
        if (state.origin != null) {
            FilterChip(
                selected = state.sortNearest,
                onClick = actions.onSortNearest,
                label = { Text(stringResource(R.string.distance_sort_nearest)) },
                modifier = Modifier.height(CHIP_HEIGHT),
            )
        }
        if (!active) {
            FilterChip(
                selected = state.startPoint != null,
                onClick = onChooseStart,
                label = { Text(state.startPoint?.label ?: stringResource(R.string.distance_start_point)) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.EditLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                modifier = Modifier.height(CHIP_HEIGHT),
            )
        }
        if (active) {
            NearbyQuery.RADIUS_OPTIONS_KM.forEach { radius ->
                FilterChip(
                    selected = state.radiusKm == radius,
                    onClick = { actions.onRadius(radius) },
                    label = { Text(stringResource(R.string.nearby_radius, radius.toInt())) },
                    modifier = Modifier.height(CHIP_HEIGHT),
                )
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val CHIP_HEIGHT = 48.dp
private val MAP_HEIGHT = 220.dp
