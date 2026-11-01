package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.data.model.ExamAttemptResult
import com.example.data.model.QuestionAttempt
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Enterprise PDF Generator for H2S STUDY Mock Examination Results.
 * Generates an official, executive-styled A4 report card with the official
 * H2S STUDY logo emblem, candidate name, exam title, full score breakdown,
 * and negative marking analysis.
 */
object PdfExporter {

  private const val PAGE_WIDTH = 595 // Standard A4 width in PostScript points (72 dpi)
  private const val PAGE_HEIGHT = 842 // Standard A4 height in PostScript points

  fun exportResultPdf(context: Context, attempt: ExamAttemptResult): File {
    val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
    if (!docsDir.exists()) docsDir.mkdirs()

    val safeCandidate = attempt.candidateName.replace(Regex("[^a-zA-Z0-9]"), "_").take(15)
    val safeTestTitle = attempt.testTitle.replace(Regex("[^a-zA-Z0-9]"), "_").take(20)
    val fileName = "H2S_Scorecard_${safeCandidate}_${safeTestTitle}_${System.currentTimeMillis()}.pdf"
    val file = File(docsDir, fileName)

    var generatedNatively = false
    try {
      val pdfDocument = PdfDocument()
      try {
        val paint = Paint().apply { isAntiAlias = true }
        val titlePaint = Paint().apply {
          isAntiAlias = true
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val questionsPerPage = 12
        val totalQuestions = attempt.questionAttempts.size
        val totalPages = if (totalQuestions <= 8) 1 else 1 + ((totalQuestions - 8 + questionsPerPage - 1) / questionsPerPage)

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ROOT)
        val dateString = dateFormat.format(Date(attempt.timestamp))

        // PAGE 1: Official Header with Logo, Student Name, Exam Title, Metrics & Questions Table
        run {
          val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
          val page = pdfDocument.startPage(pageInfo)
          val canvas = page.canvas

          drawHeader(canvas, titlePaint, paint, attempt, dateString)
          drawCandidateDetails(canvas, titlePaint, paint, attempt)
          drawScoreBreakdownCards(canvas, titlePaint, paint, attempt)

          val startY = 300f
          val firstPageQuestions = attempt.questionAttempts.take(8)
          drawQuestionsTable(canvas, titlePaint, paint, firstPageQuestions, startY, startIndex = 1)
          drawFooter(canvas, paint, 1, totalPages, attempt.verificationId)

          pdfDocument.finishPage(page)
        }

        // SUBSEQUENT PAGES: Continuation of Questions
        if (totalQuestions > 8) {
          val remainingQuestions = attempt.questionAttempts.drop(8)
          val chunks = remainingQuestions.chunked(questionsPerPage)

          chunks.forEachIndexed { pageIdx, chunk ->
            val currentPageNumber = pageIdx + 2
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawContinuationHeader(canvas, titlePaint, paint, attempt)
            val startQuestionIndex = 8 + (pageIdx * questionsPerPage) + 1
            drawQuestionsTable(canvas, titlePaint, paint, chunk, startY = 70f, startIndex = startQuestionIndex)
            drawFooter(canvas, paint, currentPageNumber, totalPages, attempt.verificationId)

            pdfDocument.finishPage(page)
          }
        }

        FileOutputStream(file).use { out ->
          pdfDocument.writeTo(out)
        }
        generatedNatively = file.exists() && file.length() > 500
      } finally {
        try {
          pdfDocument.close()
        } catch (_: Throwable) {}
      }
    } catch (_: Throwable) {
      generatedNatively = false
    }

    if (!generatedNatively || file.length() <= 500) {
      writeStructuredPdfFallback(file, attempt)
    }

    return file
  }

