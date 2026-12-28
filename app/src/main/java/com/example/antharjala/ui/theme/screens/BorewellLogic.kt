package com.example.antharjala.ui.screens

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Plain Kotlin with no Android code, so all of it can be unit tested.

const val MODERATE_FROM_FT = 200
const val CRITICAL_ABOVE_FT = 300
const val MAX_DEPTH_FT = 5000
const val MAX_YIELD_LPH = 200_000
const val FIRST_YEAR = 1900

enum class WaterStatus(val label: String) {
    SAFE("Safe"),
    MODERATE("Moderate"),
    CRITICAL("Critical"),
    UNKNOWN("Unknown")
}

private val leadingNumber = Regex("""^\d+(\.\d+)?""")

/** Reads "450", "450.5" or "450 ft". Returns null when there is no usable number. */
fun parsePositiveNumber(text: String): Int? =
    leadingNumber.find(text.trim())?.value?.toDoubleOrNull()?.roundToInt()?.takeIf { it > 0 }

val BorewellData.depthFt: Int? get() = parsePositiveNumber(depth)
val BorewellData.yieldLph: Int? get() = parsePositiveNumber(yieldValue)

val BorewellData.status: WaterStatus
    get() {
        val feet = depthFt
        return when {
            feet == null -> WaterStatus.UNKNOWN
            feet < MODERATE_FROM_FT -> WaterStatus.SAFE
            feet <= CRITICAL_ABOVE_FT -> WaterStatus.MODERATE
            else -> WaterStatus.CRITICAL
        }
    }

/** Older entries saved without GPS have 0,0, which is in the sea near Africa. */
val BorewellData.hasLocation: Boolean get() = isUsableLocation(latitude, longitude)

fun isUsableLocation(latitude: Double, longitude: Double): Boolean =
    latitude in -90.0..90.0 && longitude in -180.0..180.0 && !(latitude == 0.0 && longitude == 0.0)

/** Heat map weight from 0.2 (shallow) to 3 (900 ft or deeper), so colour follows depth. */
fun heatWeight(depthFt: Int): Double = (depthFt / CRITICAL_ABOVE_FT.toDouble()).coerceIn(0.2, 3.0)

// ---------- Form ----------

data class BorewellForm(
    val depth: String,
    val yieldValue: String,
    val soilType: String,
    val year: String,
    val locationName: String,
    val latitude: String,
    val longitude: String
)

data class FormErrors(
    val depth: String? = null,
    val yieldValue: String? = null,
    val year: String? = null,
    val locationName: String? = null,
    val coordinates: String? = null
) {
    val isEmpty get() = this == FormErrors()
}

fun validate(form: BorewellForm, currentYear: Int): FormErrors {
    val depth = form.depth.trim().toIntOrNull()
    val yieldLph = form.yieldValue.trim().toIntOrNull()
    val year = form.year.trim().toIntOrNull()
    val latitude = form.latitude.trim().toDoubleOrNull()
    val longitude = form.longitude.trim().toDoubleOrNull()
    val name = form.locationName.trim()

    return FormErrors(
        depth = if (depth == null || depth !in 1..MAX_DEPTH_FT) "Enter a depth from 1 to $MAX_DEPTH_FT ft" else null,
        yieldValue = if (form.yieldValue.isNotBlank() && (yieldLph == null || yieldLph !in 0..MAX_YIELD_LPH))
            "Enter a whole number up to $MAX_YIELD_LPH, or leave blank" else null,
        year = if (form.year.isNotBlank() && (year == null || year !in FIRST_YEAR..currentYear))
            "Enter a year from $FIRST_YEAR to $currentYear, or leave blank" else null,
        locationName = if (name.length !in 2..120) "Enter the area or village name" else null,
        coordinates = if (latitude == null || longitude == null || !isUsableLocation(latitude, longitude))
            "Location is needed. Use GPS at the well, or type the coordinates" else null
    )
}

/** Call only after [validate] finds no errors. */
fun BorewellForm.toBorewell() = BorewellData(
    depth = depth.trim().toInt().toString(),
    yieldValue = yieldValue.trim(),
    soilType = soilType.trim(),
    year = year.trim(),
    locationName = locationName.trim(),
    latitude = latitude.trim().toDouble(),
    longitude = longitude.trim().toDouble()
)

// ---------- Summaries ----------

data class WellSummary(
    val total: Int,
    val safe: Int,
    val moderate: Int,
    val critical: Int,
    val unknown: Int,
    val averageDepth: Int?,
    val shallowest: Int?,
    val deepest: Int?,
    val averageYield: Int?
)

fun summarize(wells: List<BorewellData>): WellSummary {
    val depths = wells.mapNotNull { it.depthFt }
    val yields = wells.mapNotNull { it.yieldLph }
    val counts = wells.groupingBy { it.status }.eachCount()
    return WellSummary(
        total = wells.size,
        safe = counts[WaterStatus.SAFE] ?: 0,
        moderate = counts[WaterStatus.MODERATE] ?: 0,
        critical = counts[WaterStatus.CRITICAL] ?: 0,
        unknown = counts[WaterStatus.UNKNOWN] ?: 0,
        averageDepth = depths.averageOrNull(),
        shallowest = depths.minOrNull(),
        deepest = depths.maxOrNull(),
        averageYield = yields.averageOrNull()
    )
}

private fun List<Int>.averageOrNull(): Int? = if (isEmpty()) null else average().roundToInt()

data class AreaSummary(val name: String, val summary: WellSummary)

/** Groups wells by village, ignoring capitals and extra spaces. Deepest average first. */
fun summarizeByArea(wells: List<BorewellData>): List<AreaSummary> =
    wells.filter { it.locationName.isNotBlank() }
        .groupBy { it.locationName.trim().replace(Regex("\\s+"), " ").lowercase() }
        .map { (_, group) -> AreaSummary(group.first().locationName.trim(), summarize(group)) }
        .sortedByDescending { it.summary.averageDepth ?: 0 }

// ---------- Nearby ----------

data class NearbyWell(val well: BorewellData, val distanceKm: Double)

fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * 6371.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

fun wellsNear(wells: List<BorewellData>, latitude: Double, longitude: Double, radiusKm: Int): List<NearbyWell> =
    wells.filter { it.hasLocation }
        .map { NearbyWell(it, distanceKm(latitude, longitude, it.latitude, it.longitude)) }
        .filter { it.distanceKm <= radiusKm }
        .sortedBy { it.distanceKm }

// ---------- Export ----------

fun toCsv(wells: List<BorewellData>): String = buildString {
    append("Area,Depth (ft),Status,Yield (lph),Soil,Year,Latitude,Longitude\r\n")
    wells.forEach {
        val cells = listOf(
            csvText(it.locationName), csvText(it.depth), it.status.label, csvText(it.yieldValue),
            csvText(it.soilType), csvText(it.year), it.latitude.toString(), it.longitude.toString()
        )
        append(cells.joinToString(",")).append("\r\n")
    }
}

/** Quotes text, and stops a spreadsheet from running a value such as "=1+1" as a formula. */
private fun csvText(value: String): String {
    val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
    return "\"" + safe.replace("\"", "\"\"") + "\""
}
