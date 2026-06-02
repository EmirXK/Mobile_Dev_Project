package com.example.mobiledevproject

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobiledevproject.databinding.ActivityDetailsBinding
import kotlinx.coroutines.launch

class DetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailsBinding
    private var itemId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        itemId = intent.getIntExtra("ITEM_ID", -1)
        if (itemId == -1) {
            Toast.makeText(this, "Error: Item references lost", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadItemDetails()

        binding.saveNotesButton.setOnClickListener { saveNotesToDatabase() }
        binding.summarizeButton.setOnClickListener { executeAiSummarization() }
        binding.quizButton.setOnClickListener { executeAiQuizGeneration() }
    }

    private fun loadItemDetails() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getSingleItem(itemId)
                if (response.isSuccessful && response.body() != null) {
                    val item = response.body()!!
                    binding.detailsTitle.text = item.title
                    binding.notesInput.setText(item.notes_content ?: "")
                    if (!item.ai_summary.isNullOrEmpty()) {
                        binding.summaryOutput.text = item.ai_summary
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailsActivity, "Error pulling data state", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveNotesToDatabase() {
        val notes = binding.notesInput.text.toString()
        val currentSummary = binding.summaryOutput.text.toString()

        lifecycleScope.launch {
            try {
                val payload = StudyItemUpdateRequest(notes, if (currentSummary.contains("No summary")) null else currentSummary)
                val response = RetrofitClient.instance.updateStudyItem(itemId, payload)
                if (response.isSuccessful) {
                    Toast.makeText(this@DetailsActivity, "Notes saved successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailsActivity, "Failed to connect to database", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun executeAiSummarization() {
        val notes = binding.notesInput.text.toString().trim()
        if (notes.isEmpty()) {
            Toast.makeText(this, "Cannot summarize an empty notepad", Toast.LENGTH_SHORT).show()
            return
        }

        binding.summarizeButton.isEnabled = false
        binding.summarizeButton.text = "Thinking..."

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAiSummary(NotesPayload(notes))
                if (response.isSuccessful && response.body() != null) {
                    val generatedSummary = response.body()!!.summary
                    binding.summaryOutput.text = generatedSummary

                    // Auto-sync the generated summary back to the database row
                    RetrofitClient.instance.updateStudyItem(itemId, StudyItemUpdateRequest(notes, generatedSummary))
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailsActivity, "Summarization operation failed", Toast.LENGTH_SHORT).show()
            } finally {
                binding.summarizeButton.isEnabled = true
                binding.summarizeButton.text = "AI Summarize"
            }
        }
    }

    private fun executeAiQuizGeneration() {
        val notes = binding.notesInput.text.toString().trim()
        if (notes.isEmpty()) {
            Toast.makeText(this, "Add notes before generating a quiz", Toast.LENGTH_SHORT).show()
            return
        }

        binding.quizButton.isEnabled = false
        binding.quizButton.text = "Compiling Quiz..."

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAiQuiz(NotesPayload(notes))
                if (response.isSuccessful && response.body() != null) {
                    showQuizDialog(response.body()!!)
                }
            } catch (e: Exception) {
                Toast.makeText(this@DetailsActivity, "Quiz compilation engine error", Toast.LENGTH_SHORT).show()
            } finally {
                binding.quizButton.isEnabled = true
                binding.quizButton.text = "Generate AI Practice Quiz"
            }
        }
    }

    private fun showQuizDialog(quiz: QuizResponse) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_quiz_view, null)
        val questionText = dialogView.findViewById<TextView>(R.id.quizQuestionText)
        val optionsGroup = dialogView.findViewById<RadioGroup>(R.id.quizOptionsGroup)

        questionText.text = quiz.question

        // Dynamically append the choices generated by Gemini 2.5 Flash
        quiz.options.forEachIndexed { index, option ->
            val radioButton = RadioButton(this).apply {
                id = index
                text = option
                setTextColor(getColor(R.color.white))
                textSize = 16f
                setPadding(0, 8, 0, 8)
            }
            optionsGroup.addView(radioButton)
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("AI Knowledge Check")
            .setView(dialogView)
            .setPositiveButton("Submit Answer") { _, _ ->
                val selectedOptionId = optionsGroup.checkedRadioButtonId
                if (selectedOptionId == quiz.correctAnswerIndex) {
                    Toast.makeText(this, "Correct! Concept mastered.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Incorrect. Review notes again.", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }
}