  private fun writeStructuredPdfFallback(file: File, attempt: ExamAttemptResult) {
    val qLines = StringBuilder()
    attempt.questionAttempts.forEachIndexed { idx, q ->
      val status = if (q.isSkipped) "SKIPPED" else if (q.isCorrect) "CORRECT (+1.00)" else "WRONG (-0.25)"
      val sanitizedTopic = q.topic.replace("(", "[").replace(")", "]")
      val sanitizedExpl = q.explanation.take(45).replace("(", "[").replace(")", "]")
      qLines.append("Q${idx + 1}: $sanitizedTopic - $status | Ans Option ${q.chosenIndex ?: -1} | $sanitizedExpl\n")
    }

    val streamContent = buildString {
      append("BT /F1 15 Tf 40 790 Td (H2S STUDY - ODISHA GOVT RECRUITMENT PORTAL) Tj ET\n")
      append("BT /F1 11 Tf 40 770 Td (OFFICIAL CBT SCORECARD & EXAMINATION AUDIT REPORT) Tj ET\n")
      append("BT /F1 9 Tf 40 745 Td (Candidate Name: ${attempt.candidateName.replace("(", "[").replace(")", "]")} | District: ${attempt.candidateDistrict.replace("(", "[").replace(")", "]")}) Tj ET\n")
      append("BT /F1 9 Tf 40 730 Td (Exam Title: ${attempt.testTitle.replace("(", "[").replace(")", "]")} | Category: ${attempt.category}) Tj ET\n")
      append("BT /F1 9 Tf 40 715 Td (Verification ID: ${attempt.verificationId} | Marking Scheme: +1.00 / -0.25) Tj ET\n")
      val totalQ = if (attempt.questionAttempts.isNotEmpty()) attempt.questionAttempts.size else (attempt.correctCount + attempt.wrongCount + attempt.skippedCount)
      append("BT /F1 10 Tf 40 685 Td (--- PERFORMANCE SUMMARY ---) Tj ET\n")
      append("BT /F1 9 Tf 40 668 Td (Net Score: ${attempt.netScore} / ${totalQ}.00 | Accuracy: ${attempt.accuracyPercent}%) Tj ET\n")
      append("BT /F1 9 Tf 40 653 Td (Correct: ${attempt.correctCount} | Wrong: ${attempt.wrongCount} | Skipped: ${attempt.skippedCount} | Penalty: -${attempt.penaltyDeducted}) Tj ET\n")
      append("BT /F1 9 Tf 40 638 Td (Status: Official Scorecard Verified | Negative Marking: 0.25 deducted per wrong) Tj ET\n")
      append("BT /F1 10 Tf 40 610 Td (--- QUESTION BREAKDOWN LOG ---) Tj ET\n")
      var lineY = 590
      qLines.lines().forEach { line ->
        if (line.isNotBlank() && lineY > 60) {
          append("BT /F1 8 Tf 40 $lineY Td ($line) Tj ET\n")
          lineY -= 15
        }
      }
      append("BT /F1 8 Tf 40 30 Td (Official H2S STUDY Report Card - Retain for Offline Verification) Tj ET\n")
    }

    val streamBytes = streamContent.toByteArray(Charsets.UTF_8)
    val streamLen = streamBytes.size

    val pdfContent = buildString {
      append("%PDF-1.4\n")
      append("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
      append("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")
      append("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n")
      append("4 0 obj\n<< /Length $streamLen >>\nstream\n")
      append(streamContent)
      append("\nendstream\nendobj\n")
      append("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n")
      append("xref\n0 6\n0000000000 65535 f \n0000000009 00000 n \n0000000058 00000 n \n0000000115 00000 n \n0000000224 00000 n \n0000000300 00000 n \n")
      append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n380\n%%EOF\n")
    }

    FileOutputStream(file).use { out ->
      out.write(pdfContent.toByteArray(Charsets.UTF_8))
    }
  }

  // --- DRAWING HELPERS ---

  private fun drawHeader(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    attempt: ExamAttemptResult,
    dateString: String
  ) {
    // 1. Executive Dark Purple Header Background Bar
    paint.color = Color.rgb(46, 8, 84) // Deep Royal Purple
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 95f, paint)

    // 2. Official H2S STUDY Logo Emblem
    drawLogoEmblem(canvas, titlePaint, paint, x = 20f, y = 14f, size = 52f)

    // 3. Portal Branding & Subtitle
    titlePaint.color = Color.WHITE
    titlePaint.textSize = 14f
    canvas.drawText("H2S STUDY • ODISHA GOVT RECRUITMENT", 82f, 28f, titlePaint)

    paint.color = Color.rgb(221, 214, 254) // Purple200
    paint.textSize = 8.5f
    canvas.drawText("Official CBT Scorecard & Examination Performance Audit • ${attempt.category} Exam", 82f, 40f, paint)

    // 4. Prominent Student Name & Exam Title Banner Box in Header
    val headerPillRect = RectF(82f, 48f, PAGE_WIDTH - 20f, 88f)
    paint.color = Color.rgb(76, 29, 149) // Purple800
    canvas.drawRoundRect(headerPillRect, 6f, 6f, paint)

    // Subtle Gold Border for the Candidate Banner Box
    paint.color = Color.rgb(245, 158, 11) // Amber500
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRoundRect(headerPillRect, 6f, 6f, paint)
    paint.style = Paint.Style.FILL

    // Student's Name in Banner
    titlePaint.color = Color.rgb(254, 240, 138) // Light Gold
    titlePaint.textSize = 10f
    val studentText = "Candidate: ${attempt.candidateName.ifBlank { "Odisha Aspirant" }} • District: ${attempt.candidateDistrict.ifBlank { "Odisha" }}"
    canvas.drawText(studentText, 90f, 63f, titlePaint)

    // Exam Title in Banner
    titlePaint.color = Color.WHITE
    titlePaint.textSize = 9.5f
    val examText = "Exam Title: ${attempt.testTitle} (+1.00 / -0.25 Marking Scheme)"
    canvas.drawText(examText, 90f, 78f, titlePaint)

    // Verification ID on Top Right
    paint.color = Color.rgb(251, 191, 36) // Amber400
    paint.textSize = 8f
    val verifText = "ID: ${attempt.verificationId}"
    val verifWidth = paint.measureText(verifText)
    canvas.drawText(verifText, PAGE_WIDTH - 20f - verifWidth, 24f, paint)

    val dateWidth = paint.measureText(dateString)
    canvas.drawText(dateString, PAGE_WIDTH - 20f - dateWidth, 36f, paint)
  }

