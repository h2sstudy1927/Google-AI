package com.example.data.ai

import android.util.Log
import com.example.data.model.ExamTest
import com.example.data.model.Question
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "PdfMockGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val MAX_PDF_INLINE_BYTES = 18 * 1024 * 1024 // Safely under Firebase AI Logic 20MB inline limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded"
)

data class PdfMockConfig(
  val targetCategory: String,
  val testTitle: String,
  val marksPerCorrect: Double,
  val marksPerWrong: Double,
  val timingMode: String, // "TOTAL" or "SECTIONAL"
  val totalMinutes: Int,
  val sectionTimingsInput: String = "", // Optional user hint like "Maths: 20, Reasoning: 20"
  val defaultSectionMinutes: Int = 15,
  val sequenceInstruction: String = "Extract every question sequentially and serially in exact PDF order."
)

/**
 * Generates a structured ExamTest from a user-uploaded PDF via Firebase AI Logic (Gemini).
 * Enforces strict sequential/serial extraction and proper LaTeX equation formatting.
 */
class PdfMockGeneratorService {

  private val questionSchema = Schema.obj(
    properties = mapOf(
      "questionNumber" to Schema.integer(description = "Exact serial number from the PDF (1, 2, 3, ...)"),
      "section" to Schema.string(description = "Section/subject heading exactly as shown in the PDF (e.g., Quantitative Aptitude, Reasoning, Physics)"),
      "question" to Schema.string(description = "Exact question statement preserving wording. Wrap EVERY mathematical/chemical/physics equation, fraction, root, power, integral, sum, matrix, or Greek symbol in LaTeX using \$...\$ for inline math or \$\$...\$\$ for display equations."),
      "options" to Schema.array(
        items = Schema.string(description = "Option text with any equation wrapped in LaTeX \$...\$"),
        description = "All answer choices in exact PDF order (A, B, C, D, or E)"
      ),
      "correctIndex" to Schema.integer(description = "0-based index of the correct option (0=A, 1=B, 2=C, 3=D, 4=E)"),
      "explanation" to Schema.string(description = "Concise step-by-step solution with LaTeX \$...\$ equations")
    )
  )

  private val mockTestSchema = Schema.obj(
    properties = mapOf(
      "detectedTitle" to Schema.string(description = "Exam title detected from the PDF if present"),
      "detectedSections" to Schema.array(
        items = Schema.string(),
        description = "Ordered list of distinct section names found in the PDF"
      ),
      "questions" to Schema.array(
        items = questionSchema,
        description = "Complete list of extracted questions in strict serial order (Q1, Q2, Q3...)"
      )
    ),
    optionalProperties = listOf("detectedTitle", "detectedSections")
  )

