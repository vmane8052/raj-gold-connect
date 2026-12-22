package com.example.myapplication

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.ActivityCustomerDashboardBinding

/**
 * Single-activity Customer Dashboard host keeping the 4-tab Bottom Navigation Bar
 * completely stationary across Home, History, Notifications, and Profile tabs.
 */
class CustomerDashboardActivity : AppCompatActivity() {

    enum class CustomerTab {
        HOME,
        HISTORY,
        NOTIFICATIONS,
        PROFILE
    }

    private lateinit var binding: ActivityCustomerDashboardBinding
    private var currentTab: CustomerTab = CustomerTab.HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(
            headerView = null,
            bottomInsetView = binding.customerBottomNavInclude.customerBottomNav
        )

        if (savedInstanceState != null) {
            val savedName = savedInstanceState.getString(KEY_ACTIVE_TAB)
            currentTab = savedName?.let { runCatching { CustomerTab.valueOf(it) }.getOrNull() }
                ?: CustomerTab.HOME
        }

        setupBottomNavListeners()
        selectTab(currentTab)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentTab != CustomerTab.HOME) {
                    selectTab(CustomerTab.HOME)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ACTIVE_TAB, currentTab.name)
    }

    private fun setupBottomNavListeners() {
        val nav = binding.customerBottomNavInclude
        nav.navHome.setOnClickListener { selectTab(CustomerTab.HOME) }
        nav.navHistory.setOnClickListener { selectTab(CustomerTab.HISTORY) }
        nav.navNotifications.setOnClickListener { selectTab(CustomerTab.NOTIFICATIONS) }
        nav.navProfile.setOnClickListener { selectTab(CustomerTab.PROFILE) }
    }

    fun selectTab(tab: CustomerTab) {
        currentTab = tab
        renderBottomNavState(tab)

        val tx = supportFragmentManager.beginTransaction()
        CustomerTab.entries.forEach { entry ->
            val tag = entry.name
            val existing = supportFragmentManager.findFragmentByTag(tag)
            if (entry == tab) {
                if (existing == null) {
                    tx.add(R.id.customerFragmentContainer, createFragment(entry), tag)
                } else {
                    tx.show(existing)
                }
            } else if (existing != null) {
                tx.hide(existing)
            }
        }
        tx.commitNowAllowingStateLoss()
    }

    private fun renderBottomNavState(activeTab: CustomerTab) {
        val nav = binding.customerBottomNavInclude
        val activeColor = ContextCompat.getColor(this, R.color.purple_bg_top)
        val inactiveColor = ContextCompat.getColor(this, R.color.purple_hint)

        ImageViewCompat.setImageTintList(
            nav.ivNavHome,
            ColorStateList.valueOf(if (activeTab == CustomerTab.HOME) activeColor else inactiveColor)
        )
        nav.tvNavHome.setTextColor(if (activeTab == CustomerTab.HOME) activeColor else inactiveColor)

        ImageViewCompat.setImageTintList(
            nav.ivNavHistory,
            ColorStateList.valueOf(if (activeTab == CustomerTab.HISTORY) activeColor else inactiveColor)
        )
        nav.tvNavHistory.setTextColor(if (activeTab == CustomerTab.HISTORY) activeColor else inactiveColor)

        ImageViewCompat.setImageTintList(
            nav.ivNavNotifications,
            ColorStateList.valueOf(if (activeTab == CustomerTab.NOTIFICATIONS) activeColor else inactiveColor)
        )
        nav.tvNavNotifications.setTextColor(if (activeTab == CustomerTab.NOTIFICATIONS) activeColor else inactiveColor)

        ImageViewCompat.setImageTintList(
            nav.ivNavProfile,
            ColorStateList.valueOf(if (activeTab == CustomerTab.PROFILE) activeColor else inactiveColor)
        )
        nav.tvNavProfile.setTextColor(if (activeTab == CustomerTab.PROFILE) activeColor else inactiveColor)
    }

    private fun createFragment(tab: CustomerTab): Fragment = when (tab) {
        CustomerTab.HOME -> CustomerHomeFragment()
        CustomerTab.HISTORY -> RateHistoryFragment()
        CustomerTab.NOTIFICATIONS -> CustomerNotificationsFragment()
        CustomerTab.PROFILE -> CustomerProfileFragment()
    }

    companion object {
        private const val KEY_ACTIVE_TAB = "customer_active_tab"
    }
}
