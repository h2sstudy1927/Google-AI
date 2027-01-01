package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.PdfMockGeneratorService
import com.example.data.local.ExamCategoryEntity
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Purple200
import com.example.ui.theme.Purple50
import com.example.ui.theme.Purple700
import com.example.ui.theme.Purple800
import com.example.ui.theme.Purple900
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.viewmodel.InterviewBubble
import com.example.ui.viewmodel.InterviewStep
import com.example.ui.viewmodel.PdfMockUiState
import com.example.util.SelectedPdfMetadata

@Composable
fun PdfUploadHeroCard(
  isLoadingPdf: Boolean,
  onPickPdf: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(
            Brush.linearGradient(listOf(Purple950, Purple800))
          )
          .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Text(text = "📄", fontSize = 26.sp)
          }
          Text(
            text = "Upload Questions PDF",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
          )
          Text(
            text = "AI reads every page sequentially & serially (Q1, Q2, Q3…), asks your exam settings first, and typesets real math equations.",
            color = Purple200,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center
          )
        }
      }

      if (isLoadingPdf) {
        Row(
          modifier = Modifier.padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Purple700)
          Text("Reading PDF pages & creating preview…", fontSize = 12.5.sp, color = Slate700, fontWeight = FontWeight.Medium)
        }
      } else {
        Button(
          onClick = onPickPdf,
          colors = ButtonDefaults.buttonColors(containerColor = Purple800),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("pdf_upload_btn")
        ) {
          Text("Select Question Paper PDF", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
      }

      // Feature guarantees
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        UploadFeatureChip("Serial Q1→QN", "Exact order", Modifier.weight(1f))
        UploadFeatureChip("Real Equations", "Fractions & √", Modifier.weight(1f))
        UploadFeatureChip("Max 18 MB", "Zero permission", Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun UploadFeatureChip(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Purple50)
      .border(1.dp, Purple200, RoundedCornerShape(12.dp))
      .padding(horizontal = 8.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Purple900, maxLines = 1)
    Text(subtitle, fontSize = 9.5.sp, color = Slate600, maxLines = 1)
  }
}

@Composable
fun SelectedPdfBanner(
  pdf: SelectedPdfMetadata,
  onReplacePdf: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (pdf.previewBitmap != null) {
        Image(
          bitmap = pdf.previewBitmap.asImageBitmap(),
          contentDescription = "Preview of page 1 of ${pdf.displayName}",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(width = 48.dp, height = 62.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Slate200, RoundedCornerShape(8.dp))
        )
      } else {
        Box(
          modifier = Modifier
            .size(width = 48.dp, height = 62.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Purple50)
            .border(1.dp, Purple200, RoundedCornerShape(8.dp)),
          contentAlignment = Alignment.Center
        ) {
          Text("PDF", fontWeight = FontWeight.Black, color = Purple900, fontSize = 12.sp)
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = pdf.displayName,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = Slate900,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = buildString {
            if (pdf.pageCount > 0) append("${pdf.pageCount} pages • ")
            append(pdf.sizeLabel)
          },
          fontSize = 11.5.sp,
          color = Slate600
        )
        Text(
          text = "Ready for AI serial extraction",
          fontSize = 10.5.sp,
          color = Emerald700,
          fontWeight = FontWeight.SemiBold
        )
      }

      OutlinedButton(
        onClick = onReplacePdf,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("pdf_replace_btn")
      ) {
        Text("Change", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Purple800)
      }
    }
  }
}

@Composable
fun InterviewStepProgress(
  currentStep: InterviewStep,
  onSelectStep: (InterviewStep) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White)
      .border(1.dp, Slate200, RoundedCornerShape(12.dp))
      .padding(horizontal = 8.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    InterviewStep.entries.forEach { step ->
      val isDone = step.stepIndex < currentStep.stepIndex
      val isActive = step == currentStep
      Box(
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 32.dp)
          .padding(horizontal = 2.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(
            when {
              isActive -> Purple900
              isDone -> Color(0xFFECFDF5)
              else -> Color(0xFFF1F5F9)
            }
          )
          .clickable(enabled = isDone || isActive) { onSelectStep(step) },
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = if (isDone) "✓" else "${step.stepIndex + 1}",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = when {
            isActive -> Color.White
            isDone -> Emerald700
            else -> Slate400
          }
        )
      }
    }
  }
}