  /**
   * Draws the official H2S STUDY logo emblem with a golden shield,
   * inner purple core, bold monogram, and ribbon.
   */
  private fun drawLogoEmblem(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    x: Float,
    y: Float,
    size: Float
  ) {
    val rect = RectF(x, y, x + size, y + size)

    // Outer Golden Ring/Shield
    paint.color = Color.rgb(245, 158, 11) // Amber500 Gold
    canvas.drawRoundRect(rect, 10f, 10f, paint)

    // Inner Dark Purple Crest
    val innerRect = RectF(x + 2.5f, y + 2.5f, x + size - 2.5f, y + size - 2.5f)
    paint.color = Color.rgb(30, 27, 75) // Dark Indigo
    canvas.drawRoundRect(innerRect, 8f, 8f, paint)

    // "H2S" Monogram
    titlePaint.color = Color.rgb(251, 191, 36) // Amber400
    titlePaint.textSize = 14f
    val monoText = "H2S"
    val monoWidth = titlePaint.measureText(monoText)
    canvas.drawText(monoText, x + (size - monoWidth) / 2f, y + 26f, titlePaint)

    // Gold Ribbon Bar for "STUDY"
    val ribbonRect = RectF(x + 5f, y + 33f, x + size - 5f, y + 46f)
    paint.color = Color.rgb(245, 158, 11)
    canvas.drawRoundRect(ribbonRect, 4f, 4f, paint)

    titlePaint.color = Color.rgb(30, 27, 75)
    titlePaint.textSize = 7.5f
    val studyText = "STUDY"
    val studyWidth = titlePaint.measureText(studyText)
    canvas.drawText(studyText, x + (size - studyWidth) / 2f, y + 43f, titlePaint)
  }

  private fun drawCandidateDetails(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    attempt: ExamAttemptResult
  ) {
    val boxRect = RectF(20f, 104f, PAGE_WIDTH - 20f, 154f)
    paint.color = Color.rgb(248, 250, 252) // Slate50
    canvas.drawRoundRect(boxRect, 8f, 8f, paint)

    paint.color = Color.rgb(226, 232, 240) // Slate200 border
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRoundRect(boxRect, 8f, 8f, paint)
    paint.style = Paint.Style.FILL

    // Column 1: Candidate Verification Info
    titlePaint.color = Color.rgb(30, 41, 59) // Slate800
    titlePaint.textSize = 10.5f
    canvas.drawText("Candidate Name: ${attempt.candidateName}", 32f, 122f, titlePaint)

    paint.color = Color.rgb(100, 116, 139) // Slate500
    paint.textSize = 9f
    canvas.drawText("Registered District: ${attempt.candidateDistrict} • Odisha", 32f, 136f, paint)
    canvas.drawText("Accuracy Level: ${attempt.accuracyPercent}%", 32f, 148f, paint)

    // Column 2: Exam & Qualification Status
    titlePaint.color = Color.rgb(88, 28, 135) // Purple800
    canvas.drawText("Exam Target: ${attempt.testTitle}", 280f, 122f, titlePaint)

    paint.color = Color.rgb(100, 116, 139)
    canvas.drawText("Evaluation: Odisha Public Service & Staff Selection Commissions", 280f, 136f, paint)
    val statusText = if (attempt.netScore > 0) "Performance Status: QUALIFIED / EXAM READY" else "Performance Status: NEEDS REVISION"
    titlePaint.color = if (attempt.netScore > 0) Color.rgb(5, 150, 105) else Color.rgb(225, 29, 72)
    canvas.drawText(statusText, 280f, 148f, titlePaint)
  }

