package mx.virgo.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.R
import mx.virgo.core.designsystem.motion.pressScale
import mx.virgo.core.designsystem.theme.VirGoFieldLine
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.designsystem.theme.VirGoViolet
import mx.virgo.core.designsystem.theme.brandGradient

/** 042 RF-21: píldora con degradado índigo → violeta, sombra de color y rebote al presionar. */
@Composable
fun VirGoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: String,
) {
    VirGoGradientButton(onClick = onClick, text = text, modifier = modifier, enabled = enabled)
}

/** 042 RF-21: «Reservar», «Cotizar» y demás acciones de fiesta usan el mismo morado que la principal. */
@Composable
fun VirGoPartyButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    VirGoGradientButton(onClick = onClick, text = text, modifier = modifier, enabled = enabled)
}

@Composable
private fun VirGoGradientButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier,
    enabled: Boolean,
) {
    val interaction = remember { MutableInteractionSource() }
    val background: Brush =
        if (enabled) brandGradient() else Brush.linearGradient(listOf(DisabledFill, DisabledFill))
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = VirGoPillShape,
        interactionSource = interaction,
        contentPadding = ButtonDefaults.ContentPadding,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = DisabledText,
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .pressScale(interaction)
                .then(
                    if (enabled) {
                        Modifier.shadow(
                            elevation = 10.dp,
                            shape = VirGoPillShape,
                            ambientColor = VirGoViolet,
                            spotColor = VirGoViolet,
                        )
                    } else {
                        Modifier
                    },
                ).background(background, VirGoPillShape),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 042 RF-21: secundario blanco en píldora con borde lila suave. */
@Composable
fun VirGoOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = VirGoPillShape,
        interactionSource = interaction,
        border = BorderStroke(1.5.dp, if (enabled) VirGoFieldLine else DisabledFill),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier =
            modifier
                .heightIn(min = 52.dp)
                .pressScale(interaction),
    ) {
        content()
    }
}

/** 042 RF-21: botones en píldora. */
val VirGoPillShape = RoundedCornerShape(percent = 50)

private val DisabledFill = Color(0xFFE4E1F2)
private val DisabledText = Color(0xFF6C6888)

@Preview(name = "Claro", widthDp = 393)
@Preview(name = "Oscuro", widthDp = 393, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun VirGoButtonPreview() {
    VirGoTheme {
        Surface {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VirGoButton(
                    onClick = {},
                    text = stringResource(R.string.design_preview_primary),
                )
                VirGoOutlinedButton(onClick = {}) {
                    Text(stringResource(R.string.design_preview_secondary))
                }
            }
        }
    }
}
