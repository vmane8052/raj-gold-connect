package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivitySilverRateDetailsBinding

/**
 * Customer screen displaying detailed daily Silver 999 rate per kg.
 */
class SilverRateDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySilverRateDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySilverRateDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollSilverDetails)
        binding.btnBack.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        bindRate()
        RateApiClient.syncLatestRates(this) {
            if (!isFinishing && !isDestroyed) {
                bindRate()
            }
        }
    }

    private fun bindRate() {
        val snapshot = RateStore.getSnapshot(this)
        val rupee = getString(R.string.currency_rupee)
        binding.tvSilverRate.text = "$rupee ${RateStore.formatIndianNumber(snapshot.silverRate)} / kg"
        binding.tvLastUpdated.text = "Last Updated : ${snapshot.lastUpdated}"
    }
}
