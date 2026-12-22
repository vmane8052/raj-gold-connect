package com.example.myapplication

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.ImageViewCompat
import com.example.myapplication.databinding.LayoutOwnerBottomNavBinding
import java.util.Calendar
import java.util.Locale

enum class OwnerNavTab {
    HOME,
    CUSTOMERS,
    REPORT,
    SHARE
}

/**
 * Configures edge-to-edge dark purple system bars with light icons
 * and applies top/bottom system bar insets to the target view.
 */
fun AppCompatActivity.configureLuxuryEdgeToEdge(targetView: View, applyBottomPadding: Boolean = true) {
    enableEdgeToEdge()
    WindowInsetsControllerCompat(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
    ViewCompat.setOnApplyWindowInsetsListener(targetView) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(
            view.paddingLeft,
            bars.top,
            view.paddingRight,
            if (applyBottomPadding) bars.bottom else view.paddingBottom
        )
        insets
    }
}

/**
 * Configures edge-to-edge with a dark purple header bar at top and light content below.
 */
fun AppCompatActivity.configurePurpleHeaderScreen(
    headerView: View?,
    bottomInsetView: View
) {
    enableEdgeToEdge()
    WindowInsetsControllerCompat(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = true
    }
    if (headerView != null) {
        applyTopSystemBarInset(headerView)
    }
    ViewCompat.setOnApplyWindowInsetsListener(bottomInsetView) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, bars.bottom)
        insets
    }
}

/**
 * Applies top status bar inset to a purple header view inside a Fragment or Activity.
 */
fun applyTopSystemBarInset(headerView: View) {
    ViewCompat.setOnApplyWindowInsetsListener(headerView) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPadding(view.paddingLeft, bars.top, view.paddingRight, view.paddingBottom)
        insets
    }
    ViewCompat.requestApplyInsets(headerView)
}

/**
 * Updates visual highlight state of the 4-tab Owner bottom navigation bar without moving views.
 */
fun Context.renderOwnerBottomNavState(
    nav: LayoutOwnerBottomNavBinding,
    activeTab: OwnerNavTab
) {
    val activeColor = ContextCompat.getColor(this, R.color.purple_bg_top)
    val inactiveColor = ContextCompat.getColor(this, R.color.purple_hint)
    val whatsappGreen = ContextCompat.getColor(this, R.color.whatsapp_green)

    ImageViewCompat.setImageTintList(
        nav.ivNavHome,
        ColorStateList.valueOf(if (activeTab == OwnerNavTab.HOME) activeColor else inactiveColor)
    )
    nav.tvNavHome.setTextColor(if (activeTab == OwnerNavTab.HOME) activeColor else inactiveColor)

    ImageViewCompat.setImageTintList(
        nav.ivNavCustomers,
        ColorStateList.valueOf(if (activeTab == OwnerNavTab.CUSTOMERS) activeColor else inactiveColor)
    )
    nav.tvNavCustomers.setTextColor(if (activeTab == OwnerNavTab.CUSTOMERS) activeColor else inactiveColor)

    ImageViewCompat.setImageTintList(
        nav.ivNavReport,
        ColorStateList.valueOf(if (activeTab == OwnerNavTab.REPORT) activeColor else inactiveColor)
    )
    nav.tvNavReport.setTextColor(if (activeTab == OwnerNavTab.REPORT) activeColor else inactiveColor)

    nav.tvNavShare.setTextColor(if (activeTab == OwnerNavTab.SHARE) whatsappGreen else inactiveColor)
}

/**
 * Shared Owner navigation menu dialog.
 */
fun AppCompatActivity.showSharedOwnerMenu() {
    val items = arrayOf(
        getString(R.string.menu_gold_rate_update),
        getString(R.string.menu_silver_rate_update),
        getString(R.string.menu_customer_requests),
        getString(R.string.menu_customer_list),
        getString(R.string.menu_rate_history),
        getString(R.string.menu_send_notification),
        getString(R.string.menu_whatsapp_share),
        getString(R.string.change_password),
        getString(R.string.menu_logout)
    )
    AlertDialog.Builder(this)
        .setTitle(R.string.owner_menu_title)
        .setItems(items) { _, which ->
            when (which) {
                0 -> startActivity(Intent(this, GoldRateUpdateActivity::class.java))
                1 -> startActivity(Intent(this, SilverRateUpdateActivity::class.java))
                2 -> startActivity(Intent(this, CustomerRequestsActivity::class.java))
                3 -> openOwnerTab(OwnerNavTab.CUSTOMERS)
                4 -> openOwnerTab(OwnerNavTab.REPORT)
                5 -> startActivity(Intent(this, SendNotificationActivity::class.java))
                6 -> openOwnerTab(OwnerNavTab.SHARE)
                7 -> startActivity(Intent(this, ChangePasswordActivity::class.java))
                8 -> {
                    OwnerAuthClient.clearSession(this)
                    val intent = Intent(this, OwnerLoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                }
            }
        }
        .setNegativeButton(R.string.cancel, null)
        .show()
}

private fun AppCompatActivity.openOwnerTab(tab: OwnerNavTab) {
    if (this is OwnerDashboardActivity) {
        selectTab(tab)
    } else {
        val intent = Intent(this, OwnerDashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(OwnerDashboardActivity.EXTRA_INITIAL_TAB, tab.name)
        }
        startActivity(intent)
        finish()
    }
}

/**
 * Applies a vertical metallic gold gradient shader to a TextView once laid out.
 */
fun TextView.applyGoldGradient() {
    post {
        val height = measuredHeight.toFloat().coerceAtLeast(1f)
        paint.shader = LinearGradient(
            0f,
            0f,
            0f,
            height,
            intArrayOf(
                ContextCompat.getColor(context, R.color.gold_light),
                ContextCompat.getColor(context, R.color.gold_bright),
                ContextCompat.getColor(context, R.color.gold_mid)
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        invalidate()
    }
}

/**
 * Opens a DatePickerDialog initialized from a dd/MM/yyyy date string and updates the target view.
 */
fun Context.showRateDatePicker(currentDate: String, onDateSelected: (String) -> Unit) {
    val calendar = Calendar.getInstance()
    val parts = currentDate.split("/")
    if (parts.size == 3) {
        val day = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val year = parts[2].toIntOrNull()
        if (day != null && month != null && year != null) {
            calendar.set(year, month - 1, day)
        }
    }

    DatePickerDialog(
        this,
        { _, selectedYear, selectedMonth, selectedDay ->
            val formatted = String.format(
                Locale.US,
                "%02d/%02d/%04d",
                selectedDay,
                selectedMonth + 1,
                selectedYear
            )
            onDateSelected(formatted)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

/**
 * Parses a positive rate from an EditText, stripping any commas. Returns null and sets error if invalid.
 */
fun EditText.parsePositiveRateOrError(errorMessage: String): Long? {
    val cleaned = text.toString().replace(",", "").trim()
    val value = cleaned.toLongOrNull()
    if (value == null || value <= 0L) {
        error = errorMessage
        requestFocus()
        return null
    }
    return value
}
