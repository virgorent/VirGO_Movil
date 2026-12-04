package mx.virgo.app.ui.place

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mx.virgo.app.R
import mx.virgo.app.ui.beta.STYLE_URL
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.domain.GeoPoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** Centro de Querétaro: punto inicial cuando todavía no hay dirección ni ubicación. */
val DEFAULT_MAP_CENTER = GeoPoint(20.5888, -100.3899)

/**
 * Mapa que informa su centro cada vez que se detiene. Las pruebas de Robolectric no cargan la librería
 * nativa del mapa: lo sustituyen aquí.
 */
internal val LocalPinMap =
    staticCompositionLocalOf<@Composable (GeoPoint, (GeoPoint) -> Unit, Modifier) -> Unit> {
        { start, onCenter, modifier -> PinMapView(start, onCenter, modifier) }
    }

/**
 * `051` RF-03 y D-02: pantalla completa con el pin fijo al centro; la persona mueve el mapa y confirma.
 */
@Composable
fun PinMapPicker(
    start: GeoPoint,
    onConfirm: (GeoPoint) -> Unit,
    onDismiss: () -> Unit,
) {
    var center by remember(start) { mutableStateOf(start) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val description = stringResource(R.string.place_map_description)
            LocalPinMap.current(
                start,
                { center = it },
                Modifier.fillMaxSize().semantics { contentDescription = description },
            )
            // La punta del pin queda justo en el centro del mapa.
            Icon(
                Icons.Filled.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center).offset(y = (-PIN_SIZE / 2).dp).size(PIN_SIZE.dp),
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.place_map_close))
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(R.string.place_map_title),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                VirGoButton(onClick = { onConfirm(center) }, text = stringResource(R.string.place_map_confirm))
            }
        }
    }
}

/** MapLibre con mosaicos de OpenFreeMap, sin giros ni inclinación. */
@Composable
internal fun PinMapView(
    start: GeoPoint,
    onCenter: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val report by rememberUpdatedState(onCenter)
    val mapView =
        remember {
            MapLibre.getInstance(context)
            MapView(context).apply { onCreate(Bundle()) }
        }
    DisposableEffect(lifecycle, mapView) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
        // Al registrarse recibe los eventos hasta el estado actual, así que el mapa arranca aunque la
        // pantalla ya esté activa.
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    LaunchedEffect(mapView, start) {
        mapView.getMapAsync { map ->
            map.uiSettings.isRotateGesturesEnabled = false
            map.uiSettings.isTiltGesturesEnabled = false
            map.cameraPosition =
                CameraPosition
                    .Builder()
                    .target(LatLng(start.latitude, start.longitude))
                    .zoom(PICK_ZOOM)
                    .build()
            map.setStyle(Style.Builder().fromUri(STYLE_URL))
            map.addOnCameraIdleListener {
                val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                report(GeoPoint(target.latitude, target.longitude))
            }
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

private const val PIN_SIZE = 48
private const val PICK_ZOOM = 16.0
