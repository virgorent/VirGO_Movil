package mx.virgo.app.ui.place

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mx.virgo.app.ui.beta.STYLE_URL
import mx.virgo.core.domain.GeoPoint
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** Centro de Querétaro: punto inicial cuando todavía no hay dirección ni ubicación. */
val DEFAULT_MAP_CENTER = GeoPoint(20.5888, -100.3899)

/** `052` RF-03: punto al que se mueve el mapa; `version` cambia en cada orden, aunque el punto se repita. */
data class MapFocus(
    val point: GeoPoint,
    val version: Int,
)

/**
 * Mapa que informa su centro cada vez que se detiene. Las pruebas de Robolectric no cargan la librería
 * nativa del mapa: lo sustituyen aquí.
 */
internal val LocalPinMap =
    staticCompositionLocalOf<@Composable (GeoPoint, MapFocus?, (GeoPoint) -> Unit, Modifier) -> Unit> {
        { start, focus, onCenter, modifier -> PinMapView(start, focus, onCenter, modifier) }
    }

/** MapLibre con mosaicos de OpenFreeMap, sin giros ni inclinación. */
@Composable
internal fun PinMapView(
    start: GeoPoint,
    focus: MapFocus?,
    onCenter: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val report by rememberUpdatedState(onCenter)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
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
    LaunchedEffect(mapView) {
        mapView.getMapAsync { ready ->
            ready.uiSettings.isRotateGesturesEnabled = false
            ready.uiSettings.isTiltGesturesEnabled = false
            ready.cameraPosition =
                CameraPosition
                    .Builder()
                    .target(LatLng(start.latitude, start.longitude))
                    .zoom(PICK_ZOOM)
                    .build()
            ready.setStyle(Style.Builder().fromUri(STYLE_URL))
            ready.addOnCameraIdleListener {
                val target = ready.cameraPosition.target ?: return@addOnCameraIdleListener
                report(GeoPoint(target.latitude, target.longitude))
            }
            map = ready
        }
    }
    LaunchedEffect(map, focus?.version) {
        val target = focus?.point ?: return@LaunchedEffect
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.latitude, target.longitude), PICK_ZOOM))
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

private const val PICK_ZOOM = 16.0
