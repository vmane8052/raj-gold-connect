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
 * REST client & session manager connecting the Android app to the Node.js + MongoDB Atlas backend.
 */
object OwnerAuthClient {

    private const val PREFS_NAME = "raj_gold_auth_prefs"
    private const val KEY_BASE_URL = "api_base_url"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_LOGIN_ID = "owner_login_id"
    private const val KEY_OWNER_NAME = "owner_name"
    private const val KEY_SHOP_NAME = "shop_name"

    // Live Render deployment URL for Raj Gold Connect Node.js backend.
    private const val DEFAULT_BASE_URL = "https://raj-gold-connect.onrender.com"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    sealed class LoginResult {
        data class Success(val loginId: String, val name: String) : LoginResult()
        data class Failure(val message: String, val isNetworkError: Boolean) : LoginResult()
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

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TOKEN)
            .remove(KEY_LOGIN_ID)
            .remove(KEY_OWNER_NAME)
            .remove(KEY_SHOP_NAME)
            .apply()
    }

    fun loginOwner(
        context: Context,
        loginId: String,
        password: String,
        callback: (LoginResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val endpoint = "${getBaseUrl(appContext)}/api/auth/owner-login"

        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 30000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }

                val payload = JSONObject().apply {
                    put("loginId", loginId)
                    put("password", password)
                }

                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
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
                    val token = json.optString("token", "")
                    val userObj = json.optJSONObject("user")
                    val ownerLoginId = userObj?.optString("loginId", loginId) ?: loginId
                    val ownerName = userObj?.optString("name", "Owner") ?: "Owner"
                    val shopName = userObj?.optString("shopName", "Raj Gold Connect") ?: "Raj Gold Connect"

                    saveSession(appContext, token, ownerLoginId, ownerName, shopName)
                    mainHandler.post {
                        callback(LoginResult.Success(ownerLoginId, ownerName))
                    }
                } else {
                    val serverMsg = json?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Login failed (HTTP $statusCode)"
                    mainHandler.post {
                        callback(LoginResult.Failure(serverMsg, isNetworkError = false))
                    }
                }
            } catch (e: Exception) {
                val message = e.localizedMessage ?: "Unable to reach backend server."
                mainHandler.post {
                    callback(LoginResult.Failure(message, isNetworkError = true))
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun saveSession(
        context: Context,
        token: String,
        loginId: String,
        name: String,
        shopName: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_LOGIN_ID, loginId)
            .putString(KEY_OWNER_NAME, name)
            .putString(KEY_SHOP_NAME, shopName)
            .apply()
    }
}
