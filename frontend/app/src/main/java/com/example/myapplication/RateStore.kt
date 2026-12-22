package com.example.myapplication

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local persistence for daily gold/silver rates, historical rate entries,
 * and formatted display helpers.
 */
object RateStore {

    private const val PREFS_NAME = "raj_gold_rates_prefs"
    private const val KEY_GOLD_24K = "gold_24k"
    private const val KEY_GOLD_22K = "gold_22k"
    private const val KEY_GOLD_18K = "gold_18k"
    private const val KEY_SILVER_RATE = "silver_rate"
    private const val KEY_GOLD_DATE = "gold_date"
    private const val KEY_SILVER_DATE = "silver_date"
    private const val KEY_LAST_UPDATED = "last_updated"
    private const val KEY_GOLD_HISTORY = "gold_history_json"
    private const val KEY_SILVER_HISTORY = "silver_history_json"

    private const val DEFAULT_GOLD_24K = 67500L
    private const val DEFAULT_GOLD_22K = 61800L
    private const val DEFAULT_GOLD_18K = 50500L
    private const val DEFAULT_SILVER = 92000L
    private const val DEFAULT_DATE = "19/12/2026"
    private const val DEFAULT_LAST_UPDATED = "Today : 09:00 AM"

    data class Snapshot(
        val gold24k: Long,
        val gold22k: Long,
        val gold18k: Long,
        val silverRate: Long,
        val goldDate: String,
        val silverDate: String,
        val lastUpdated: String
    )

    data class GoldHistoryEntry(
        val date: String,
        val rate24k: Long,
        val rate22k: Long,
        val rate18k: Long
    )

    data class SilverHistoryEntry(
        val date: String,
        val ratePerKg: Long
    )

