package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityGoldRateDetailsBinding

/**
 * Customer screen displaying detailed daily 24K, 22K, and 18K Gold rates.
 */
class GoldRateDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGoldRateDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoldRateDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollGoldDetails)
        binding.btnBack.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        bindRates()
        RateApiClient.syncLatestRates(this) {
            if (!isFinishing && !isDestroyed) {
                bindRates()
            }
        }
    }

    private fun bindRates() {
        val snapshot = RateStore.getSnapshot(this)
        val rupee = getString(R.string.currency_rupee)
        binding.tvRate24k.text = "$rupee ${RateStore.formatIndianNumber(snapshot.gold24k)} / gm"
        binding.tvRate22kLine.text = "22K Gold - $rupee ${RateStore.formatIndianNumber(snapshot.gold22k)} / gm"
        binding.tvRate18kLine.text = "18K Gold - $rupee ${RateStore.formatIndianNumber(snapshot.gold18k)} / gm"
        binding.tvLastUpdated.text = "Last Updated : ${snapshot.lastUpdated}"
    }
}
