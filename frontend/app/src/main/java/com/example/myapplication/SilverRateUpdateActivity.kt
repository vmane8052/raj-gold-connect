package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySilverRateUpdateBinding

/**
 * Screen for the Owner to update the daily Silver rate per kg
 * and persist it to MongoDB Atlas via the Render Node.js backend.
 */
class SilverRateUpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySilverRateUpdateBinding
    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySilverRateUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollSilverRate)
        binding.tvHeaderTitle.applyGoldGradient()

        loadCurrentRate()
        setupListeners()
    }

    private fun loadCurrentRate() {
        val snapshot = RateStore.getSnapshot(this)
        binding.etSilverRate.setText(RateStore.formatIndianNumber(snapshot.silverRate))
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

        binding.btnSaveSilverRate.setOnClickListener {
            saveSilverRate()
        }
    }

    private fun saveSilverRate() {
        if (isSaving) return

        val silverRate = binding.etSilverRate.parsePositiveRateOrError(
            getString(R.string.error_invalid_rate)
        ) ?: return
        val rateDate = binding.tvRateDate.text.toString()

        setSavingState(true)

        RateApiClient.saveSilverRate(this, silverRate, rateDate) { result ->
            if (isFinishing || isDestroyed) return@saveSilverRate
            setSavingState(false)

            when (result) {
                is RateApiClient.SaveResult.Success -> {
                    Toast.makeText(this, R.string.msg_silver_rate_saved, Toast.LENGTH_SHORT).show()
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
        binding.btnSaveSilverRate.isEnabled = !saving
        binding.btnSaveSilverRate.text = getString(
            if (saving) R.string.btn_saving_rate else R.string.btn_save_rate
        )
    }
}
