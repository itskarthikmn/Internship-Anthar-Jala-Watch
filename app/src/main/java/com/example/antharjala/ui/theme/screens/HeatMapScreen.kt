package com.example.antharjala.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.antharjala.ui.theme.TextMuted
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.TileOverlay
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng

@Composable
fun HeatMapScreen(onBack: () -> Unit) {
    // Wells without a usable depth or location say nothing about water stress, so leave them out.
    val wells = BorewellRepository.borewellList.filter { it.hasLocation && it.depthFt != null }
    var mapLoaded by remember { mutableStateOf(false) }
    val camera = rememberWellsCamera(wells.map { LatLng(it.latitude, it.longitude) }, mapLoaded)

    val provider = remember(wells) {
        if (wells.isEmpty()) null
        else HeatmapTileProvider.Builder()
            .weightedData(wells.map { WeightedLatLng(LatLng(it.latitude, it.longitude), heatWeight(it.depthFt ?: 0)) })
            .radius(50)
            // A fixed scale, so a single shallow well stays green instead of becoming the "hottest" point.
            .maxIntensity(3.0)
            .build()
    }

    AppScreen("Heat Map", onBack) {
        Text(
            "Green: shallower wells. Red: very deep wells, or many wells close together.",
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        GoogleMap(
            modifier = Modifier.fillMaxWidth().weight(1f),
            cameraPositionState = camera,
            onMapLoaded = { mapLoaded = true }
        ) {
            if (provider != null) key(provider) { TileOverlay(tileProvider = provider) }
        }
    }
}
