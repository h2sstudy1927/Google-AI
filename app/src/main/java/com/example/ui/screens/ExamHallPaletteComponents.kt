package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.PdfMockGeneratorService
import com.example.data.model.CbtQuestionProgress
import com.example.data.model.CbtQuestionStatus
import com.example.data.model.ExamTest
import com.example.ui.components.MathParser

// Authentic Oliveboard / TCS iON Light CBT Palette
internal val CbtHeaderBlue = Color(0xFF0B74B8)
internal val CbtHeaderBlueDark = Color(0xFF085C93)
internal val CbtSidebarIce = Color(0xFFE6F2FA)
internal val CbtSoftButtonFill = Color(0xFFC5E3F6)
internal val CbtSoftButtonBorder = Color(0xFF7CB6DE)
internal val CbtFrameBorder = Color(0xFFB7C7D4)
internal val CbtHairlineBorder = Color(0xFFD5E1EB)
internal val CbtTextPrimary = Color(0xFF111827)
internal val CbtTextSecondary = Color(0xFF334155)
internal val CbtTextMuted = Color(0xFF64748B)
internal val CbtAnsweredGreen = Color(0xFF33A32C)
internal val CbtAnsweredGreenDark = Color(0xFF217A1C)
internal val CbtNotAnsweredRed = Color(0xFFD9381E)
internal val CbtNotAnsweredRedDark = Color(0xFFA8230E)
internal val CbtMarkedPurple = Color(0xFF7B43A1)
internal val CbtMarkedPurpleDark = Color(0xFF5A2C7C)
internal val CbtNotVisitedGrayTop = Color(0xFFF3F4F6)
internal val CbtNotVisitedGrayBottom = Color(0xFFDCDFE4)
internal val CbtNotVisitedBorder = Color(0xFF9CA3AF)

// Upward-beveled polygon (Answered — matches green shape in reference)
internal val AnsweredPolygonShape: Shape = GenericShape { size, _ ->
  val cutX = size.width * 0.22f
  val cutY = size.height * 0.30f
  moveTo(cutX, 0f)
  lineTo(size.width - cutX, 0f)
  lineTo(size.width, cutY)
  lineTo(size.width, size.height)
  lineTo(0f, size.height)
  lineTo(0f, cutY)
  close()
}

// Downward-beveled polygon (Not Answered — matches red shape in reference)
internal val NotAnsweredPolygonShape: Shape = GenericShape { size, _ ->
  val cutX = size.width * 0.22f
  val cutY = size.height * 0.70f
  moveTo(0f, 0f)
  lineTo(size.width, 0f)
  lineTo(size.width, cutY)
  lineTo(size.width - cutX, size.height)
  lineTo(cutX, size.height)
  lineTo(0f, cutY)
  close()
}

@Composable
internal fun CandidateAvatarSilhouette(
  modifier: Modifier = Modifier,
  showCaption: Boolean = true
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(width = if (showCaption) 52.dp else 36.dp, height = if (showCaption) 44.dp else 34.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(Color(0xFFF8FAFC))
        .border(1.dp, Color(0xFFDCE5ED), RoundedCornerShape(3.dp)),
      contentAlignment = Alignment.BottomCenter
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val silhouetteColor = Color(0xFF575B60)
        // Head
        drawCircle(
          color = silhouetteColor,
          radius = w * 0.21f,
          center = Offset(w * 0.5f, h * 0.33f)
        )
        // Shoulders & torso
        val shoulders = Path().apply {
          moveTo(w * 0.10f, h)
          cubicTo(w * 0.12f, h * 0.64f, w * 0.30f, h * 0.58f, w * 0.5f, h * 0.58f)
          cubicTo(w * 0.70f, h * 0.58f, w * 0.88f, h * 0.64f, w * 0.90f, h)
          close()
        }
        drawPath(path = shoulders, color = silhouetteColor)
      }
    }
    if (showCaption) {
      Text(
        text = "Your photo appears here",
        color = CbtTextSecondary,
        fontSize = 6.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1
      )
    }
  }
}

