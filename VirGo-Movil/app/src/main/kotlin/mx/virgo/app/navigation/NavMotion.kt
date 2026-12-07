package mx.virgo.app.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

/**
 * Transiciones entre pantallas: deslizamiento corto y rápido en lugar del desvanecido de 700 ms que trae
 * Navigation por defecto (se veía lento y encimado al regresar). Ir hacia adelante entra desde la derecha;
 * regresar entra desde la izquierda.
 */
internal object NavMotion {
    private const val DURATION_MS = 260
    private const val SHIFT_DIVISOR = 5

    private fun <T> spec() = tween<T>(DURATION_MS, easing = FastOutSlowInEasing)

    val enter: EnterTransition =
        slideInHorizontally(spec()) { it / SHIFT_DIVISOR } + fadeIn(spec())
    val exit: ExitTransition =
        slideOutHorizontally(spec()) { -it / SHIFT_DIVISOR } + fadeOut(spec())
    val popEnter: EnterTransition =
        slideInHorizontally(spec()) { -it / SHIFT_DIVISOR } + fadeIn(spec())
    val popExit: ExitTransition =
        slideOutHorizontally(spec()) { it / SHIFT_DIVISOR } + fadeOut(spec())
}
