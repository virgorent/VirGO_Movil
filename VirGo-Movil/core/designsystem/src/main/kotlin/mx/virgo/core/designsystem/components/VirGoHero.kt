@file:Suppress("MatchingDeclarationName")

package mx.virgo.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.theme.VirGoLilac
import mx.virgo.core.designsystem.theme.brandGradient
import mx.virgo.core.designsystem.theme.pageBackground

/**
 * Lo que pinta la franja de la barra de estado. Una pantalla con encabezado de degradado la reclama
 * para que el morado llegue hasta arriba y los íconos del sistema se vuelvan blancos.
 */
@Stable
class VirGoTopBarState {
    var brush: Brush? by mutableStateOf(null)
        private set

    /** La pantalla dibuja debajo de la barra de estado (p. ej. la foto de la bienvenida); no hay franja. */
    var fullBleed: Boolean by mutableStateOf(false)
        private set

    /** Color detrás de la barra de navegación del sistema mientras la pantalla va de borde a borde. */
    var bottomColor: Color? by mutableStateOf(null)
        private set

    /** Íconos del sistema en blanco. */
    val lightIcons: Boolean get() = brush != null || fullBleed
    private var owner: Any? = null

    fun claim(
        key: Any,
        value: Brush?,
        edgeToEdge: Boolean = false,
        bottom: Color? = null,
    ) {
        owner = key
        brush = value
        fullBleed = edgeToEdge
        bottomColor = bottom
    }

    fun release(key: Any) {
        if (owner === key) {
            owner = null
            brush = null
            fullBleed = false
            bottomColor = null
        }
    }
}

/** La pantalla que lo llama ocupa también la franja de la barra de estado y pone sus íconos en blanco. */
@Composable
fun ClaimFullBleed(bottomColor: Color) {
    val topBar = LocalVirGoTopBar.current
    val key = remember { Any() }
    DisposableEffect(bottomColor) {
        topBar.claim(key, null, edgeToEdge = true, bottom = bottomColor)
        onDispose { topBar.release(key) }
    }
}

val LocalVirGoTopBar = staticCompositionLocalOf { VirGoTopBarState() }

/** 042 RF-23: fondo con degradado de marca y un brillo lila arriba a la derecha; el contenido va en blanco. */
@Composable
fun VirGoHeroBackground(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val brush = brandGradient()
    val topBar = LocalVirGoTopBar.current
    val key = remember { Any() }
    DisposableEffect(brush) {
        topBar.claim(key, brush)
        onDispose { topBar.release(key) }
    }
    Box(modifier.fillMaxWidth().background(brush)) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.width * GLOW_RADIUS
            drawCircle(
                brush =
                    Brush.radialGradient(
                        listOf(VirGoLilac.copy(alpha = GLOW_ALPHA), Color.Transparent),
                        center = Offset(size.width - radius * GLOW_INSET, 0f),
                        radius = radius,
                    ),
                radius = radius,
                center = Offset(size.width - radius * GLOW_INSET, 0f),
            )
        }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(Modifier.fillMaxWidth().padding(contentPadding), content = content)
        }
    }
}

/**
 * 042 RF-23: página con encabezado de degradado; el cuerpo sube 28 dp sobre él para que las primeras
 * tarjetas (p. ej. métricas) queden montadas en el borde, como en la maqueta.
 */
@Composable
fun VirGoHeroPage(
    hero: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(pageBackground())
            .verticalScroll(rememberScrollState()),
    ) {
        VirGoHeroBackground(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 52.dp),
            content = hero,
        )
        Column(
            Modifier
                .offset(y = (-28).dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

private const val GLOW_RADIUS = 0.5f
private const val GLOW_INSET = 0.35f
private const val GLOW_ALPHA = 0.55f
