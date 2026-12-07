@file:Suppress("MatchingDeclarationName")

package mx.virgo.app.ui.beta

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mx.virgo.app.location.Coordinates
import mx.virgo.core.domain.Venue
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Punto del mapa; solo salones con coordenadas (`043` RF-07, CA-06). */
internal data class MapPin(
    val id: String,
    val latitude: Double,
    val longitude: Double,
)

internal fun mapPins(venues: List<Venue>): List<MapPin> =
    venues.mapNotNull { venue ->
        val lat = venue.latitude?.takeIf { it.isFinite() }
        val lng = venue.longitude?.takeIf { it.isFinite() }
        if (lat == null || lng == null) null else MapPin(venue.id, lat, lng)
    }

/** Las pruebas de Robolectric no cargan la librería nativa del mapa: lo sustituyen aquí. */
internal val LocalNearbyMap =
    staticCompositionLocalOf<@Composable (List<MapPin>, Coordinates?, ((String) -> Unit)?, Modifier) -> Unit> {
        { pins, here, onOpen, modifier -> NearbyMap(pins, here, onOpen, modifier) }
    }

/** MapLibre con mosaicos de OpenFreeMap; la atribución de OpenStreetMap la dibuja el propio mapa (RNF-02). */
@Composable
internal fun NearbyMap(
    pins: List<MapPin>,
    here: Coordinates?,
    onOpen: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val open by rememberUpdatedState(onOpen)
    val mapView =
        remember {
            MapLibre.getInstance(context)
            MapView(context).apply { onCreate(Bundle()) }
        }
    // El oyente de toques se registra una sola vez aunque cambien los salones.
    val clickReady = remember { booleanArrayOf(false) }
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
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
    LaunchedEffect(mapView, pins, here) {
        mapView.getMapAsync { loaded ->
            loaded.uiSettings.isRotateGesturesEnabled = false
            loaded.uiSettings.isTiltGesturesEnabled = false
            loaded.setStyle(Style.Builder().fromUri(STYLE_URL)) { style ->
                showPins(style, pins, here)
                frame(loaded, pins, here)
            }
            if (clickReady[0]) return@getMapAsync
            clickReady[0] = true
            loaded.addOnMapClickListener { point ->
                val screen = loaded.projection.toScreenLocation(point)
                val id =
                    loaded
                        .queryRenderedFeatures(screen, VENUE_LAYER)
                        .firstOrNull()
                        ?.getStringProperty(ID_PROPERTY)
                id?.let { open?.invoke(it) }
                id != null
            }
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun showPins(
    style: Style,
    pins: List<MapPin>,
    here: Coordinates?,
) {
    val venues =
        FeatureCollection.fromFeatures(
            pins.map { pin ->
                Feature.fromGeometry(Point.fromLngLat(pin.longitude, pin.latitude)).apply {
                    addStringProperty(ID_PROPERTY, pin.id)
                }
            },
        )
    val user =
        FeatureCollection.fromFeatures(
            listOfNotNull(here?.let { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) }),
        )
    style.addSource(GeoJsonSource(VENUE_SOURCE, venues))
    style.addSource(GeoJsonSource(USER_SOURCE, user))
    style.addLayer(
        CircleLayer(VENUE_LAYER, VENUE_SOURCE).withProperties(
            PropertyFactory.circleRadius(PIN_RADIUS),
            PropertyFactory.circleColor(PIN_COLOR),
            PropertyFactory.circleStrokeWidth(PIN_STROKE),
            PropertyFactory.circleStrokeColor(WHITE),
        ),
    )
    style.addLayer(
        CircleLayer(USER_LAYER, USER_SOURCE).withProperties(
            PropertyFactory.circleRadius(USER_RADIUS),
            PropertyFactory.circleColor(USER_COLOR),
            PropertyFactory.circleStrokeWidth(PIN_STROKE),
            PropertyFactory.circleStrokeColor(WHITE),
        ),
    )
}

private fun frame(
    map: MapLibreMap,
    pins: List<MapPin>,
    here: Coordinates?,
) {
    val points =
        pins.map { LatLng(it.latitude, it.longitude) } + listOfNotNull(here?.let { LatLng(it.latitude, it.longitude) })
    when {
        points.size >= 2 ->
            map.moveCamera(
                CameraUpdateFactory.newLatLngBounds(LatLngBounds.Builder().includes(points).build(), FRAME_PADDING),
            )
        points.size == 1 -> map.moveCamera(CameraUpdateFactory.newLatLngZoom(points.first(), SINGLE_ZOOM))
        else -> Unit
    }
}

internal const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val VENUE_SOURCE = "virgo-venues"
private const val VENUE_LAYER = "virgo-venues-layer"
private const val USER_SOURCE = "virgo-user"
private const val USER_LAYER = "virgo-user-layer"
private const val ID_PROPERTY = "id"
private const val PIN_RADIUS = 9f
private const val USER_RADIUS = 7f
private const val PIN_STROKE = 2f
private const val PIN_COLOR = "#4F46E5"
private const val USER_COLOR = "#E11D48"
private const val WHITE = "#FFFFFF"
private const val FRAME_PADDING = 80
private const val SINGLE_ZOOM = 13.0
