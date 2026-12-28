package com.example.antharjala

import com.example.antharjala.ui.screens.*
import org.junit.Assert.*
import org.junit.Test

class BorewellLogicTest {

    private fun well(depth: String, area: String = "Hebbal", lat: Double = 13.0, lng: Double = 77.6, yieldValue: String = "") =
        BorewellData(depth = depth, locationName = area, latitude = lat, longitude = lng, yieldValue = yieldValue)

    private val goodForm = BorewellForm("450", "1000", "Clay", "2018", " Hebbal ", "13.035", "77.597")

    @Test fun `status changes at 200 and 300 feet`() {
        val expected = mapOf("199" to WaterStatus.SAFE, "200" to WaterStatus.MODERATE,
            "300" to WaterStatus.MODERATE, "301" to WaterStatus.CRITICAL)
        expected.forEach { (depth, status) -> assertEquals(depth, status, well(depth).status) }
    }

    @Test fun `unreadable depth is unknown, never safe`() {
        listOf("", "abc", "0", "-5").forEach { assertEquals(it, WaterStatus.UNKNOWN, well(it).status) }
    }

    @Test fun `older entries with units still count`() {
        assertEquals(WaterStatus.CRITICAL, well("450 ft").status)
        assertEquals(451, well("450.6").depthFt)
    }

    @Test fun `a complete form passes and is trimmed`() {
        assertTrue(validate(goodForm, 2026).isEmpty)
        assertEquals("Hebbal", goodForm.toBorewell().locationName)
    }

    @Test fun `optional fields can be blank`() {
        assertTrue(validate(goodForm.copy(yieldValue = "", soilType = "", year = ""), 2026).isEmpty)
    }

    @Test fun `bad values are each reported`() {
        val errors = validate(BorewellForm("0", "x", "", "2027", " ", "", ""), 2026)
        assertNotNull(errors.depth)
        assertNotNull(errors.yieldValue)
        assertNotNull(errors.year)
        assertNotNull(errors.locationName)
        assertNotNull(errors.coordinates)
    }

    @Test fun `zero and out of range coordinates are refused`() {
        listOf("0" to "0", "91" to "77", "13" to "181", "NaN" to "77").forEach { (lat, lng) ->
            assertNotNull("$lat,$lng", validate(goodForm.copy(latitude = lat, longitude = lng), 2026).coordinates)
        }
    }

    @Test fun `average ignores wells without a depth`() {
        val summary = summarize(listOf(well("100"), well("400"), well("")))
        assertEquals(250, summary.averageDepth)
        assertEquals(1, summary.unknown)
        assertEquals(3, summary.total)
    }

    @Test fun `summary of nothing has no average`() {
        assertNull(summarize(emptyList()).averageDepth)
    }

    @Test fun `areas ignore capitals and spacing`() {
        val areas = summarizeByArea(listOf(well("100", "Hebbal"), well("300", " hebbal "), well("500", "Yelahanka")))
        assertEquals(listOf("Yelahanka", "Hebbal"), areas.map { it.name })
        assertEquals(200, areas[1].summary.averageDepth)
    }

    @Test fun `distance is right for Bengaluru to Mysuru`() {
        assertEquals(128.0, distanceKm(12.9716, 77.5946, 12.2958, 76.6394), 3.0)
    }

    @Test fun `nearby is limited, sorted and skips wells without location`() {
        val wells = listOf(well("1", "far", 14.0), well("2", "near", 13.02), well("3", "here"), well("4", "none", 0.0, 0.0))
        assertEquals(listOf("here", "near"), wellsNear(wells, 13.0, 77.6, 5).map { it.well.locationName })
    }

    @Test fun `heat follows depth within limits`() {
        assertEquals(0.2, heatWeight(10), 0.0)
        assertEquals(1.0, heatWeight(300), 0.0)
        assertEquals(3.0, heatWeight(5000), 0.0)
    }

    @Test fun `csv escapes quotes and disarms formulas`() {
        val row = toCsv(listOf(well("450", "=HYPERLINK(\"x\")"))).lines()[1]
        assertTrue(row, row.startsWith("\"'=HYPERLINK(\"\"x\"\")\",\"450\",Critical"))
    }
}
