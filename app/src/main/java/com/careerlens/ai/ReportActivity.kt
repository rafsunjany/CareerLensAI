package com.careerlens.ai

import android.content.ContentValues
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.CircularProgressIndicator
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        val score = intent.getIntExtra("EXTRA_SCORE", 0)
        val matchedSkills = intent.getStringArrayListExtra("EXTRA_MATCHED") ?: arrayListOf()
        val missingSkills = intent.getStringArrayListExtra("EXTRA_MISSING") ?: arrayListOf()
        val hasEmailOrPhone = intent.getBooleanExtra("EXTRA_HAS_CONTACT", true)
        val hasMetrics = intent.getBooleanExtra("EXTRA_HAS_METRICS", false)

        val tvScoreNumber: TextView = findViewById(R.id.tvScoreNumber)
        val tvMatchLabel: TextView = findViewById(R.id.tvMatchLabel)
        val tvCirclePercent: TextView = findViewById(R.id.tvCirclePercent)
        val progressCircle: CircularProgressIndicator = findViewById(R.id.progressCircle)
        val chipGroup: ChipGroup = findViewById(R.id.chipGroupSkills)
        val badgeContact: TextView = findViewById(R.id.badgeContact)
        val badgeAchievements: TextView = findViewById(R.id.badgeAchievements)
        val badgeAts: TextView = findViewById(R.id.badgeAts)
        val tvRecommendations: TextView = findViewById(R.id.tvRecommendations)
        val btnExportPdf: Button = findViewById(R.id.btnExportPdf)
        val btnBack: Button = findViewById(R.id.btnBack)

        // Set Scores
        tvScoreNumber.text = "$score%"
        tvCirclePercent.text = "$score%"
        progressCircle.progress = score

        val matchLabelText = when {
            score >= 70 -> "High match • Strong alignment"
            score >= 40 -> "Moderate match • Needs tuning"
            else -> "Low match • Key requirements missing"
        }
        tvMatchLabel.text = matchLabelText

        // Add Green Matched Chips
        matchedSkills.forEach { skill ->
            val chip = Chip(this).apply {
                text = "✓ $skill"
                chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this@ReportActivity, R.color.badge_green_bg))
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.badge_green_text))
                chipStrokeWidth = 0f
                isClickable = false
            }
            chipGroup.addView(chip)
        }

        // Add Red Missing Chips
        missingSkills.forEach { skill ->
            val chip = Chip(this).apply {
                text = "✕ $skill"
                chipBackgroundColor = ColorStateList.valueOf(ContextCompat.getColor(this@ReportActivity, R.color.badge_red_bg))
                setTextColor(ContextCompat.getColor(this@ReportActivity, R.color.badge_red_text))
                chipStrokeWidth = 0f
                isClickable = false
            }
            chipGroup.addView(chip)
        }

        // Resume Quality Statuses
        if (hasEmailOrPhone) {
            badgeContact.text = "Found"
            badgeContact.setBackgroundResource(R.drawable.badge_bg_green)
            badgeContact.setTextColor(ContextCompat.getColor(this, R.color.badge_green_text))
        } else {
            badgeContact.text = "Missing"
            badgeContact.setBackgroundResource(R.drawable.badge_bg_red)
            badgeContact.setTextColor(ContextCompat.getColor(this, R.color.badge_red_text))
        }

        if (hasMetrics) {
            badgeAchievements.text = "Good"
            badgeAchievements.setBackgroundResource(R.drawable.badge_bg_green)
            badgeAchievements.setTextColor(ContextCompat.getColor(this, R.color.badge_green_text))
        } else {
            badgeAchievements.text = "Needs review"
            badgeAchievements.setBackgroundResource(R.drawable.badge_bg_orange)
            badgeAchievements.setTextColor(ContextCompat.getColor(this, R.color.badge_orange_text))
        }

        if (missingSkills.isEmpty()) {
            badgeAts.text = "Optimal"
            badgeAts.setBackgroundResource(R.drawable.badge_bg_green)
            badgeAts.setTextColor(ContextCompat.getColor(this, R.color.badge_green_text))
        } else {
            badgeAts.text = "Some missing"
            badgeAts.setBackgroundResource(R.drawable.badge_bg_orange)
            badgeAts.setTextColor(ContextCompat.getColor(this, R.color.badge_orange_text))
        }

        // Dynamic Recommendations
        val recommendationsText = buildString {
            append("1. Add relevant projects that clearly demonstrate the requested skills.\n\n")
            append("2. Improve experience bullet points with specific, quantified outcomes (e.g., percentages, scale, speed).\n\n")
            if (missingSkills.isNotEmpty()) {
                val topMissing = missingSkills.take(3).joinToString(", ")
                append("3. Incorporate relevant job keywords like ($topMissing) into your resume where truthful.")
            } else {
                append("3. Highlight your leadership or problem-solving approaches to stand out.")
            }
        }
        tvRecommendations.text = recommendationsText

        btnExportPdf.setOnClickListener {
            exportReportToPdf(
                score = score,
                matchLabel = matchLabelText,
                matchedSkills = matchedSkills,
                missingSkills = missingSkills,
                hasContact = hasEmailOrPhone,
                hasMetrics = hasMetrics,
                recommendations = recommendationsText
            )
        }

        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun exportReportToPdf(
        score: Int,
        matchLabel: String,
        matchedSkills: List<String>,
        missingSkills: List<String>,
        hasContact: Boolean,
        hasMetrics: Boolean,
        recommendations: String
    ) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#4F46E5")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 12f
        }

        var y = 50f
        val leftMargin = 40f
        val maxWidth = 515f

        // Header
        canvas.drawText("CareerLens AI - Resume Diagnostic Report", leftMargin, y, titlePaint)
        y += 22f
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText("Generated on: $dateStr", leftMargin, y, bodyPaint)
        y += 30f

        // Match Score
        canvas.drawText("Overall Match Score: $score%", leftMargin, y, headingPaint)
        y += 18f
        canvas.drawText(matchLabel, leftMargin, y, bodyPaint)
        y += 28f

        // Matched Skills
        canvas.drawText("Matched Skills (${matchedSkills.size})", leftMargin, y, headingPaint)
        y += 18f
        val matchedText = if (matchedSkills.isEmpty()) "None" else matchedSkills.joinToString(", ")
        y = drawWrappedText(canvas, matchedText, leftMargin, y, maxWidth, bodyPaint)
        y += 20f

        // Missing Skills
        canvas.drawText("Missing Skills (${missingSkills.size})", leftMargin, y, headingPaint)
        y += 18f
        val missingText = if (missingSkills.isEmpty()) "None" else missingSkills.joinToString(", ")
        y = drawWrappedText(canvas, missingText, leftMargin, y, maxWidth, bodyPaint)
        y += 20f

        // Quality Audit
        canvas.drawText("Resume Quality Audit", leftMargin, y, headingPaint)
        y += 18f
        canvas.drawText("• Contact Info: ${if (hasContact) "Found" else "Missing"}", leftMargin, y, bodyPaint)
        y += 16f
        canvas.drawText("• Measurable Metrics: ${if (hasMetrics) "Good" else "Needs review"}", leftMargin, y, bodyPaint)
        y += 16f
        canvas.drawText("• ATS Keyword Coverage: ${if (missingSkills.isEmpty()) "Optimal" else "Some missing"}", leftMargin, y, bodyPaint)
        y += 28f

        // Recommendations
        canvas.drawText("Recommendations", leftMargin, y, headingPaint)
        y += 18f
        drawWrappedText(canvas, recommendations.replace("\n\n", "\n"), leftMargin, y, maxWidth, bodyPaint)

        pdfDocument.finishPage(page)

        val fileName = "CareerLens_Report_${System.currentTimeMillis()}.pdf"
        try {
            val outputStream: OutputStream? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                uri?.let { contentResolver.openOutputStream(it) }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(downloadsDir, fileName)
                FileOutputStream(file)
            }

            outputStream?.use {
                pdfDocument.writeTo(it)
                Toast.makeText(this, "Saved to Downloads: $fileName", Toast.LENGTH_LONG).show()
            } ?: Toast.makeText(this, "Failed to create PDF file", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error exporting PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint
    ): Float {
        var y = startY
        val paragraphs = text.split("\n")
        for (paragraph in paragraphs) {
            val words = paragraph.split(" ")
            var line = ""
            for (word in words) {
                val testLine = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(testLine) <= maxWidth) {
                    line = testLine
                } else {
                    canvas.drawText(line, x, y, paint)
                    y += 16f
                    line = word
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                y += 16f
            }
        }
        return y
    }
}
