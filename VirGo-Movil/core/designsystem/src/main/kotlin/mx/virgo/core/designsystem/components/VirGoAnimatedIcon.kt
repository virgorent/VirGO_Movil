@file:Suppress("TooManyFunctions", "MatchingDeclarationName", "MagicNumber")

package mx.virgo.core.designsystem.components

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.motion.LocalReducedMotion
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoPink
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.VirGoTeal
import mx.virgo.core.designsystem.theme.VirGoViolet

/** 042 RF-22: íconos propios de VirGo, dibujados a color y con su propia animación. */
enum class VirGoIconKind { EXPLORE, HEART, SPARKLE, CALENDAR, USER, PARTY, BELL, PIN, PEOPLE }

private enum class Fill { INDIGO, PINK, SUN, TEAL }

private enum class Motion { NONE, SPIN, BEAT, TWINKLE, TWINKLE_LATE, FLIP, BOUNCE, RING, WAVE }

private class Part(
    path: String,
    val fill: Fill? = null,
    val stroke: Boolean = true,
    val motion: Motion = Motion.NONE,
    val pivot: Offset = Offset(12f, 12f),
) {
    val path: Path = PathParser().parsePathString(path).toPath()
}

private fun circle(
    cx: Float,
    cy: Float,
    r: Float,
) = "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0 Z"

private fun roundRect(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    r: Float,
) = "M${x + r},$y h${w - 2 * r} a$r,$r 0 0 1 $r,$r v${h - 2 * r} a$r,$r 0 0 1 -$r,$r " +
    "h${-(w - 2 * r)} a$r,$r 0 0 1 -$r,-$r v${-(h - 2 * r)} a$r,$r 0 0 1 $r,-$r Z"

private val Parts: Map<VirGoIconKind, List<Part>> by lazy {
    mapOf(
        VirGoIconKind.EXPLORE to
            listOf(
                Part(circle(12f, 12f, 9.5f), Fill.INDIGO),
                Part("M12 5.5l2.2 6.5L12 18.5 9.8 12z", Fill.SUN, motion = Motion.SPIN),
            ),
        VirGoIconKind.HEART to
            listOf(
                Part(
                    "M12 20s-7.5-4.6-7.5-10.2A4.3 4.3 0 0 1 12 7.2a4.3 4.3 0 0 1 7.5 2.6C19.5 15.4 12 20 12 20z",
                    Fill.PINK,
                    motion = Motion.BEAT,
                    pivot = Offset(12f, 13f),
                ),
            ),
        VirGoIconKind.SPARKLE to
            listOf(
                Part(
                    "M10 3l1.8 5.2L17 10l-5.2 1.8L10 17l-1.8-5.2L3 10l5.2-1.8z",
                    Fill.INDIGO,
                    motion = Motion.TWINKLE,
                    pivot = Offset(10f, 10f),
                ),
                Part(
                    "M18 14l.9 2.1L21 17l-2.1.9L18 20l-.9-2.1L15 17l2.1-.9z",
                    Fill.SUN,
                    stroke = false,
                    motion = Motion.TWINKLE_LATE,
                    pivot = Offset(18f, 17f),
                ),
                Part(
                    "M18.5 3.5l.6 1.4 1.4.6-1.4.6-.6 1.4-.6-1.4-1.4-.6 1.4-.6z",
                    Fill.PINK,
                    stroke = false,
                    motion = Motion.TWINKLE,
                    pivot = Offset(18.5f, 5.5f),
                ),
            ),
        VirGoIconKind.CALENDAR to
            listOf(
                Part(roundRect(3.5f, 5f, 17f, 15f, 3.5f), Fill.TEAL),
                Part("M8 3v4M16 3v4"),
                Part(roundRect(7f, 11f, 10f, 5.5f, 1.5f), Fill.SUN, motion = Motion.FLIP, pivot = Offset(12f, 13.75f)),
                Part("M9.5 13.8l1.6 1.4 3.4-3", motion = Motion.FLIP, pivot = Offset(12f, 13.75f)),
            ),
        VirGoIconKind.USER to
            listOf(
                Part(circle(12f, 8.5f, 4f), Fill.PINK, motion = Motion.BOUNCE),
                Part("M4.5 20.5a7.5 7.5 0 0 1 15 0z", Fill.INDIGO),
            ),
        VirGoIconKind.PARTY to
            listOf(
                Part("M4 20l4.5-12 7.5 7.5z", Fill.PINK, motion = Motion.WAVE, pivot = Offset(6f, 18f)),
                Part(circle(16f, 5f, 1.6f), Fill.SUN, stroke = false, motion = Motion.TWINKLE, pivot = Offset(16f, 5f)),
                Part(
                    circle(20f, 10f, 1.3f),
                    Fill.TEAL,
                    stroke = false,
                    motion = Motion.TWINKLE_LATE,
                    pivot = Offset(20f, 10f),
                ),
            ),
        VirGoIconKind.BELL to
            listOf(
                Part("M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z", Fill.SUN, motion = Motion.RING, pivot = Offset(12f, 4f)),
                Part("M10 20.5a2 2 0 0 0 4 0"),
            ),
        VirGoIconKind.PIN to
            listOf(
                Part("M12 21s-6.5-6-6.5-11a6.5 6.5 0 0 1 13 0c0 5-6.5 11-6.5 11z", Fill.INDIGO, motion = Motion.BOUNCE),
                Part(circle(12f, 10f, 2.4f), Fill.SUN, stroke = false, motion = Motion.BOUNCE),
            ),
        VirGoIconKind.PEOPLE to
            listOf(
                Part(circle(8.5f, 8.5f, 3f), Fill.TEAL),
                Part(circle(16f, 9.5f, 2.6f), Fill.PINK, motion = Motion.BOUNCE),
                Part("M3 19a5.5 5.5 0 0 1 11 0M13.5 18.5a4.5 4.5 0 0 1 7.5-2.8"),
            ),
    )
}