@Composable
internal fun CbtStatusTile(
  label: String,
  status: CbtQuestionStatus,
  isCurrent: Boolean = false,
  width: Dp = 36.dp,
  height: Dp = 28.dp,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val shape: Shape = when (status) {
    CbtQuestionStatus.ATTEMPTED -> AnsweredPolygonShape
    CbtQuestionStatus.UNATTEMPTED -> NotAnsweredPolygonShape
    CbtQuestionStatus.MARKED_FOR_REVIEW, CbtQuestionStatus.ATTEMPTED_AND_MARKED -> CircleShape
    CbtQuestionStatus.UNSEEN -> RoundedCornerShape(4.dp)
  }

  val bgBrush = when (status) {
    CbtQuestionStatus.ATTEMPTED -> Brush.verticalGradient(listOf(Color(0xFF58C747), CbtAnsweredGreen))
    CbtQuestionStatus.UNATTEMPTED -> Brush.verticalGradient(listOf(Color(0xFFEB4D2C), CbtNotAnsweredRed))
    CbtQuestionStatus.MARKED_FOR_REVIEW, CbtQuestionStatus.ATTEMPTED_AND_MARKED ->
      Brush.verticalGradient(listOf(Color(0xFF9661BA), CbtMarkedPurple))
    CbtQuestionStatus.UNSEEN -> Brush.verticalGradient(listOf(CbtNotVisitedGrayTop, CbtNotVisitedGrayBottom))
  }

  val borderColor = when {
    isCurrent -> Color(0xFF0F172A)
    status == CbtQuestionStatus.ATTEMPTED -> CbtAnsweredGreenDark
    status == CbtQuestionStatus.UNATTEMPTED -> CbtNotAnsweredRedDark
    status == CbtQuestionStatus.MARKED_FOR_REVIEW || status == CbtQuestionStatus.ATTEMPTED_AND_MARKED -> CbtMarkedPurpleDark
    else -> CbtNotVisitedBorder
  }

  val textColor = if (status == CbtQuestionStatus.UNSEEN) CbtTextPrimary else Color.White

  val tileModifier = modifier
    .size(
      width = if (shape == CircleShape) height + 4.dp else width,
      height = height
    )
    .clip(shape)
    .background(bgBrush)
    .border(if (isCurrent) 2.dp else 1.dp, borderColor, shape)
    .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }

  Box(
    modifier = tileModifier,
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = textColor,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center
    )
    if (status == CbtQuestionStatus.ATTEMPTED_AND_MARKED) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 2.dp, bottom = 2.dp)
          .size(7.dp)
          .clip(CircleShape)
          .background(CbtAnsweredGreen)
          .border(1.dp, Color.White, CircleShape)
      )
    }
  }
}

