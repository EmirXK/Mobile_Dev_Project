package com.example.mobiledevproject

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobiledevproject.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener {
            val email = binding.emailEdit.text.toString().trim()
            val password = binding.passwordEdit.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter both email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            executeLogin(email, password)
        }

        binding.registerLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

    }

    private fun executeLogin(email: String, password: String) {
        binding.loginButton.isEnabled = false
        binding.loginButton.text = "Authenticating..."

        lifecycleScope.launch {
            try {
                val requestPayload = UserLoginRequest(email, password)
                val response = RetrofitClient.instance.loginUser(requestPayload)

                if (response.isSuccessful && response.body() != null) {
                    val userId = response.body()!!.user_id

                    val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                    sharedPreferences.edit().putString("USER_ID", userId).apply()

                    Toast.makeText(this@LoginActivity, "Login successful", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this@LoginActivity, DashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this@LoginActivity, "Authentication failed: Invalid credentials", Toast.LENGTH_LONG).show()
                    resetLoginButton()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Connection error: Check if backend is live", Toast.LENGTH_LONG).show()
                resetLoginButton()
            }
        }
    }

    private fun resetLoginButton() {
        binding.loginButton.isEnabled = true
        binding.loginButton.text = "Enter Dashboard"
    }
}