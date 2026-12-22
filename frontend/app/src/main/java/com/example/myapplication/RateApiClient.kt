package com.example.myapplication

import android.content.Context
import org.json.JSONObject

/**
 * Network API client for saving and fetching Gold & Silver rates
 * from the Node.js + MongoDB Atlas backend (`gold_rates` and `silver_rates` collections).
 */
object RateApiClient {

    sealed class SaveResult {
        data object Success : SaveResult()
        data class Failure(val message: String) : SaveResult()
    }

    fun saveGoldRates(
        context: Context,
        rate24k: Long,
        rate22k: Long,
        rate18k: Long,
        rateDate: String,
        callback: (SaveResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = OwnerAuthClient.getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(SaveResult.Failure("Owner session expired. Please login again."))
            return
        }

        val payload = JSONObject().apply {
            put("rate24k", rate24k)
            put("rate22k", rate22k)
            put("rate18k", rate18k)
            put("date", rateDate)
        }

        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/rates/gold",
            method = "POST",
            bodyJson = payload,
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val lastUpdated = response.json.optString("lastUpdated").takeIf { it.isNotBlank() }
                    RateStore.saveGoldRates(appContext, rate24k, rate22k, rate18k, rateDate, lastUpdated)
                    callback(SaveResult.Success)
                }

                is OwnerAuthClient.ApiResponse.Failure -> {
                    callback(SaveResult.Failure(response.message))
                }
            }
        }
    }

    fun saveSilverRate(
        context: Context,
        ratePerKg: Long,
        rateDate: String,
        callback: (SaveResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = OwnerAuthClient.getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(SaveResult.Failure("Owner session expired. Please login again."))
            return
        }

        val payload = JSONObject().apply {
            put("ratePerKg", ratePerKg)
            put("date", rateDate)
        }

        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/rates/silver",
            method = "POST",
            bodyJson = payload,
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val lastUpdated = response.json.optString("lastUpdated").takeIf { it.isNotBlank() }
                    RateStore.saveSilverRate(appContext, ratePerKg, rateDate, lastUpdated)
                    callback(SaveResult.Success)
                }

                is OwnerAuthClient.ApiResponse.Failure -> {
                    callback(SaveResult.Failure(response.message))
                }
            }
        }
    }

    fun syncLatestRates(context: Context, onSynced: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/rates/latest",
            method = "GET"
        ) { response ->
            if (response is OwnerAuthClient.ApiResponse.Success) {
                val lastUpdated = response.json.optString("lastUpdated").takeIf { it.isNotBlank() }
                response.json.optJSONObject("gold")?.let { gold ->
                    RateStore.saveGoldRates(
                        context = appContext,
                        rate24k = gold.optLong("rate24k", 67500L),
                        rate22k = gold.optLong("rate22k", 61800L),
                        rate18k = gold.optLong("rate18k", 50500L),
                        rateDate = gold.optString("date", "19/12/2026"),
                        lastUpdatedOverride = lastUpdated
                    )
                }
                response.json.optJSONObject("silver")?.let { silver ->
                    RateStore.saveSilverRate(
                        context = appContext,
                        silverRate = silver.optLong("ratePerKg", 92000L),
                        rateDate = silver.optString("date", "19/12/2026"),
                        lastUpdatedOverride = lastUpdated
                    )
                }
                onSynced?.invoke()
            }
        }
    }

    fun syncRateHistory(context: Context, onSynced: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/rates/history",
            method = "GET"
        ) { response ->
            if (response is OwnerAuthClient.ApiResponse.Success) {
                val goldArr = response.json.optJSONArray("goldHistory")
                val goldList = mutableListOf<RateStore.GoldHistoryEntry>()
                if (goldArr != null) {
                    for (i in 0 until goldArr.length()) {
                        val item = goldArr.getJSONObject(i)
                        goldList.add(
                            RateStore.GoldHistoryEntry(
                                date = item.optString("date"),
                                rate24k = item.optLong("rate24k"),
                                rate22k = item.optLong("rate22k"),
                                rate18k = item.optLong("rate18k")
                            )
                        )
                    }
                }

                val silverArr = response.json.optJSONArray("silverHistory")
                val silverList = mutableListOf<RateStore.SilverHistoryEntry>()
                if (silverArr != null) {
                    for (i in 0 until silverArr.length()) {
                        val item = silverArr.getJSONObject(i)
                        silverList.add(
                            RateStore.SilverHistoryEntry(
                                date = item.optString("date"),
                                ratePerKg = item.optLong("ratePerKg")
                            )
                        )
                    }
                }

                RateStore.replaceHistoryFromServer(appContext, goldList, silverList)
                onSynced?.invoke()
            }
        }
    }
}