    fun getSnapshot(context: Context): Snapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return Snapshot(
            gold24k = prefs.getLong(KEY_GOLD_24K, DEFAULT_GOLD_24K),
            gold22k = prefs.getLong(KEY_GOLD_22K, DEFAULT_GOLD_22K),
            gold18k = prefs.getLong(KEY_GOLD_18K, DEFAULT_GOLD_18K),
            silverRate = prefs.getLong(KEY_SILVER_RATE, DEFAULT_SILVER),
            goldDate = prefs.getString(KEY_GOLD_DATE, DEFAULT_DATE) ?: DEFAULT_DATE,
            silverDate = prefs.getString(KEY_SILVER_DATE, DEFAULT_DATE) ?: DEFAULT_DATE,
            lastUpdated = prefs.getString(KEY_LAST_UPDATED, DEFAULT_LAST_UPDATED) ?: DEFAULT_LAST_UPDATED
        )
    }

    fun saveGoldRates(
        context: Context,
        rate24k: Long,
        rate22k: Long,
        rate18k: Long,
        rateDate: String,
        lastUpdatedOverride: String? = null
    ) {
        val history = getGoldHistory(context).toMutableList()
        val existingIdx = history.indexOfFirst { it.date == rateDate }
        val entry = GoldHistoryEntry(rateDate, rate24k, rate22k, rate18k)
        if (existingIdx >= 0) {
            history[existingIdx] = entry
        } else {
            history.add(0, entry)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_GOLD_24K, rate24k)
            .putLong(KEY_GOLD_22K, rate22k)
            .putLong(KEY_GOLD_18K, rate18k)
            .putString(KEY_GOLD_DATE, rateDate)
            .putString(KEY_LAST_UPDATED, lastUpdatedOverride ?: formatUpdatedNow())
            .putString(KEY_GOLD_HISTORY, serializeGoldHistory(history))
            .apply()
    }

    fun saveSilverRate(
        context: Context,
        silverRate: Long,
        rateDate: String,
        lastUpdatedOverride: String? = null
    ) {
        val history = getSilverHistory(context).toMutableList()
        val existingIdx = history.indexOfFirst { it.date == rateDate }
        val entry = SilverHistoryEntry(rateDate, silverRate)
        if (existingIdx >= 0) {
            history[existingIdx] = entry
        } else {
            history.add(0, entry)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_SILVER_RATE, silverRate)
            .putString(KEY_SILVER_DATE, rateDate)
            .putString(KEY_LAST_UPDATED, lastUpdatedOverride ?: formatUpdatedNow())
            .putString(KEY_SILVER_HISTORY, serializeSilverHistory(history))
            .apply()
    }

    fun replaceHistoryFromServer(
        context: Context,
        goldHistory: List<GoldHistoryEntry>,
        silverHistory: List<SilverHistoryEntry>
    ) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (goldHistory.isNotEmpty()) {
            val latest = goldHistory.first()
            editor.putLong(KEY_GOLD_24K, latest.rate24k)
                .putLong(KEY_GOLD_22K, latest.rate22k)
                .putLong(KEY_GOLD_18K, latest.rate18k)
                .putString(KEY_GOLD_DATE, latest.date)
                .putString(KEY_GOLD_HISTORY, serializeGoldHistory(goldHistory))
        }
        if (silverHistory.isNotEmpty()) {
            val latestSilver = silverHistory.first()
            editor.putLong(KEY_SILVER_RATE, latestSilver.ratePerKg)
                .putString(KEY_SILVER_DATE, latestSilver.date)
                .putString(KEY_SILVER_HISTORY, serializeSilverHistory(silverHistory))
        }
        editor.apply()
    }

    fun getGoldHistory(context: Context): List<GoldHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_GOLD_HISTORY, null)
        if (raw == null) {
            val defaults = defaultGoldHistory()
            prefs.edit().putString(KEY_GOLD_HISTORY, serializeGoldHistory(defaults)).apply()
            return defaults
        }
        val list = mutableListOf<GoldHistoryEntry>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                GoldHistoryEntry(
                    date = obj.getString("date"),
                    rate24k = obj.getLong("rate24k"),
                    rate22k = obj.getLong("rate22k"),
                    rate18k = obj.getLong("rate18k")
                )
            )
        }
        return list
    }

    fun getSilverHistory(context: Context): List<SilverHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SILVER_HISTORY, null)
        if (raw == null) {
            val defaults = defaultSilverHistory()
            prefs.edit().putString(KEY_SILVER_HISTORY, serializeSilverHistory(defaults)).apply()
            return defaults
        }
        val list = mutableListOf<SilverHistoryEntry>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                SilverHistoryEntry(
                    date = obj.getString("date"),
                    ratePerKg = obj.getLong("ratePerKg")
                )
            )
        }
        return list
    }

    fun formatIndianNumber(amount: Long): String {
        val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
        return format.format(amount)
    }

    private fun serializeGoldHistory(list: List<GoldHistoryEntry>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("date", item.date)
                    put("rate24k", item.rate24k)
                    put("rate22k", item.rate22k)
                    put("rate18k", item.rate18k)
                }
            )
        }
        return array.toString()
    }

    private fun serializeSilverHistory(list: List<SilverHistoryEntry>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("date", item.date)
                    put("ratePerKg", item.ratePerKg)
                }
            )
        }
        return array.toString()
    }

    private fun defaultGoldHistory(): List<GoldHistoryEntry> = listOf(
        GoldHistoryEntry("19/12/2026", 67500L, 61800L, 50500L),
        GoldHistoryEntry("18/12/2026", 66800L, 61200L, 49900L),
        GoldHistoryEntry("17/12/2026", 66200L, 60700L, 49200L),
        GoldHistoryEntry("16/12/2026", 65900L, 60100L, 48800L)
    )

    private fun defaultSilverHistory(): List<SilverHistoryEntry> = listOf(
        SilverHistoryEntry("19/12/2026", 92000L),
        SilverHistoryEntry("18/12/2026", 91200L),
        SilverHistoryEntry("17/12/2026", 90700L),
        SilverHistoryEntry("16/12/2026", 91000L)
    )

    private fun formatUpdatedNow(): String {
        val timeText = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        return "Today : $timeText"
    }
}
