package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityOwnerLoginBinding

/**
 * Owner authentication screen for Raj Gold Connect.
 * Authenticates Login ID & Password against the Node.js + MongoDB Atlas `user` collection.
 */
class OwnerLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOwnerLoginBinding
    private var isPasswordVisible = false
    private var isLoggingIn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOwnerLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configureLuxuryEdgeToEdge(binding.scrollLogin, applyBottomPadding = true)
        binding.tvBrandTitle.applyGoldGradient()

        setupListeners()
    }

    private fun setupListeners() {
        binding.btnTogglePassword.setOnClickListener {
            togglePasswordVisibility()
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptOwnerLogin()
                true
            } else {
                false
            }
        }

        binding.btnLogin.setOnClickListener {
            attemptOwnerLogin()
        }

        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible
        val selection = binding.etPassword.selectionEnd

        if (isPasswordVisible) {
            binding.etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
            binding.btnTogglePassword.setImageResource(R.drawable.ic_eye_closed)
        } else {
            binding.etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            binding.btnTogglePassword.setImageResource(R.drawable.ic_eye_open)
        }

        if (selection >= 0) {
            binding.etPassword.setSelection(selection)
        }
    }

    private fun attemptOwnerLogin() {
        if (isLoggingIn) return

        val loginId = binding.etLoginId.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (loginId.isEmpty()) {
            binding.etLoginId.error = getString(R.string.error_login_id_required)
            binding.etLoginId.requestFocus()
            return
        }

        if (password.isEmpty()) {
            binding.etPassword.error = getString(R.string.error_password_required)
            binding.etPassword.requestFocus()
            return
        }

        setLoadingState(true)

        OwnerAuthClient.loginOwner(this, loginId, password) { result ->
            if (isFinishing || isDestroyed) return@loginOwner
            setLoadingState(false)

            when (result) {
                is OwnerAuthClient.LoginResult.Success -> {
                    startActivity(Intent(this, OwnerDashboardActivity::class.java))
                    finish()
                }

                is OwnerAuthClient.LoginResult.Failure -> {
                    if (result.isNetworkError) {
                        showServerConnectionDialog()
                    } else {
                        Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun setLoadingState(loading: Boolean) {
        isLoggingIn = loading
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = getString(
            if (loading) R.string.btn_logging_in else R.string.btn_login
        )
    }

    private fun showServerConnectionDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setText(OwnerAuthClient.getBaseUrl(this@OwnerLoginActivity))
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.login_connection_error_title)
            .setMessage(getString(R.string.login_connection_error_msg, OwnerAuthClient.getBaseUrl(this)))
            .setView(input)
            .setPositiveButton(R.string.save_server_url) { _, _ ->
                OwnerAuthClient.setBaseUrl(this, input.text.toString())
                Toast.makeText(this, R.string.msg_server_url_updated, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showForgotPasswordDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.forgot_password_title)
            .setMessage(R.string.forgot_password_message)
            .setPositiveButton(R.string.ok, null)
            .show()
    }
}
