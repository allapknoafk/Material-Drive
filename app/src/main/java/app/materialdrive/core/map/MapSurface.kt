package app.materialdrive.core.map

import android.graphics.RectF
import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.materialdrive.core.nav.LatLon
import app.materialdrive.core.nav.Route
import app.materialdrive.core.settings.MarkerStyle
import app.materialdrive.ui.theme.routeLineColor
import com.google.gson.JsonParser
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

const val MAP_ATTRIBUTION = "© OpenStreetMap contributors · © OpenMapTiles"

private const val ROUTE_SOURCE = "md-route-source"
private const val ROUTE_LAYER = "md-route-layer"
private const val CAR_SOURCE = "md-car-source"
private const val CAR_LAYER = "md-car-layer"
private const val CAR_IMAGE = "md-car"
private const val BUILDINGS_LAYER = "md-buildings-3d"
private const val PINS_SOURCE = "md-pins-source"
private const val PINS_LAYER = "md-pins-layer"
private const val SINGLE_FIT_DEG = 0.001

data class MapPin(val id: String, val at: LatLon)
private const val LOOK_AHEAD_FRACTION = 0.3f
private const val TILT_DEGREES = 55.0
private const val CAR_ICON_SCALE = 0.55f
private const val FIT_PADDING_DP = 48

