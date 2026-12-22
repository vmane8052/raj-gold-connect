package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySplashBinding

/**
 * Entry splash screen for Raj Gold Connect featuring the RG Crown brand mark
 * and molten gold crucible artwork before transitioning to Owner Login.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val navigationHandler = Handler(Looper.getMainLooper())
    private var hasNavigated = false

    private val navigateRunnable = Runnable {
        openOwnerLogin()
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
            openOwnerLogin()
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

    private fun openOwnerLogin() {
        if (hasNavigated || isFinishing || isDestroyed) return
        hasNavigated = true
        navigationHandler.removeCallbacks(navigateRunnable)

        startActivity(Intent(this, OwnerLoginActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        navigationHandler.removeCallbacks(navigateRunnable)
        super.onDestroy()
    }

    companion object {
        private const val SPLASH_DELAY_MS = 2200L
    }
}
