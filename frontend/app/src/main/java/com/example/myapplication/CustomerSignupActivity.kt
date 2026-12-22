package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityCustomerSignupBinding

/**
 * Customer self-registration screen creating a pending account in MongoDB Atlas
 * and routing to PendingApprovalActivity until approved by the Owner.
 */
class CustomerSignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerSignupBinding
    private var isPasswordVisible = false
    private var isRegistering = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerSignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(headerView = null, bottomInsetView = binding.scrollSignup)
        setupListeners()
    }

    private fun setupListeners() {
        binding.btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            val selection = binding.etPassword.selectionEnd
            if (isPasswordVisible) {
                binding.etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                binding.btnTogglePassword.setImageResource(R.drawable.ic_eye_closed)
            } else {
                binding.etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                binding.btnTogglePassword.setImageResource(R.drawable.ic_eye_open)
            }
            if (selection >= 0) binding.etPassword.setSelection(selection)
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegistration()
                true
            } else {
                false
            }
        }

        binding.btnRegister.setOnClickListener {
            attemptRegistration()
        }

        binding.rowBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun attemptRegistration() {
        if (isRegistering) return

        val name = binding.etFullName.text.toString().trim()
        val phone = binding.etMobileNumber.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (name.length < 2) {
            binding.etFullName.error = getString(R.string.error_full_name_required)
            binding.etFullName.requestFocus()
            return
        }

        val digits = phone.replace(Regex("\\D"), "")
        if (digits.length < 10) {
            binding.etMobileNumber.error = getString(R.string.error_mobile_required)
            binding.etMobileNumber.requestFocus()
            return
        }

        if (password.length < 4) {
            binding.etPassword.error = getString(R.string.error_password_min)
            binding.etPassword.requestFocus()
            return
        }

        setRegisteringState(true)

        OwnerAuthClient.registerCustomer(this, name, phone, password) { result ->
            if (isFinishing || isDestroyed) return@registerCustomer
            setRegisteringState(false)

            when (result) {
                is OwnerAuthClient.AuthResult.Success -> {
                    val intent = Intent(this, PendingApprovalActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }

                is OwnerAuthClient.AuthResult.Failure -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setRegisteringState(loading: Boolean) {
        isRegistering = loading
        binding.btnRegister.isEnabled = !loading
        binding.btnRegister.text = getString(
            if (loading) R.string.btn_registering else R.string.btn_register
        )
    }
}
