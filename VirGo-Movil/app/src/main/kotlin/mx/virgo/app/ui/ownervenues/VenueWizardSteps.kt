package mx.virgo.app.ui.ownervenues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.ui.media.PhotoGallery
import mx.virgo.app.ui.media.PhotoGalleryActions
import mx.virgo.app.ui.place.AddressSearchUi
import mx.virgo.app.ui.place.AddressSuggestions
import mx.virgo.app.ui.place.DEFAULT_MAP_CENTER
import mx.virgo.app.ui.place.LocalPinMap
import mx.virgo.app.ui.place.MapFocus
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoTextField
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.FieldProblem
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.PriceUnit
import mx.virgo.core.domain.VenueCatalogs
import mx.virgo.core.domain.VenueDraftValidator
import mx.virgo.core.domain.VenueField

private val decimalKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** `052`: buscador, ubicación del teléfono y movimiento del mapa; vacío en pruebas que no los usan. */
internal data class VenuePlaceActions(
    val search: AddressSearchUi = AddressSearchUi(),
    val onSearch: (String) -> Unit = {},
    val onPick: (AddressSuggestion) -> Unit = {},
    val onUseMyLocation: () -> Unit = {},
    val onMapMoved: (GeoPoint) -> Unit = {},
)

/** `052` RF-05: fotos del alta; `onAdd` abre el selector de imágenes. */
internal data class VenuePhotoActions(
    val onAdd: () -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onCover: (String) -> Unit = {},
)

/** 1. `052` RF-02: tipo de lugar con tarjetas. */
@Composable
internal fun TypeStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_type_title), stringResource(R.string.wizard_type_subtitle))
    SelectableCards(
        options = VenueCatalogs.categories.map { CardOption(it, venueCategoryLabel(it), categoryIcon(it)) },
        selected = form.categories.toSet(),
    ) { value -> onChange { it.copy(categories = it.categories.toggle(value)) } }
    errors[VenueField.CATEGORIES]?.let { ErrorLine(fieldErrorText(VenueField.CATEGORIES, it)) }
}

/** 2. `052` RF-03: mapa a pantalla completa con el pin fijo, buscador y «Usar mi ubicación». */
@Composable
internal fun LocationStep(
    state: VenueWizardUiState,
    place: VenuePlaceActions,
) {
    var query by rememberSaveable { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        val description = stringResource(R.string.place_map_description)
        val focus = state.mapFocus?.let { MapFocus(it, state.focusVersion) }
        LocalPinMap.current(
            state.form.point ?: DEFAULT_MAP_CENTER,
            focus,
            place.onMapMoved,
            Modifier.fillMaxSize().semantics { contentDescription = description },
        )
        // La punta del pin queda justo en el centro del mapa.
        Icon(
            Icons.Filled.Place,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.Center).offset(y = (-PIN_SIZE / 2).dp).size(PIN_SIZE.dp),
        )
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = MaterialTheme.shapes.large, shadowElevation = 4.dp) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepTitle(stringResource(R.string.wizard_location_title))
                    VirGoTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            place.onSearch(it)
                        },
                        placeholder = stringResource(R.string.wizard_location_search),
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    )
                    AddressSuggestions(place.search, onPick = {
                        query = ""
                        place.onPick(it)
                    })
                }
            }
            Surface(shape = MaterialTheme.shapes.extraLarge, shadowElevation = 2.dp) {
                TextButton(onClick = place.onUseMyLocation, enabled = !state.locating) {
                    Icon(Icons.Outlined.MyLocation, null)
                    Text(
                        stringResource(
                            if (state.locating) R.string.wizard_location_locating else R.string.wizard_location_mine,
                        ),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        PointCard(state.form, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Dirección del punto donde quedó el pin. */
@Composable
private fun PointCard(
    form: VenueForm,
    modifier: Modifier,
) {
    VirGoCard(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                form.address.ifBlank { stringResource(R.string.wizard_location_hint) },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** 3. `052` RF-04: dirección editable; la zona se asigna sola (`053` RF-12). */
@Composable
internal fun AddressStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_address_title), stringResource(R.string.wizard_address_subtitle))
    LabeledField(
        R.string.venue_field_address,
        form.address,
        errors[VenueField.ADDRESS],
        VenueField.ADDRESS,
        R.string.wizard_address_hint,
        singleLine = false,
    ) { value -> onChange { it.copy(address = value) } }
    // `053` RF-12: la zona se asigna sola con el pin; si faltara, se pide mover el pin.
    errors[VenueField.ZONE]?.let { ErrorLine(stringResource(R.string.wizard_error_no_point)) }
}

/** 4. `052` RF-05: fotos desde el principio. */
@Composable
internal fun PhotosStep(
    state: VenueWizardUiState,
    actions: VenuePhotoActions,
) {
    StepTitle(
        stringResource(R.string.wizard_photos_title),
        stringResource(R.string.wizard_photos_subtitle, ImageUpload.MAX_PHOTOS),
    )
    PhotoGallery(
        photos = state.photos,
        idle = !state.uploading && !state.busy,
        uploading = state.uploading,
        actions = PhotoGalleryActions(actions.onAdd, actions.onRemove, actions.onCover),
    )
    if (state.uploading) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.venue_media_uploading), style = MaterialTheme.typography.bodyMedium)
        }
    }
    state.photoProblem?.let { ErrorLine(state.photoMessage ?: stringResource(it.text())) }
}

