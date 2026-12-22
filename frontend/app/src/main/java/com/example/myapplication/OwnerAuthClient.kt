package com.example.myapplication

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Shared REST HTTP client & session manager for both Owner and Customer
 * connecting the Android app to the Render Node.js + MongoDB Atlas backend.
 */
object OwnerAuthClient {

    private const val PREFS_NAME = "raj_gold_auth_prefs"
    private const val KEY_BASE_URL = "api_base_url"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_LOGIN_ID = "owner_login_id"
    private const val KEY_USER_NAME = "owner_name"
    private const val KEY_USER_PHONE = "user_phone"
    private const val KEY_USER_ROLE = "user_role"
    private const val KEY_USER_STATUS = "user_status"
    private const val KEY_SHOP_NAME = "shop_name"

    private const val DEFAULT_BASE_URL = "https://raj-gold-connect.onrender.com"

    private val executor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())

    data class AuthUser(
        val loginId: String,
        val name: String,
        val phone: String,
        val role: String,
        val status: String
    )

    sealed class AuthResult {
        data class Success(val user: AuthUser) : AuthResult()
        data class Failure(val message: String, val isNetworkError: Boolean) : AuthResult()
    }

    sealed class ApiResponse {
        data class Success(val json: JSONObject) : ApiResponse()
        data class Failure(val message: String, val isNetworkError: Boolean, val statusCode: Int = 0) : ApiResponse()
    }

    fun getBaseUrl(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BASE_URL, DEFAULT_BASE_URL)
            ?.trimEnd('/') ?: DEFAULT_BASE_URL
    }

    fun setBaseUrl(context: Context, baseUrl: String) {
        val cleaned = baseUrl.trim().trimEnd('/')
        if (cleaned.isNotEmpty()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BASE_URL, cleaned)
                .apply()
        }
    }

    fun getToken(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TOKEN, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun isLoggedIn(context: Context): Boolean = getToken(context) != null

    fun getUserRole(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_ROLE, "") ?: ""
    }

    fun getUserStatus(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_STATUS, "") ?: ""
    }

    fun getUserName(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_NAME, "Customer") ?: "Customer"
    }

    fun getUserPhone(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_PHONE, "") ?: ""
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TOKEN)
            .remove(KEY_LOGIN_ID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_PHONE)
            .remove(KEY_USER_ROLE)
            .remove(KEY_USER_STATUS)
            .remove(KEY_SHOP_NAME)
            .apply()
    }

    /**
     * Unified login for both Owner (admin) and Customer via POST /api/auth/login.
     */
    fun login(
        context: Context,
        loginId: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val payload = JSONObject().apply {
            put("loginId", loginId)
            put("password", password)
        }

        executeJsonRequest(
            context = appContext,
            path = "/api/auth/login",
            method = "POST",
            bodyJson = payload,
            bearerToken = null
        ) { response ->
            handleAuthResponse(appContext, response, loginId, callback)
        }
    }

    /**
     * Customer self-registration via POST /api/auth/customer-register (status='pending').
     */
    fun registerCustomer(
        context: Context,
        name: String,
        phone: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val payload = JSONObject().apply {
            put("name", name)
            put("phone", phone)
            put("password", password)
        }

        executeJsonRequest(
            context = appContext,
            path = "/api/auth/customer-register",
            method = "POST",
            bodyJson = payload,
            bearerToken = null
        ) { response ->
            handleAuthResponse(appContext, response, phone, callback)
        }
    }

    /**
     * Fetches current user status from MongoDB via GET /api/auth/me.
     */
    fun refreshCurrentUser(
        context: Context,
        callback: (AuthResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(AuthResult.Failure("Session expired. Please login again.", isNetworkError = false))
            return
        }

        executeJsonRequest(
            context = appContext,
            path = "/api/auth/me",
            method = "GET",
            bodyJson = null,
            bearerToken = token
        ) { response ->
            when (response) {
                is ApiResponse.Success -> {
                    val userObj = response.json.optJSONObject("user")
                    if (userObj != null) {
                        val authUser = parseAuthUser(userObj, "")
                        saveSession(appContext, token, authUser, userObj.optString("shopName", "Raj Gold Connect"))
                        callback(AuthResult.Success(authUser))
                    } else {
                        callback(AuthResult.Failure("Invalid user response.", isNetworkError = false))
                    }
                }

                is ApiResponse.Failure -> {
                    callback(AuthResult.Failure(response.message, response.isNetworkError))
                }
            }
        }
    }

    fun updateProfile(
        context: Context,
        name: String,
        phone: String,
        callback: (AuthResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(AuthResult.Failure("Session expired. Please login again.", isNetworkError = false))
            return
        }
        val payload = JSONObject().apply {
            put("name", name)
            put("phone", phone)
        }
        executeJsonRequest(
            context = appContext,
            path = "/api/auth/profile",
            method = "PATCH",
            bodyJson = payload,
            bearerToken = token
        ) { response ->
            when (response) {
                is ApiResponse.Success -> {
                    val userObj = response.json.optJSONObject("user")
                    val authUser = if (userObj != null) {
                        parseAuthUser(userObj, phone)
                    } else {
                        AuthUser(phone, name, phone, getUserRole(appContext), getUserStatus(appContext))
                    }
                    val shopName = userObj?.optString("shopName", "Raj Gold Connect") ?: "Raj Gold Connect"
                    saveSession(appContext, token, authUser, shopName)
                    callback(AuthResult.Success(authUser))
                }

                is ApiResponse.Failure -> callback(AuthResult.Failure(response.message, response.isNetworkError))
            }
        }
    }

    fun changePassword(
        context: Context,
        currentPassword: String,
        newPassword: String,
        callback: (Boolean, String?) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(false, "Session expired. Please login again.")
            return
        }
        val payload = JSONObject().apply {
            put("currentPassword", currentPassword)
            put("newPassword", newPassword)
        }
        executeJsonRequest(
            context = appContext,
            path = "/api/auth/change-password",
            method = "POST",
            bodyJson = payload,
            bearerToken = token
        ) { response ->
            when (response) {
                is ApiResponse.Success -> callback(true, null)
                is ApiResponse.Failure -> callback(false, response.message)
            }
        }
    }

    private fun handleAuthResponse(
        appContext: Context,
        response: ApiResponse,
        fallbackLoginId: String,
        callback: (AuthResult) -> Unit
    ) {
        when (response) {
            is ApiResponse.Success -> {
                val token = response.json.optString("token", "")
                val userObj = response.json.optJSONObject("user")
                val authUser = if (userObj != null) {
                    parseAuthUser(userObj, fallbackLoginId)
                } else {
                    AuthUser(fallbackLoginId, "User", fallbackLoginId, "customer", "pending")
                }
                val shopName = userObj?.optString("shopName", "Raj Gold Connect") ?: "Raj Gold Connect"
                saveSession(appContext, token, authUser, shopName)
                callback(AuthResult.Success(authUser))
            }

            is ApiResponse.Failure -> {
                callback(AuthResult.Failure(response.message, response.isNetworkError))
            }
        }
    }

    private fun parseAuthUser(userObj: JSONObject, fallbackLoginId: String): AuthUser {
        return AuthUser(
            loginId = userObj.optString("loginId", fallbackLoginId),
            name = userObj.optString("name", "User"),
            phone = userObj.optString("phone", fallbackLoginId),
            role = userObj.optString("role", "customer"),
            status = userObj.optString("status", "pending")
        )
    }

    fun executeJsonRequest(
        context: Context,
        path: String,
        method: String,
        bodyJson: JSONObject? = null,
        bearerToken: String? = null,
        callback: (ApiResponse) -> Unit
    ) {
        val appContext = context.applicationContext
        val endpoint = "${getBaseUrl(appContext)}$path"

        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 30000
                    readTimeout = 30000
                    setRequestProperty("Accept", "application/json")
                    if (!bearerToken.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $bearerToken")
                    }
                    if (bodyJson != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                }

                if (bodyJson != null) {
                    OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(bodyJson.toString())
                        writer.flush()
                    }
                }

                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseBody = stream?.use {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
                }.orEmpty()

                val json = runCatching { JSONObject(responseBody) }.getOrNull()
                if (statusCode in 200..299 && json?.optBoolean("success", false) == true) {
                    mainHandler.post { callback(ApiResponse.Success(json)) }
                } else {
                    val serverMsg = json?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Request failed (HTTP $statusCode)"
                    mainHandler.post {
                        callback(ApiResponse.Failure(serverMsg, isNetworkError = false, statusCode = statusCode))
                    }
                }
            } catch (e: Exception) {
                val message = e.localizedMessage ?: "Unable to reach backend server."
                mainHandler.post {
                    callback(ApiResponse.Failure(message, isNetworkError = true))
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun saveSession(
        context: Context,
        token: String,
        user: AuthUser,
        shopName: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_LOGIN_ID, user.loginId)
            .putString(KEY_USER_NAME, user.name)
            .putString(KEY_USER_PHONE, user.phone)
            .putString(KEY_USER_ROLE, user.role)
            .putString(KEY_USER_STATUS, user.status)
            .putString(KEY_SHOP_NAME, shopName)
            .apply()
    }
}
