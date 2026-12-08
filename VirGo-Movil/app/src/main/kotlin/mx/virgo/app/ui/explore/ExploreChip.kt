package mx.virgo.app.ui.explore

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.motion.pressScale
import mx.virgo.core.designsystem.theme.Slate200
import mx.virgo.core.designsystem.theme.Slate700
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoOnSun
import mx.virgo.core.designsystem.theme.VirGoPinkStrong
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.VirGoTealText

private val ChipShape = RoundedCornerShape(percent = 50)
private val ChipHPadding = 14.dp
private val ChipMinHeight = 48.dp
private val ChipBorder = 1.dp

/**
 * Chip seleccionable. El área táctil mide 48 dp (RNF-02 del spec `005`).
 * 042 RF-07: activo en su color [accent]; sobre el encabezado índigo ([onHeader]) el inactivo es translúcido.
 */
@Composable
internal fun ExploreChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: ChipAccent = ChipAccent.INDIGO,
    onHeader: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val background =
        when {
            selected -> accent.container
            onHeader -> Color.White.copy(alpha = HEADER_CHIP_ALPHA)
            else -> Color.White
        }
    val border =
        when {
            selected -> accent.container
            onHeader -> Color.White.copy(alpha = HEADER_BORDER_ALPHA)
            else -> Slate200
        }
    val content =
        when {
            selected -> accent.content
            onHeader -> Color.White
            else -> Slate700
        }
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = ChipMinHeight)
                .pressScale(interaction)
                .clip(ChipShape)
                .background(background)
                .border(width = ChipBorder, color = border, shape = ChipShape)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = ChipHPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = content,
        )
    }
}

/** Colores vivos de los chips, cada uno con su texto AA. */
internal enum class ChipAccent(
    val container: Color,
    val content: Color,
) {
    INDIGO(VirGoIndigo, Color.White),
    PINK(VirGoPinkStrong, Color.White),
    TEAL(VirGoTealText, Color.White),
    SUN(VirGoSun, VirGoOnSun),
    ;

    companion object {
        fun forIndex(index: Int): ChipAccent = entries[index % entries.size]
    }
}

private const val HEADER_CHIP_ALPHA = 0.14f
private const val HEADER_BORDER_ALPHA = 0.45f
