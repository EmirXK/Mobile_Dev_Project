package com.example.mobiledevproject

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobiledevproject.databinding.ActivityProfileBinding
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private var userId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        userId = sharedPreferences.getString("USER_ID", "") ?: ""

        if (userId.isEmpty()) {
            cleanExitToLogin()
            return
        }

        loadUserProfileData()

        binding.saveProfileButton.setOnClickListener { executeProfileUpdate() }
        binding.logoutButton.setOnClickListener { executeLogout() }
        binding.deleteAccountButton.setOnClickListener { displayDestructionWarning() }
    }

    private fun loadUserProfileData() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getUserProfile(userId)
                if (response.isSuccessful && response.body() != null) {
                    val profile = response.body()!!
                    binding.profileEmailDisplay.text = profile.email ?: "No structural email mapped"
                    binding.editNameEdit.setText(profile.full_name ?: "")
                    binding.editMajorEdit.setText(profile.academic_major ?: "")
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Failed to pull profile metrics", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun executeProfileUpdate() {
        val updatedName = binding.editNameEdit.text.toString().trim()
        val updatedMajor = binding.editMajorEdit.text.toString().trim()

        if (updatedName.isEmpty() || updatedMajor.isEmpty()) {
            Toast.makeText(this, "Profile metrics cannot be blank", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val payload = ProfileUpdateRequest(updatedName, updatedMajor)
                val response = RetrofitClient.instance.updateUserProfile(userId, payload)
                if (response.isSuccessful) {
                    Toast.makeText(this@ProfileActivity, "Profile successfully synced", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Network transport failure during profile update", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun executeLogout() {
        val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        sharedPreferences.edit().remove("USER_ID").apply()
        Toast.makeText(this, "Session logged out cleanly", Toast.LENGTH_SHORT).show()
        cleanExitToLogin()
    }

    private fun displayDestructionWarning() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("WARNING: Permanent Account Purge")
            .setMessage("Are you absolutely sure? This triggers a cascading deletion across Supabase Auth and removes all your courses, custom notes, and AI summaries forever.")
            .setPositiveButton("DELETE EVERYTHING") { _, _ -> executeAccountPurge() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun executeAccountPurge() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.deleteUserAccount(userId)
                if (response.isSuccessful) {
                    val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
                    sharedPreferences.edit().remove("USER_ID").apply()

                    Toast.makeText(this@ProfileActivity, "Identity permanently wiped", Toast.LENGTH_LONG).show()
                    cleanExitToLogin()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, "Network communication error during wipe sequence", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cleanExitToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}