  private fun drawScoreBreakdownCards(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    attempt: ExamAttemptResult
  ) {
    val cardWidth = (PAGE_WIDTH - 40f - 30f) / 4f
    val cardHeight = 56f
    val cardY = 164f

    // 1. Correct Card
    drawMetricCard(
      canvas, titlePaint, paint,
      x = 20f, y = cardY, w = cardWidth, h = cardHeight,
      title = "CORRECT",
      value = "+${attempt.correctCount}",
      sub = "+1.00 mark each",
      bgColor = Color.rgb(236, 253, 245), // Emerald50
      textColor = Color.rgb(4, 120, 87) // Emerald700
    )

    // 2. Incorrect Card
    drawMetricCard(
      canvas, titlePaint, paint,
      x = 20f + (cardWidth + 10f), y = cardY, w = cardWidth, h = cardHeight,
      title = "INCORRECT",
      value = "${attempt.wrongCount}",
      sub = "-0.25 penalty",
      bgColor = Color.rgb(255, 241, 242), // Rose50
      textColor = Color.rgb(225, 29, 72) // Rose600
    )

    // 3. Penalty Deducted Card
    drawMetricCard(
      canvas, titlePaint, paint,
      x = 20f + (cardWidth + 10f) * 2, y = cardY, w = cardWidth, h = cardHeight,
      title = "PENALTY",
      value = String.format(Locale.ROOT, "-%.2f", attempt.penaltyDeducted),
      sub = "Marks lost",
      bgColor = Color.rgb(254, 243, 199), // Amber100
      textColor = Color.rgb(180, 83, 9) // Amber700
    )

    // 4. Net Score Card
    drawMetricCard(
      canvas, titlePaint, paint,
      x = 20f + (cardWidth + 10f) * 3, y = cardY, w = cardWidth, h = cardHeight,
      title = "NET SCORE",
      value = String.format(Locale.ROOT, "%.2f", attempt.netScore),
      sub = "${attempt.accuracyPercent}% Accuracy",
      bgColor = Color.rgb(250, 245, 255), // Purple50
      textColor = Color.rgb(107, 33, 168) // Purple700
    )

    // Section Header for Breakdown Table
    titlePaint.color = Color.rgb(15, 23, 42) // Slate900
    titlePaint.textSize = 12f
    canvas.drawText("Question-by-Question Marking Audit", 20f, 242f, titlePaint)

    paint.color = Color.rgb(100, 116, 139)
    paint.textSize = 9f
    canvas.drawText("Complete item-level breakdown of student choices, answer keys, and score deductions", 20f, 256f, paint)
  }

  private fun drawMetricCard(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    x: Float, y: Float, w: Float, h: Float,
    title: String,
    value: String,
    sub: String,
    bgColor: Int,
    textColor: Int
  ) {
    val rect = RectF(x, y, x + w, y + h)
    paint.color = bgColor
    canvas.drawRoundRect(rect, 8f, 8f, paint)

    paint.color = Color.rgb(226, 232, 240)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRoundRect(rect, 8f, 8f, paint)
    paint.style = Paint.Style.FILL

    // Label
    paint.color = Color.rgb(100, 116, 139)
    paint.textSize = 8f
    canvas.drawText(title, x + 8f, y + 16f, paint)

    // Value
    titlePaint.color = textColor
    titlePaint.textSize = 15f
    canvas.drawText(value, x + 8f, y + 36f, titlePaint)

    // Subtext
    paint.color = Color.rgb(100, 116, 139)
    paint.textSize = 7.5f
    canvas.drawText(sub, x + 8f, y + 48f, paint)
  }

