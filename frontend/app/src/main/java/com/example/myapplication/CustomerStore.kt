package com.example.myapplication

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local persistence for pending customer registration requests
 * and approved customers (with Active / Inactive status toggle).
 */
object CustomerStore {

    private const val PREFS_NAME = "raj_gold_customers_prefs"
    private const val KEY_PENDING_JSON = "pending_requests_json"
    private const val KEY_CUSTOMERS_JSON = "approved_customers_json"

    data class CustomerRequest(
        val id: String,
        val name: String,
        val phone: String,
        val requestDate: String
    )

    data class Customer(
        val id: String,
        val name: String,
        val phone: String,
        val isActive: Boolean
    )

    fun getPendingRequests(context: Context): MutableList<CustomerRequest> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_JSON, null)
        if (raw == null) {
            val defaults = defaultPendingRequests()
            savePendingRequests(context, defaults)
            return defaults
        }
        return parseRequests(raw)
    }

    fun getCustomers(context: Context): MutableList<Customer> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOMERS_JSON, null)
        if (raw == null) {
            val defaults = defaultCustomers()
            saveCustomers(context, defaults)
            return defaults
        }
        return parseCustomers(raw)
    }

    fun approveRequest(context: Context, request: CustomerRequest) {
        val pending = getPendingRequests(context)
        pending.removeAll { it.id == request.id }
        savePendingRequests(context, pending)

        val customers = getCustomers(context)
        val existingIndex = customers.indexOfFirst { it.phone == request.phone }
        val approved = Customer(
            id = request.id,
            name = request.name,
            phone = request.phone,
            isActive = true
        )
        if (existingIndex >= 0) {
            customers[existingIndex] = approved
        } else {
            customers.add(0, approved)
        }
        saveCustomers(context, customers)
    }

    fun rejectRequest(context: Context, request: CustomerRequest) {
        val pending = getPendingRequests(context)
        pending.removeAll { it.id == request.id }
        savePendingRequests(context, pending)
    }

    /**
     * Toggles a customer's status between Active and Inactive and returns the updated Customer.
     */
    fun toggleCustomerStatus(context: Context, customerId: String): Customer? {
        val customers = getCustomers(context)
        val index = customers.indexOfFirst { it.id == customerId }
        if (index < 0) return null

        val updated = customers[index].copy(isActive = !customers[index].isActive)
        customers[index] = updated
        saveCustomers(context, customers)
        return updated
    }

    fun getPendingCount(context: Context): Int = getPendingRequests(context).size

    fun getActiveCustomerCount(context: Context): Int = getCustomers(context).count { it.isActive }

    fun getTotalCustomerCount(context: Context): Int = getCustomers(context).size

    private fun savePendingRequests(context: Context, list: List<CustomerRequest>) {
        val array = JSONArray()
        list.forEach { req ->
            array.put(
                JSONObject().apply {
                    put("id", req.id)
                    put("name", req.name)
                    put("phone", req.phone)
                    put("requestDate", req.requestDate)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_JSON, array.toString())
            .apply()
    }

    private fun saveCustomers(context: Context, list: List<Customer>) {
        val array = JSONArray()
        list.forEach { customer ->
            array.put(
                JSONObject().apply {
                    put("id", customer.id)
                    put("name", customer.name)
                    put("phone", customer.phone)
                    put("isActive", customer.isActive)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOMERS_JSON, array.toString())
            .apply()
    }

    private fun parseRequests(raw: String): MutableList<CustomerRequest> {
        val list = mutableListOf<CustomerRequest>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                CustomerRequest(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    phone = obj.getString("phone"),
                    requestDate = obj.getString("requestDate")
                )
            )
        }
        return list
    }

    private fun parseCustomers(raw: String): MutableList<Customer> {
        val list = mutableListOf<Customer>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                Customer(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    phone = obj.getString("phone"),
                    isActive = obj.getBoolean("isActive")
                )
            )
        }
        return list
    }

    private fun defaultPendingRequests(): MutableList<CustomerRequest> = mutableListOf(
        CustomerRequest("req_1", "Rohit Patil", "+91 98765 4321", "19/12/2026"),
        CustomerRequest("req_2", "Sneha Desai", "+91 87654 3210", "19/12/2026"),
        CustomerRequest("req_3", "Pankaj More", "+91 76543 2109", "18/12/2026")
    )

    private fun defaultCustomers(): MutableList<Customer> = mutableListOf(
        Customer("cust_1", "Rohit Patil", "+91 98765 4321", true),
        Customer("cust_2", "Sneha Desai", "+91 87654 3210", true),
        Customer("cust_3", "Pankaj More", "+91 76543 2109", true),
        Customer("cust_4", "Anita Shinde", "+91 95432 1001", true)
    )
}
