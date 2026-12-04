package mx.virgo.app.ui.ownervenues

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.ui.place.DEFAULT_MAP_CENTER
import mx.virgo.app.ui.place.PinMapPicker
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueStep

@Composable
internal fun VenueWizardRoute(
    key: String,
    venue: OwnerVenue?,
    viewModel: VenueWizardViewModel,
    onClose: (VenueWizardOutcome?) -> Unit,
) {
    LaunchedEffect(key) { viewModel.start(key, venue) }
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.outcome) { state.outcome?.let(onClose) }
    val actions =
        VenueWizardActions(
            onChange = viewModel::update,
            onGoTo = viewModel::goTo,
            onNext = viewModel::next,
            onSaveDraft = viewModel::saveAsDraft,
            onPublish = viewModel::publish,
            onCancel = { onClose(null) },
        )
    BackHandler {
        if (state.step == VenueStep.DETAILS) onClose(null) else viewModel.goTo(previous(state.step))
    }
    val search by viewModel.addressSearch.state.collectAsState()
    val place =
        VenuePlaceActions(
            search = search,
            onAddressTyped = viewModel::onAddressTyped,
            onPick = viewModel::pickAddress,
        )
    if (state.key == key) {
        val known = state.form.point
        CompositionLocalProvider(LocalVenueMedia provides { id -> VenueMediaSection(id, venue, known) }) {
            VenueWizardContent(state, actions, place, onPoint = viewModel::setPoint)
        }
    }
}

@Composable
internal fun VenueWizardContent(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
    place: VenuePlaceActions = VenuePlaceActions(),
    onPoint: ((GeoPoint) -> Unit)? = null,
) {
    // 051 RF-03: elegir una sugerencia abre el mapa para afinar el punto.
    var mapOpen by rememberSaveable { mutableStateOf(false) }
    val withMap =
        if (onPoint == null) {
            place
        } else {
            place.copy(
                onPick = { suggestion ->
                    place.onPick(suggestion)
                    mapOpen = true
                },
                onOpenMap = { mapOpen = true },
            )
        }
    VirGoPageBody {
        StepHeading(state.step)
        state.error?.let { ErrorBanner(message = stringResource(wizardErrorText(it))) }
        when (state.step) {
            VenueStep.DETAILS -> DetailsStep(state.form, state.fieldErrors, actions.onChange, withMap)
            VenueStep.CAPACITY_PRICE -> CapacityStep(state.form, state.fieldErrors, actions.onChange)
            VenueStep.REVIEW -> {
                // 051 RF-01: con el salón ya guardado, primero ubicación y fotos; luego el resumen.
                state.venueId?.let { id -> LocalVenueMedia.current?.invoke(id) }
                ReviewStep(state.form, actions.onGoTo)
            }
        }
        WizardActions(state, actions)
    }
    if (mapOpen && onPoint != null) {
        PinMapPicker(
            start = state.form.point ?: DEFAULT_MAP_CENTER,
            onConfirm = { point ->
                onPoint(point)
                mapOpen = false
            },
            onDismiss = { mapOpen = false },
        )
    }
}

@Composable
private fun StepHeading(step: VenueStep) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.venue_wizard_step, step.ordinal + 1),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text =
                stringResource(
                    when (step) {
                        VenueStep.DETAILS -> R.string.venue_wizard_step_details
                        VenueStep.CAPACITY_PRICE -> R.string.venue_wizard_step_capacity
                        VenueStep.REVIEW -> R.string.venue_wizard_step_review
                    },
                ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun WizardActions(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
) {
    val busy = state.busy
    if (state.step == VenueStep.REVIEW) {
        VirGoButton(
            onClick = actions.onPublish,
            enabled = !busy,
            text = stringResource(if (busy) R.string.venue_wizard_saving else R.string.venue_wizard_publish),
        )
        VirGoOutlinedButton(onClick = actions.onSaveDraft, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.venue_wizard_save_draft))
        }
    } else {
        VirGoButton(
            onClick = actions.onNext,
            enabled = !busy,
            text = stringResource(if (busy) R.string.venue_wizard_saving else R.string.venue_wizard_next),
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.step != VenueStep.DETAILS) {
            VirGoOutlinedButton(
                onClick = { actions.onGoTo(previous(state.step)) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.venue_wizard_back)) }
        }
        VirGoOutlinedButton(onClick = actions.onCancel, enabled = !busy, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.venue_wizard_cancel))
        }
    }
}

private fun previous(step: VenueStep): VenueStep = VenueStep.entries[maxOf(step.ordinal - 1, 0)]

private fun wizardErrorText(error: WizardError): Int =
    when (error) {
        WizardError.CHECK_FIELDS -> R.string.venue_error_check_fields
        WizardError.NETWORK -> R.string.venue_error_network
        WizardError.FORBIDDEN -> R.string.venue_error_forbidden
        WizardError.NOT_FOUND -> R.string.venue_error_not_found
        WizardError.SERVER -> R.string.venue_error_server
    }
