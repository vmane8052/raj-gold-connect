package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySilverRateUpdateBinding

/**
 * Screen for the Owner to update the daily Silver rate per kg along with the Rate Date.
 */
class SilverRateUpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySilverRateUpdateBinding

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
        binding.tvRateDate.text = snapshot.silverDate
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
        val silverRate = binding.etSilverRate.parsePositiveRateOrError(
            getString(R.string.error_invalid_rate)
        ) ?: return
        val rateDate = binding.tvRateDate.text.toString()

        RateStore.saveSilverRate(this, silverRate, rateDate)
        Toast.makeText(this, R.string.msg_silver_rate_saved, Toast.LENGTH_SHORT).show()
        finish()
    }
}
