package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.ActivityOwnerDashboardBinding

/**
 * Single-activity Owner host keeping the 4-tab Bottom Navigation Bar
 * completely stationary across Home, Customers, Report, and Share tabs.
 */
class OwnerDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOwnerDashboardBinding
    private var currentTab: OwnerNavTab = OwnerNavTab.HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOwnerDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(headerView = null, bottomInsetView = binding.bottomNavInclude.ownerBottomNav)

        if (savedInstanceState != null) {
            val savedName = savedInstanceState.getString(KEY_ACTIVE_TAB)
            currentTab = savedName?.let { runCatching { OwnerNavTab.valueOf(it) }.getOrNull() } ?: OwnerNavTab.HOME
        } else {
            intent.getStringExtra(EXTRA_INITIAL_TAB)?.let { tabName ->
                currentTab = runCatching { OwnerNavTab.valueOf(tabName) }.getOrNull() ?: OwnerNavTab.HOME
            }
        }

        setupBottomNavListeners()
        selectTab(currentTab)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentTab != OwnerNavTab.HOME) {
                    selectTab(OwnerNavTab.HOME)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_INITIAL_TAB)?.let { tabName ->
            val target = runCatching { OwnerNavTab.valueOf(tabName) }.getOrNull() ?: return
            selectTab(target)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ACTIVE_TAB, currentTab.name)
    }

    private fun setupBottomNavListeners() {
        val nav = binding.bottomNavInclude
        nav.navHome.setOnClickListener { selectTab(OwnerNavTab.HOME) }
        nav.navCustomers.setOnClickListener { selectTab(OwnerNavTab.CUSTOMERS) }
        nav.navReport.setOnClickListener { selectTab(OwnerNavTab.REPORT) }
        nav.navShare.setOnClickListener { selectTab(OwnerNavTab.SHARE) }
    }

    fun selectTab(tab: OwnerNavTab) {
        currentTab = tab
        renderOwnerBottomNavState(binding.bottomNavInclude, tab)

        val tx = supportFragmentManager.beginTransaction()
        OwnerNavTab.entries.forEach { entry ->
            val tag = entry.name
            val existing = supportFragmentManager.findFragmentByTag(tag)
            if (entry == tab) {
                if (existing == null) {
                    tx.add(R.id.ownerFragmentContainer, createFragment(entry), tag)
                } else {
                    tx.show(existing)
                }
            } else if (existing != null) {
                tx.hide(existing)
            }
        }
        tx.commitNowAllowingStateLoss()
    }

    private fun createFragment(tab: OwnerNavTab): Fragment = when (tab) {
        OwnerNavTab.HOME -> OwnerDashboardFragment()
        OwnerNavTab.CUSTOMERS -> CustomerListFragment()
        OwnerNavTab.REPORT -> RateHistoryFragment()
        OwnerNavTab.SHARE -> WhatsAppShareFragment()
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        private const val KEY_ACTIVE_TAB = "key_active_tab"
    }
}
