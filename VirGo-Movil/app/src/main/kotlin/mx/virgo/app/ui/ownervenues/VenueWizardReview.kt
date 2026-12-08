package mx.virgo.app.ui.ownervenues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoPhoto
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.PriceUnit

/** 9. `052` RF-10: vista previa como en el catálogo y cada sección con su valor para corregir. */
@Composable
internal fun ReviewStep(
    state: VenueWizardUiState,
    onEdit: (VenueSection) -> Unit,
) {
    StepTitle(stringResource(R.string.wizard_review_title), stringResource(R.string.wizard_review_subtitle))
    VenuePreview(state)
    SectionRows(state, onEdit)
}

/** `052` RF-11 a RF-13: «Editar salón» con sus secciones; publicar solo si es borrador. */
@Composable
internal fun EditVenueList(
    state: VenueWizardUiState,
    actions: VenueWizardActions,
    stateSection: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onCancel, enabled = !state.busy) {
            Icon(Icons.Rounded.Close, stringResource(R.string.wizard_exit))
        }
        Text(
            stringResource(R.string.wizard_edit_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.changesSaved) {
            VirGoRow(
                title = stringResource(R.string.wizard_changes_saved),
                icon = Icons.Outlined.CheckCircle,
                tone = VirGoTone.GREEN,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        state.error?.let { ErrorBanner(message = stringResource(wizardErrorText(it))) }
        VenuePreview(state)
        SectionRows(state, actions.onOpenSection)
        if (!state.published) {
            VirGoButton(
                onClick = actions.onPublish,
                enabled = !state.busy,
                text =
                    stringResource(
                        if (state.busy) R.string.venue_wizard_saving else R.string.venue_wizard_publish,
                    ),
            )
        }
        stateSection()
    }
}

/** Portada, nombre, zona, capacidad y precio, como la tarjeta del catálogo. */
@Composable
private fun VenuePreview(state: VenueWizardUiState) {
    val form = state.form
    VirGoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VirGoPhoto(
                state.photos.firstOrNull(),
                null,
                Modifier.fillMaxWidth().aspectRatio(PREVIEW_RATIO),
            )
            Text(
                form.name.ifBlank { stringResource(R.string.wizard_preview_no_name) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                listOfNotNull(form.zone, form.capacity.takeIf { it.isNotBlank() }?.let { capacityText(it) })
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (form.price.isNotBlank()) {
                Text(priceText(form), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Cada sección con lo capturado; tocarla abre su pantalla. */
@Composable
private fun SectionRows(
    state: VenueWizardUiState,
    onOpen: (VenueSection) -> Unit,
) {
    VirGoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            VenueSection.entries.forEachIndexed { index, section ->
                if (index > 0) VirGoRowDivider()
                VirGoRow(
                    title = stringResource(section.title()),
                    subtitle = sectionValue(state, section),
                    // Lo capturado se muestra completo para poder revisarlo.
                    subtitleMaxLines = Int.MAX_VALUE,
                    icon = section.icon(),
                    standalone = false,
                    onClick = if (state.busy) null else ({ onOpen(section) }),
                )
            }
        }
    }
}

@Composable
private fun sectionValue(
    state: VenueWizardUiState,
    section: VenueSection,
): String {
    val form = state.form
    val none = stringResource(R.string.venue_review_none)
    return when (section) {
        VenueSection.PHOTOS ->
            if (state.photos.isEmpty()) {
                stringResource(R.string.wizard_photos_none)
            } else {
                pluralStringResource(R.plurals.wizard_photos_count, state.photos.size, state.photos.size)
            }
        VenueSection.LOCATION -> form.address.ifBlank { none }
        VenueSection.TYPE ->
            form.categories
                .map { venueCategoryLabel(it) }
                .joinToString(", ")
                .ifBlank { none }
        VenueSection.BASICS ->
            listOfNotNull(
                form.capacity.takeIf { it.isNotBlank() }?.let { capacityText(it) },
                form.minHours.takeIf { it.isNotBlank() }?.let { stringResource(R.string.wizard_min_hours_value, it) },
            ).joinToString(" · ").ifBlank { none }
        VenueSection.AMENITIES -> form.amenities.joinToString(", ").ifBlank { none }
        VenueSection.TEXT -> form.name.ifBlank { none }
        VenueSection.PRICE -> if (form.price.isBlank()) none else priceText(form)
    }
}

@Composable
private fun capacityText(capacity: String): String = stringResource(R.string.wizard_capacity_value, capacity)

@Composable
private fun priceText(form: VenueForm): String =
    stringResource(
        if (form.unit == PriceUnit.DAY.wire) R.string.wizard_price_per_day else R.string.wizard_price_per_hour,
        form.price,
    )

internal fun VenueSection.title(): Int =
    when (this) {
        VenueSection.PHOTOS -> R.string.wizard_section_photos
        VenueSection.LOCATION -> R.string.wizard_section_location
        VenueSection.TYPE -> R.string.wizard_section_type
        VenueSection.BASICS -> R.string.wizard_section_basics
        VenueSection.AMENITIES -> R.string.wizard_section_amenities
        VenueSection.TEXT -> R.string.wizard_section_text
        VenueSection.PRICE -> R.string.wizard_section_price
    }

private fun VenueSection.icon() =
    when (this) {
        VenueSection.PHOTOS -> Icons.Outlined.PhotoLibrary
        VenueSection.LOCATION -> Icons.Outlined.Place
        VenueSection.TYPE -> Icons.Outlined.Storefront
        VenueSection.BASICS -> Icons.Outlined.Groups
        VenueSection.AMENITIES -> Icons.Outlined.Checklist
        VenueSection.TEXT -> Icons.Outlined.EditNote
        VenueSection.PRICE -> Icons.Outlined.Payments
    }

private const val PREVIEW_RATIO = 1.6f
