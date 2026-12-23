package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySendNotificationBinding

/**
 * Screen for the Owner to broadcast rate alerts or custom messages
 * saved in MongoDB Atlas `notifications` collection and delivered to customers.
 */
class SendNotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySendNotificationBinding
    private var isSending = false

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
        binding.etMessageContent.setText("आजचा 24K (99.50) सोन्याचा भाव\n₹ $gold24k /gm आहे.")
    }

    private fun submitNotification() {
        if (isSending) return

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

        setSendingState(true)

        NotificationApiClient.sendNotification(
            context = this,
            title = title,
            message = content,
            sendToAll = binding.cbSendToAll.isChecked
        ) { ok, activeCount, err ->
            if (isFinishing || isDestroyed) return@sendNotification
            setSendingState(false)

            if (ok) {
                Toast.makeText(
                    this,
                    getString(R.string.msg_notification_sent, activeCount),
                    Toast.LENGTH_LONG
                ).show()
                finish()
            } else {
                Toast.makeText(this, err ?: "Failed to send notification", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setSendingState(sending: Boolean) {
        isSending = sending
        binding.btnSendNotification.isEnabled = !sending
        binding.btnSendNotification.text = getString(
            if (sending) R.string.btn_sending else R.string.btn_send_notification
        )
    }
}
