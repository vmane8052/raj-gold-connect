package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySendNotificationBinding

/**
 * Screen for the Owner to broadcast rate alerts or custom messages to approved customers.
 */
class SendNotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySendNotificationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySendNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollNotification)
        binding.tvHeaderTitle.applyGoldGradient()

        prefillRateMessage()

        binding.btnMenu.setOnClickListener {
            showSharedOwnerMenu()
        }

        binding.btnSendNotification.setOnClickListener {
            submitNotification()
        }
    }

    private fun prefillRateMessage() {
        val gold24k = RateStore.formatIndianNumber(RateStore.getSnapshot(this).gold24k)
        binding.etMessageContent.setText("आजचा 24K सोन्याचा भाव\n₹ $gold24k /gm आहे.")
    }

    private fun submitNotification() {
        val title = binding.etMessageTitle.text.toString().trim()
        val content = binding.etMessageContent.text.toString().trim()

        if (title.isEmpty()) {
            binding.etMessageTitle.error = getString(R.string.error_notif_title_required)
            binding.etMessageTitle.requestFocus()
            return
        }
        if (content.isEmpty()) {
            binding.etMessageContent.error = getString(R.string.error_notif_content_required)
            binding.etMessageContent.requestFocus()
            return
        }

        val activeCount = CustomerStore.getActiveCustomerCount(this)
        Toast.makeText(
            this,
            getString(R.string.msg_notification_sent, activeCount),
            Toast.LENGTH_LONG
        ).show()
        finish()
    }
}
