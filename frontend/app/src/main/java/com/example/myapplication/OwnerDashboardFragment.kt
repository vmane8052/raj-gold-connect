package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentOwnerDashboardBinding

/**
 * Home tab fragment displaying today's Gold (24K) & Silver rates,
 * live customer summary counts, last updated timestamp, and quick rate update actions.
 */
class OwnerDashboardFragment : Fragment() {

    private var _binding: FragmentOwnerDashboardBinding? = null
    private val binding get() = _binding!!
    private var lastPendingCount = 0
    private var lastTotalCount = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOwnerDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)
        binding.tvHeaderTitle.applyGoldGradient()
        setupClickListeners()
    }

    override fun onResume() {
        super.onResume()
        refreshContent()
        syncFromServer()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            refreshContent()
            syncFromServer()
        }
    }

    private fun syncFromServer() {
        val ctx = context ?: return
        RateApiClient.syncLatestRates(ctx) {
            if (isAdded && _binding != null) {
                refreshContent()
            }
        }
        CustomerApiClient.fetchSummary(ctx) { summary ->
            if (summary != null && isAdded && _binding != null) {
                lastPendingCount = summary.pendingCount
                lastTotalCount = summary.totalCount
                binding.tvPendingCount.text = "(${summary.pendingCount})"
                binding.tvTotalCount.text = "(${summary.totalCount})"
            }
        }
    }

    fun refreshContent() {
        val ctx = context ?: return
        val snapshot = RateStore.getSnapshot(ctx)
        val rupee = getString(R.string.currency_rupee)
        binding.tvGoldRateValue.text = "$rupee ${RateStore.formatIndianNumber(snapshot.gold24k)}"
        binding.tvSilverRateValue.text = "$rupee ${RateStore.formatIndianNumber(snapshot.silverRate)}"
        binding.tvPendingCount.text = "($lastPendingCount)"
        binding.tvTotalCount.text = "($lastTotalCount)"
        binding.tvLastUpdatedValue.text = snapshot.lastUpdated
    }

    private fun setupClickListeners() {
        binding.cardGoldRate.setOnClickListener {
            startActivity(Intent(requireContext(), GoldRateUpdateActivity::class.java))
        }

        binding.cardSilverRate.setOnClickListener {
            startActivity(Intent(requireContext(), SilverRateUpdateActivity::class.java))
        }

        binding.btnUpdateRates.setOnClickListener {
            showRateTypeChooser()
        }

        binding.btnMenu.setOnClickListener {
            (activity as? AppCompatActivity)?.showSharedOwnerMenu()
        }

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), SendNotificationActivity::class.java))
        }

        binding.cardPendingCustomers.setOnClickListener {
            startActivity(Intent(requireContext(), CustomerRequestsActivity::class.java))
        }

        binding.cardTotalCustomers.setOnClickListener {
            (activity as? OwnerDashboardActivity)?.selectTab(OwnerNavTab.CUSTOMERS)
        }
    }

    private fun showRateTypeChooser() {
        val options = arrayOf(
            getString(R.string.option_update_gold),
            getString(R.string.option_update_silver)
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.choose_rate_to_update)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(requireContext(), GoldRateUpdateActivity::class.java))
                    1 -> startActivity(Intent(requireContext(), SilverRateUpdateActivity::class.java))
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