/**
 * Ícono animado de VirGo. `animated` lo mantiene en movimiento (la pestaña activa); `colored = false`
 * lo dibuja con relleno gris claro, como las pestañas inactivas. Es decorativo: el texto vecino lo nombra.
 */
@Composable
fun VirGoAnimatedIcon(
    kind: VirGoIconKind,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    animated: Boolean = true,
    colored: Boolean = true,
) {
    val reduced = LocalReducedMotion.current
    val progress = iconProgress(animated && !reduced)
    val parts = Parts.getValue(kind)
    Canvas(modifier.size(size).clearAndSetSemantics {}) {
        val unit = this.size.minDimension / VIEWPORT
        scale(unit, unit, pivot = Offset.Zero) {
            parts.forEach { part -> drawPart(part, progress.value, tint, colored) }
        }
    }
}

@Composable
private fun iconProgress(running: Boolean): State<Float> {
    if (!running) return remember { mutableFloatStateOf(0f) }
    val transition: InfiniteTransition = rememberInfiniteTransition(label = "virgoIcon")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "virgoIconProgress",
    )
}

private fun DrawScope.drawPart(
    part: Part,
    t: Float,
    tint: Color,
    colored: Boolean,
) {
    withMotion(part.motion, part.pivot, t) {
        part.fill?.let { fill -> drawPath(part.path, brushFor(fill, colored)) }
        if (part.stroke) {
            drawPath(
                part.path,
                tint,
                style = Stroke(width = STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

private fun brushFor(
    fill: Fill,
    colored: Boolean,
): Brush =
    if (!colored) {
        Brush.linearGradient(listOf(InactiveFill, InactiveFill))
    } else {
        when (fill) {
            Fill.INDIGO ->
                Brush.linearGradient(
                    listOf(VirGoViolet, VirGoIndigo),
                    Offset.Zero,
                    Offset(VIEWPORT, VIEWPORT),
                )
            Fill.PINK -> Brush.linearGradient(listOf(PinkStart, VirGoPink), Offset.Zero, Offset(VIEWPORT, VIEWPORT))
            Fill.SUN -> Brush.linearGradient(listOf(VirGoSun, VirGoSun))
            Fill.TEAL -> Brush.linearGradient(listOf(VirGoTeal, VirGoTeal))
        }
    }

private inline fun DrawScope.withMotion(
    motion: Motion,
    pivot: Offset,
    t: Float,
    block: DrawScope.() -> Unit,
) {
    when (motion) {
        Motion.NONE -> block()
        Motion.SPIN -> rotate(spinDegrees(t), pivot, block)
        Motion.BEAT -> beatScale(t).let { s -> scale(s, s, pivot, block) }
        Motion.TWINKLE -> twinkle(t).let { s -> scale(s, s, pivot, block) }
        Motion.TWINKLE_LATE -> twinkle((t + HALF) % 1f).let { s -> scale(s, s, pivot, block) }
        Motion.FLIP -> scale(1f, flipScale(t), pivot, block)
        Motion.BOUNCE -> translate(top = bounceOffset(t), block = block)
        Motion.RING -> rotate(ringDegrees(t), pivot, block)
        Motion.WAVE -> rotate(waveDegrees(t), pivot, block)
    }
}

// Curvas de cada movimiento sobre un ciclo de 0 a 1 (las mismas de la página de ejemplos).
private fun spinDegrees(t: Float): Float =
    when {
        t < SPIN_START -> 0f
        t < SPIN_END -> FULL_TURN * easeInOut((t - SPIN_START) / (SPIN_END - SPIN_START))
        else -> 0f
    }

private fun beatScale(t: Float): Float =
    when {
        t < BEAT_1 -> 1f + BEAT_BIG * (t / BEAT_1)
        t < BEAT_2 -> 1f + BEAT_BIG - (BEAT_BIG + BEAT_DIP) * ((t - BEAT_1) / (BEAT_2 - BEAT_1))
        t < BEAT_3 -> 1f - BEAT_DIP + (BEAT_DIP + BEAT_SMALL) * ((t - BEAT_2) / (BEAT_3 - BEAT_2))
        t < BEAT_END -> 1f + BEAT_SMALL * (1f - (t - BEAT_3) / (BEAT_END - BEAT_3))
        else -> 1f
    }

private fun twinkle(t: Float): Float {
    val wave = if (t < HALF) t / HALF else (1f - t) / HALF
    return TWINKLE_MIN + (TWINKLE_MAX - TWINKLE_MIN) * easeInOut(wave)
}

private fun flipScale(t: Float): Float =
    when {
        t < FLIP_START || t > FLIP_END -> 1f
        else -> kotlin.math.cos(((t - FLIP_START) / (FLIP_END - FLIP_START)) * 2f * PI_F)
    }

private fun bounceOffset(t: Float): Float {
    val wave = if (t < HALF) t / HALF else (1f - t) / HALF
    return -BOUNCE_HEIGHT * easeInOut(wave)
}

private fun ringDegrees(t: Float): Float =
    when {
        t < RING_START -> 0f
        else -> {
            val local = (t - RING_START) / (1f - RING_START)
            RING_ANGLE * kotlin.math.sin(local * RING_SWINGS * PI_F) * (1f - local)
        }
    }

private fun waveDegrees(t: Float): Float = WAVE_ANGLE * kotlin.math.sin(t * 2f * PI_F)

private fun easeInOut(x: Float): Float = x * x * (3f - 2f * x)

private val InactiveFill = Color(0xFFE7E4F3)
private val PinkStart = Color(0xFFFF8A3D)
private const val VIEWPORT = 24f
private const val STROKE = 2f
private const val CYCLE_MILLIS = 2000
private const val HALF = 0.5f
private const val FULL_TURN = 360f
private const val SPIN_START = 0.2f
private const val SPIN_END = 0.6f
private const val BEAT_1 = 0.15f
private const val BEAT_2 = 0.3f
private const val BEAT_3 = 0.45f
private const val BEAT_END = 0.6f
private const val BEAT_BIG = 0.22f
private const val BEAT_DIP = 0.05f
private const val BEAT_SMALL = 0.12f
private const val TWINKLE_MIN = 0.7f
private const val TWINKLE_MAX = 1.12f
private const val FLIP_START = 0.7f
private const val FLIP_END = 0.85f
private const val BOUNCE_HEIGHT = 1.6f
private const val RING_START = 0.6f
private const val RING_ANGLE = 14f
private const val RING_SWINGS = 4f
private const val WAVE_ANGLE = 8f
private const val PI_F = kotlin.math.PI.toFloat()