/** 5. `052` RF-06: capacidad y horas mínimas con contadores. */
@Composable
internal fun BasicsStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_basics_title), stringResource(R.string.wizard_basics_subtitle))
    CounterRow(
        label = stringResource(R.string.wizard_capacity),
        hint = stringResource(R.string.wizard_capacity_hint),
        value = form.capacity,
        step = CAPACITY_STEP,
        error = errors[VenueField.CAPACITY]?.let { fieldErrorText(VenueField.CAPACITY, it) },
    ) { value -> onChange { it.copy(capacity = value) } }
    CounterRow(
        label = stringResource(R.string.wizard_min_hours),
        hint = stringResource(R.string.wizard_min_hours_hint),
        value = form.minHours,
        step = 1,
        error = errors[VenueField.MIN_HOURS]?.let { fieldErrorText(VenueField.MIN_HOURS, it) },
    ) { value -> onChange { it.copy(minHours = value) } }
}

/** 6. `052` RF-07: amenidades con tarjetas y servicios opcionales. */
@Composable
internal fun AmenitiesStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_amenities_title), stringResource(R.string.wizard_amenities_subtitle))
    SelectableCards(
        options = VenueCatalogs.amenities.map { CardOption(it, it, amenityIcon(it)) },
        selected = form.amenities.toSet(),
    ) { value -> onChange { it.copy(amenities = it.amenities.toggle(value)) } }
    LabeledField(
        R.string.venue_field_services,
        form.services,
        errors[VenueField.SERVICES],
        VenueField.SERVICES,
        R.string.venue_field_services_hint,
    ) { value -> onChange { it.copy(services = value) } }
}

/** 7. `052` RF-08: nombre y descripción. */
@Composable
internal fun TextStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_text_title), stringResource(R.string.wizard_text_subtitle))
    LabeledField(R.string.venue_field_name, form.name, errors[VenueField.NAME], VenueField.NAME, null) { value ->
        onChange { it.copy(name = value) }
    }
    LabeledField(
        R.string.venue_field_short_name,
        form.shortName,
        errors[VenueField.SHORT_NAME],
        VenueField.SHORT_NAME,
        R.string.venue_field_short_name_hint,
    ) { value -> onChange { it.copy(shortName = value) } }
    LabeledField(
        R.string.venue_field_description,
        form.description,
        errors[VenueField.DESCRIPTION],
        VenueField.DESCRIPTION,
        R.string.venue_field_description_hint,
        singleLine = false,
    ) { value -> onChange { it.copy(description = value) } }
    Text(
        stringResource(R.string.wizard_text_count, form.description.trim().length, VenueDraftValidator.DESCRIPTION_MAX),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** 8. `052` RF-09: precio y unidad. */
@Composable
internal fun PriceStep(
    form: VenueForm,
    errors: Map<VenueField, FieldProblem>,
    onChange: ((VenueForm) -> VenueForm) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_price_title), stringResource(R.string.wizard_price_subtitle))
    LabeledField(
        R.string.venue_field_price,
        form.price,
        errors[VenueField.PRICE_BASE],
        VenueField.PRICE_BASE,
        R.string.wizard_price_hint,
        keyboard = decimalKeyboard,
    ) { value -> onChange { it.copy(price = value) } }
    SelectableCards(
        options =
            listOf(
                CardOption(PriceUnit.HOUR.wire, stringResource(R.string.venue_unit_hour), Icons.Outlined.Schedule),
                CardOption(PriceUnit.DAY.wire, stringResource(R.string.venue_unit_day), Icons.Outlined.CalendarMonth),
            ),
        selected = setOf(form.unit),
    ) { unit -> onChange { it.copy(unit = unit) } }
}

private const val PIN_SIZE = 48
private const val CAPACITY_STEP = 10
