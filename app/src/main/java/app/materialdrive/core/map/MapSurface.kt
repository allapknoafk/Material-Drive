package app.materialdrive.core.map

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Route
import app.materialdrive.core.settings.Servers
import app.materialdrive.ui.theme.routeLineColor
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/** Map style URLs for the light and dark themes. Provided from Settings in AppRoot. */
data class MapStyles(val light: String = Servers.MAP_STYLE_LIGHT, val dark: String = Servers.MAP_STYLE_DARK)

val LocalMapStyles = staticCompositionLocalOf { MapStyles() }

const val MAP_ATTRIBUTION = "© OpenStreetMap contributors · © OpenMapTiles"

private const val ROUTE_SOURCE = "md-route-source"
private const val ROUTE_LAYER = "md-route-layer"
private const val CAR_SOURCE = "md-car-source"
private const val CAR_LAYER = "md-car-layer"
private const val CAR_IMAGE = "md-car"
private const val BUILDINGS_LAYER = "md-buildings-3d"
private const val LOOK_AHEAD_FRACTION = 0.3f
private const val TILT_DEGREES = 55.0
private const val CAR_ICON_SCALE = 0.55f

/** Map centered on the car with a position marker and the route line. Attribution is always visible. */
@Composable
fun MapSurface(
    position: LatLon?,
    bearingDeg: Float?,
    route: Route?,
    modifier: Modifier = Modifier,
    zoom: Double = DEFAULT_ZOOM,
    headingUp: Boolean = true,
    tilted: Boolean = false,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val routeColor = routeLineColor(colors, dark).toArgb() // the theme's second accent
    val carColor = colors.primary.toArgb()
    val carRing = colors.onPrimary.toArgb()
    val buildingColor = colors.surfaceContainerHighest.toArgb()
    val styles = LocalMapStyles.current
    val styleUrl = if (dark) styles.dark else styles.light

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            // A car knob or keyboard moves focus between buttons; the map view must not grab it
            // (it would dim itself and use the arrow keys to pan). Touch panning is unaffected.
            isFocusable = false
            isFocusableInTouchMode = false
            defaultFocusHighlightEnabled = false
        }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { map = it }
        onDispose { }
    }

    LaunchedEffect(map, styleUrl, routeColor, carColor, carRing, buildingColor) {
        val m = map ?: return@LaunchedEffect
        styleReady = false
        m.uiSettings.isAttributionEnabled = false // shown as visible text below instead of an info button
        m.uiSettings.isLogoEnabled = false
        m.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            style.addSource(GeoJsonSource(ROUTE_SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
            style.addLayer(
                LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                    PropertyFactory.lineColor(routeColor),
                    PropertyFactory.lineWidth(6f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round"),
                ),
            )
            // 3D buildings from the map data's heights; hidden until the tilted view is turned on.
            // (The light style ships its own extrusions: switch those off so the two never overlap.)
            style.getLayer("building-3d")?.setProperties(PropertyFactory.visibility(Property.NONE))
            val buildings = FillExtrusionLayer(BUILDINGS_LAYER, "openmaptiles")
                .withSourceLayer("building")
                .withProperties(
                    PropertyFactory.fillExtrusionColor(buildingColor),
                    PropertyFactory.fillExtrusionHeight(Expression.coalesce(Expression.get("render_height"), Expression.literal(6))),
                    PropertyFactory.fillExtrusionBase(Expression.coalesce(Expression.get("render_min_height"), Expression.literal(0))),
                    PropertyFactory.fillExtrusionOpacity(0.85f),
                    PropertyFactory.visibility(Property.NONE),
                )
            buildings.minZoom = 14f
            if (style.getLayer("building") != null) style.addLayerAbove(buildings, "building") else style.addLayerBelow(buildings, ROUTE_LAYER)

            style.addImage(CAR_IMAGE, markerBitmap(body = carColor, arrow = carRing))
            style.addSource(GeoJsonSource(CAR_SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
            style.addLayer(
                SymbolLayer(CAR_LAYER, CAR_SOURCE).withProperties(
                    PropertyFactory.iconImage(CAR_IMAGE),
                    PropertyFactory.iconRotate(Expression.get("bearing")),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconSize(CAR_ICON_SCALE),
                ),
            )
            styleReady = true
        }
    }

    LaunchedEffect(styleReady, route) {
        val style = map?.style?.takeIf { styleReady } ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE) ?: return@LaunchedEffect
        val features = if (route == null) {
            emptyList()
        } else {
            listOf(Feature.fromGeometry(LineString.fromLngLats(route.points.map { Point.fromLngLat(it.lon, it.lat) })))
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(styleReady, tilted) {
        val style = map?.style?.takeIf { styleReady } ?: return@LaunchedEffect
        style.getLayer(BUILDINGS_LAYER)?.setProperties(
            PropertyFactory.visibility(if (tilted) Property.VISIBLE else Property.NONE),
        )
    }

    LaunchedEffect(styleReady, position, bearingDeg, zoom, headingUp, tilted) {
        val m = map ?: return@LaunchedEffect
        val style = m.style?.takeIf { styleReady } ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(CAR_SOURCE) ?: return@LaunchedEffect
        if (position == null) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
            return@LaunchedEffect
        }
        val car = Feature.fromGeometry(Point.fromLngLat(position.lon, position.lat))
        car.addNumberProperty("bearing", (bearingDeg ?: 0f).toDouble())
        source.setGeoJson(car)
        // Facing the direction of travel: put the car in the lower part of the map so more road ahead shows.
        val following = headingUp && bearingDeg != null
        m.setPadding(0, if (following) (mapView.height * LOOK_AHEAD_FRACTION).toInt() else 0, 0, 0)
        val camera = CameraPosition.Builder()
            .target(LatLng(position.lat, position.lon))
            .zoom(zoom)
            .bearing(if (headingUp) (bearingDeg ?: 0f).toDouble() else 0.0)
            .tilt(if (tilted) TILT_DEGREES else 0.0)
            .build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(camera), 1000)
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.matchParentSize())
        // Until the style has loaded the map draws plain white; hide that behind the theme color and fade it out.
        val cover by animateFloatAsState(if (styleReady) 0f else 1f, tween(350), label = "map-cover")
        val coverColor = colors.surfaceContainerHigh
        if (cover > 0.01f) Box(Modifier.matchParentSize().graphicsLayer { alpha = cover }.background(coverColor))
        Text(
            text = MAP_ATTRIBUTION,
            fontSize = 10.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 4.dp),
        )
    }
}
