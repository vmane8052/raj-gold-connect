package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.myapplication.databinding.ActivityPendingApprovalBinding

/**
 * Pending Approval screen shown to customers after registration or login
 * until the shop owner approves their request in MongoDB.
 */
class PendingApprovalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPendingApprovalBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPendingApprovalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        enableEdgeToEdge()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        val basePadH = binding.pendingRoot.paddingLeft
        ViewCompat.setOnApplyWindowInsetsListener(binding.pendingRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(basePadH, bars.top, basePadH, bars.bottom)
            insets
        }

        binding.tvRefreshStatus.setOnClickListener {
            checkApprovalStatus(showPendingToast = true)
        }

        binding.btnBackToHome.setOnClickListener {
            OwnerAuthClient.clearSession(this)
            val intent = Intent(this, OwnerLoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        checkApprovalStatus(showPendingToast = false)
    }

    private fun checkApprovalStatus(showPendingToast: Boolean) {
        OwnerAuthClient.refreshCurrentUser(this) { result ->
            if (isFinishing || isDestroyed) return@refreshCurrentUser
            if (result is OwnerAuthClient.AuthResult.Success) {
                when (result.user.status) {
                    "active" -> {
                        startActivity(Intent(this, CustomerDashboardActivity::class.java))
                        finish()
                    }

                    "rejected" -> {
                        Toast.makeText(this, R.string.account_rejected_message, Toast.LENGTH_LONG).show()
                        OwnerAuthClient.clearSession(this)
                        startActivity(Intent(this, OwnerLoginActivity::class.java))
                        finish()
                    }

                    else -> {
                        if (showPendingToast) {
                            Toast.makeText(this, R.string.still_pending_message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}
