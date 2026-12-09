package mx.virgo.app.ui.ownervenues

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.ui.media.rememberCheckedImagePicker
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.clearFocusOnTap
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueStep

/** `052`: el alta y la edición ocupan toda la pantalla, sin la barra de pestañas, como en Airbnb. */
@Composable
internal fun VenueWizardRoute(
    key: String,
    venue: OwnerVenue?,
    viewModel: VenueWizardViewModel,
    onClose: (VenueWizardOutcome?) -> Unit,
    stateViewModel: VenueStateViewModel = hiltViewModel(),
) {
    LaunchedEffect(key) {
        viewModel.start(key, venue)
        stateViewModel.reset()
    }
    val state by viewModel.state.collectAsState()
    val venueState by stateViewModel.state.collectAsState()
    LaunchedEffect(state.outcome) { state.outcome?.let(onClose) }
    LaunchedEffect(venueState.done) { venueState.done?.let(onClose) }
    val search by viewModel.addressSearch.state.collectAsState()
    val pickImage = rememberCheckedImagePicker(viewModel::addPhoto)
    // Sin permiso, `LocationProvider` devuelve `null` y la pantalla lo explica.
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            viewModel.useMyLocation()
        }
    val close = { onClose(if (state.edited) VenueWizardOutcome.SAVED else null) }
    val actions =
        VenueWizardActions(
            onChange = viewModel::update,
            onGoTo = viewModel::goTo,
            onNext = viewModel::next,
            onBack = viewModel::back,
            onSaveDraft = viewModel::saveAsDraft,
            onPublish = viewModel::publish,
            onCancel = close,
            onOpenSection = viewModel::openSection,
        )
    val place =
        VenuePlaceActions(
            search = search,
            onSearch = viewModel::onSearchTyped,
            onPick = viewModel::pickAddress,
            onUseMyLocation = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onMapMoved = viewModel::onMapMoved,
        )
    val photos = VenuePhotoActions(pickImage, viewModel::removePhoto, viewModel::makeCover)
    Dialog(
        onDismissRequest = {
            val atStart =
                if (state.mode == WizardMode.EDIT) state.section == null else state.step == VenueStep.TYPE
            if (atStart) close() else viewModel.back()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val stateSection: @Composable () -> Unit = {
            val venueId = state.venueId
            if (state.mode == WizardMode.EDIT && venueId != null) {
                VenueStateSection(
                    name = state.form.name,
                    published = state.published,
                    state = venueState,
                    actions = VenueStateActions(stateViewModel::ask) { stateViewModel.apply(venueId) },
                )
            }
        }
        if (state.key == key) VenueWizardContent(state, actions, place, photos, stateSection)
    }
}

@Composable
internal fun VenueWizardContent(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
    place: VenuePlaceActions = VenuePlaceActions(),
    photos: VenuePhotoActions = VenuePhotoActions(),
    stateSection: @Composable () -> Unit = {},
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .clearFocusOnTap(),
        ) {
            if (state.mode == WizardMode.EDIT && state.section == null) {
                EditVenueList(state, actions, stateSection)
            } else {
                WizardTopBar(state, actions)
                if (state.mode == WizardMode.CREATE) {
                    LinearProgressIndicator(
                        progress = { (state.step.ordinal + 1f) / VenueStep.entries.size },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (state.step == VenueStep.LOCATION) {
                        LocationStep(state, place)
                    } else {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) { StepBody(state, actions, photos) }
                    }
                }
                state.error?.let {
                    ErrorBanner(
                        message = stringResource(wizardErrorText(it)),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                WizardBottomBar(state, actions)
            }
        }
    }
}

@Composable
private fun StepBody(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
    photos: VenuePhotoActions,
) {
    val form = state.form
    val errors = state.fieldErrors
    when (state.step) {
        VenueStep.TYPE -> TypeStep(form, errors, actions.onChange)
        VenueStep.LOCATION -> Unit
        VenueStep.ADDRESS -> AddressStep(form, errors, actions.onChange)
        VenueStep.PHOTOS -> PhotosStep(state, photos)
        VenueStep.BASICS -> BasicsStep(form, errors, actions.onChange)
        VenueStep.AMENITIES -> AmenitiesStep(form, errors, actions.onChange)
        VenueStep.TEXT -> TextStep(form, errors, actions.onChange)
        VenueStep.PRICE -> PriceStep(form, errors, actions.onChange)
        VenueStep.REVIEW -> ReviewStep(state) { section -> actions.onGoTo(section.steps.first()) }
    }
}

/** `052` RF-01: cerrar o volver arriba a la izquierda; «Guardar y salir» cuando el salón ya existe. */
@Composable
private fun WizardTopBar(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
) {
    val editing = state.mode == WizardMode.EDIT
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (editing) {
            IconButton(onClick = actions.onBack, enabled = !state.busy) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.wizard_back_to_sections))
            }
            Text(
                stringResource(state.section?.title() ?: R.string.wizard_edit_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        } else {
            IconButton(onClick = actions.onCancel, enabled = !state.busy) {
                Icon(Icons.Rounded.Close, stringResource(R.string.wizard_exit))
            }
            Spacer(Modifier.weight(1f))
            if (state.venueId != null) {
                TextButton(onClick = actions.onSaveDraft, enabled = !state.busy) {
                    Text(stringResource(R.string.wizard_save_and_exit))
                }
            }
        }
    }
}

/** `052` RF-01 y RF-12: «Atrás» a la izquierda y el botón principal a la derecha, siempre visibles. */
@Composable
private fun WizardBottomBar(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
) {
    val busy = state.busy
    val first = state.steps.firstOrNull() == state.step
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Ambos lados comparten el ancho: con letra grande ninguno deja al otro sin espacio.
        val side = Modifier.weight(1f)
        when {
            state.step == VenueStep.REVIEW ->
                UnderlinedButton(R.string.venue_wizard_save_draft, !busy, actions.onSaveDraft, side)
            !first -> UnderlinedButton(R.string.venue_wizard_back, !busy, actions.onBack, side)
            // En edición no hay «Atrás» abajo: «Guardar cambios» ocupa todo el ancho.
            state.mode == WizardMode.CREATE -> Spacer(side)
        }
        val label =
            when {
                busy -> R.string.venue_wizard_saving
                state.mode == WizardMode.EDIT && state.isLastStep -> R.string.wizard_save_changes
                state.step == VenueStep.REVIEW -> R.string.venue_wizard_publish
                else -> R.string.venue_wizard_next
            }
        val onClick = if (state.step == VenueStep.REVIEW) actions.onPublish else actions.onNext
        VirGoButton(
            onClick = onClick,
            enabled = !busy && !state.uploading,
            text = stringResource(label),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun UnderlinedButton(
    text: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text(stringResource(text), fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline)
    }
}

internal fun wizardErrorText(error: WizardError): Int =
    when (error) {
        WizardError.CHECK_FIELDS -> R.string.venue_error_check_fields
        WizardError.NO_POINT -> R.string.wizard_error_no_point
        WizardError.NO_LOCATION -> R.string.wizard_error_no_location
        WizardError.NETWORK -> R.string.venue_error_network
        WizardError.FORBIDDEN -> R.string.venue_error_forbidden
        WizardError.NOT_FOUND -> R.string.venue_error_not_found
        WizardError.SERVER -> R.string.venue_error_server
    }
