package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PdfMockGeneratorService
import com.example.data.local.ExamCategoryEntity
import com.example.data.model.ExamTest
import com.example.data.model.Question
import com.example.ui.components.MathText
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Purple200
import com.example.ui.theme.Purple50
import com.example.ui.theme.Purple700
import com.example.ui.theme.Purple800
import com.example.ui.theme.Purple900
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.viewmodel.PdfMockStage
import com.example.ui.viewmodel.PdfMockViewModel

@Composable
fun PdfMockCreatorScreen(
  categories: List<ExamCategoryEntity>,
  onBack: () -> Unit,
  onTestPublishedAndOpenFolder: (String) -> Unit,
  onStartExamNow: (ExamTest) -> Unit,
  onShowToast: (String) -> Unit,
  pdfViewModel: PdfMockViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val state by pdfViewModel.uiState.collectAsStateWithLifecycle()
  var editingQuestionIndex by remember { mutableStateOf<Int?>(null) }

  // Zero-permission Android document picker for PDFs
  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      pdfViewModel.onPdfSelected(uri)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp)
  ) {
    // Error Banner (transparent, real error surfaced)
    state.errorMessage?.let { err ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F2))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = err,
            color = Rose600,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
          )
          TextButton(
            onClick = { pdfViewModel.clearError() },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Text("Dismiss", fontSize = 11.5.sp, color = Rose600, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    when (state.stage) {
      PdfMockStage.UPLOAD -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item {
            PdfUploadHeroCard(
              isLoadingPdf = state.isLoadingPdf,
              onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
            )
          }
          item {
            EquationPreviewShowcaseCard()
          }
          item {
            OutlinedButton(
              onClick = onBack,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
            ) {
              Text("← Back to Dashboard", color = Slate700, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      PdfMockStage.INTERVIEW -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          state.selectedPdf?.let { pdf ->
            item {
              SelectedPdfBanner(
                pdf = pdf,
                onReplacePdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
              )
            }
          }
          item {
            InterviewStepProgress(
              currentStep = state.interviewStep,
              onSelectStep = { pdfViewModel.jumpBackToStep(it) }
            )
          }
          itemsIndexed(state.messages, key = { _, b -> b.id }) { _, bubble ->
            InterviewChatBubble(bubble = bubble)
          }
          item {
            InterviewAnswerPanel(
              state = state,
              categories = categories,
              onSubmitCategory = { id, label -> pdfViewModel.submitCategory(id, label) },
              onSubmitTitle = { t -> pdfViewModel.submitTitle(t) },
              onSubmitCorrectMarks = { m -> pdfViewModel.submitCorrectMarks(m) },
              onSubmitWrongMarks = { p -> pdfViewModel.submitWrongMarks(p) },
              onSubmitTimingMode = { mode -> pdfViewModel.submitTimingMode(mode) },
              onSubmitDuration = { total, secInput, defSec -> pdfViewModel.submitDuration(total, secInput, defSec) },
              onEditStep = { step -> pdfViewModel.jumpBackToStep(step) },
              onGenerateMock = { pdfViewModel.generateMock() }
            )
          }
        }
      }

      PdfMockStage.GENERATING -> {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center
        ) {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(46.dp),
                strokeWidth = 4.dp,
                color = Purple800
              )
              Text(
                text = "Building Your Mock Test",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Slate900
              )
              Text(
                text = state.generationStatus,
                fontSize = 13.sp,
                color = Purple700,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Purple50)
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = if (state.estimatedQuestions > 0) "${state.estimatedQuestions}" else "…",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Purple900
                  )
                  Text("Questions Drafted", fontSize = 10.sp, color = Slate600)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "${state.streamedChars / 1024} KB",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Purple900
                  )
                  Text("Data Streamed", fontSize = 10.sp, color = Slate600)
                }
              }
              Text(
                text = "Extracting every question in exact serial order and formatting equations with LaTeX fractions, roots, powers, integrals & symbols.",
                fontSize = 11.5.sp,
                color = Slate500,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
              )
              OutlinedButton(
                onClick = { pdfViewModel.cancelGeneration() },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Cancel", color = Slate700, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      PdfMockStage.PREVIEW -> {
        val test = state.generatedTest
        if (test != null) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            item {
              GeneratedMockSummaryHeader(
                test = test,
                isPublishing = state.isPublishing,
                isPublished = state.isPublished,
                onPublish = {
                  pdfViewModel.publishTest { saved ->
                    onShowToast("Published '${saved.title}' to ${saved.category}!")
                    onTestPublishedAndOpenFolder(saved.category)
                  }
                },
                onStartNow = {
                  if (state.isPublished) {
                    onStartExamNow(test)
                  } else {
                    pdfViewModel.publishTest { saved ->
                      onShowToast("Saved to ${saved.category}. Starting test!")
                      onStartExamNow(saved)
                    }
                  }
                },
                onReset = { pdfViewModel.resetFlow() }
              )
            }

            itemsIndexed(test.questions, key = { idx, q -> "${q.id}_$idx" }) { idx, q ->
              SerialQuestionPreviewCard(
                serialNumber = idx + 1,
                question = q,
                onEdit = { editingQuestionIndex = idx },
                onDelete = { pdfViewModel.deleteGeneratedQuestion(idx) },
                canDelete = test.questions.size > 1
              )
            }
          }
        }
      }
    }
  }

  val editIdx = editingQuestionIndex
  val activeTest = state.generatedTest
  if (editIdx != null && activeTest != null && editIdx in activeTest.questions.indices) {
    EditGeneratedQuestionDialog(
      question = activeTest.questions[editIdx],
      serialNumber = editIdx + 1,
      onSave = { updated ->
        pdfViewModel.updateGeneratedQuestion(editIdx, updated)
        editingQuestionIndex = null
      },
      onDismiss = { editingQuestionIndex = null }
    )
  }
}

