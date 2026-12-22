package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityGoldRateUpdateBinding

/**
 * Screen for the Owner to update daily 24K, 22K, and 18K Gold rates along with the Rate Date.
 */
class GoldRateUpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGoldRateUpdateBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoldRateUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollGoldRate)
        binding.tvHeaderTitle.applyGoldGradient()

        loadCurrentRates()
        setupListeners()
    }

    private fun loadCurrentRates() {
        val snapshot = RateStore.getSnapshot(this)
        binding.etRate24k.setText(RateStore.formatIndianNumber(snapshot.gold24k))
        binding.etRate22k.setText(RateStore.formatIndianNumber(snapshot.gold22k))
        binding.etRate18k.setText(RateStore.formatIndianNumber(snapshot.gold18k))
        binding.tvRateDate.text = snapshot.goldDate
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
            saveGoldRates()
        }
    }

    private fun saveGoldRates() {
        val invalidMessage = getString(R.string.error_invalid_rate)
        val rate24k = binding.etRate24k.parsePositiveRateOrError(invalidMessage) ?: return
        val rate22k = binding.etRate22k.parsePositiveRateOrError(invalidMessage) ?: return
        val rate18k = binding.etRate18k.parsePositiveRateOrError(invalidMessage) ?: return
        val rateDate = binding.tvRateDate.text.toString()

        RateStore.saveGoldRates(this, rate24k, rate22k, rate18k, rateDate)
        Toast.makeText(this, R.string.msg_gold_rates_saved, Toast.LENGTH_SHORT).show()
        finish()
    }
}
