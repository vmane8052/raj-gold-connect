package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.myapplication.databinding.FragmentCustomerProfileBinding

/**
 * Customer My Profile tab with Edit Profile, Change Password, and Logout actions.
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

        bindProfile()

        binding.rowEditProfile.setOnClickListener {
            showEditProfileDialog()
        }

        binding.rowChangePassword.setOnClickListener {
            startActivity(Intent(requireContext(), ChangePasswordActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            val ctx = requireContext()
            OwnerAuthClient.clearSession(ctx)
            val intent = Intent(ctx, OwnerLoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        bindProfile()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            bindProfile()
        }
    }

    private fun bindProfile() {
        val ctx = context ?: return
        binding.tvProfileName.text = OwnerAuthClient.getUserName(ctx)
        binding.tvProfilePhone.text = OwnerAuthClient.getUserPhone(ctx)
    }

    private fun showEditProfileDialog() {
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val pad = (18 * density).toInt()

        val nameInput = EditText(ctx).apply {
            hint = getString(R.string.hint_full_name)
            inputType = InputType.TYPE_TEXT_VARIATION_PERSON_NAME or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setText(OwnerAuthClient.getUserName(ctx))
        }
        val phoneInput = EditText(ctx).apply {
            hint = getString(R.string.hint_mobile_number)
            inputType = InputType.TYPE_CLASS_PHONE
            setText(OwnerAuthClient.getUserPhone(ctx))
        }

        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
            addView(nameInput)
            addView(phoneInput)
        }

        AlertDialog.Builder(ctx)
            .setTitle(R.string.edit_profile)
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                val newName = nameInput.text.toString().trim()
                val newPhone = phoneInput.text.toString().trim()
                if (newName.length < 2) {
                    Toast.makeText(ctx, R.string.error_full_name_required, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                OwnerAuthClient.updateProfile(ctx, newName, newPhone) { result ->
                    if (!isAdded || _binding == null) return@updateProfile
                    when (result) {
                        is OwnerAuthClient.AuthResult.Success -> {
                            bindProfile()
                            Toast.makeText(ctx, R.string.msg_profile_updated, Toast.LENGTH_SHORT).show()
                        }

                        is OwnerAuthClient.AuthResult.Failure -> {
                            Toast.makeText(ctx, result.message, Toast.LENGTH_LONG).show()
                        }
                    }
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
