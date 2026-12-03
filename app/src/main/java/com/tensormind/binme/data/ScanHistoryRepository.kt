package com.tensormind.binme.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tensormind.binme.data.remote.ScanResultData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryItem(
    val id: String,
    val itemName: String,
    val category: String,
    val confidence: String,
    val timestamp: String,
    val description: String,
    val co2SavedKg: Double = 0.12,
    val landfillDivertedKg: Double = 0.05
)

object ScanHistoryRepository {
    private const val PREFS_NAME = "binme_scan_history_prefs"
    private const val KEY_HISTORY_JSON = "history_items_json"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null

    private val defaultSeedHistory = listOf(
        HistoryItem(
            id = "1",
            itemName = "Plastic Water Bottle (PET #1)",
            category = "Recycle",
            confidence = "94% confidence",
            timestamp = "Today, 10:15 AM",
            description = "Recyclable in Lake Oswego mixed recycling bin after rinsing.",
            co2SavedKg = 0.18,
            landfillDivertedKg = 0.04
        ),
        HistoryItem(
            id = "2",
            itemName = "Greasy Pizza Box",
            category = "Compost",
            confidence = "91% confidence",
            timestamp = "Yesterday, 7:40 PM",
            description = "Compostable in Lake Oswego curbside green bin.",
            co2SavedKg = 0.25,
            landfillDivertedKg = 0.35
        )
    )

    private val _historyList = MutableStateFlow<List<HistoryItem>>(defaultSeedHistory)
    val historyList: StateFlow<List<HistoryItem>> = _historyList.asStateFlow()

    /** Initializes persistent SharedPreferences storage and loads saved scan history. */
    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = appPrefs
        val savedJson = appPrefs.getString(KEY_HISTORY_JSON, null)
        if (!savedJson.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<HistoryItem>>() {}.type
                val restored: List<HistoryItem>? = gson.fromJson(savedJson, type)
                if (restored != null) {
                    _historyList.value = restored
                }
            } catch (_: Exception) {
                // Keep default seed history if stored JSON is malformed
            }
        }
    }

    fun addScanResult(result: ScanResultData) {
        val currentTime = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
        val newItem = HistoryItem(
            id = System.currentTimeMillis().toString(),
            itemName = result.itemName,
            category = result.category,
            confidence = result.confidence,
            timestamp = currentTime,
            description = result.description,
            co2SavedKg = result.co2SavedKg,
            landfillDivertedKg = result.landfillDivertedKg
        )
        val updated = listOf(newItem) + _historyList.value
        _historyList.value = updated
        persist(updated)
    }

    fun clearHistory() {
        _historyList.value = emptyList()
        persist(emptyList())
    }

    /** Resets in-memory state (useful for unit tests). */
    internal fun resetForTesting(items: List<HistoryItem> = defaultSeedHistory) {
        prefs = null
        _historyList.value = items
    }

    private fun persist(items: List<HistoryItem>) {
        prefs?.edit()?.putString(KEY_HISTORY_JSON, gson.toJson(items))?.apply()
    }
}
