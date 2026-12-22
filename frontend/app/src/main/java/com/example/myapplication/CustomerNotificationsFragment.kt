package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentCustomerNotificationsBinding

/**
 * Customer Notifications tab displaying the latest daily gold & silver rate update alert.
 */
class CustomerNotificationsFragment : Fragment() {

    private var _binding: FragmentCustomerNotificationsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)
        binding.tvHeaderTitle.applyGoldGradient()
    }

    override fun onResume() {
        super.onResume()
        bindNotification()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            bindNotification()
        }
    }

    private fun bindNotification() {
        val ctx = context ?: return
        val snapshot = RateStore.getSnapshot(ctx)
        val gold = RateStore.formatIndianNumber(snapshot.gold24k)
        val silver = RateStore.formatIndianNumber(snapshot.silverRate)
        binding.tvNotifRates.text = "आजचा 24K सोन्याचा भाव ₹ $gold /gm आणि चांदीचा भाव ₹ $silver /kg आहे."
        binding.tvNotifTime.text = snapshot.lastUpdated
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