@Composable
internal fun OlivePaletteSidebar(
  test: ExamTest,
  activeSectionName: String,
  currentQuestionIndex: Int,
  cbtProgress: Map<Int, CbtQuestionProgress>,
  onJumpToQuestion: (Int) -> Unit,
  onOpenQuestionPaper: () -> Unit,
  onOpenInstructions: () -> Unit,
  onOpenProfile: () -> Unit,
  onOpenSubmit: () -> Unit,
  onCollapse: () -> Unit,
  showCloseIcon: Boolean = false,
  modifier: Modifier = Modifier
) {
  val total = test.questions.size
  val answeredCount = cbtProgress.values.count { it.selectedOption != null }
  val notAnsweredCount = cbtProgress.values.count { it.isVisited && it.selectedOption == null && !it.isMarkedForReview }
  val markedCount = cbtProgress.values.count { it.isMarkedForReview }
  val notVisitedCount = (total - cbtProgress.values.count { it.isVisited }).coerceAtLeast(0)

  val sectionQuestions = test.questions.withIndex().filter { it.value.topic == activeSectionName }
  val displayQuestions = sectionQuestions.ifEmpty { test.questions.withIndex().toList() }

  Surface(
    modifier = modifier.fillMaxHeight(),
    color = CbtSidebarIce,
    shadowElevation = if (showCloseIcon) 12.dp else 0.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
      // Legend Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Legend",
          color = CbtTextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold
        )
        if (showCloseIcon) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(4.dp))
              .clickable(onClick = onCollapse),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "»",
              color = CbtTextPrimary,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // 2x2 Oliveboard Legend Counters
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          LegendCounterItem(
            count = answeredCount,
            label = "Answered",
            status = CbtQuestionStatus.ATTEMPTED,
            modifier = Modifier.weight(1f)
          )
          LegendCounterItem(
            count = notAnsweredCount,
            label = "Not Answered",
            status = CbtQuestionStatus.UNATTEMPTED,
            modifier = Modifier.weight(1.15f)
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          LegendCounterItem(
            count = markedCount,
            label = "Marked",
            status = CbtQuestionStatus.MARKED_FOR_REVIEW,
            modifier = Modifier.weight(1f)
          )
          LegendCounterItem(
            count = notVisitedCount,
            label = "Not Visited",
            status = CbtQuestionStatus.UNSEEN,
            modifier = Modifier.weight(1.15f)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // "You are viewing <Section> section" & "Question Palette:"
      Text(
        text = buildAnnotatedString {
          append("You are viewing ")
          withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CbtTextPrimary)) {
            append(activeSectionName)
          }
          append(" section")
        },
        color = CbtTextPrimary,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Question Palette:",
        color = CbtTextPrimary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 4-Column Question Palette Grid (Scrollable)
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        val rows = displayQuestions.chunked(4)
        rows.forEach { rowItems ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
          ) {
            rowItems.forEach { indexedQ ->
              val qIdx = indexedQ.index
              val prog = cbtProgress[qIdx] ?: CbtQuestionProgress(qIdx)
              val isCurrent = qIdx == currentQuestionIndex
              CbtStatusTile(
                label = "${qIdx + 1}",
                status = prog.status,
                isCurrent = isCurrent,
                width = 36.dp,
                height = 28.dp,
                onClick = { onJumpToQuestion(qIdx) },
                modifier = Modifier.testTag("grid_q_${qIdx + 1}")
              )
            }
            repeat(4 - rowItems.size) {
              Spacer(modifier = Modifier.width(36.dp))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 2x2 Sidebar Footer Action Buttons: Question Paper | Instructions / Profile | Submit
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          SoftIceActionButton(
            text = "Question Paper",
            onClick = onOpenQuestionPaper,
            modifier = Modifier
              .weight(1f)
              .testTag("question_paper_btn")
          )
          SoftIceActionButton(
            text = "Instructions",
            onClick = onOpenInstructions,
            modifier = Modifier
              .weight(1f)
              .testTag("sidebar_instructions_btn")
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          SoftIceActionButton(
            text = "Profile",
            onClick = onOpenProfile,
            modifier = Modifier
              .weight(1f)
              .testTag("sidebar_profile_btn")
          )
          SoftIceActionButton(
            text = "Submit",
            onClick = onOpenSubmit,
            modifier = Modifier
              .weight(1f)
              .testTag("submit_test_btn")
          )
        }
      }
    }
  }
}

