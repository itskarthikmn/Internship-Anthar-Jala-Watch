package com.example.antharjala.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

enum class LocationState { IDLE, SEARCHING, FOUND, DENIED, UNAVAILABLE }

class LocationFinder(val state: LocationState, val find: () -> Unit)

private val locationPermissions =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

fun hasLocationPermission(context: Context) = locationPermissions.any {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

/** Asks for permission when needed, then reads the phone's current position once per [LocationFinder.find]. */
@Composable
fun rememberLocationFinder(onLocation: (Location) -> Unit): LocationFinder {
    val context = LocalContext.current
    val currentOnLocation by rememberUpdatedState(onLocation)
    var state by remember { mutableStateOf(LocationState.IDLE) }

    @SuppressLint("MissingPermission") // Only called after hasLocationPermission
    fun read() {
        state = LocationState.SEARCHING
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnCompleteListener { task ->
                val location = if (task.isSuccessful) task.result else null
                if (location == null) {
                    state = LocationState.UNAVAILABLE
                } else {
                    state = LocationState.FOUND
                    currentOnLocation(location)
                }
            }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocationPermission(context)) read() else state = LocationState.DENIED
    }

    return LocationFinder(state) {
        if (hasLocationPermission(context)) read() else launcher.launch(locationPermissions)
    }
}

val LocationState.message: String?
    get() = when (this) {
        LocationState.SEARCHING -> "Finding your location…"
        LocationState.DENIED -> "Location permission is off. Allow it in the phone's Settings."
        LocationState.UNAVAILABLE -> "Could not find your location. Turn on GPS, go outdoors and try again."
        else -> null
    }
