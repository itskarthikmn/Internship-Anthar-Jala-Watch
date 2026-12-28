package com.example.antharjala.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.antharjala.ui.theme.*
import java.util.Locale

/** Answers the question people have before spending money on a borewell: how deep did my neighbours go? */
@Composable
fun NearbyScreen(onBack: () -> Unit) {
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var radiusKm by rememberSaveable { mutableIntStateOf(5) }

    val finder = rememberLocationFinder {
        latitude = it.latitude
        longitude = it.longitude
    }
    LaunchedEffect(Unit) { if (latitude == null) finder.find() }

    val lat = latitude
    val lng = longitude
    val nearby = if (lat == null || lng == null) emptyList()
    else wellsNear(BorewellRepository.borewellList, lat, lng, radiusKm)
    val summary = summarize(nearby.map { it.well })

    AppScreen("Check Before You Drill", onBack) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 5, 10, 25).forEach { km ->
                        FilterChip(selected = radiusKm == km, onClick = { radiusKm = km }, label = { Text("$km km") })
                    }
                }
                finder.state.message?.let { Text(it, color = ModerateYellow) }
                OutlinedButton(
                    onClick = { finder.find() },
                    enabled = finder.state != LocationState.SEARCHING,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("📍 Update my location") }
            }

            if (lat != null) item {
                InfoCard {
                    if (nearby.isEmpty()) {
                        Text("No wells recorded within $radiusKm km", fontWeight = FontWeight.Bold)
                        Text("Try a wider distance, or add the wells you know about.", color = TextMuted)
                    } else {
                        Text(
                            if (summary.total == 1) "1 well within $radiusKm km" else "${summary.total} wells within $radiusKm km",
                            fontWeight = FontWeight.Bold
                        )
                        summary.averageDepth?.let {
                            Text("$it ft average depth", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text("From ${summary.shallowest} ft to ${summary.deepest} ft")
                        }
                        Text(summary.averageYield?.let { "Average yield $it litres per hour" } ?: "No yield recorded nearby")
                        if (summary.total < 5) Text("Only a few wells are recorded here, so treat this as a rough guide.", color = ModerateYellow)
                    }
                    Text(
                        "Based on community reports, which are not checked. Ask a groundwater expert for a site survey before drilling.",
                        color = TextMuted, fontSize = 13.sp
                    )
                }
            }

            items(nearby, key = { it.well.id }) {
                WellCard(it.well, String.format(Locale.US, "%.1f km away", it.distanceKm))
            }
        }
    }
}
