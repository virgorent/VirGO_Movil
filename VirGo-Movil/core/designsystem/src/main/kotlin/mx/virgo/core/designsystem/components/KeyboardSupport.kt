package mx.virgo.core.designsystem.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/**
 * `053` RF-04: tocar un área vacía cierra el teclado.
 *
 * Solo recibe toques que ningún hijo consumió (botones y campos los consumen al bajar el dedo),
 * así que no interfiere con los controles.
 */
fun Modifier.clearFocusOnTap(): Modifier =
    composed {
        val focus = LocalFocusManager.current
        pointerInput(focus) { detectTapGestures { focus.clearFocus() } }
    }