  private val systemPrompt = content {
    text(
      """
      You are an expert competitive exam paper digitizer for H2S STUDY.
      Your job is to transcribe and structure questions from the attached PDF with 100% fidelity:
      1. EXACT, SEQUENTIAL & SERIAL ORDER: Extract questions strictly in the exact order printed in the PDF (Q1, Q2, Q3, ...). Do NOT skip, reorder, shuffle, merge, or summarize questions. Preserve exact question numbers, numerical values, conditions, and option order.
      2. PROPER MATHEMATICAL EQUATIONS (CRITICAL): Never write math expressions as crude plain text (like a/b, sqrt(x), x^2, int_0^1). ALWAYS write every formula, fraction, radical, exponent, subscript, integral, summation, limit, matrix, trigonometric/logarithmic expression, vector, inequality, Greek letter, and chemical equation using clean LaTeX wrapped in ${'$'}...${'$'} for inline math or ${'$'}${'$'}...${'$'}${'$'} for standalone display equations.
         Examples:
         - Fraction: ${'$'}\frac{x + 1}{x - 1}${'$'}
         - Square root: ${'$'}\sqrt{b^2 - 4ac}${'$'}
         - Powers & subscripts: ${'$'}x^{2} + y^{2} = r^{2}${'$'}, ${'$'}H_2SO_4{'$'}
         - Definite integral: ${'$'}${'$'}\int_{0}^{1} x^{2}\,dx = \frac{1}{3}${'$'}${'$'}
         - Summation: ${'$'}\sum_{i=1}^{n} i = \frac{n(n+1)}{2}${'$'}
         - Matrix: ${'$'}\begin{bmatrix} 1 & 2 \\ 3 & 4 \end{bmatrix}${'$'}
         - Angles & symbols: ${'$'}\theta = 45^\circ{'$'}, ${'$'}\alpha + \beta = \pi{'$'}, ${'$'}\leq{'$'}, ${'$'}\geq{'$'}, ${'$'}\neq{'$'}, ${'$'}\pm{'$'}
      3. ACCURATE ANSWERS: If an answer key is included in the PDF, follow it strictly. Otherwise carefully solve each question and set correctIndex (0-based) accurately.
      4. CONCISE STEP-BY-STEP EXPLANATION: Include a clear, accurate explanation using proper LaTeX equations.
      5. SECTIONS: Preserve the exact section headings from the PDF. If none are shown, assign a concise subject label (e.g., Mathematics, Reasoning, General Knowledge).
      """.trimIndent()
    )
  }

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = mockTestSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW),
      systemInstruction = systemPrompt
    )
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemPrompt
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    block: suspend (GenerativeModel) -> T
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to flash-lite", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generateMockFromPdf(
    pdfBytes: ByteArray,
    config: PdfMockConfig,
    onProgress: (status: String, streamedChars: Int, estimatedQuestions: Int) -> Unit
  ): ExamTest {
    if (pdfBytes.isEmpty()) {
      throw IllegalArgumentException("The selected PDF file appears to be empty.")
    }
    if (pdfBytes.size > MAX_PDF_INLINE_BYTES) {
      throw IllegalArgumentException("PDF exceeds 18 MB limit. Please upload a smaller or compressed PDF.")
    }

    val userPrompt = buildString {
      appendLine("Extract the attached PDF question paper into a complete mock test JSON.")
      appendLine("Target Exam Folder: ${config.targetCategory}")
      appendLine("Test Title: ${config.testTitle}")
      appendLine("Marking Scheme: +${formatNum(config.marksPerCorrect)} per correct answer, -${formatNum(config.marksPerWrong)} per wrong answer, 0 unanswered.")
      appendLine("Timing Mode: ${config.timingMode}")
      appendLine("Sequence Requirement: ${config.sequenceInstruction}")
      appendLine("CRITICAL: Extract every question in strict serial order (Q1, Q2, Q3...) exactly as written in the PDF.")
      appendLine("CRITICAL: Write EVERY equation, fraction, root, exponent, subscript, integral, sum, matrix, and math/chemistry symbol in clean LaTeX (\$...\$ or \$\$...\$\$).")
      appendLine("Escape backslashes properly inside JSON strings (e.g., \"\\\\frac{a}{b}\").")
    }

    val promptContent = content {
      inlineData(pdfBytes, "application/pdf")
      text(userPrompt)
    }

    onProgress("Uploading PDF to AI & scanning pages…", 0, 0)

    val jsonString = runWithFallback { model ->
      val buffer = StringBuilder()
      var lastReportedQ = 0
      model.generateContentStream(promptContent).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          val textSoFar = buffer.toString()
          val estCount = Regex("\"questionNumber\"\\s*:").findAll(textSoFar).count()
          if (estCount != lastReportedQ || buffer.length % 400 < delta.length) {
            lastReportedQ = estCount
            val label = if (estCount > 0) {
              "Extracting questions serially… ($estCount drafted)"
            } else {
              "Reading PDF & typesetting equations…"
            }
            onProgress(label, buffer.length, estCount)
          }
        }
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      throw IllegalStateException("AI returned an empty response for this PDF. Please try again.")
    }

    onProgress("Validating serial order & LaTeX equations…", jsonString.length, 0)

    val root = JSONObject(jsonString)
    val qArray = root.getJSONArray("questions")
    if (qArray.length() == 0) {
      throw IllegalStateException("No questions could be extracted from the uploaded PDF.")
    }

    val parsedQuestions = mutableListOf<Question>()
    for (i in 0 until qArray.length()) {
      val obj = qArray.getJSONObject(i)
      val optsArr = obj.getJSONArray("options")
      val opts = mutableListOf<String>()
      for (j in 0 until optsArr.length()) {
        opts.add(optsArr.getString(j).trim())
      }
      if (opts.size < 2) continue
      val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
      val rawSerial = obj.optInt("questionNumber", i + 1)
      val topic = obj.optString("section", "General").ifBlank { "General" }.trim()

      parsedQuestions.add(
        Question(
          id = rawSerial,
          topic = topic,
          question = obj.optString("question", "").trim(),
          options = opts,
          correctIndex = correctIdx,
          explanation = obj.optString("explanation", "").trim()
        )
      )
    }

    if (parsedQuestions.isEmpty()) {
      throw IllegalStateException("Could not parse valid multiple-choice questions from the PDF.")
    }

    // Sort strictly by serial question number (preserving original order if duplicate/missing)
    val orderedQuestions = parsedQuestions
      .sortedBy { it.id }
      .mapIndexed { idx, q -> q.copy(id = idx + 1) }

    val orderedSections = orderedQuestions.map { it.topic }.distinct()

    // Build section timings map if SECTIONAL mode selected
    val sectionTimingsMap = mutableMapOf<String, Int>()
    val effectiveDurationMins: Int
    if (config.timingMode == "SECTIONAL") {
      val userOverrides = parseSectionTimingOverrides(config.sectionTimingsInput)
      orderedSections.forEachIndexed { idx, sec ->
        val matched = userOverrides.entries.firstOrNull { (k, _) ->
          sec.contains(k, ignoreCase = true) || k.contains(sec, ignoreCase = true)
        }?.value
        val positional = userOverrides.values.elementAtOrNull(idx)
        val perSec = matched ?: positional ?: config.defaultSectionMinutes.coerceAtLeast(1)
        sectionTimingsMap[sec] = perSec
      }
      effectiveDurationMins = sectionTimingsMap.values.sum().coerceAtLeast(1)
    } else {
      effectiveDurationMins = config.totalMinutes.coerceAtLeast(1)
    }

    val finalTitle = config.testTitle.trim().ifBlank {
      root.optString("detectedTitle", "").ifBlank { "AI Generated PDF Mock Test" }
    }
    val totalMarksInt = kotlin.math.ceil(orderedQuestions.size * config.marksPerCorrect).toInt().coerceAtLeast(1)
    val timingDesc = if (config.timingMode == "SECTIONAL") {
      "Sectional Timing (${sectionTimingsMap.entries.joinToString { "${it.key}: ${it.value}m" }})"
    } else {
      "Total Timing: $effectiveDurationMins min"
    }

    return ExamTest(
      id = "mock_pdf_ai_${System.currentTimeMillis()}",
      title = finalTitle,
      category = config.targetCategory,
      subject = orderedSections.firstOrNull() ?: "Mixed PDF Paper",
      durationMinutes = effectiveDurationMins,
      totalMarks = totalMarksInt,
      description = "${orderedQuestions.size} Qs extracted serially from PDF | +${formatNum(config.marksPerCorrect)} / -${formatNum(config.marksPerWrong)} | $timingDesc",
      questions = orderedQuestions,
      marksPerCorrect = config.marksPerCorrect,
      marksPerWrong = config.marksPerWrong,
      timingMode = config.timingMode,
      sectionTimings = sectionTimingsMap
    )
  }

  private fun parseSectionTimingOverrides(raw: String): LinkedHashMap<String, Int> {
    val map = LinkedHashMap<String, Int>()
    if (raw.isBlank()) return map
    raw.split(",", ";", "\n").forEach { entry ->
      val trimmed = entry.trim()
      if (trimmed.isEmpty()) return@forEach
      val parts = trimmed.split(":", "=")
      if (parts.size == 2) {
        val name = parts[0].trim()
        val mins = Regex("\\d+").find(parts[1])?.value?.toIntOrNull()
        if (name.isNotEmpty() && mins != null && mins > 0) {
          map[name] = mins
        }
      } else {
        val mins = Regex("\\d+").find(trimmed)?.value?.toIntOrNull()
        if (mins != null && mins > 0) {
          map["section_${map.size + 1}"] = mins
        }
      }
    }
    return map
  }

  companion object {
    fun formatNum(value: Double): String {
      return if (value == value.toLong().toDouble()) {
        String.format(Locale.US, "%.0f", value)
      } else {
        String.format(Locale.US, "%.2f", value)
      }
    }
  }
}
