package com.example.myapplication

import android.content.Context
import org.json.JSONObject

/**
 * REST client for Owner management of customer registration requests
 * and approved customer Active / Inactive status in MongoDB Atlas.
 */
object CustomerApiClient {

    data class CustomerSummary(val pendingCount: Int, val totalCount: Int)

    fun fetchSummary(context: Context, callback: (CustomerSummary?) -> Unit) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(null)
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers/summary",
            method = "GET",
            bearerToken = token
        ) { response ->
            if (response is OwnerAuthClient.ApiResponse.Success) {
                callback(
                    CustomerSummary(
                        pendingCount = response.json.optInt("pendingCount", 0),
                        totalCount = response.json.optInt("totalCount", 0)
                    )
                )
            } else {
                callback(null)
            }
        }
    }

    fun fetchPendingRequests(
        context: Context,
        callback: (List<CustomerStore.CustomerRequest>?, String?) -> Unit
    ) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(null, "Owner session expired.")
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers/requests",
            method = "GET",
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val arr = response.json.optJSONArray("requests")
                    val list = mutableListOf<CustomerStore.CustomerRequest>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            list.add(
                                CustomerStore.CustomerRequest(
                                    id = obj.optString("id"),
                                    name = obj.optString("name"),
                                    phone = obj.optString("phone"),
                                    requestDate = obj.optString("requestDate")
                                )
                            )
                        }
                    }
                    callback(list, null)
                }

                is OwnerAuthClient.ApiResponse.Failure -> callback(null, response.message)
            }
        }
    }

    fun approveRequest(
        context: Context,
        customerId: String,
        callback: (Boolean, String?) -> Unit
    ) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(false, "Owner session expired.")
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers/$customerId/approve",
            method = "POST",
            bodyJson = JSONObject(),
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> callback(true, null)
                is OwnerAuthClient.ApiResponse.Failure -> callback(false, response.message)
            }
        }
    }

    fun rejectRequest(
        context: Context,
        customerId: String,
        callback: (Boolean, String?) -> Unit
    ) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(false, "Owner session expired.")
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers/$customerId/reject",
            method = "POST",
            bodyJson = JSONObject(),
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> callback(true, null)
                is OwnerAuthClient.ApiResponse.Failure -> callback(false, response.message)
            }
        }
    }

    fun fetchCustomers(
        context: Context,
        callback: (List<CustomerStore.Customer>?, String?) -> Unit
    ) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(null, "Owner session expired.")
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers",
            method = "GET",
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val arr = response.json.optJSONArray("customers")
                    val list = mutableListOf<CustomerStore.Customer>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            list.add(
                                CustomerStore.Customer(
                                    id = obj.optString("id"),
                                    name = obj.optString("name"),
                                    phone = obj.optString("phone"),
                                    isActive = obj.optBoolean("isActive", true)
                                )
                            )
                        }
                    }
                    callback(list, null)
                }

                is OwnerAuthClient.ApiResponse.Failure -> callback(null, response.message)
            }
        }
    }

    fun toggleCustomerStatus(
        context: Context,
        customerId: String,
        callback: (CustomerStore.Customer?, String?) -> Unit
    ) {
        val token = OwnerAuthClient.getToken(context) ?: run {
            callback(null, "Owner session expired.")
            return
        }
        OwnerAuthClient.executeJsonRequest(
            context = context,
            path = "/api/customers/$customerId/toggle-status",
            method = "PATCH",
            bodyJson = JSONObject(),
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val obj = response.json.optJSONObject("customer")
                    val updated = obj?.let {
                        CustomerStore.Customer(
                            id = it.optString("id"),
                            name = it.optString("name"),
                            phone = it.optString("phone"),
                            isActive = it.optBoolean("isActive", true)
                        )
                    }
                    callback(updated, null)
                }

                is OwnerAuthClient.ApiResponse.Failure -> callback(null, response.message)
            }
        }
    }
}
