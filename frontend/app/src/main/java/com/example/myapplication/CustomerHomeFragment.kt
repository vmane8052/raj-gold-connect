package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentCustomerHomeBinding

/**
 * Customer Home tab showing Welcome header and live 2x2 Today's Gold & Silver Rate grid.
 */
class CustomerHomeFragment : Fragment() {

    private var _binding: FragmentCustomerHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)

        binding.btnBell.setOnClickListener {
            (activity as? CustomerDashboardActivity)?.selectTab(
                CustomerDashboardActivity.CustomerTab.NOTIFICATIONS
            )
        }

        val openGoldDetails = View.OnClickListener {
            startActivity(Intent(requireContext(), GoldRateDetailsActivity::class.java))
        }
        binding.cardGold24k.setOnClickListener(openGoldDetails)
        binding.cardGold22k.setOnClickListener(openGoldDetails)
        binding.cardGold18k.setOnClickListener(openGoldDetails)

        binding.cardSilver999.setOnClickListener {
            startActivity(Intent(requireContext(), SilverRateDetailsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        bindContent()
        syncRates()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            bindContent()
            syncRates()
        }
    }

    private fun bindContent() {
        val ctx = context ?: return
        binding.tvCustomerName.text = OwnerAuthClient.getUserName(ctx)
        val snapshot = RateStore.getSnapshot(ctx)
        val rupee = getString(R.string.currency_rupee)
        binding.tvRate24k.text = "$rupee ${RateStore.formatIndianNumber(snapshot.gold24k)}"
        binding.tvRate22k.text = "$rupee ${RateStore.formatIndianNumber(snapshot.gold22k)}"
        binding.tvRate18k.text = "$rupee ${RateStore.formatIndianNumber(snapshot.gold18k)}"
        binding.tvSilverRate.text = "$rupee ${RateStore.formatIndianNumber(snapshot.silverRate)}"
        binding.tvLastUpdated.text = "Last Updated : ${snapshot.lastUpdated}"
    }

    private fun syncRates() {
        val ctx = context ?: return
        RateApiClient.syncLatestRates(ctx) {
            if (isAdded && _binding != null) {
                bindContent()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
