package com.example.antharjala.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.antharjala.ui.theme.*

@Composable
fun AlertsScreen(onBack: () -> Unit) {
    val critical = BorewellRepository.borewellList
        .filter { it.status == WaterStatus.CRITICAL }
        .sortedByDescending { it.depthFt }

    AppScreen("Water Alerts", onBack) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                when {
                    critical.isNotEmpty() -> Text(
                        (if (critical.size == 1) "1 well is" else "${critical.size} wells are") +
                            " deeper than $CRITICAL_ABOVE_FT ft, a sign of water stress. Deepest first.",
                        color = TextMuted
                    )
                    BorewellRepository.loadState == LoadState.READY ->
                        Text("No wells deeper than $CRITICAL_ABOVE_FT ft have been reported.", color = SafeGreen)
                }
            }
            items(critical, key = { it.id }) { well ->
                WellCard(well, "${(well.depthFt ?: 0) - CRITICAL_ABOVE_FT} ft past the critical level")
            }
        }
    }
}