@Composable
private fun LegendCounterItem(
  count: Int,
  label: String,
  status: CbtQuestionStatus,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    CbtStatusTile(
      label = "$count",
      status = status,
      isCurrent = false,
      width = 28.dp,
      height = 24.dp
    )
    Text(
      text = label,
      color = CbtTextPrimary,
      fontSize = 11.sp,
      fontWeight = FontWeight.Normal,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
internal fun SoftIceActionButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  minHeight: Dp = 36.dp
) {
  Box(
    modifier = modifier
      .heightIn(min = minHeight)
      .clip(RoundedCornerShape(2.dp))
      .background(CbtSoftButtonFill)
      .border(1.dp, CbtSoftButtonBorder, RoundedCornerShape(2.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      color = CbtTextPrimary,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

// ==========================================
// LIGHT-THEME CBT DIALOGS (NO DEAD ENDS)
// ==========================================

@Composable
internal fun QuestionPaperDialog(
  test: ExamTest,
  cbtProgress: Map<Int, CbtQuestionProgress>,
  onJumpToQuestion: (Int) -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Question Paper — ${test.title}",
          color = CbtHeaderBlue,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 420.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        test.questions.forEachIndexed { idx, q ->
          val prog = cbtProgress[idx]
          val answered = prog?.selectedOption != null
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(4.dp))
              .background(if (answered) Color(0xFFF0FDF4) else Color(0xFFF8FAFC))
              .border(1.dp, CbtHairlineBorder, RoundedCornerShape(4.dp))
              .clickable {
                onJumpToQuestion(idx)
                onDismiss()
              }
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Q.${idx + 1} [${q.topic}]",
                color = CbtHeaderBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (answered) "Answered" else if (prog?.isMarkedForReview == true) "Marked" else "Not Answered",
                color = if (answered) CbtAnsweredGreen else CbtTextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
            Text(
              text = MathParser.toUnicodeReadable(q.question),
              color = CbtTextPrimary,
              fontSize = 12.sp,
              lineHeight = 17.sp
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
        shape = RoundedCornerShape(4.dp)
      ) {
        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  )
}

@Composable
internal fun CandidateProfileDialog(
  candidateName: String,
  candidateDistrict: String,
  test: ExamTest,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = "Candidate Profile",
        color = CbtHeaderBlue,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          CandidateAvatarSilhouette(showCaption = false)
          Column {
            Text(
              text = candidateName,
              color = CbtTextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              fontStyle = FontStyle.Italic
            )
            Text(
              text = "District: $candidateDistrict, Odisha",
              color = CbtTextMuted,
              fontSize = 12.sp
            )
          }
        }
        HorizontalDivider(color = CbtHairlineBorder)
        ProfileRow("Exam Name", test.title)
        ProfileRow("Category", test.category)
        ProfileRow("Total Questions", "${test.questions.size}")
        ProfileRow("Duration", "${test.durationMinutes} Minutes")
        ProfileRow(
          "Marking Scheme",
          "+${PdfMockGeneratorService.formatNum(test.marksPerCorrect)} Correct / -${PdfMockGeneratorService.formatNum(test.marksPerWrong)} Wrong"
        )
        ProfileRow(
          "Timing Mode",
          if (test.timingMode.equals("SECTIONAL", ignoreCase = true)) "Sectional" else "Total"
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
        shape = RoundedCornerShape(4.dp)
      ) {
        Text("Back to Exam", color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  )
}

@Composable
private fun ProfileRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, color = CbtTextMuted, fontSize = 12.sp)
    Text(value, color = CbtTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
internal fun LightSubmitConfirmDialog(
  test: ExamTest,
  cbtProgress: Map<Int, CbtQuestionProgress>,
  onSubmitExam: () -> Unit,
  onDismiss: () -> Unit
) {
  val total = test.questions.size
  val answered = cbtProgress.values.count { it.selectedOption != null }
  val marked = cbtProgress.values.count { it.isMarkedForReview }
  val notAnswered = cbtProgress.values.count { it.isVisited && it.selectedOption == null && !it.isMarkedForReview }
  val notVisited = (total - cbtProgress.values.count { it.isVisited }).coerceAtLeast(0)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = "Submit Exam Confirmation",
        color = CbtHeaderBlue,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Review your attempt summary before final submission:",
          color = CbtTextSecondary,
          fontSize = 12.5.sp
        )
        HorizontalDivider(color = CbtHairlineBorder)
        SummaryStatRow("Total Questions", "$total", CbtTextPrimary)
        SummaryStatRow("Answered", "$answered", CbtAnsweredGreen)
        SummaryStatRow("Not Answered", "$notAnswered", CbtNotAnsweredRed)
        SummaryStatRow("Marked for Review", "$marked", CbtMarkedPurple)
        SummaryStatRow("Not Visited", "$notVisited", CbtTextMuted)
        HorizontalDivider(color = CbtHairlineBorder)
        Text(
          text = "Once submitted, you cannot modify your responses. Are you sure you want to submit?",
          color = CbtTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onSubmitExam,
        colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.testTag("confirm_submit_btn")
      ) {
        Text("Yes, Submit Test", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(4.dp)
      ) {
        Text("Cancel", color = CbtTextPrimary)
      }
    }
  )
}

@Composable
private fun SummaryStatRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, color = CbtTextSecondary, fontSize = 12.5.sp)
    Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
  }
}

