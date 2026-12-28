package com.example.antharjala.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*

private val bengaluru = LatLng(12.9716, 77.5946)

/** Starts on Bengaluru, then moves once to show every well. */
@Composable
fun rememberWellsCamera(points: List<LatLng>, mapLoaded: Boolean): CameraPositionState {
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(bengaluru, 10f) }
    var fitted by remember { mutableStateOf(false) }
    LaunchedEffect(mapLoaded, points) {
        if (mapLoaded && !fitted && points.isNotEmpty()) {
            val bounds = LatLngBounds.builder().apply { points.forEach(::include) }.build()
            camera.move(CameraUpdateFactory.newLatLngBounds(bounds, 150))
            // A single well would otherwise zoom in to one rooftop.
            if (camera.position.zoom > 14f) camera.move(CameraUpdateFactory.zoomTo(14f))
            fitted = true
        }
    }
    return camera
}

@Composable
fun MapScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val wells = BorewellRepository.borewellList.filter { it.hasLocation }
    val missing = BorewellRepository.borewellList.size - wells.size
    var shown by remember { mutableStateOf<WaterStatus?>(null) }
    var mapLoaded by remember { mutableStateOf(false) }
    val camera = rememberWellsCamera(wells.map { LatLng(it.latitude, it.longitude) }, mapLoaded)

    AppScreen("Water Map", onBack) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = shown == null, onClick = { shown = null }, label = { Text("All") })
            listOf(WaterStatus.SAFE, WaterStatus.MODERATE, WaterStatus.CRITICAL).forEach { status ->
                FilterChip(selected = shown == status, onClick = { shown = status }, label = { StatusLabel(status) })
            }
        }
        if (missing > 0) {
            Text(
                "$missing not shown: saved without a location",
                color = com.example.antharjala.ui.theme.TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        GoogleMap(
            modifier = Modifier.fillMaxWidth().weight(1f),
            cameraPositionState = camera,
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission(context)),
            onMapLoaded = { mapLoaded = true }
        ) {
            wells.filter { shown == null || it.status == shown }.forEach { well ->
                key(well.id) {
                    Marker(
                        state = remember { MarkerState(LatLng(well.latitude, well.longitude)) },
                        title = well.locationName,
                        snippet = well.depthFt?.let { "$it ft deep, ${well.status.label.lowercase()}" } ?: "Depth not known",
                        icon = BitmapDescriptorFactory.defaultMarker(well.status.markerHue)
                    )
                }
            }
        }
    }
}

private val WaterStatus.markerHue: Float
    get() = when (this) {
        WaterStatus.SAFE -> BitmapDescriptorFactory.HUE_GREEN
        WaterStatus.MODERATE -> BitmapDescriptorFactory.HUE_YELLOW
        WaterStatus.CRITICAL -> BitmapDescriptorFactory.HUE_RED
        WaterStatus.UNKNOWN -> BitmapDescriptorFactory.HUE_AZURE
    }