@Composable
private fun EquationPreviewShowcaseCard() {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = "How Equations Will Render",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold,
        color = Slate900
      )
      Text(
        text = "No raw x^2 or sqrt(x) text — formulas are rendered cleanly like real textbook print:",
        fontSize = 11.5.sp,
        color = Slate600
      )
      MathText(
        text = "Quadratic formula: \$\$x = \\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}\$\$",
        fontSize = 13.5.sp,
        color = Slate900
      )
      MathText(
        text = "Definite integral: \$\\int_{0}^{1} x^{2}\\,dx = \\frac{1}{3}\$ and sum: \$\\sum_{i=1}^{n} i = \\frac{n(n+1)}{2}\$",
        fontSize = 13.sp,
        color = Slate900
      )
    }
  }
}

@Composable
private fun GeneratedMockSummaryHeader(
  test: ExamTest,
  isPublishing: Boolean,
  isPublished: Boolean,
  onPublish: () -> Unit,
  onStartNow: () -> Unit,
  onReset: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFECFDF5))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "✓ ${test.questions.size} Serial Qs Ready",
            color = Emerald700,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Text(
          text = test.category,
          color = Purple900,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Black
        )
      }

      Text(
        text = test.title,
        fontSize = 17.sp,
        fontWeight = FontWeight.Black,
        color = Slate900
      )

      Text(
        text = buildString {
          append("+${PdfMockGeneratorService.formatNum(test.marksPerCorrect)} / -${PdfMockGeneratorService.formatNum(test.marksPerWrong)} Marks  •  ")
          if (test.timingMode == "SECTIONAL" && test.sectionTimings.isNotEmpty()) {
            append("Sectional: ")
            append(test.sectionTimings.entries.joinToString { "${it.key} ${it.value}m" })
          } else {
            append("Total Time: ${test.durationMinutes} min")
          }
        },
        fontSize = 12.sp,
        color = Slate600,
        fontWeight = FontWeight.Medium
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onPublish,
          enabled = !isPublishing,
          colors = ButtonDefaults.buttonColors(containerColor = Purple900),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("publish_pdf_mock_btn")
        ) {
          Text(
            text = if (isPublishing) "Saving…" else if (isPublished) "Saved ✓" else "Publish to Folder",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = Amber400
          )
        }
        Button(
          onClick = onStartNow,
          enabled = !isPublishing,
          colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("start_pdf_mock_btn")
        ) {
          Text("Start Test →", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
      }

      OutlinedButton(
        onClick = onReset,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
      ) {
        Text("Upload Another PDF", fontSize = 12.sp, color = Slate700, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun SerialQuestionPreviewCard(
  serialNumber: Int,
  question: Question,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  canDelete: Boolean
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Slate200, RoundedCornerShape(16.dp)),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Purple900),
            contentAlignment = Alignment.Center
          ) {
            Text("$serialNumber", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
          Text(
            text = question.topic,
            color = Purple700,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Edit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Purple800)
          }
          if (canDelete) {
            TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
              Text("Delete", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Rose600)
            }
          }
        }
      }

      MathText(
        text = question.question,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = Slate900
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val letters = listOf("A", "B", "C", "D", "E")
        question.options.forEachIndexed { idx, opt ->
          val isCorrect = idx == question.correctIndex
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(if (isCorrect) Color(0xFFECFDF5) else Color(0xFFF8FAFC))
              .border(
                1.dp,
                if (isCorrect) Color(0xFF6EE7B7) else Slate200,
                RoundedCornerShape(10.dp)
              )
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${letters.getOrElse(idx) { "${idx + 1}" }}.",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (isCorrect) Emerald700 else Slate700
            )
            Spacer(modifier = Modifier.width(8.dp))
            MathText(
              text = opt,
              fontSize = 13.sp,
              lineHeight = 19.sp,
              color = if (isCorrect) Emerald700 else Slate900,
              modifier = Modifier.weight(1f)
            )
            if (isCorrect) {
              Text("✓", color = Emerald700, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
          }
        }
      }

      if (question.explanation.isNotBlank()) {
        HorizontalDivider(color = Slate200.copy(alpha = 0.7f))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("Solution:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Purple800)
          MathText(
            text = question.explanation,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = Slate700
          )
        }
      }
    }
  }
}