@Composable
internal fun LightInstructionsDialog(
  test: ExamTest,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = "CBT Exam Instructions",
        color = CbtHeaderBlue,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = "Exam: ${test.title} (${test.durationMinutes} Mins • ${test.questions.size} Qs)",
          color = CbtTextPrimary,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          "• Each correct response awards +${PdfMockGeneratorService.formatNum(test.marksPerCorrect)} mark(s); each incorrect response deducts -${PdfMockGeneratorService.formatNum(test.marksPerWrong)} mark(s).",
          color = CbtTextSecondary,
          fontSize = 12.sp
        )
        Text("• Unanswered questions carry zero penalty (0.00).", color = CbtTextSecondary, fontSize = 12.sp)
        Text("• Click Save & Next to save your selected response and move to the next question.", color = CbtTextSecondary, fontSize = 12.sp)
        Text("• Click Mark for Review & Next to flag a question for revisiting before final submission.", color = CbtTextSecondary, fontSize = 12.sp)
        Text("• Click Clear Response to deselect your chosen option.", color = CbtTextSecondary, fontSize = 12.sp)
        Text("• Green = Answered, Red = Not Answered, Purple = Marked, Gray = Not Visited.", color = CbtTextSecondary, fontSize = 12.sp)
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
        shape = RoundedCornerShape(4.dp)
      ) {
        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  )
}

@Composable
internal fun LightPausedOverlay(
  onResume: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xB30F172A)),
    contentAlignment = Alignment.Center
  ) {
    Card(
      shape = RoundedCornerShape(8.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(32.dp)
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(CbtSidebarIce)
            .border(2.dp, CbtHeaderBlue, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text("⏸", fontSize = 22.sp, color = CbtHeaderBlue)
        }
        Text(
          text = "Test Paused",
          color = CbtTextPrimary,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Your exam countdown timer is paused. Click Resume Test whenever you are ready to continue.",
          color = CbtTextMuted,
          fontSize = 13.sp,
          textAlign = TextAlign.Center
        )
        Button(
          onClick = onResume,
          colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
          shape = RoundedCornerShape(4.dp),
          contentPadding = PaddingValues(vertical = 12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Resume Test", color = Color.White, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
internal fun LightReportQuestionDialog(
  questionNumber: Int,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Text(
        text = "Report Question No $questionNumber",
        color = CbtHeaderBlue,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
      )
    },
    text = {
      Text(
        text = "Report a typo, incorrect option, or translation discrepancy in Question No $questionNumber? H2S STUDY faculty will verify it.",
        color = CbtTextSecondary,
        fontSize = 13.sp
      )
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = CbtHeaderBlue),
        shape = RoundedCornerShape(4.dp)
      ) {
        Text("Submit Report", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(4.dp)) {
        Text("Dismiss", color = CbtTextPrimary)
      }
    }
  )
}
