package com.example.myapplication

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentWhatsappShareBinding

/**
 * Share tab fragment for previewing today's Gold & Silver rates and sharing via WhatsApp.
 */
class WhatsAppShareFragment : Fragment() {

    private var _binding: FragmentWhatsappShareBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWhatsappShareBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)
        binding.tvHeaderTitle.applyGoldGradient()

        binding.btnBack.setOnClickListener {
            (activity as? OwnerDashboardActivity)?.selectTab(OwnerNavTab.HOME)
        }
        binding.btnShareNow.setOnClickListener {
            shareRatesOnWhatsApp()
        }
    }

    override fun onResume() {
        super.onResume()
        bindRatePreview()
        context?.let { ctx ->
            RateApiClient.syncLatestRates(ctx) {
                if (isAdded && _binding != null) {
                    bindRatePreview()
                }
            }
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            bindRatePreview()
            context?.let { ctx ->
                RateApiClient.syncLatestRates(ctx) {
                    if (isAdded && _binding != null) {
                        bindRatePreview()
                    }
                }
            }
        }
    }

    private fun bindRatePreview() {
        val ctx = context ?: return
        val snapshot = RateStore.getSnapshot(ctx)
        binding.tvRate24kLine.text = "24K : ₹ ${RateStore.formatIndianNumber(snapshot.gold24k)} /gm"
        binding.tvRate22kLine.text = "22K : ₹ ${RateStore.formatIndianNumber(snapshot.gold22k)} /gm"
        binding.tvRate18kLine.text = "18K : ₹ ${RateStore.formatIndianNumber(snapshot.gold18k)} /gm"
        binding.tvSilverLine.text = "Silver : ₹ ${RateStore.formatIndianNumber(snapshot.silverRate)} /kg"
    }

    private fun shareRatesOnWhatsApp() {
        val ctx = context ?: return
        val snapshot = RateStore.getSnapshot(ctx)
        val message = buildString {
            appendLine("*RAJ GOLD CONNECT*")
            appendLine("आजचा सोन्याचा भाव (${snapshot.goldDate})")
            appendLine()
            appendLine("24K : ₹ ${RateStore.formatIndianNumber(snapshot.gold24k)} /gm")
            appendLine("22K : ₹ ${RateStore.formatIndianNumber(snapshot.gold22k)} /gm")
            appendLine("18K : ₹ ${RateStore.formatIndianNumber(snapshot.gold18k)} /gm")
            append("Silver : ₹ ${RateStore.formatIndianNumber(snapshot.silverRate)} /kg")
        }

        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }

        try {
            startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            startActivity(Intent.createChooser(fallbackIntent, getString(R.string.share_chooser_title)))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
