package com.example.antharjala.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.antharjala.ui.theme.*
import java.io.File
import java.io.IOException

@Composable
fun AnalyticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val wells = BorewellRepository.borewellList
    val summary = summarize(wells)
    val areas = summarizeByArea(wells)

    AppScreen(
        title = "Water Analytics",
        onBack = onBack,
        actions = {
            IconButton(onClick = { shareCsv(context, wells.toList()) }, enabled = wells.isNotEmpty()) {
                Icon(Icons.Filled.Share, contentDescription = "Export as spreadsheet")
            }
        }
    ) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat("Total wells", summary.total.toString(), Modifier.weight(1f))
                    Stat("Average depth", summary.averageDepth?.let { "$it ft" } ?: "–", Modifier.weight(1f))
                }
            }
            item {
                InfoCard {
                    StatusLabel(WaterStatus.SAFE, "${summary.safe} safe (under $MODERATE_FROM_FT ft)")
                    StatusLabel(WaterStatus.MODERATE, "${summary.moderate} moderate ($MODERATE_FROM_FT–$CRITICAL_ABOVE_FT ft)")
                    StatusLabel(WaterStatus.CRITICAL, "${summary.critical} critical (over $CRITICAL_ABOVE_FT ft)")
                    if (summary.unknown > 0) StatusLabel(WaterStatus.UNKNOWN, "${summary.unknown} without a usable depth")
                    Text("Status is a simple guide based only on borewell depth.", color = TextMuted, fontSize = 13.sp)
                }
            }
            if (areas.isNotEmpty()) {
                item { Text("By area, deepest first", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                items(areas) { area ->
                    InfoCard {
                        Text(area.name, fontWeight = FontWeight.Bold)
                        Text(
                            (area.summary.averageDepth?.let { "$it ft average" } ?: "Depth not known") +
                                "  •  " + if (area.summary.total == 1) "1 well" else "${area.summary.total} wells",
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(title: String, value: String, modifier: Modifier) {
    InfoCard(modifier) {
        Text(title, color = TextMuted)
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

private fun shareCsv(context: Context, wells: List<BorewellData>) {
    try {
        val file = File(context.cacheDir, "exports/borewells.csv")
        file.parentFile?.mkdirs()
        file.writeText("\uFEFF" + toCsv(wells)) // The marker makes Excel read Kannada and other scripts correctly
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("borewells.csv", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share borewell data"))
    } catch (e: IOException) {
        Toast.makeText(context, "Could not create the file", Toast.LENGTH_LONG).show()
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app can share this file", Toast.LENGTH_LONG).show()
    }
}
