package com.tensormind.binme

import com.tensormind.binme.data.LocalRecyclingDatabase
import com.tensormind.binme.data.ScanHistoryRepository
import com.tensormind.binme.data.remote.ActionPillData
import com.tensormind.binme.data.remote.ScanResultData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BinMeCoreTest {

    @Before
    fun setUp() {
        ScanHistoryRepository.resetForTesting(emptyList())
    }

    @Test
    fun offlineRule_greasyPizzaBox_routesToCompost() {
        val result = LocalRecyclingDatabase.lookupOfflineRule("greasy pizza box")
        assertEquals("Compost", result.category)
        assertTrue(result.actionPills.isNotEmpty())
        assertTrue(result.co2SavedKg > 0.0)
    }

    @Test
    fun offlineRule_cleanPizzaBox_routesToRecycle() {
        val result = LocalRecyclingDatabase.lookupOfflineRule("pizza box")
        assertEquals("Recycle", result.category)
    }

    @Test
    fun offlineRule_battery_providesDropOffGuidance() {
        val result = LocalRecyclingDatabase.lookupOfflineRule("lithium battery")
        assertEquals("Trash", result.category)
        assertTrue(result.nearbyLocations.isNotEmpty())
    }

    @Test
    fun scanHistory_addAndClear_updatesStateFlow() {
        val sample = ScanResultData(
            category = "Recycle",
            confidence = "97% confidence",
            itemName = "Aluminum Soda Can",
            description = "Clean aluminum cans are infinitely recyclable.",
            locationGuidanceTitle = "Yes, recycle in mixed bin",
            locationGuidanceSubtitle = "Rinse and place in blue bin.",
            actionPills = listOf(ActionPillData("Rinse", "Quick rinse", "water")),
            co2SavedKg = 0.21,
            landfillDivertedKg = 0.02
        )

        ScanHistoryRepository.addScanResult(sample)
        assertEquals(1, ScanHistoryRepository.historyList.value.size)
        assertEquals("Aluminum Soda Can", ScanHistoryRepository.historyList.value.first().itemName)
        assertEquals(0.21, ScanHistoryRepository.historyList.value.first().co2SavedKg, 0.001)

        ScanHistoryRepository.clearHistory()
        assertTrue(ScanHistoryRepository.historyList.value.isEmpty())
    }
}
