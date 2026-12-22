package com.example.myapplication

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

/**
 * REST client + local notification dispatcher for Owner -> Customer notifications
 * stored in the MongoDB `notifications` collection.
 */
object NotificationApiClient {

    private const val PREFS_NAME = "raj_gold_notif_prefs"
    private const val KEY_LAST_NOTIFIED_ID = "last_notified_id"
    private const val CHANNEL_ID = "raj_gold_rate_alerts"

    data class NotificationItem(
        val id: String,
        val title: String,
        val message: String,
        val timeLabel: String
    )

    fun sendNotification(
        context: Context,
        title: String,
        message: String,
        sendToAll: Boolean,
        callback: (Boolean, Int, String?) -> Unit
    ) {
        val appContext = context.applicationContext
        val token = OwnerAuthClient.getToken(appContext)
        if (token.isNullOrBlank()) {
            callback(false, 0, "Owner session expired. Please login again.")
            return
        }

        val payload = JSONObject().apply {
            put("title", title)
            put("message", message)
            put("sendToAll", sendToAll)
        }

        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/notifications",
            method = "POST",
            bodyJson = payload,
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val count = response.json.optInt("activeCustomerCount", 0)
                    callback(true, count, null)
                }

                is OwnerAuthClient.ApiResponse.Failure -> {
                    callback(false, 0, response.message)
                }
            }
        }
    }

    fun fetchNotifications(
        context: Context,
        notifyIfNew: Boolean = false,
        callback: ((List<NotificationItem>?, String?) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val token = OwnerAuthClient.getToken(appContext)
        if (token.isNullOrBlank()) {
            callback?.invoke(null, "Session expired.")
            return
        }

        OwnerAuthClient.executeJsonRequest(
            context = appContext,
            path = "/api/notifications",
            method = "GET",
            bearerToken = token
        ) { response ->
            when (response) {
                is OwnerAuthClient.ApiResponse.Success -> {
                    val arr = response.json.optJSONArray("notifications")
                    val list = mutableListOf<NotificationItem>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            list.add(
                                NotificationItem(
                                    id = obj.optString("id"),
                                    title = obj.optString("title"),
                                    message = obj.optString("message"),
                                    timeLabel = obj.optString("timeLabel")
                                )
                            )
                        }
                    }

                    if (notifyIfNew && list.isNotEmpty()) {
                        dispatchSystemAlertIfUnseen(appContext, list.first())
                    }
                    callback?.invoke(list, null)
                }

                is OwnerAuthClient.ApiResponse.Failure -> {
                    callback?.invoke(null, response.message)
                }
            }
        }
    }

    fun markLatestAsSeen(context: Context, latestId: String) {
        if (latestId.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_NOTIFIED_ID, latestId)
            .apply()
    }

    private fun dispatchSystemAlertIfUnseen(context: Context, latest: NotificationItem) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getString(KEY_LAST_NOTIFIED_ID, null)
        if (lastId == latest.id) return

        prefs.edit().putString(KEY_LAST_NOTIFIED_ID, latest.id).apply()

        // Skip system banner on very first launch before any baseline was recorded
        if (lastId == null) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureNotificationChannel(context)

        val openIntent = Intent(context, CustomerDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(
                CustomerDashboardActivity.EXTRA_INITIAL_TAB,
                CustomerDashboardActivity.CustomerTab.NOTIFICATIONS.name
            )
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bell_gold)
            .setContentTitle(latest.title)
            .setContentText(latest.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(latest.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(latest.id.hashCode(), notification)
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Raj Gold Rate Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily gold and silver rate notifications from Raj Gold Connect"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