@Composable
private fun EditGeneratedQuestionDialog(
  question: Question,
  serialNumber: Int,
  onSave: (Question) -> Unit,
  onDismiss: () -> Unit
) {
  var qText by remember { mutableStateOf(question.question) }
  var topicText by remember { mutableStateOf(question.topic) }
  var optTexts by remember { mutableStateOf(question.options) }
  var correctIdx by remember { mutableIntStateOf(question.correctIndex) }
  var explanationText by remember { mutableStateOf(question.explanation) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = { Text("Edit Question #$serialNumber", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = topicText,
          onValueChange = { topicText = it },
          label = { Text("Section") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = qText,
          onValueChange = { qText = it },
          label = { Text("Question (LaTeX \$...\$ supported)") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
        optTexts.forEachIndexed { idx, opt ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            OutlinedTextField(
              value = opt,
              onValueChange = { newVal ->
                optTexts = optTexts.toMutableList().apply { set(idx, newVal) }
              },
              label = { Text("Option ${'A' + idx}") },
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = { correctIdx = idx },
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text(if (correctIdx == idx) "✓" else "${'A' + idx}", fontWeight = FontWeight.Bold)
            }
          }
        }
        OutlinedTextField(
          value = explanationText,
          onValueChange = { explanationText = it },
          label = { Text("Explanation") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            question.copy(
              topic = topicText.trim().ifBlank { "General" },
              question = qText.trim(),
              options = optTexts.map { it.trim() },
              correctIndex = correctIdx.coerceIn(0, optTexts.lastIndex),
              explanation = explanationText.trim()
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = Purple900)
      ) {
        Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}