  private fun drawQuestionsTable(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    questions: List<QuestionAttempt>,
    startY: Float,
    startIndex: Int
  ) {
    var curY = startY

    // Table Header Bar
    paint.color = Color.rgb(241, 245, 249) // Slate100
    canvas.drawRect(20f, curY, PAGE_WIDTH - 20f, curY + 20f, paint)

    titlePaint.color = Color.rgb(51, 65, 85) // Slate700
    titlePaint.textSize = 8.5f

    canvas.drawText("#", 26f, curY + 14f, titlePaint)
    canvas.drawText("Topic", 48f, curY + 14f, titlePaint)
    canvas.drawText("Question Statement", 120f, curY + 14f, titlePaint)
    canvas.drawText("Student Choice", 365f, curY + 14f, titlePaint)
    canvas.drawText("Answer Key", 435f, curY + 14f, titlePaint)
    canvas.drawText("Marking", 505f, curY + 14f, titlePaint)

    curY += 24f

    questions.forEachIndexed { idx, q ->
      val qNum = startIndex + idx
      val rowBg = if (idx % 2 == 0) Color.WHITE else Color.rgb(248, 250, 252)
      paint.color = rowBg
      canvas.drawRect(20f, curY - 12f, PAGE_WIDTH - 20f, curY + 18f, paint)

      // Q Number
      paint.color = Color.rgb(71, 85, 105)
      paint.textSize = 8f
      canvas.drawText("Q$qNum", 26f, curY + 2f, paint)

      // Topic
      paint.color = Color.rgb(107, 33, 168)
      paint.textSize = 8f
      val topicText = q.topic.take(14)
      canvas.drawText(topicText, 48f, curY + 2f, paint)

      // Question preview
      paint.color = Color.rgb(30, 41, 59)
      paint.textSize = 8f
      val shortQ = if (q.question.length > 50) q.question.take(48) + "..." else q.question
      canvas.drawText(shortQ, 120f, curY + 2f, paint)

      // Candidate answer
      val chosenText = when {
        q.isSkipped -> "Skipped"
        q.chosenIndex != null -> "Opt ${(q.chosenIndex + 'A'.code).toChar()}"
        else -> "None"
      }
      paint.color = if (q.isCorrect) Color.rgb(4, 120, 87) else if (q.isSkipped) Color.rgb(100, 116, 139) else Color.rgb(225, 29, 72)
      canvas.drawText(chosenText, 365f, curY + 2f, paint)

      // Correct answer
      val correctText = "Opt ${(q.correctIndex + 'A'.code).toChar()}"
      paint.color = Color.rgb(4, 120, 87)
      canvas.drawText(correctText, 435f, curY + 2f, paint)

      // Marking Result
      val markText = when {
        q.isCorrect -> "+1.00 pts"
        q.isSkipped -> " 0.00 pts"
        else -> "-0.25 pts"
      }
      titlePaint.textSize = 8f
      titlePaint.color = when {
        q.isCorrect -> Color.rgb(4, 120, 87)
        q.isSkipped -> Color.rgb(100, 116, 139)
        else -> Color.rgb(225, 29, 72)
      }
      canvas.drawText(markText, 505f, curY + 2f, titlePaint)

      curY += 24f
    }
  }

  private fun drawContinuationHeader(
    canvas: Canvas,
    titlePaint: Paint,
    paint: Paint,
    attempt: ExamAttemptResult
  ) {
    paint.color = Color.rgb(46, 8, 84)
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 48f, paint)

    // Compact Logo
    drawLogoEmblem(canvas, titlePaint, paint, x = 16f, y = 8f, size = 32f)

    titlePaint.color = Color.WHITE
    titlePaint.textSize = 10f
    canvas.drawText("H2S STUDY • ${attempt.candidateName} • ${attempt.testTitle}", 56f, 24f, titlePaint)

    paint.color = Color.rgb(221, 214, 254)
    paint.textSize = 8.5f
    val idText = "Verification: ${attempt.verificationId}"
    val idWidth = paint.measureText(idText)
    canvas.drawText(idText, PAGE_WIDTH - 20f - idWidth, 24f, paint)
  }

  private fun drawFooter(
    canvas: Canvas,
    paint: Paint,
    currentPage: Int,
    totalPages: Int,
    verificationId: String
  ) {
    val footerY = PAGE_HEIGHT - 20f

    paint.color = Color.rgb(226, 232, 240)
    paint.strokeWidth = 1f
    canvas.drawLine(20f, footerY - 12f, PAGE_WIDTH - 20f, footerY - 12f, paint)

    paint.color = Color.rgb(148, 163, 184)
    paint.textSize = 8f
    canvas.drawText("Official H2S STUDY Report • Developer Hemanand Hans (Kalahandi, Odisha)", 20f, footerY, paint)

    val pageText = "Page $currentPage of $totalPages"
    val pageWidth = paint.measureText(pageText)
    canvas.drawText(pageText, PAGE_WIDTH - 20f - pageWidth, footerY, paint)
  }

  fun shareOrViewPdf(context: Context, file: File) {
    try {
      val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
      )

      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "H2S STUDY Mock Exam Results")
        putExtra(Intent.EXTRA_TEXT, "Here is my official H2S STUDY mock examination scorecard and negative marking performance breakdown.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }

      val chooser = Intent.createChooser(intent, "Open or Share Exam Scorecard PDF")
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
    } catch (_: Exception) {
      try {
        val uri: Uri = FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          file
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/pdf")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(viewIntent)
      } catch (_: Exception) {}
    }
  }
}
