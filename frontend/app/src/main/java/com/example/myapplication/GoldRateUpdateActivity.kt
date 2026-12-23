package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityGoldRateUpdateBinding

/**
 * Screen for the Owner to update daily 24K (99.50) Gold rate
 * and persist it to MongoDB Atlas via the Render Node.js backend.
 */
class GoldRateUpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGoldRateUpdateBinding
    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoldRateUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollGoldRate)
        binding.tvHeaderTitle.applyGoldGradient()

        loadCurrentRate()
        setupListeners()
    }

    private fun loadCurrentRate() {
        val snapshot = RateStore.getSnapshot(this)
        binding.etRate24k.setText(RateStore.formatIndianNumber(snapshot.gold24k))
        binding.tvRateDate.text = RateStore.todayDateString()
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.rowRateDate.setOnClickListener {
            showRateDatePicker(binding.tvRateDate.text.toString()) { formattedDate ->
                binding.tvRateDate.text = formattedDate
            }
        }

        binding.btnSaveGoldRate.setOnClickListener {
            saveGoldRate()
        }
    }

    private fun saveGoldRate() {
        if (isSaving) return

        val invalidMessage = getString(R.string.error_invalid_rate)
        val rate24k = binding.etRate24k.parsePositiveRateOrError(invalidMessage) ?: return
        val rateDate = binding.tvRateDate.text.toString()

        setSavingState(true)

        RateApiClient.saveGoldRate(this, rate24k, rateDate) { result ->
            if (isFinishing || isDestroyed) return@saveGoldRate
            setSavingState(false)

            when (result) {
                is RateApiClient.SaveResult.Success -> {
                    Toast.makeText(this, R.string.msg_gold_rates_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }

                is RateApiClient.SaveResult.Failure -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setSavingState(saving: Boolean) {
        isSaving = saving
        binding.btnSaveGoldRate.isEnabled = !saving
        binding.btnSaveGoldRate.text = getString(
            if (saving) R.string.btn_saving_rate else R.string.btn_save_rate
        )
    }
}
