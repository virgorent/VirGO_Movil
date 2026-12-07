package mx.virgo.app.ui.ownervenues

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Deck
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Villa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoTextField

/** `052` RF-01: título grande y explicación de cada pantalla del alta. */
@Composable
internal fun StepTitle(
    title: String,
    subtitle: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        subtitle?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Opción de tarjeta con ícono que se marca y desmarca, como «Tipo de lugar» de Airbnb. */
internal data class CardOption(
    val value: String,
    val label: String,
    val icon: ImageVector,
)

/** `052` RF-02/RF-07: cuadrícula de 2 columnas de tarjetas seleccionables. */
@Composable
internal fun SelectableCards(
    options: List<CardOption>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { option ->
                    SelectableCard(option, option.value in selected, Modifier.weight(1f)) { onToggle(option.value) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SelectableCard(
    option: CardOption,
    selected: Boolean,
    modifier: Modifier,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.primaryContainer.copy(alpha = SELECTED_ALPHA) else colors.surface,
        border =
            BorderStroke(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else colors.outlineVariant,
            ),
        modifier =
            modifier
                .heightIn(min = CARD_MIN_HEIGHT.dp)
                .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() }),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                option.icon,
                contentDescription = null,
                tint = if (selected) colors.primary else colors.onSurface,
                modifier = Modifier.size(30.dp),
            )
            Text(option.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** `052` RF-06: «− N +» con el número editable para saltos grandes. */
@Composable
internal fun CounterRow(
    label: String,
    hint: String?,
    value: String,
    step: Int,
    error: String?,
    onValueChange: (String) -> Unit,
) {
    val number = value.trim().toIntOrNull() ?: 0
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            hint?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        val less = stringResource(R.string.wizard_counter_less, label)
        val more = stringResource(R.string.wizard_counter_more, label)
        OutlinedIconButton(
            onClick = { onValueChange((number - step).coerceAtLeast(0).toString()) },
            enabled = number > 0,
            shape = CircleShape,
            modifier = Modifier.size(TOUCH_DP.dp).semantics { contentDescription = less },
        ) { Icon(Icons.Outlined.Remove, null) }
        VirGoTextField(
            value = value,
            onValueChange = { typed -> onValueChange(typed.filter(Char::isDigit).take(MAX_DIGITS)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(COUNTER_WIDTH.dp).semantics { contentDescription = label },
        )
        OutlinedIconButton(
            onClick = { onValueChange((number + step).toString()) },
            shape = CircleShape,
            modifier = Modifier.size(TOUCH_DP.dp).semantics { contentDescription = more },
        ) { Icon(Icons.Outlined.Add, null) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

private const val SELECTED_ALPHA = 0.35f
private const val CARD_MIN_HEIGHT = 96
private const val COUNTER_WIDTH = 96
private const val MAX_DIGITS = 6
private const val TOUCH_DP = 48

@Composable
internal fun ErrorLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

internal fun MediaProblem.text(): Int =
    when (this) {
        MediaProblem.UPLOAD_UNAVAILABLE -> R.string.venue_media_upload_unavailable
        MediaProblem.BAD_IMAGE -> R.string.venue_media_bad_image
        MediaProblem.TOO_MANY -> R.string.venue_media_too_many
        MediaProblem.NETWORK -> R.string.venue_error_network
        MediaProblem.SERVER -> R.string.venue_error_server
    }

internal fun categoryIcon(value: String) =
    when (value) {
        "Salon" -> Icons.Outlined.Storefront
        "Jardin" -> Icons.Outlined.Park
        "Terraza" -> Icons.Outlined.Deck
        "Hacienda" -> Icons.Outlined.Villa
        "Rooftop" -> Icons.Outlined.Apartment
        else -> Icons.Outlined.Celebration
    }

internal fun amenityIcon(value: String) =
    when (value) {
        "Estacionamiento" -> Icons.Outlined.LocalParking
        "Cocina" -> Icons.Outlined.Kitchen
        "Aire acondicionado" -> Icons.Outlined.AcUnit
        "Pista de baile" -> Icons.Outlined.Nightlife
        "Sonido" -> Icons.Outlined.Speaker
        else -> Icons.Outlined.Tv
    }

internal fun List<String>.toggle(value: String): List<String> = if (value in this) this - value else this + value

@Composable
internal fun venueCategoryLabel(value: String): String =
    stringResource(
        when (value) {
            "Salon" -> R.string.venue_category_salon
            "Jardin" -> R.string.venue_category_jardin
            "Terraza" -> R.string.venue_category_terraza
            "Hacienda" -> R.string.venue_category_hacienda
            "Rooftop" -> R.string.venue_category_rooftop
            else -> R.string.venue_category_salon_eventos
        },
    )