@Composable
fun MapSurface(
    position: LatLon?,
    bearingDeg: Float?,
    route: Route?,
    modifier: Modifier = Modifier,
    zoom: Double = DEFAULT_ZOOM,
    headingUp: Boolean = true,
    tilted: Boolean = false,
    following: Boolean = true,
    onUserPan: () -> Unit = {},
    marker: MarkerStyle = LocalMarkerStyle.current,
    pins: List<MapPin> = emptyList(),
    selectedPin: String? = null,
    onPin: (String) -> Unit = {},
    fit: List<LatLon>? = null,
    fitTopInset: Dp = 0.dp,
    fitStartInset: Dp = 0.dp,
    fitBottomInset: Dp = 0.dp,
    followStartInset: Dp = 0.dp,
    followBottomInset: Dp = 0.dp,
    attributionInsets: WindowInsets = WindowInsets(0),
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val routeColor = routeLineColor(colors, dark).toArgb()
    val carColor = colors.primary.toArgb()
    val carDetail = colors.onPrimary.toArgb()
    val buildingColor = colors.surfaceContainerHighest.toArgb()
    val styles = LocalMapStyles.current
    val styleUrl = if (dark) styles.dark else styles.light

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
            defaultFocusHighlightEnabled = false
            // Keep drags from scrolling a parent; MapLibre still gets the gesture.
            setOnTouchListener { v, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    val lastView = remember { object { var value: ViewState? = null } }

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

    val panned by rememberUpdatedState(onUserPan)
    DisposableEffect(map) {
        val m = map ?: return@DisposableEffect onDispose { }
        val listener = MapLibreMap.OnCameraMoveStartedListener { reason ->
            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) panned()
        }
        m.addOnCameraMoveStartedListener(listener)
        onDispose { m.removeOnCameraMoveStartedListener(listener) }
    }

    val pinTapped by rememberUpdatedState(onPin)
    DisposableEffect(map) {
        val m = map ?: return@DisposableEffect onDispose { }
        // A finger-sized box, since the pins are only a few dp across.
        val slop = 12 * context.resources.displayMetrics.density
        val listener = MapLibreMap.OnMapClickListener { latLng ->
            val p = m.projection.toScreenLocation(latLng)
            val hit = m.queryRenderedFeatures(RectF(p.x - slop, p.y - slop, p.x + slop, p.y + slop), PINS_LAYER)
            val id = hit.firstNotNullOfOrNull { it.getStringProperty("id") } ?: return@OnMapClickListener false
            pinTapped(id)
            true
        }
        m.addOnMapClickListener(listener)
        onDispose { m.removeOnMapClickListener(listener) }
    }

    LaunchedEffect(map, styleUrl, styles.blackBackground, marker, routeColor, carColor, carDetail, buildingColor) {
        val m = map ?: return@LaunchedEffect
        styleReady = false
        m.uiSettings.isAttributionEnabled = false // shown as text instead
        m.uiSettings.isLogoEnabled = false
        m.uiSettings.isCompassEnabled = false
        m.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            scaleLabels(style)
            tint(style, styleTints(styleUrl))
            if (styles.blackBackground) {
                val background = style.getLayer("background") as? BackgroundLayer
                background?.setProperties(PropertyFactory.backgroundColor("#000000"))
            }
            style.addSource(GeoJsonSource(ROUTE_SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
            style.addLayer(
                LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                    PropertyFactory.lineColor(routeColor),
                    PropertyFactory.lineWidth(6f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round"),
                ),
            )
            style.getLayer("building-3d")?.setProperties(PropertyFactory.visibility(Property.NONE))
            val buildingHeight = Expression.coalesce(Expression.get("render_height"), Expression.literal(6))
            val buildingBase = Expression.coalesce(Expression.get("render_min_height"), Expression.literal(0))
            val buildings = FillExtrusionLayer(BUILDINGS_LAYER, "openmaptiles")
                .withSourceLayer("building")
                .withProperties(
                    PropertyFactory.fillExtrusionColor(buildingColor),
                    PropertyFactory.fillExtrusionHeight(buildingHeight),
                    PropertyFactory.fillExtrusionBase(buildingBase),
                    PropertyFactory.fillExtrusionOpacity(0.85f),
                    PropertyFactory.visibility(Property.NONE),
                )
            buildings.minZoom = 14f
            if (style.getLayer("building") != null) {
                style.addLayerAbove(buildings, "building")
            } else {
                style.addLayerBelow(buildings, ROUTE_LAYER)
            }

            style.addSource(GeoJsonSource(PINS_SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
            val selected = Expression.eq(Expression.get("selected"), Expression.literal(true))
            val pinRadius = Expression.switchCase(selected, Expression.literal(9f), Expression.literal(6f))
            val pinStroke = Expression.switchCase(selected, Expression.literal(3f), Expression.literal(0f))
            style.addLayer(
                CircleLayer(PINS_LAYER, PINS_SOURCE).withProperties(
                    PropertyFactory.circleColor(carColor),
                    PropertyFactory.circleRadius(pinRadius),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(pinStroke),
                ),
            )

            style.addImage(CAR_IMAGE, markerBitmap(marker, body = carColor, detail = carDetail))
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

    LaunchedEffect(styleReady, pins, selectedPin) {
        val style = map?.style?.takeIf { styleReady } ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(PINS_SOURCE) ?: return@LaunchedEffect
        // Selected last so it draws on top of its neighbours.
        val features = pins.sortedBy { it.id == selectedPin }.map { pin ->
            Feature.fromGeometry(Point.fromLngLat(pin.at.lon, pin.at.lat)).apply {
                addStringProperty("id", pin.id)
                addBooleanProperty("selected", pin.id == selectedPin)
            }
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    // Refit on a new list or a rotation, a frame later so the map has its new size.
    LaunchedEffect(map, fit, fitStartInset) {
        val m = map ?: return@LaunchedEffect
        val points = fit ?: return@LaunchedEffect
        withFrameNanos { }
        val density = context.resources.displayMetrics.density
        val pad = (FIT_PADDING_DP * density).toInt()
        val top = pad + (fitTopInset.value * density).toInt()
        val start = pad + (fitStartInset.value * density).toInt()
        val bottom = pad + (fitBottomInset.value * density).toInt()
        val target = runCatching {
            // A single point gets a small box around it, so it lands in the clear area like a list does.
            val bounds = if (points.size == 1) {
                val p = points[0]
                LatLngBounds.from(
                    p.lat + SINGLE_FIT_DEG,
                    p.lon + SINGLE_FIT_DEG,
                    p.lat - SINGLE_FIT_DEG,
                    p.lon - SINGLE_FIT_DEG,
                )
            } else {
                LatLngBounds.Builder().includes(points.map { LatLng(it.lat, it.lon) }).build()
            }
            m.getCameraForLatLngBounds(bounds, intArrayOf(start, top, pad, bottom))
        }.getOrNull() ?: return@LaunchedEffect
        m.setPadding(0, 0, 0, 0)
        val camera = CameraPosition.Builder(target).zoom(minOf(target.zoom, zoom)).bearing(0.0).tilt(0.0).build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(camera), 1000)
    }

    LaunchedEffect(styleReady, tilted) {
        val style = map?.style?.takeIf { styleReady } ?: return@LaunchedEffect
        style.getLayer(BUILDINGS_LAYER)?.setProperties(
            PropertyFactory.visibility(if (tilted) Property.VISIBLE else Property.NONE),
        )
    }

    LaunchedEffect(
        styleReady,
        position,
        bearingDeg,
        zoom,
        headingUp,
        tilted,
        following,
        followStartInset,
        followBottomInset,
    ) {
        val m = map ?: return@LaunchedEffect
        val style = m.style?.takeIf { styleReady } ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(CAR_SOURCE) ?: return@LaunchedEffect
        val view = ViewState(zoom, tilted, headingUp)
        val before = lastView.value
        lastView.value = view
        if (position == null) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
            if (!shouldIdleMove(before, view)) return@LaunchedEffect
            val now = m.cameraPosition
            val want = idleCamera(zoom, headingUp = headingUp, tilted = tilted, bearingDeg = bearingDeg)
            // Drop the look-ahead padding left over from following a fix.
            val camera = CameraPosition.Builder(now).zoom(want.zoom).bearing(want.bearing).tilt(want.tilt)
                .padding(0.0, 0.0, 0.0, 0.0).build()
            m.animateCamera(CameraUpdateFactory.newCameraPosition(camera), 1000)
            return@LaunchedEffect
        }
        val car = Feature.fromGeometry(Point.fromLngLat(position.lon, position.lat))
        car.addNumberProperty("bearing", (bearingDeg ?: 0f).toDouble())
        source.setGeoJson(car)
        if (!following) return@LaunchedEffect
        val lookAhead = headingUp && bearingDeg != null
        val density = context.resources.displayMetrics.density
        val pad = followPadding(
            mapView.width, mapView.height, lookAhead,
            (followStartInset.value * density).toInt(), (followBottomInset.value * density).toInt(),
        )
        m.setPadding(pad.start, pad.top, pad.end, pad.bottom)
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
        val cover by animateFloatAsState(if (styleReady) 0f else 1f, tween(350), label = "map-cover")
        val coverColor = colors.surfaceContainerHigh
        if (cover > 0.01f) Box(Modifier.matchParentSize().graphicsLayer { alpha = cover }.background(coverColor))
        Text(
            text = MAP_ATTRIBUTION,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(attributionInsets)
                .padding(start = 8.dp, bottom = 4.dp),
        )
    }
}

private fun tint(style: Style, colors: Map<String, String>) {
    for ((id, color) in colors) {
        when (val layer = style.getLayer(id)) {
            is FillLayer -> layer.setProperties(PropertyFactory.fillColor(color))
            is LineLayer -> layer.setProperties(PropertyFactory.lineColor(color))
            else -> Unit
        }
    }
}

private fun scaleLabels(style: Style) {
    for (layer in style.layers) {
        if (layer !is SymbolLayer) continue
        runCatching {
            val size = layer.textSize
            val scaled = when {
                size.isNull -> return@runCatching
                size.isExpression -> {
                    val expression = JsonParser.parseString(size.expression.toString())
                    Expression.raw(scaleTextSize(expression, LABEL_SCALE).toString())
                }
                else -> Expression.literal((size.value ?: return@runCatching) * LABEL_SCALE)
            }
            layer.setProperties(PropertyFactory.textSize(scaled))
        }
    }
}

internal data class CameraWish(val zoom: Double, val bearing: Double, val tilt: Double)

// With no fix there is no target to follow, so only zoom, tilt and heading change.
internal fun idleCamera(
    zoom: Double, headingUp: Boolean, tilted: Boolean, bearingDeg: Float?,
): CameraWish = CameraWish(
    zoom = zoom,
    bearing = if (headingUp) (bearingDeg ?: 0f).toDouble() else 0.0,
    tilt = if (tilted) TILT_DEGREES else 0.0,
)

internal data class FollowPadding(val start: Int, val top: Int, val end: Int, val bottom: Int)

// Cards over the map take at most two thirds of it, so the car always has somewhere to go.
internal fun followPadding(
    widthPx: Int,
    heightPx: Int,
    lookAhead: Boolean,
    startPx: Int,
    bottomPx: Int,
): FollowPadding {
    val start = startPx.coerceIn(0, widthPx * 2 / 3)
    val bottom = bottomPx.coerceIn(0, heightPx * 2 / 3)
    val top = if (lookAhead) ((heightPx - bottom) * LOOK_AHEAD_FRACTION).toInt() else 0
    return FollowPadding(start, top, 0, bottom)
}

internal data class ViewState(val zoom: Double, val tilted: Boolean, val headingUp: Boolean)

// The first pass keeps the initial world view; only a real change moves the camera without a fix.
internal fun shouldIdleMove(before: ViewState?, now: ViewState): Boolean = before != null && before != now
