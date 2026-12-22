package com.example.myapplication

import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityChangePasswordBinding

/**
 * Shared Change Password screen for both Customer and Owner,
 * updating the password in MongoDB Atlas via POST /api/auth/change-password.
 */
class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChangePasswordBinding
    private var isUpdating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChangePasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.scrollChangePassword)

        binding.btnBack.setOnClickListener { finish() }
        bindPasswordToggle(binding.etCurrentPassword, binding.btnToggleCurrent)
        bindPasswordToggle(binding.etNewPassword, binding.btnToggleNew)
        bindPasswordToggle(binding.etConfirmPassword, binding.btnToggleConfirm)

        binding.btnUpdatePassword.setOnClickListener {
            submitPasswordUpdate()
        }
    }

    private fun bindPasswordToggle(editText: EditText, toggleButton: ImageButton) {
        var visible = false
        toggleButton.setOnClickListener {
            visible = !visible
            val selection = editText.selectionEnd
            if (visible) {
                editText.transformationMethod = HideReturnsTransformationMethod.getInstance()
                toggleButton.setImageResource(R.drawable.ic_eye_closed)
            } else {
                editText.transformationMethod = PasswordTransformationMethod.getInstance()
                toggleButton.setImageResource(R.drawable.ic_eye_open)
            }
            if (selection >= 0) editText.setSelection(selection)
        }
    }

    private fun submitPasswordUpdate() {
        if (isUpdating) return

        val current = binding.etCurrentPassword.text.toString()
        val next = binding.etNewPassword.text.toString()
        val confirm = binding.etConfirmPassword.text.toString()

        if (current.isEmpty()) {
            binding.etCurrentPassword.error = getString(R.string.error_password_required)
            binding.etCurrentPassword.requestFocus()
            return
        }
        if (next.length < 4) {
            binding.etNewPassword.error = getString(R.string.error_password_min)
            binding.etNewPassword.requestFocus()
            return
        }
        if (next != confirm) {
            binding.etConfirmPassword.error = getString(R.string.error_password_mismatch)
            binding.etConfirmPassword.requestFocus()
            return
        }

        setUpdatingState(true)

        OwnerAuthClient.changePassword(this, current, next) { ok, err ->
            if (isFinishing || isDestroyed) return@changePassword
            setUpdatingState(false)
            if (ok) {
                Toast.makeText(this, R.string.msg_password_updated, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, err ?: "Failed to update password", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setUpdatingState(updating: Boolean) {
        isUpdating = updating
        binding.btnUpdatePassword.isEnabled = !updating
        binding.btnUpdatePassword.text = getString(
            if (updating) R.string.btn_updating else R.string.btn_update_password
        )
    }
}
