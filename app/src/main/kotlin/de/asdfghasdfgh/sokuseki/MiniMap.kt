package de.asdfghasdfgh.sokuseki

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mudita.mmd.components.text.TextMMD
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point

/**
 * The last fix on the same monochrome OpenFreeMap style norikae walks on. It is a
 * preview, not a map to use: every gesture is off and there is only the dot.
 */
@Composable
fun MiniMap(lat: Double?, lon: Double?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context)
        // A SurfaceView does not compose with this layout; texture mode does.
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true))
            .apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { ready ->
            // The stock controls are too large for a 140 dp preview; the
            // attribution below is the visible credit instead.
            ready.uiSettings.isLogoEnabled = false
            ready.uiSettings.isAttributionEnabled = false
            ready.uiSettings.setAllGesturesEnabled(false)
            ready.setStyle(Style.Builder().fromUri("asset://map_style.json")) { loaded ->
                loaded.addSource(GeoJsonSource("position"))
                loaded.addLayer(
                    CircleLayer("position-halo", "position").withProperties(
                        circleRadius(7f),
                        circleColor("#ffffff"),
                    ),
                )
                loaded.addLayer(
                    CircleLayer("position-dot", "position").withProperties(
                        circleRadius(4f),
                        circleColor("#000000"),
                    ),
                )
                style = loaded
                map = ready
            }
        }
    }

    LaunchedEffect(style, lat, lon) {
        if (lat == null || lon == null) return@LaunchedEffect
        style?.getSourceAs<GeoJsonSource>("position")
            ?.setGeoJson(Feature.fromGeometry(Point.fromLngLat(lon, lat)))
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 15.0))
    }

    Box(modifier = modifier.background(Color.White)) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        if (lat == null || lon == null) {
            TextMMD(
                text = stringResource(R.string.map_no_position),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        TextMMD(
            text = "© OpenStreetMap contributors",
            fontSize = 8.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(Color.White)
                .padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
