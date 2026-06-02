package com.example.mobiledevproject

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobiledevproject.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.registerButton.setOnClickListener {
            val name = binding.nameEdit.text.toString().trim()
            val major = binding.majorEdit.text.toString().trim()
            val email = binding.emailEdit.text.toString().trim()
            val password = binding.passwordEdit.text.toString().trim()

            if (name.isEmpty() || major.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all registration fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            executeRegistration(name, major, email, password)
        }
    }

    private fun executeRegistration(name: String, major: String, email: String, password: String) {
        binding.registerButton.isEnabled = false
        binding.registerButton.text = "Creating Account..."

        lifecycleScope.launch {
            try {
                val payload = UserSignUpRequest(email, password, name, major)
                val response = RetrofitClient.instance.registerUser(payload)

                if (response.isSuccessful && response.body() != null) {
                    val userId = response.body()!!.user_id

                    // Session storage hook so the system knows who owns subsequent study items
                    val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                    sharedPreferences.edit().putString("USER_ID", userId).apply()

                    Toast.makeText(this@RegisterActivity, "Registration successful!", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this@RegisterActivity, DashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this@RegisterActivity, "Registration failed: User may already exist", Toast.LENGTH_LONG).show()
                    resetRegisterButton()
                }
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, "Network fault: Server is unreachable", Toast.LENGTH_LONG).show()
                resetRegisterButton()
            }
        }
    }

    private fun resetRegisterButton() {
        binding.registerButton.isEnabled = true
        binding.registerButton.text = "Sign Up & Enter"
    }
}