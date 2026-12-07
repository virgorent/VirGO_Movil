package mx.virgo.app.ui.assistant

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.motion.LocalReducedMotion
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoLilac

/** `054` RF-06: el avatar con tres puntos; sin animación si el sistema pide reducir movimiento. */
@Composable
internal fun Thinking() {
    val label = stringResource(R.string.assistant_thinking)
    val reduced = LocalReducedMotion.current
    Row(
        Modifier.clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Spark()
        val pulse = if (reduced) 1f else typingPulse()
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DOT_WEIGHTS.forEach { weight ->
                Box(
                    Modifier
                        .size(7.dp)
                        .alpha((pulse * weight).coerceIn(MIN_DOT_ALPHA, 1f))
                        .clip(CircleShape)
                        .background(VirGoLilac),
                )
            }
        }
    }
}

@Composable
private fun typingPulse(): Float {
    val transition = rememberInfiniteTransition(label = "typing")
    val pulse by transition.animateFloat(
        initialValue = MIN_DOT_ALPHA,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(TYPING_MILLIS), RepeatMode.Reverse),
        label = "dots",
    )
    return pulse
}

@Composable
internal fun Spark() {
    Box(
        Modifier.size(30.dp).clip(CircleShape).background(SparkBrush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.AutoAwesome,
            null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** `054` RF-07: caja redonda con botón circular y un solo aviso de IA. */
@Composable
internal fun Composer(
    state: AssistantUiState,
    actions: AssistantActions,
) {
    val label = stringResource(R.string.assistant_input)
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(ComposerShape)
                .background(colors.surfaceVariant.copy(alpha = 0.5f))
                .border(1.dp, colors.outlineVariant, ComposerShape)
                .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = state.input,
                onValueChange = actions.onInput,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (state.canSend) actions.onSend(state.input) }),
                maxLines = MAX_INPUT_LINES,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                        .semantics { contentDescription = label },
                decorationBox = { field ->
                    Box {
                        if (state.input.isEmpty()) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                        }
                        field()
                    }
                },
            )
            Spacer(Modifier.width(6.dp))
            SendButton(state.canSend) { actions.onSend(state.input) }
        }
        Text(
            stringResource(R.string.assistant_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun SendButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (enabled) colors.primary else colors.outlineVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ArrowUpward,
                stringResource(R.string.assistant_send),
                tint = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
    }
}

private val ComposerShape = RoundedCornerShape(28.dp)
private val DOT_WEIGHTS = listOf(0.5f, 0.75f, 1f)
private const val MIN_DOT_ALPHA = 0.3f
private const val TYPING_MILLIS = 600
private const val MAX_INPUT_LINES = 5
internal val SparkBrush = Brush.linearGradient(listOf(VirGoIndigo, VirGoLilac))