@Composable
fun InterviewChatBubble(
  bubble: InterviewBubble,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = if (bubble.isAi) Arrangement.Start else Arrangement.End
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(0.90f)
        .clip(
          RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = if (bubble.isAi) 4.dp else 16.dp,
            bottomEnd = if (bubble.isAi) 16.dp else 4.dp
          )
        )
        .background(if (bubble.isAi) Color.White else Purple900)
        .border(
          width = 1.dp,
          color = if (bubble.isAi) Slate200 else Purple900,
          shape = RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = if (bubble.isAi) 4.dp else 16.dp,
            bottomEnd = if (bubble.isAi) 16.dp else 4.dp
          )
        )
        .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (bubble.isAi) {
          Text(
            text = "🤖 H2S PDF AI Architect",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Purple700
          )
        }
        Text(
          text = bubble.text.replace("**", ""),
          color = if (bubble.isAi) Slate900 else Color.White,
          fontSize = 13.sp,
          lineHeight = 19.sp
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterviewAnswerPanel(
  state: PdfMockUiState,
  categories: List<ExamCategoryEntity>,
  onSubmitCategory: (String, String) -> Unit,
  onSubmitTitle: (String) -> Unit,
  onSubmitCorrectMarks: (Double) -> Unit,
  onSubmitWrongMarks: (Double) -> Unit,
  onSubmitTimingMode: (String) -> Unit,
  onSubmitDuration: (Int, String, Int) -> Unit,
  onEditStep: (InterviewStep) -> Unit,
  onGenerateMock: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      when (state.interviewStep) {
        InterviewStep.CATEGORY -> {
          Text("Choose Exam Tab", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
          val options = if (categories.isNotEmpty()) {
            categories.map { it.id to it.title }
          } else {
            listOf(
              "OPSC" to "OPSC",
              "OSSC" to "OSSC",
              "OSSSC" to "OSSSC",
              "OUSSSC" to "OUSSSC",
              "TEACHING" to "Teaching",
              "BANKING" to "RRB / Banking"
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            options.forEach { (id, name) ->
              FilterChip(
                selected = state.targetCategory.equals(id, ignoreCase = true),
                onClick = { onSubmitCategory(id, name) },
                label = { Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = Purple900,
                  selectedLabelColor = Color.White
                ),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("interview_cat_$id")
              )
            }
          }
        }

        InterviewStep.TITLE -> {
          var titleInput by remember(state.testTitle) { mutableStateOf(state.testTitle) }
          Text("Mock Test Title", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
          OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Enter exam title") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Purple700),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("interview_title_input")
          )
          Button(
            onClick = { onSubmitTitle(titleInput) },
            colors = ButtonDefaults.buttonColors(containerColor = Purple800),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("interview_title_continue_btn")
          ) {
            Text("Continue →", fontWeight = FontWeight.Bold, color = Color.White)
          }
        }

        InterviewStep.CORRECT_MARKS -> {
          var customCorrect by remember { mutableStateOf(PdfMockGeneratorService.formatNum(state.marksPerCorrect)) }
          Text("Marks per Correct Answer", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1.0, 2.0, 3.0, 4.0).forEach { value ->
              FilterChip(
                selected = state.marksPerCorrect == value,
                onClick = { onSubmitCorrectMarks(value) },
                label = { Text("+${PdfMockGeneratorService.formatNum(value)}", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("interview_correct_${PdfMockGeneratorService.formatNum(value)}")
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = customCorrect,
              onValueChange = { customCorrect = it },
              label = { Text("Custom (+)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f)
            )
            Button(
              onClick = {
                val parsed = customCorrect.toDoubleOrNull() ?: state.marksPerCorrect
                onSubmitCorrectMarks(parsed)
              },
              colors = ButtonDefaults.buttonColors(containerColor = Purple800),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Set", fontWeight = FontWeight.Bold, color = Color.White)
            }
          }
        }

        InterviewStep.WRONG_MARKS -> {
          var customWrong by remember { mutableStateOf(PdfMockGeneratorService.formatNum(state.marksPerWrong)) }
          Text("Negative Marking per Wrong Answer", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.0 to "No Penalty (0)", 0.25 to "-0.25", 0.33 to "-0.33", 0.5 to "-0.50", 1.0 to "-1.00").forEach { (value, label) ->
              FilterChip(
                selected = state.marksPerWrong == value,
                onClick = { onSubmitWrongMarks(value) },
                label = { Text(label, fontWeight = FontWeight.Bold) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("interview_wrong_${PdfMockGeneratorService.formatNum(value)}")
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = customWrong,
              onValueChange = { customWrong = it },
              label = { Text("Custom penalty") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f)
            )
            Button(
              onClick = {
                val parsed = customWrong.toDoubleOrNull() ?: state.marksPerWrong
                onSubmitWrongMarks(parsed)
              },
              colors = ButtonDefaults.buttonColors(containerColor = Purple800),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Set", fontWeight = FontWeight.Bold, color = Color.White)
            }
          }
        }

        InterviewStep.TIMING_MODE -> {
          Text("Select Timing Structure", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            TimingOptionCard(
              title = "Total Timing",
              subtitle = "One shared timer for full exam",
              selected = state.timingMode == "TOTAL",
              onClick = { onSubmitTimingMode("TOTAL") },
              modifier = Modifier
                .weight(1f)
                .testTag("interview_timing_total")
            )
            TimingOptionCard(
              title = "Sectional Timing",
              subtitle = "Dedicated timer per section",
              selected = state.timingMode == "SECTIONAL",
              onClick = { onSubmitTimingMode("SECTIONAL") },
              modifier = Modifier
                .weight(1f)
                .testTag("interview_timing_sectional")
            )
          }
        }

        InterviewStep.DURATION -> {
          if (state.timingMode == "TOTAL") {
            var minsText by remember { mutableStateOf("${state.totalMinutes}") }
            Text("Total Duration (Minutes)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(15, 30, 45, 60, 90, 120, 180).forEach { mins ->
                FilterChip(
                  selected = state.totalMinutes == mins,
                  onClick = { onSubmitDuration(mins, "", state.defaultSectionMinutes) },
                  label = { Text("${mins}m", fontWeight = FontWeight.Bold) },
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = minsText,
                onValueChange = { minsText = it.filter(Char::isDigit) },
                label = { Text("Custom minutes") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
              )
              Button(
                onClick = {
                  onSubmitDuration(minsText.toIntOrNull() ?: state.totalMinutes, "", state.defaultSectionMinutes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Purple800),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Confirm", fontWeight = FontWeight.Bold, color = Color.White)
              }
            }
          } else {
            var defaultSecText by remember { mutableStateOf("${state.defaultSectionMinutes}") }
            var customMapText by remember { mutableStateOf(state.sectionTimingsInput) }
            Text("Sectional Timing Setup", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(10, 15, 20, 25, 30).forEach { mins ->
                FilterChip(
                  selected = defaultSecText == "$mins",
                  onClick = { defaultSecText = "$mins" },
                  label = { Text("${mins}m / sec", fontWeight = FontWeight.Bold) },
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }
            OutlinedTextField(
              value = customMapText,
              onValueChange = { customMapText = it },
              label = { Text("Optional: Maths: 20, Reasoning: 20, English: 15") },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
            )
            Button(
              onClick = {
                onSubmitDuration(
                  state.totalMinutes,
                  customMapText,
                  defaultSecText.toIntOrNull() ?: state.defaultSectionMinutes
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = Purple800),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("interview_sectional_confirm_btn")
            ) {
              Text("Save Sectional Timing →", fontWeight = FontWeight.Bold, color = Color.White)
            }
          }
        }

        InterviewStep.CONFIRM -> {
          Text("Ready to Generate Mock Test", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Slate900)
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Purple50)
              .border(1.dp, Purple200, RoundedCornerShape(12.dp))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            SummaryRow("Exam Tab", state.targetCategory)
            SummaryRow("Title", state.testTitle)
            SummaryRow(
              "Marking",
              "+${PdfMockGeneratorService.formatNum(state.marksPerCorrect)} / -${PdfMockGeneratorService.formatNum(state.marksPerWrong)}"
            )
            SummaryRow(
              "Timing",
              if (state.timingMode == "SECTIONAL") {
                if (state.sectionTimingsInput.isNotBlank()) "Sectional (${state.sectionTimingsInput})"
                else "Sectional (${state.defaultSectionMinutes}m/sec)"
              } else {
                "Total (${state.totalMinutes} min)"
              }
            )
            SummaryRow("Order & Math", "Strict Q1→QN • Real Equations")
          }

          Button(
            onClick = onGenerateMock,
            colors = ButtonDefaults.buttonColors(containerColor = Purple900),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 50.dp)
              .testTag("generate_pdf_mock_btn")
          ) {
            Text("Generate Mock Test with AI", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Amber400)
          }

          OutlinedButton(
            onClick = { onEditStep(InterviewStep.CATEGORY) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
          ) {
            Text("Edit Setup Answers", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Purple800)
          }
        }
      }
    }
  }
}

@Composable
private fun TimingOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .heightIn(min = 78.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) Purple900 else Color(0xFFF8FAFC))
      .border(1.5.dp, if (selected) Purple900 else Slate200, RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Text(
      text = title,
      color = if (selected) Color.White else Slate900,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold
    )
    Text(
      text = subtitle,
      color = if (selected) Purple200 else Slate600,
      fontSize = 11.sp,
      lineHeight = 14.sp
    )
  }
}

@Composable
private fun SummaryRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, fontSize = 11.5.sp, color = Slate600, fontWeight = FontWeight.Medium)
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      fontSize = 11.5.sp,
      color = Slate900,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.End,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f, fill = false)
    )
  }
}
