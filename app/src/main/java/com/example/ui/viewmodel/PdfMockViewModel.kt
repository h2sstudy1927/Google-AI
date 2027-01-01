package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.PdfMockConfig
import com.example.data.ai.PdfMockGeneratorService
import com.example.data.model.ExamTest
import com.example.data.model.Question
import com.example.data.repository.H2sRepository
import com.example.util.PdfReaderUtil
import com.example.util.SelectedPdfMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PdfMockStage {
  UPLOAD,
  INTERVIEW,
  GENERATING,
  PREVIEW
}

enum class InterviewStep(val stepIndex: Int, val shortLabel: String) {
  CATEGORY(0, "Exam Tab"),
  TITLE(1, "Test Title"),
  CORRECT_MARKS(2, "Correct Marks"),
  WRONG_MARKS(3, "Wrong Penalty"),
  TIMING_MODE(4, "Timing Mode"),
  DURATION(5, "Duration"),
  CONFIRM(6, "Confirm")
}

data class InterviewBubble(
  val id: String,
  val isAi: Boolean,
  val text: String,
  val step: InterviewStep? = null
)

data class PdfMockUiState(
  val stage: PdfMockStage = PdfMockStage.UPLOAD,
  val selectedPdf: SelectedPdfMetadata? = null,
  val isLoadingPdf: Boolean = false,
  val interviewStep: InterviewStep = InterviewStep.CATEGORY,
  val messages: List<InterviewBubble> = emptyList(),
  val targetCategory: String = "OSSSC",
  val testTitle: String = "",
  val marksPerCorrect: Double = 1.0,
  val marksPerWrong: Double = 0.25,
  val timingMode: String = "TOTAL", // "TOTAL" or "SECTIONAL"
  val totalMinutes: Int = 60,
  val defaultSectionMinutes: Int = 20,
  val sectionTimingsInput: String = "",
  val generationStatus: String = "Preparing PDF for AI extraction…",
  val streamedChars: Int = 0,
  val estimatedQuestions: Int = 0,
  val generatedTest: ExamTest? = null,
  val isPublishing: Boolean = false,
  val isPublished: Boolean = false,
  val errorMessage: String? = null
)

class PdfMockViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = H2sRepository.getInstance(application)
  private val generatorService = PdfMockGeneratorService()

  private val _uiState = MutableStateFlow(PdfMockUiState())
  val uiState: StateFlow<PdfMockUiState> = _uiState.asStateFlow()

  private var activeJob: Job? = null
  private var bubbleSeq = 0

  private fun nextBubbleId(): String {
    bubbleSeq += 1
    return "b_$bubbleSeq"
  }

  fun onPdfSelected(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingPdf = true, errorMessage = null) }
      val result = PdfReaderUtil.loadPdfFromUri(getApplication(), uri)
      result.fold(
        onSuccess = { meta ->
          val cleanTitle = meta.displayName
            .substringBeforeLast(".")
            .replace("_", " ")
            .replace("-", " ")
            .trim()
            .ifBlank { "PDF Mock Test" }
          val pageLabel = if (meta.pageCount > 0) "${meta.pageCount} page${if (meta.pageCount == 1) "" else "s"}" else "PDF ready"
          val greeting = buildString {
            append("I've loaded \"${meta.displayName}\" ($pageLabel, ${meta.sizeLabel}).\n\n")
            append("Before I extract every question serially with properly typeset equations, let me ask a few quick setup questions.\n\n")
            append("1️⃣ For which **exam tab / folder** should I create this mock test?")
          }
          _uiState.update {
            it.copy(
              isLoadingPdf = false,
              selectedPdf = meta,
              testTitle = cleanTitle,
              stage = PdfMockStage.INTERVIEW,
              interviewStep = InterviewStep.CATEGORY,
              messages = listOf(
                InterviewBubble(
                  id = nextBubbleId(),
                  isAi = true,
                  text = greeting,
                  step = InterviewStep.CATEGORY
                )
              ),
              generatedTest = null,
              isPublished = false,
              errorMessage = null
            )
          }
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              isLoadingPdf = false,
              errorMessage = err.localizedMessage ?: "Failed to read the selected PDF."
            )
          }
        }
      )
    }
  }

  fun submitCategory(categoryId: String, categoryLabel: String) {
    val cleanId = categoryId.trim().uppercase().ifBlank { "OSSSC" }
    appendExchange(
      userText = categoryLabel.ifBlank { cleanId },
      aiNextText = "Great! I'll place it inside the $cleanId tab.\n\n2️⃣ What title should appear on this mock test?",
      nextStep = InterviewStep.TITLE
    ) { state ->
      state.copy(targetCategory = cleanId)
    }
  }

  fun submitTitle(title: String) {
    val clean = title.trim().ifBlank {
      _uiState.value.selectedPdf?.displayName?.substringBeforeLast(".") ?: "PDF Mock Test"
    }
    appendExchange(
      userText = clean,
      aiNextText = "Got it — \"$clean\".\n\n3️⃣ How many marks should be awarded for each correct answer?",
      nextStep = InterviewStep.CORRECT_MARKS
    ) { state ->
      state.copy(testTitle = clean)
    }
  }

  fun submitCorrectMarks(marks: Double) {
    val valid = marks.coerceAtLeast(0.25)
    val label = "+${PdfMockGeneratorService.formatNum(valid)} mark${if (valid == 1.0) "" else "s"}"
    appendExchange(
      userText = label,
      aiNextText = "Correct answer: $label.\n\n4️⃣ How many marks should be deducted for each wrong answer (negative marking)?",
      nextStep = InterviewStep.WRONG_MARKS
    ) { state ->
      state.copy(marksPerCorrect = valid)
    }
  }

  fun submitWrongMarks(penalty: Double) {
    val valid = penalty.coerceAtLeast(0.0)
    val label = if (valid == 0.0) "0 (No negative marking)" else "-${PdfMockGeneratorService.formatNum(valid)} mark${if (valid == 1.0) "" else "s"}"
    appendExchange(
      userText = label,
      aiNextText = "Wrong answer penalty: $label.\n\n5️⃣ Do you want **Total Exam Timing** (one shared countdown) or **Sectional Timing** (separate timer per section)?",
      nextStep = InterviewStep.TIMING_MODE
    ) { state ->
      state.copy(marksPerWrong = valid)
    }
  }

  fun submitTimingMode(mode: String) {
    val normalized = if (mode.equals("SECTIONAL", ignoreCase = true)) "SECTIONAL" else "TOTAL"
    val userLabel = if (normalized == "SECTIONAL") "Sectional Timing" else "Total Exam Timing"
    val nextPrompt = if (normalized == "SECTIONAL") {
      "6️⃣ Please choose default minutes per section (or enter custom timings like \"Maths: 20, Reasoning: 20, English: 15\")."
    } else {
      "6️⃣ What should be the total exam duration in minutes?"
    }
    appendExchange(
      userText = userLabel,
      aiNextText = nextPrompt,
      nextStep = InterviewStep.DURATION
    ) { state ->
      state.copy(timingMode = normalized)
    }
  }

  fun submitDuration(totalMinutes: Int, sectionTimingsInput: String, defaultSectionMinutes: Int) {
    val stateNow = _uiState.value
    val isSectional = stateNow.timingMode == "SECTIONAL"
    val safeTotal = totalMinutes.coerceIn(1, 360)
    val safeDefaultSec = defaultSectionMinutes.coerceIn(1, 180)
    val cleanSecInput = sectionTimingsInput.trim()

    val userLabel = if (isSectional) {
      if (cleanSecInput.isNotBlank()) "Sectional: $cleanSecInput (default ${safeDefaultSec}m)"
      else "Sectional: $safeDefaultSec mins per section"
    } else {
      "$safeTotal minutes total"
    }

    val summary = buildString {
      append("Perfect! Here is your mock test blueprint:\n")
      append("• Exam Tab: ${stateNow.targetCategory}\n")
      append("• Title: ${stateNow.testTitle}\n")
      append("• Marking: +${PdfMockGeneratorService.formatNum(stateNow.marksPerCorrect)} correct / -${PdfMockGeneratorService.formatNum(stateNow.marksPerWrong)} wrong\n")
      append("• Timing: ${if (isSectional) "Sectional ($userLabel)" else "Total ($safeTotal min)"}\n")
      append("• Extraction: Exact serial order (Q1, Q2, Q3…) with rendered LaTeX equations.\n\n")
      append("Tap \"Generate Mock Test\" below when you're ready!")
    }

    appendExchange(
      userText = userLabel,
      aiNextText = summary,
      nextStep = InterviewStep.CONFIRM
    ) { state ->
      state.copy(
        totalMinutes = safeTotal,
        defaultSectionMinutes = safeDefaultSec,
        sectionTimingsInput = cleanSecInput
      )
    }
  }

  fun jumpBackToStep(step: InterviewStep) {
    _uiState.update { state ->
      state.copy(
        stage = PdfMockStage.INTERVIEW,
        interviewStep = step,
        errorMessage = null
      )
    }
  }

  private fun appendExchange(
    userText: String,
    aiNextText: String,
    nextStep: InterviewStep,
    transform: (PdfMockUiState) -> PdfMockUiState
  ) {
    _uiState.update { state ->
      val updated = transform(state)
      val newMsgs = updated.messages + listOf(
        InterviewBubble(id = nextBubbleId(), isAi = false, text = userText),
        InterviewBubble(id = nextBubbleId(), isAi = true, text = aiNextText, step = nextStep)
      )
      updated.copy(
        messages = newMsgs,
        interviewStep = nextStep,
        errorMessage = null
      )
    }
  }

  fun generateMock() {
    val current = _uiState.value
    val pdf = current.selectedPdf ?: run {
      _uiState.update { it.copy(errorMessage = "Please upload a PDF question paper first.") }
      return
    }

    activeJob?.cancel()
    activeJob = viewModelScope.launch {
      _uiState.update {
        it.copy(
          stage = PdfMockStage.GENERATING,
          generationStatus = "Sending PDF to AI…",
          streamedChars = 0,
          estimatedQuestions = 0,
          errorMessage = null
        )
      }

      val config = PdfMockConfig(
        targetCategory = current.targetCategory,
        testTitle = current.testTitle,
        marksPerCorrect = current.marksPerCorrect,
        marksPerWrong = current.marksPerWrong,
        timingMode = current.timingMode,
        totalMinutes = current.totalMinutes,
        sectionTimingsInput = current.sectionTimingsInput,
        defaultSectionMinutes = current.defaultSectionMinutes
      )

      try {
        val examTest = generatorService.generateMockFromPdf(
          pdfBytes = pdf.bytes,
          config = config,
          onProgress = { status, chars, estQ ->
            _uiState.update {
              it.copy(
                generationStatus = status,
                streamedChars = chars,
                estimatedQuestions = maxOf(it.estimatedQuestions, estQ)
              )
            }
          }
        )
        _uiState.update {
          it.copy(
            stage = PdfMockStage.PREVIEW,
            generatedTest = examTest,
            isPublished = false,
            errorMessage = null
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("PdfMockViewModel", "PDF mock generation failed", e)
        _uiState.update {
          it.copy(
            stage = PdfMockStage.INTERVIEW,
            interviewStep = InterviewStep.CONFIRM,
            errorMessage = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
              ?: "AI could not process this PDF. Please check your connection and try again."
          )
        }
      }
    }
  }

  fun cancelGeneration() {
    activeJob?.cancel()
    activeJob = null
    _uiState.update {
      it.copy(
        stage = PdfMockStage.INTERVIEW,
        interviewStep = InterviewStep.CONFIRM,
        errorMessage = "Generation cancelled."
      )
    }
  }

  fun updateGeneratedQuestion(index: Int, updatedQuestion: Question) {
    _uiState.update { state ->
      val test = state.generatedTest ?: return@update state
      if (index !in test.questions.indices) return@update state
      val mutable = test.questions.toMutableList()
      mutable[index] = updatedQuestion.copy(id = index + 1)
      state.copy(
        generatedTest = test.copy(questions = mutable),
        isPublished = false
      )
    }
  }

  fun deleteGeneratedQuestion(index: Int) {
    _uiState.update { state ->
      val test = state.generatedTest ?: return@update state
      if (test.questions.size <= 1 || index !in test.questions.indices) return@update state
      val reindexed = test.questions
        .filterIndexed { i, _ -> i != index }
        .mapIndexed { i, q -> q.copy(id = i + 1) }
      val newTotalMarks = kotlin.math.ceil(reindexed.size * test.marksPerCorrect).toInt().coerceAtLeast(1)
      state.copy(
        generatedTest = test.copy(
          questions = reindexed,
          totalMarks = newTotalMarks
        ),
        isPublished = false
      )
    }
  }

  fun publishTest(onPublished: (ExamTest) -> Unit) {
    val test = _uiState.value.generatedTest ?: return
    if (_uiState.value.isPublishing) return
    viewModelScope.launch {
      _uiState.update { it.copy(isPublishing = true, errorMessage = null) }
      try {
        repository.addMockTest(test)
        _uiState.update { it.copy(isPublishing = false, isPublished = true) }
        onPublished(test)
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isPublishing = false,
            errorMessage = "Could not save mock test: ${e.localizedMessage}"
          )
        }
      }
    }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun resetFlow() {
    activeJob?.cancel()
    activeJob = null
    _uiState.value = PdfMockUiState()
  }
}
