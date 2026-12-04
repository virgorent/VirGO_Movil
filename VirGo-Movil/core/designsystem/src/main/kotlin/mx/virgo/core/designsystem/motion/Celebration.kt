package mx.virgo.core.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoLilac
import mx.virgo.core.designsystem.theme.VirGoPink
import mx.virgo.core.designsystem.theme.VirGoPinkStrong
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.VirGoTeal
import mx.virgo.core.designsystem.theme.VirGoTealStrong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

const val CONFETTI_TAG = "virgo_confetti"

/**
 * 042 ADR-05: confeti propio (≤ 40 piezas, ≤ 800 ms) que estalla desde arriba al centro.
 * Con movimiento reducido no se dibuja nada (RF-15).
 */
@Composable
fun VirGoConfetti(
    trigger: Any?,
    modifier: Modifier = Modifier,
) {
    if (LocalReducedMotion.current || trigger == null) return
    val pieces = remember(trigger) { confettiPieces(Random(trigger.hashCode())) }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { progress.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(modifier.testTag(CONFETTI_TAG)) {
        val t = progress.value
        val origin = Offset(size.width / 2, size.height * ORIGIN_Y)
        pieces.forEach { piece ->
            val distance = piece.speed * size.minDimension * t
            val x = origin.x + cos(piece.angle) * distance
            val y = origin.y + sin(piece.angle) * distance + GRAVITY * size.height * t * t
            drawRect(
                color = piece.color.copy(alpha = 1f - t * t),
                topLeft = Offset(x, y),
                size =
                    androidx.compose.ui.geometry
                        .Size(piece.width, piece.width * PIECE_RATIO),
            )
        }
    }
}

/** 042 RF-14: palomita turquesa que se dibuja dentro de un círculo. Fija con movimiento reducido. */
@Composable
fun VirGoSuccessCheck(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) progress.animateTo(1f, tween(CHECK_MILLIS, easing = FastOutSlowInEasing))
    }
    val check = remember { PathParser().parsePathString(CHECK_PATH).toPath() }
    Box(
        modifier = modifier.size(size).background(VirGoTealStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val scale = this.size.minDimension / CHECK_VIEWPORT
            val measure =
                androidx.compose.ui.graphics
                    .PathMeasure()
            val scaled = Path().apply { addPath(check) }
            scaled.transform(
                androidx.compose.ui.graphics
                    .Matrix()
                    .apply { scale(scale, scale) },
            )
            measure.setPath(scaled, false)
            val partial = Path()
            measure.getSegment(0f, measure.length * progress.value, partial, true)
            drawPath(partial, Color.White, style = Stroke(width = CHECK_STROKE * scale, cap = StrokeCap.Round))
        }
    }
}

/** 042 RF-08 y RF-12: corazón en círculo rosa que rebota al marcarse. */
@Composable
fun VirGoFavoriteToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val reduced = LocalReducedMotion.current
    val scale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked && !reduced) {
            scale.snapTo(BOUNCE_START)
            scale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }
    IconToggleButton(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }.background(if (checked) VirGoPinkStrong else Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (checked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = contentDescription,
                tint = if (checked) Color.White else VirGoPinkStrong,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private class ConfettiPiece(
    val angle: Float,
    val speed: Float,
    val width: Float,
    val color: Color,
)

private fun confettiPieces(random: Random): List<ConfettiPiece> =
    List(CONFETTI_PIECES) {
        ConfettiPiece(
            angle = (-PI + random.nextDouble() * PI).toFloat(),
            speed = MIN_SPEED + random.nextFloat() * SPEED_RANGE,
            width = MIN_WIDTH + random.nextFloat() * WIDTH_RANGE,
            color = ConfettiColors[it % ConfettiColors.size],
        )
    }

private val ConfettiColors = listOf(VirGoPink, VirGoSun, VirGoTeal, VirGoLilac, VirGoIndigo)
private const val CONFETTI_PIECES = 40
private const val CONFETTI_MILLIS = 800
private const val ORIGIN_Y = 0.3f
private const val GRAVITY = 0.6f
private const val MIN_SPEED = 0.35f
private const val SPEED_RANGE = 0.45f
private const val MIN_WIDTH = 10f
private const val WIDTH_RANGE = 10f
private const val PIECE_RATIO = 0.6f
private const val CHECK_MILLIS = 500
private const val CHECK_PATH = "M26,46 L39,59 L63,33"
private const val CHECK_VIEWPORT = 88f
private const val CHECK_STROKE = 8f
private const val BOUNCE_START = 0.6f
