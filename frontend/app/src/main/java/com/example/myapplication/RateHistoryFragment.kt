package com.example.myapplication

import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentRateHistoryBinding

/**
 * Report tab fragment with Gold / Silver tabs, daily rate table, and trend chart.
 */
class RateHistoryFragment : Fragment() {

    private var _binding: FragmentRateHistoryBinding? = null
    private val binding get() = _binding!!
    private var showingGold = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRateHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)
        binding.tvHeaderTitle.applyGoldGradient()

        binding.btnBack.setOnClickListener {
            (activity as? OwnerDashboardActivity)?.selectTab(OwnerNavTab.HOME)
                ?: (activity as? CustomerDashboardActivity)?.selectTab(CustomerDashboardActivity.CustomerTab.HOME)
        }
        if (activity is CustomerDashboardActivity) {
            binding.btnBack.visibility = View.GONE
        }
        binding.tabGold.setOnClickListener {
            if (!showingGold) {
                showingGold = true
                renderSelectedTab()
            }
        }
        binding.tabSilver.setOnClickListener {
            if (showingGold) {
                showingGold = false
                renderSelectedTab()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        renderSelectedTab()
        context?.let { ctx ->
            RateApiClient.syncRateHistory(ctx) {
                if (isAdded && _binding != null) {
                    renderSelectedTab()
                }
            }
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            renderSelectedTab()
            context?.let { ctx ->
                RateApiClient.syncRateHistory(ctx) {
                    if (isAdded && _binding != null) {
                        renderSelectedTab()
                    }
                }
            }
        }
    }

    private fun renderSelectedTab() {
        if (showingGold) {
            binding.tabGold.setBackgroundResource(R.drawable.bg_gold_rate_card)
            binding.tabGold.elevation = 4f
            binding.tabSilver.setBackgroundResource(R.drawable.bg_tab_inactive)
            binding.tabSilver.elevation = 1f
            renderGoldHistory()
        } else {
            binding.tabSilver.setBackgroundResource(R.drawable.bg_gold_rate_card)
            binding.tabSilver.elevation = 4f
            binding.tabGold.setBackgroundResource(R.drawable.bg_tab_inactive)
            binding.tabGold.elevation = 1f
            renderSilverHistory()
        }
    }

    private fun renderGoldHistory() {
        val ctx = context ?: return
        binding.tvCol1.text = getString(R.string.col_date)
        binding.tvCol2.text = getString(R.string.col_24k)
        binding.tvCol3.text = getString(R.string.col_change)
        binding.tvCol4.visibility = View.GONE

        val history = RateStore.getGoldHistory(ctx)
        binding.tableRowsContainer.removeAllViews()

        history.forEachIndexed { index, entry ->
            val previous = history.getOrNull(index + 1)?.rate24k
            val changeText = formatChange(entry.rate24k, previous)
            addTableRow(
                cells = listOf(
                    entry.date,
                    "₹ ${RateStore.formatIndianNumber(entry.rate24k)}",
                    changeText
                ),
                weights = listOf(1.35f, 1.15f, 1f),
                isLast = index == history.lastIndex
            )
        }

        binding.rateTrendChart.setData(
            rateValuesChronological = history.reversed().map { it.rate24k },
            goldMode = true
        )
        binding.viewLegendDot.setBackgroundColor(ContextCompat.getColor(ctx, R.color.gold_mid))
        binding.tvLegendLabel.setText(R.string.legend_24k_gold)
    }

    private fun renderSilverHistory() {
        val ctx = context ?: return
        binding.tvCol1.text = getString(R.string.col_date)
        binding.tvCol2.text = getString(R.string.col_silver_rate)
        binding.tvCol3.text = getString(R.string.col_change)
        binding.tvCol4.visibility = View.GONE

        val history = RateStore.getSilverHistory(ctx)
        binding.tableRowsContainer.removeAllViews()

        history.forEachIndexed { index, entry ->
            val previous = history.getOrNull(index + 1)?.ratePerKg
            val changeText = formatChange(entry.ratePerKg, previous)
            addTableRow(
                cells = listOf(
                    entry.date,
                    "₹ ${RateStore.formatIndianNumber(entry.ratePerKg)}",
                    changeText
                ),
                weights = listOf(1.35f, 1.15f, 1f),
                isLast = index == history.lastIndex
            )
        }

        binding.rateTrendChart.setData(
            rateValuesChronological = history.reversed().map { it.ratePerKg },
            goldMode = false
        )
        binding.viewLegendDot.setBackgroundColor(ContextCompat.getColor(ctx, R.color.purple_icon))
        binding.tvLegendLabel.setText(R.string.legend_silver_kg)
    }

    private fun formatChange(current: Long, previous: Long?): String {
        if (previous == null) return "—"
        val diff = current - previous
        return when {
            diff > 0 -> "+ ₹${RateStore.formatIndianNumber(diff)}"
            diff < 0 -> "- ₹${RateStore.formatIndianNumber(-diff)}"
            else -> "₹0"
        }
    }

    private fun addTableRow(cells: List<String>, weights: List<Float>, isLast: Boolean) {
        val ctx = context ?: return
        val density = resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt(), (12 * density).toInt())
        }

        val textColor = ContextCompat.getColor(ctx, R.color.purple_text_dark)
        cells.forEachIndexed { idx, value ->
            val tv = TextView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weights[idx])
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
                setTextColor(textColor)
                gravity = if (idx == 0) Gravity.START else Gravity.END
            }
            row.addView(tv)
        }

        binding.tableRowsContainer.addView(row)

        if (!isLast) {
            val divider = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (1 * density).toInt().coerceAtLeast(1)
                ).apply {
                    marginStart = (12 * density).toInt()
                    marginEnd = (12 * density).toInt()
                }
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider_soft))
            }
            binding.tableRowsContainer.addView(divider)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
