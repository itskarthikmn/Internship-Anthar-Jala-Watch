package com.example.antharjala.ui.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.antharjala.ui.theme.*
import java.util.Calendar
import java.util.Locale

private val soilTypes = listOf("Red Soil", "Black Soil", "Clay", "Sandy", "Loamy", "Laterite", "Rocky", "Other")

@Composable
fun AddBorewellScreen(onBack: () -> Unit) {
    val appContext = LocalContext.current.applicationContext
    val focus = LocalFocusManager.current

    var depth by rememberSaveable { mutableStateOf("") }
    var yieldValue by rememberSaveable { mutableStateOf("") }
    var soilType by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableStateOf("") }
    var locationName by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var accuracy by rememberSaveable { mutableStateOf<Int?>(null) }

    var errors by remember { mutableStateOf(FormErrors()) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }

    val finder = rememberLocationFinder {
        // Locale.US keeps the decimal point a "." on every phone language.
        latitude = String.format(Locale.US, "%.6f", it.latitude)
        longitude = String.format(Locale.US, "%.6f", it.longitude)
        accuracy = it.accuracy.toInt()
        errors = errors.copy(coordinates = null)
    }

    fun clear() {
        depth = ""; yieldValue = ""; soilType = ""; year = ""; locationName = ""
        latitude = ""; longitude = ""; accuracy = null
    }

    fun save() {
        focus.clearFocus()
        message = null
        val form = BorewellForm(depth, yieldValue, soilType, year, locationName, latitude, longitude)
        errors = validate(form, Calendar.getInstance().get(Calendar.YEAR))
        if (!errors.isEmpty) {
            failed = true
            message = "Please fix the fields marked in red."
            return
        }

        val well = form.toBorewell()
        val online = BorewellRepository.isConnected
        saving = online
        failed = false
        BorewellRepository.addBorewell(well) { accepted ->
            if (online) {
                saving = false
                failed = !accepted
                message = if (accepted) "Saved. Thank you for helping your community!"
                else "The server did not accept this entry. Nothing was saved."
                if (accepted) clear()
            }
            // Also covers a queued entry that is refused after the user has left this screen.
            if (!accepted) {
                Toast.makeText(appContext, "Could not save ${well.locationName}", Toast.LENGTH_LONG).show()
            }
        }
        if (!online) {
            message = "You are offline. The well is stored on this phone. Open the app when you have internet to upload it."
            clear()
        }
    }

    AppScreen("Add Borewell", onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field("Area / village name *", locationName, errors.locationName, KeyboardType.Text) { locationName = it.take(120); errors = errors.copy(locationName = null) }
                    Field("Depth (ft) *", depth, errors.depth) { depth = it.digits(4); errors = errors.copy(depth = null) }
                    Field("Yield (litres per hour)", yieldValue, errors.yieldValue) { yieldValue = it.digits(6); errors = errors.copy(yieldValue = null) }
                    Field("Year dug", year, errors.year) { year = it.digits(4); errors = errors.copy(year = null) }

                    Text("Soil type", color = TextMuted)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        soilTypes.forEach { soil ->
                            FilterChip(
                                selected = soilType == soil,
                                onClick = { soilType = if (soilType == soil) "" else soil },
                                label = { Text(soil) }
                            )
                        }
                    }

                    Text("Well location *", color = TextMuted)
                    OutlinedButton(
                        onClick = { finder.find() },
                        enabled = finder.state != LocationState.SEARCHING,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📍 I am at the well – use GPS") }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field("Latitude", latitude, null, KeyboardType.Text, Modifier.weight(1f)) { latitude = it.take(12); accuracy = null; errors = errors.copy(coordinates = null) }
                        Field("Longitude", longitude, null, KeyboardType.Text, Modifier.weight(1f)) { longitude = it.take(12); accuracy = null; errors = errors.copy(coordinates = null) }
                    }
                    finder.state.message?.let { Text(it, color = ModerateYellow) }
                    accuracy?.let { Text("GPS is accurate to about $it m", color = TextMuted) }
                    errors.coordinates?.let { Text(it, color = CriticalRed) }

                    Button(
                        onClick = ::save,
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo, contentColor = TextMain)
                    ) {
                        if (saving) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = TextMain, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (saving) "Saving…" else "Save Borewell")
                    }
                    message?.let { Text(it, color = if (failed) CriticalRed else SafeGreen) }
                    Text("Entries are public, including the exact location.", color = TextMuted, fontSize = 13.sp)

                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Community wells (${BorewellRepository.borewellList.size})",
                        color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Start)
                    )
                }
            }
            // Firebase keys sort by time, so reversing shows the newest first.
            items(BorewellRepository.borewellList.asReversed(), key = { it.id }) { WellCard(it) }
        }
    }
}

private fun String.digits(max: Int) = filter { it in '0'..'9' }.take(max)

@Composable
private fun Field(
    label: String,
    value: String,
    error: String?,
    keyboard: KeyboardType = KeyboardType.Number,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            capitalization = KeyboardCapitalization.Words
        ),
        modifier = modifier
    )
}
