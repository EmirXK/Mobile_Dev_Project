package com.example.mobiledevproject

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mobiledevproject.databinding.ActivityDashboardBinding
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var adapter: StudyItemAdapter
    private var userId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sharedPreferences = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        userId = sharedPreferences.getString("USER_ID", "") ?: ""

        if (userId.isEmpty()) {
            Toast.makeText(this, "Session expired. Re-authenticate.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupRecyclerView()
        fetchWorkspaceItems()

        binding.addItemButton.setOnClickListener { showAddItemDialog() }

        // Open Profile Settings
        binding.profileLinkButton.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        fetchWorkspaceItems() // Refreshes screen if modifications occur downstream
    }

    private fun setupRecyclerView() {
        binding.itemsRecyclerView.layoutManager = LinearLayoutManager(this)

        adapter = StudyItemAdapter(
            emptyList(),
            onItemClick = { selectedItem ->
                val intent = Intent(this@DashboardActivity, DetailsActivity::class.java).apply {
                    putExtra("ITEM_ID", selectedItem.id)
                }
                startActivity(intent)
            },
            onItemLongClick = { targetItem ->
                showDeleteConfirmationDialog(targetItem)
            }
        )
        binding.itemsRecyclerView.adapter = adapter
    }

    private fun fetchWorkspaceItems() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getUserItems(userId)
                if (response.isSuccessful && response.body() != null) {
                    adapter.updateData(response.body()!!)
                }
            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Network connection failure", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDeleteConfirmationDialog(item: StudyItemResponse) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Remove Workspace Entry?")
            .setMessage("Are you sure you want to delete '${item.title}'? This action cannot be undone.")
            .setPositiveButton("Remove") { _, _ -> executeItemDeletion(item.id) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun executeItemDeletion(itemId: Int) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.deleteStudyItem(itemId)
                if (response.isSuccessful) {
                    Toast.makeText(this@DashboardActivity, "Item removed cleanly", Toast.LENGTH_SHORT).show()
                    fetchWorkspaceItems() // Repopulate list
                }
            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Failed to connect to delete endpoint", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddItemDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null)
        val titleEdit = dialogView.findViewById<EditText>(R.id.dialogTitleEdit)
        val subtitleEdit = dialogView.findViewById<EditText>(R.id.dialogSubtitleEdit)
        val typeGroup = dialogView.findViewById<RadioGroup>(R.id.dialogTypeGroup)

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("New Study Entry")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val title = titleEdit.text.toString().trim()
                val subtitle = subtitleEdit.text.toString().trim()
                val selectedType = if (typeGroup.checkedRadioButtonId == R.id.radioProject) "PROJECT" else "COURSE"

                if (title.isNotEmpty() && subtitle.isNotEmpty()) {
                    executeAddItem(title, subtitle, selectedType)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun executeAddItem(title: String, subtitle: String, type: String) {
        lifecycleScope.launch {
            try {
                val payload = StudyItemCreate(userId, title, subtitle, type)
                val response = RetrofitClient.instance.addStudyItem(payload)
                if (response.isSuccessful) {
                    fetchWorkspaceItems()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Error saving entry", Toast.LENGTH_SHORT).show()
            }
        }
    }
}