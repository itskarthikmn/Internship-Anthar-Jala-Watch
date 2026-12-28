package com.example.antharjala.ui.screens

import com.google.firebase.database.Exclude

/** One borewell, stored in Firebase under `borewells/{id}`. */
data class BorewellData(
    val depth: String = "",
    val yieldValue: String = "",
    val soilType: String = "",
    val year: String = "",
    val locationName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    /** Firebase key. Kept out of the stored record. */
    @get:Exclude val id: String = ""
)
