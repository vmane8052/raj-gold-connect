package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySplashBinding

/**
 * Entry splash screen for Raj Gold Connect.
 * Automatically restores logged-in Owner or Customer sessions without asking for login again.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val navigationHandler = Handler(Looper.getMainLooper())
    private var hasNavigated = false

    private val navigateRunnable = Runnable {
        routeNextScreen()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configureLuxuryEdgeToEdge(binding.brandContainer, applyBottomPadding = false)

        binding.tvBrandLine1.applyGoldGradient()
        binding.tvBrandLine2.applyGoldGradient()

        playEntranceAnimation()

        binding.splashRoot.setOnClickListener {
            routeNextScreen()
        }

        navigationHandler.postDelayed(navigateRunnable, SPLASH_DELAY_MS)
    }

    private fun playEntranceAnimation() {
        binding.brandContainer.alpha = 0f
        binding.brandContainer.translationY = 28f
        binding.brandContainer.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(750L)
            .start()
    }

    private fun routeNextScreen() {
        if (hasNavigated || isFinishing || isDestroyed) return
        hasNavigated = true
        navigationHandler.removeCallbacks(navigateRunnable)

        if (!OwnerAuthClient.isLoggedIn(this)) {
            openAndFinish(OwnerLoginActivity::class.java)
            return
        }

        val cachedRole = OwnerAuthClient.getUserRole(this)
        val cachedStatus = OwnerAuthClient.getUserStatus(this)

        if (cachedRole == "owner") {
            openAndFinish(OwnerDashboardActivity::class.java)
            return
        }

        // For customers, verify latest approval/active status with server; fallback cleanly if offline.
        OwnerAuthClient.refreshCurrentUser(this) { result ->
            if (isFinishing || isDestroyed) return@refreshCurrentUser
            when (result) {
                is OwnerAuthClient.AuthResult.Success -> {
                    when (result.user.status) {
                        "active" -> openAndFinish(CustomerDashboardActivity::class.java)
                        "pending" -> openAndFinish(PendingApprovalActivity::class.java)
                        else -> {
                            OwnerAuthClient.clearSession(this)
                            openAndFinish(OwnerLoginActivity::class.java)
                        }
                    }
                }

                is OwnerAuthClient.AuthResult.Failure -> {
                    if (result.isNetworkError) {
                        when (cachedStatus) {
                            "active" -> openAndFinish(CustomerDashboardActivity::class.java)
                            "pending" -> openAndFinish(PendingApprovalActivity::class.java)
                            else -> openAndFinish(OwnerLoginActivity::class.java)
                        }
                    } else {
                        OwnerAuthClient.clearSession(this)
                        openAndFinish(OwnerLoginActivity::class.java)
                    }
                }
            }
        }
    }

    private fun openAndFinish(target: Class<out AppCompatActivity>) {
        if (isFinishing || isDestroyed) return
        startActivity(Intent(this, target))
        finish()
    }

    override fun onDestroy() {
        navigationHandler.removeCallbacks(navigateRunnable)
        super.onDestroy()
    }

    companion object {
        private const val SPLASH_DELAY_MS = 1600L
    }
}
