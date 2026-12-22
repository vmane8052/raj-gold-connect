package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentCustomerProfileBinding

/**
 * Customer Profile tab displaying customer name, mobile number, Active badge, and Logout action.
 */
class CustomerProfileFragment : Fragment() {

    private var _binding: FragmentCustomerProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)
        binding.tvHeaderTitle.applyGoldGradient()

        val ctx = requireContext()
        binding.tvProfileName.text = OwnerAuthClient.getUserName(ctx)
        binding.tvProfilePhone.text = OwnerAuthClient.getUserPhone(ctx)

        binding.btnLogout.setOnClickListener {
            OwnerAuthClient.clearSession(ctx)
            val intent = Intent(ctx, OwnerLoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
