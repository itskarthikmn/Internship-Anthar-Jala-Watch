package com.example.antharjala.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.antharjala.ui.theme.*
import kotlinx.coroutines.delay

val WaterStatus.color: Color
    get() = when (this) {
        WaterStatus.SAFE -> SafeGreen
        WaterStatus.MODERATE -> ModerateYellow
        WaterStatus.CRITICAL -> CriticalRed
        WaterStatus.UNKNOWN -> TextMuted
    }

/** Title bar with a back button, plus the offline and error messages every data screen needs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(
    title: String,
    onBack: () -> Unit,
    showDataStatus: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Night)
            )
        },
        containerColor = Night
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            if (showDataStatus) DataStatusBanner()
            content()
        }
    }
}

@Composable
fun DataStatusBanner() {
    val connected = BorewellRepository.isConnected
    // Connecting takes a moment, so wait before calling it offline.
    var offline by remember { mutableStateOf(false) }
    LaunchedEffect(connected) {
        if (connected) offline = false else { delay(4000); offline = true }
    }

    when {
        BorewellRepository.loadState == LoadState.FAILED -> Banner("Could not load borewells.") {
            TextButton(onClick = { BorewellRepository.retry() }) { Text("Try again") }
        }
        offline -> Banner("You are offline. Showing wells saved on this phone.")
        BorewellRepository.loadState == LoadState.LOADING -> LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun Banner(message: String, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(NightCard).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, color = ModerateYellow, modifier = Modifier.weight(1f))
        action()
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NightCard, contentColor = TextMain)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Status is always written out as well as coloured, for people who cannot tell the colours apart. */
@Composable
fun StatusLabel(status: WaterStatus, text: String = status.label) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(status.color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = status.color, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun WellCard(well: BorewellData, note: String? = null) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                well.locationName.trim().ifBlank { "Unnamed area" },
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusLabel(well.status)
        }
        Text(well.depthFt?.let { "$it ft deep" } ?: "Depth not known")
        val details = listOfNotNull(
            well.yieldLph?.let { "$it lph" },
            well.soilType.trim().ifBlank { null },
            well.year.trim().ifBlank { null }?.let { "dug $it" }
        )
        if (details.isNotEmpty()) Text(details.joinToString("  •  "), color = TextMuted)
        if (note != null) Text(note, color = IndigoLight)
    }
}
