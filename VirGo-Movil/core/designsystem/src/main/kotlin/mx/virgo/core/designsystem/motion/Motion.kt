package mx.virgo.core.designsystem.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/** 042 RF-15 / ADR-07: `true` cuando el sistema pide quitar animaciones (escala en 0). */
val LocalReducedMotion = compositionLocalOf { false }

@Composable
internal fun systemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** 042 RF-13: el elemento se encoge un poco mientras se presiona. */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier =
    composed {
        val reduced = LocalReducedMotion.current
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed && !reduced) PRESSED_SCALE else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "pressScale",
        )
        graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

/** 042 RF-11: cada elemento de una lista entra con un pequeño desfase según su posición. */
fun Modifier.staggeredEnter(index: Int): Modifier =
    composed {
        val reduced = LocalReducedMotion.current
        val progress = remember { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(Unit) {
            if (!reduced) {
                progress.animateTo(
                    1f,
                    tween(
                        durationMillis = ENTER_MILLIS,
                        delayMillis = index.coerceAtMost(MAX_STAGGER_ITEMS) * STAGGER_MILLIS,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
        graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * ENTER_OFFSET_PX
        }
    }

/** 042 RF-11: brillo que recorre el esqueleto mientras carga; fijo con movimiento reducido. */
fun Modifier.shimmer(
    base: Color,
    highlight: Color,
): Modifier =
    composed {
        val reduced = LocalReducedMotion.current
        val shift =
            if (reduced) {
                0f
            } else {
                val transition = rememberInfiniteTransition(label = "shimmer")
                val value by transition.animateFloat(
                    initialValue = -1f,
                    targetValue = 2f,
                    animationSpec =
                        infiniteRepeatable(
                            tween(SHIMMER_MILLIS, easing = LinearEasing),
                            RepeatMode.Restart,
                        ),
                    label = "shimmerShift",
                )
                value
            }
        drawWithContent {
            val start = size.width * shift
            drawRect(
                brush =
                    Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(start - size.width / 2, 0f),
                        end = Offset(start + size.width / 2, size.height),
                    ),
            )
        }
    }

private const val PRESSED_SCALE = 0.96f
private const val ENTER_MILLIS = 320
private const val STAGGER_MILLIS = 60
private const val MAX_STAGGER_ITEMS = 8
private const val ENTER_OFFSET_PX = 48f
private const val SHIMMER_MILLIS = 1200
