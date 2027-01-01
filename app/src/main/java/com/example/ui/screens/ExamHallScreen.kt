package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.PdfMockGeneratorService
import com.example.data.model.CbtQuestionProgress
import com.example.data.model.CbtQuestionStatus
import com.example.data.model.ExamTest
import com.example.ui.components.InteractiveWhiteboard
import com.example.ui.components.MathText
import java.util.Locale

@Composable
fun ExamHallScreen(
  test: ExamTest,
  questionIndex: Int,
  selectedOptionIndex: Int?,
  secondsRemaining: Int,
  questionTimeSeconds: Int,
  isPaused: Boolean,
  cbtProgress: Map<Int, CbtQuestionProgress>,
  activeSection: String,
  isPaletteDrawerOpen: Boolean,
  paletteTab: String,
  showInstructionsModal: Boolean,
  showSubmitConfirmModal: Boolean,
  showReportDialog: Boolean,
  onSelectOption: (Int) -> Unit,
  onClearOption: () -> Unit,
  onSaveAndNext: () -> Unit,
  onMarkAndNext: () -> Unit,
  onToggleBookmark: () -> Unit,
  onToggleReview: () -> Unit,
  onJumpToQuestion: (Int) -> Unit,
  onSelectSection: (String) -> Unit,
  onTogglePause: () -> Unit,
  onSetPaletteDrawerOpen: (Boolean) -> Unit,
  onSetPaletteTab: (String) -> Unit,
  onSetShowInstructionsModal: (Boolean) -> Unit,
  onSetShowSubmitConfirmModal: (Boolean) -> Unit,
  onSetShowReportDialog: (Boolean) -> Unit,
  onSubmitExam: () -> Unit,
  onExitExam: () -> Unit,
  candidateName: String = "Aspirant",
  candidateDistrict: String = "Odisha",
  sectionSecondsRemaining: Map<String, Int> = emptyMap(),
  expiredSections: Set<String> = emptySet(),
  modifier: Modifier = Modifier
) {
  val currentQuestion = test.questions.getOrNull(questionIndex) ?: return
  val totalQuestions = test.questions.size
  val sections = remember(test) { test.questions.map { it.topic }.distinct() }
  val displaySectionName = currentQuestion.topic.ifBlank { activeSection.ifBlank { "General" } }

  val isSectional = test.timingMode.equals("SECTIONAL", ignoreCase = true) && sectionSecondsRemaining.isNotEmpty()
  val displayedSeconds = if (isSectional) (sectionSecondsRemaining[displaySectionName] ?: secondsRemaining) else secondsRemaining
  val totalMins = displayedSeconds / 60
  val secs = displayedSeconds % 60
  val timeLeftFormatted = String.format(Locale.ROOT, "%02d:%02d", totalMins, secs)
  val markingLabel = "+${PdfMockGeneratorService.formatNum(test.marksPerCorrect)} / -${PdfMockGeneratorService.formatNum(test.marksPerWrong)}"

  val qMins = questionTimeSeconds / 60
  val qSecs = questionTimeSeconds % 60
  val qTimerFormatted = String.format(Locale.ROOT, "%02d:%02d", qMins, qSecs)

  var showWhiteboard by remember { mutableStateOf(false) }
  var showQuestionPaperModal by remember { mutableStateOf(false) }
  var showProfileModal by remember { mutableStateOf(false) }
  var isWideSidebarVisible by remember { mutableStateOf(true) }

  // Split optional "Directions :" / passage prefix if present in question statement, otherwise build clean section directions
  val splitPair = remember(currentQuestion.id, currentQuestion.question, currentQuestion.topic, test.description) {
    val raw = currentQuestion.question.trim()
    val dirIdx = raw.indexOf("Directions", ignoreCase = true)
    if (dirIdx == 0 && raw.contains("\n")) {
      val splitAt = raw.lastIndexOf("\n")
      raw.substring(0, splitAt).trim() to raw.substring(splitAt + 1).trim()
    } else {
      val sectionInfo = buildString {
        append("Read the question carefully and select the single most appropriate option from the choices provided below.\n\n")
        append("Section: ${currentQuestion.topic}\n")
        if (test.description.isNotBlank()) {
          append("Exam Focus: ${test.description}\n\n")
        }
        append("Marking Scheme: +${PdfMockGeneratorService.formatNum(test.marksPerCorrect)} mark(s) for every correct answer and -${PdfMockGeneratorService.formatNum(test.marksPerWrong)} negative marking for every incorrect response. Unattempted questions carry 0 marks.")
      }
      sectionInfo to raw
    }
  }
  val directionsBody = splitPair.first
  val questionBody = splitPair.second

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(Color.White)
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val isWideLayout = maxWidth >= 600.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // ================================================================
      // 1. TOP VIBRANT CBT BLUE HEADER BAR (#0B74B8)
      //    Left: Exam Title | Center: H2S STUDY emblem | Right: Scratchpad
      // ================================================================
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(CbtHeaderBlue)
          .padding(horizontal = 14.dp, vertical = 9.dp)
      ) {
        // Left: Exam Title
        Text(
          text = test.title,
          color = Color.White,
          fontSize = if (isWideLayout) 17.sp else 13.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .align(Alignment.CenterStart)
            .fillMaxWidth(if (isWideLayout) 0.34f else 0.48f)
        )

        // Center: H2S STUDY Branding Emblem (replaces Oliveboard logo cleanly)
        Row(
          modifier = Modifier.align(Alignment.Center),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(Color.White),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.size(16.dp)) {
              drawCircle(
                color = CbtHeaderBlue,
                radius = size.minDimension * 0.42f,
                style = Stroke(width = 3.2f)
              )
              drawLine(
                color = CbtHeaderBlue,
                start = Offset(size.width * 0.25f, size.height * 0.52f),
                end = Offset(size.width * 0.78f, size.height * 0.30f),
                strokeWidth = 3.2f
              )
            }
          }
          Text(
            text = "H2S STUDY",
            color = Color.White,
            fontSize = if (isWideLayout) 19.sp else 14.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
          )
        }

        // Right: Rough Sheet Scratchpad + Palette Toggle (on compact)
        Row(
          modifier = Modifier.align(Alignment.CenterEnd),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(if (showWhiteboard) Color.White else CbtHeaderBlueDark)
              .clickable { showWhiteboard = !showWhiteboard }
              .testTag("rough_whiteboard_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "✏️",
              fontSize = 14.sp
            )
          }
          if (!isWideLayout) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CbtHeaderBlueDark)
                .clickable { onSetPaletteDrawerOpen(!isPaletteDrawerOpen) }
                .testTag("palette_toggle_btn"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (isPaletteDrawerOpen) "»" else "«",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      // ================================================================
      // 2. WHITE SUB-HEADER: Sections Fieldset + Candidate / Time Left / Pause
      // ================================================================
      if (isWideLayout) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          SectionsFieldsetBox(
            sections = sections,
            activeSection = displaySectionName,
            expiredSections = expiredSections,
            onSelectSection = onSelectSection,
            modifier = Modifier.weight(1f)
          )

          CandidateTimerBlock(
            candidateName = candidateName,
            timeLeftFormatted = timeLeftFormatted,
            isSectional = isSectional,
            isLowTime = displayedSeconds < 300,
            isPaused = isPaused,
            showPhotoCaption = true,
            onTogglePause = onTogglePause,
            modifier = Modifier.width(250.dp)
          )
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 5.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          CandidateTimerBlock(
            candidateName = candidateName,
            timeLeftFormatted = timeLeftFormatted,
            isSectional = isSectional,
            isLowTime = displayedSeconds < 300,
            isPaused = isPaused,
            showPhotoCaption = false,
            onTogglePause = onTogglePause,
            modifier = Modifier.fillMaxWidth()
          )
          SectionsFieldsetBox(
            sections = sections,
            activeSection = displaySectionName,
            expiredSections = expiredSections,
            onSelectSection = onSelectSection,
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      // ================================================================
      // 3. MAIN WORKSPACE: Bordered Question Container + Right Ice-Blue Palette
      // ================================================================
      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(start = 6.dp, end = if (isWideLayout && isWideSidebarVisible) 0.dp else 6.dp, bottom = 6.dp)
      ) {
        // LEFT/MAIN BORDERED QUESTION CONTAINER
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .border(1.dp, CbtFrameBorder, RoundedCornerShape(2.dp))
            .background(Color.White)
        ) {
          // Question No Header Strip
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color.White)
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Question No ${questionIndex + 1}",
              color = CbtTextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "⏱ $qTimerFormatted",
                color = CbtTextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
              )
              Text(
                text = markingLabel,
                color = CbtAnsweredGreenDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = "⚠",
                color = CbtTextMuted,
                fontSize = 13.sp,
                modifier = Modifier
                  .clickable { onSetShowReportDialog(true) }
                  .padding(horizontal = 4.dp)
                  .testTag("report_question_btn")
              )
            }
          }

          HorizontalDivider(color = CbtHairlineBorder, thickness = 1.dp)

          // QUESTION READING & OPTIONS AREA (Split 2-Pane on Wide, Stacked on Portrait)
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
          ) {
            if (isWideLayout) {
              Row(modifier = Modifier.fillMaxSize()) {
                // Left Sub-Pane: Directions & Context
                Column(
                  modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Text(
                    text = buildAnnotatedString {
                      withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CbtTextPrimary)) {
                        append("Directions : ")
                      }
                      append(directionsBody)
                    },
                    color = CbtTextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp
                  )
                }

                VerticalDivider(color = CbtFrameBorder, thickness = 1.dp)

                // Right Sub-Pane: Question Statement + Radio Options a), b), c), d)
                QuestionAndRadioOptionsPane(
                  questionText = questionBody,
                  options = currentQuestion.options,
                  selectedOptionIndex = selectedOptionIndex,
                  onSelectOption = onSelectOption,
                  modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                )
              }
            } else {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
              ) {
                // Compact Directions Box on Portrait Mobile
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FBFE))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                  Text(
                    text = buildAnnotatedString {
                      withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CbtTextPrimary)) {
                        append("Directions : ")
                      }
                      append("Choose the correct option for ${currentQuestion.topic} ($markingLabel).")
                    },
                    color = CbtTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                  )
                }
                HorizontalDivider(color = CbtHairlineBorder, thickness = 1.dp)

                QuestionAndRadioOptionsContent(
                  questionText = currentQuestion.question,
                  options = currentQuestion.options,
                  selectedOptionIndex = selectedOptionIndex,
                  onSelectOption = onSelectOption,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                )
              }
            }

            // Optional Rough Sheet Whiteboard Overlay
            if (showWhiteboard) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(Color(0xF5FFFFFF))
                  .padding(10.dp)
              ) {
                Column(modifier = Modifier.fillMaxSize()) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "Rough Sheet / Scratchpad",
                      color = CbtHeaderBlue,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                      onClick = { showWhiteboard = false },
                      shape = RoundedCornerShape(4.dp)
                    ) {
                      Text("Close Rough Sheet", color = CbtTextPrimary, fontSize = 12.sp)
                    }
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  InteractiveWhiteboard(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(6.dp))
                      .border(1.dp, CbtFrameBorder, RoundedCornerShape(6.dp)),
                    title = "Rough Sheet",
                    subtitle = "Quick rough calculations for Question ${questionIndex + 1}"
                  )
                }
              }
            }
          }

          HorizontalDivider(color = CbtHairlineBorder, thickness = 1.dp)

          // ================================================================
          // 4. BOTTOM ACTION BAR
          //    Left: Mark for Review & Next | Clear Response   Right: Save & Next
          // ================================================================
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color.White)
              .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f, fill = false)
            ) {
              SoftIceActionButton(
                text = if (isWideLayout) "Mark for Review & Next" else "Mark & Next",
                onClick = onMarkAndNext,
                minHeight = 40.dp,
                modifier = Modifier.testTag("mark_and_next_btn")
              )
              SoftIceActionButton(
                text = if (isWideLayout) "Clear Response" else "Clear",
                onClick = onClearOption,
                minHeight = 40.dp,
                modifier = Modifier.testTag("clear_option_btn")
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Save & Next (Solid Vibrant CBT Blue #0B74B8)
            Box(
              modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(CbtHeaderBlue)
                .border(1.dp, CbtHeaderBlueDark, RoundedCornerShape(2.dp))
                .clickable(onClick = onSaveAndNext)
                .padding(horizontal = if (isWideLayout) 28.dp else 16.dp, vertical = 8.dp)
                .testTag("save_and_next_btn"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (questionIndex == totalQuestions - 1) "Save & Submit" else "Save & Next",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // WIDE-SCREEN COLLAPSIBLE RIGHT SIDEBAR WITH » / « CHEVRON
        if (isWideLayout) {
          Box(
            modifier = Modifier
              .fillMaxHeight()
              .width(20.dp)
              .clickable { isWideSidebarVisible = !isWideSidebarVisible }
              .testTag("palette_toggle_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = if (isWideSidebarVisible) "»" else "«",
              color = CbtTextPrimary,
              fontSize = 20.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }

          if (isWideSidebarVisible) {
            OlivePaletteSidebar(
              test = test,
              activeSectionName = displaySectionName,
              currentQuestionIndex = questionIndex,
              cbtProgress = cbtProgress,
              onJumpToQuestion = onJumpToQuestion,
              onOpenQuestionPaper = { showQuestionPaperModal = true },
              onOpenInstructions = { onSetShowInstructionsModal(true) },
              onOpenProfile = { showProfileModal = true },
              onOpenSubmit = { onSetShowSubmitConfirmModal(true) },
              onCollapse = { isWideSidebarVisible = false },
              showCloseIcon = false,
              modifier = Modifier.width(250.dp)
            )
          }
        }
      }
    }

    // COMPACT PORTRAIT: Right-Edge Floating « Handle + Slide-Out Ice-Blue Palette Sidebar
    if (!isWideLayout) {
      if (!isPaletteDrawerOpen) {
        Box(
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
            .background(CbtSidebarIce)
            .border(1.dp, CbtSoftButtonBorder, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
            .clickable { onSetPaletteDrawerOpen(true) }
            .padding(horizontal = 6.dp, vertical = 14.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "«",
            color = CbtHeaderBlue,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
          )
        }
      }

      AnimatedVisibility(
        visible = isPaletteDrawerOpen,
        enter = slideInHorizontally(initialOffsetX = { it }),
        exit = slideOutHorizontally(targetOffsetX = { it }),
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .fillMaxHeight()
          .width(290.dp)
      ) {
        OlivePaletteSidebar(
          test = test,
          activeSectionName = displaySectionName,
          currentQuestionIndex = questionIndex,
          cbtProgress = cbtProgress,
          onJumpToQuestion = { idx ->
            onJumpToQuestion(idx)
            onSetPaletteDrawerOpen(false)
          },
          onOpenQuestionPaper = {
            onSetPaletteDrawerOpen(false)
            showQuestionPaperModal = true
          },
          onOpenInstructions = {
            onSetPaletteDrawerOpen(false)
            onSetShowInstructionsModal(true)
          },
          onOpenProfile = {
            onSetPaletteDrawerOpen(false)
            showProfileModal = true
          },
          onOpenSubmit = {
            onSetPaletteDrawerOpen(false)
            onSetShowSubmitConfirmModal(true)
          },
          onCollapse = { onSetPaletteDrawerOpen(false) },
          showCloseIcon = true,
          modifier = Modifier.fillMaxSize()
        )
      }
    }

    // ================================================================
    // 5. LIGHT-THEME MODALS & OVERLAYS
    // ================================================================
    if (showQuestionPaperModal) {
      QuestionPaperDialog(
        test = test,
        cbtProgress = cbtProgress,
        onJumpToQuestion = onJumpToQuestion,
        onDismiss = { showQuestionPaperModal = false }
      )
    }

    if (showProfileModal) {
      CandidateProfileDialog(
        candidateName = candidateName,
        candidateDistrict = candidateDistrict,
        test = test,
        onDismiss = { showProfileModal = false }
      )
    }

    if (showSubmitConfirmModal) {
      LightSubmitConfirmDialog(
        test = test,
        cbtProgress = cbtProgress,
        onSubmitExam = onSubmitExam,
        onDismiss = { onSetShowSubmitConfirmModal(false) }
      )
    }

    if (showInstructionsModal) {
      LightInstructionsDialog(
        test = test,
        onDismiss = { onSetShowInstructionsModal(false) }
      )
    }

    if (showReportDialog) {
      LightReportQuestionDialog(
        questionNumber = questionIndex + 1,
        onDismiss = { onSetShowReportDialog(false) }
      )
    }

    if (isPaused) {
      LightPausedOverlay(onResume = onTogglePause)
    }
  }
}

@Composable
private fun SectionsFieldsetBox(
  sections: List<String>,
  activeSection: String,
  expiredSections: Set<String> = emptySet(),
  onSelectSection: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Box(modifier = modifier.padding(top = 6.dp)) {
    // Bordered box
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, CbtFrameBorder, RoundedCornerShape(2.dp))
        .horizontalScroll(rememberScrollState())
        .padding(start = 8.dp, end = 8.dp, top = 11.dp, bottom = 7.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      sections.forEach { secName ->
        val isActive = secName == activeSection
        val isLocked = secName in expiredSections
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(
              when {
                isActive -> CbtHeaderBlue
                isLocked -> Color(0xFFE2E8F0)
                else -> CbtSoftButtonFill
              }
            )
            .border(
              width = 1.dp,
              color = if (isActive) CbtHeaderBlueDark else CbtSoftButtonBorder,
              shape = RoundedCornerShape(2.dp)
            )
            .clickable { onSelectSection(secName) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
            text = if (isLocked) "🔒 $secName" else secName,
            color = when {
              isActive -> Color.White
              isLocked -> CbtTextMuted
              else -> CbtTextPrimary
            },
            fontSize = 11.5.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
          )
        }
      }
    }

    // Floating "Sections" label cutting across the top border (classic HTML <fieldset><legend>)
    Text(
      text = "Sections",
      color = CbtTextPrimary,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier
        .offset(x = 10.dp, y = (-7).dp)
        .background(Color.White)
        .padding(horizontal = 4.dp)
    )
  }
}

@Composable
private fun CandidateTimerBlock(
  candidateName: String,
  timeLeftFormatted: String,
  isSectional: Boolean = false,
  isLowTime: Boolean,
  isPaused: Boolean,
  showPhotoCaption: Boolean,
  onTogglePause: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    CandidateAvatarSilhouette(showCaption = showPhotoCaption)

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = if (isSectional) "Sec Left: $timeLeftFormatted" else "Time Left: $timeLeftFormatted",
          color = if (isLowTime) CbtNotAnsweredRed else CbtTextPrimary,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("exam_timer_display")
        )
        if (!showPhotoCaption) {
          // Compact Pause pill on the right side for portrait phones
          PauseTestInlineButton(isPaused = isPaused, onClick = onTogglePause)
        }
      }

      Text(
        text = candidateName,
        color = CbtTextSecondary,
        fontSize = 12.sp,
        fontStyle = FontStyle.Italic,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      if (showPhotoCaption) {
        Spacer(modifier = Modifier.height(2.dp))
        PauseTestInlineButton(isPaused = isPaused, onClick = onTogglePause)
      }
    }
  }
}

@Composable
private fun PauseTestInlineButton(
  isPaused: Boolean,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(4.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 4.dp, vertical = 3.dp)
      .testTag("pause_exam_btn"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Box(
      modifier = Modifier
        .size(20.dp)
        .clip(CircleShape)
        .border(1.5.dp, CbtTextSecondary, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = if (isPaused) "▶" else "⏸",
        color = CbtTextPrimary,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold
      )
    }
    Text(
      text = if (isPaused) "Resume Test" else "Pause Test",
      color = CbtTextPrimary,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold
    )
  }
}

@Composable
private fun QuestionAndRadioOptionsPane(
  questionText: String,
  options: List<String>,
  selectedOptionIndex: Int?,
  onSelectOption: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 14.dp)
  ) {
    QuestionAndRadioOptionsContent(
      questionText = questionText,
      options = options,
      selectedOptionIndex = selectedOptionIndex,
      onSelectOption = onSelectOption
    )
  }
}

@Composable
private fun QuestionAndRadioOptionsContent(
  questionText: String,
  options: List<String>,
  selectedOptionIndex: Int?,
  onSelectOption: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    MathText(
      text = questionText,
      color = CbtTextPrimary,
      fontSize = 14.5.sp,
      fontWeight = FontWeight.Normal,
      lineHeight = 22.sp,
      equationBackground = Color(0xFFF0F7FC),
      equationBorder = CbtSoftButtonBorder,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("exam_question_statement")
    )

    Spacer(modifier = Modifier.height(4.dp))

    val optionLetters = listOf("a)", "b)", "c)", "d)", "e)")
    options.forEachIndexed { optIndex, optionText ->
      val isSelected = selectedOptionIndex == optIndex
      val letterLabel = optionLetters.getOrElse(optIndex) { "${optIndex + 1})" }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(if (isSelected) Color(0xFFEBF5FC) else Color.Transparent)
          .then(
            if (isSelected) Modifier.border(1.dp, CbtSoftButtonBorder, RoundedCornerShape(4.dp))
            else Modifier
          )
          .clickable { onSelectOption(optIndex) }
          .padding(horizontal = 8.dp, vertical = 8.dp)
          .testTag("option_card_$optIndex"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Authentic Classic Radio Circle
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(
              width = if (isSelected) 2.dp else 1.5.dp,
              color = if (isSelected) CbtHeaderBlue else Color(0xFF7B8794),
              shape = CircleShape
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isSelected) {
            Box(
              modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(CbtHeaderBlue)
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
          text = letterLabel,
          color = CbtTextPrimary,
          fontSize = 14.sp,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )

        Spacer(modifier = Modifier.width(6.dp))

        MathText(
          text = optionText,
          color = CbtTextPrimary,
          fontSize = 14.sp,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
          lineHeight = 20.sp,
          equationBackground = Color(0xFFF0F7FC),
          equationBorder = CbtSoftButtonBorder,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

// Preserved public helper composable for any external references
@Composable
fun CbtGridBadge(
  questionNumber: Int,
  status: CbtQuestionStatus,
  isCurrent: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  CbtStatusTile(
    label = "$questionNumber",
    status = status,
    isCurrent = isCurrent,
    width = 38.dp,
    height = 30.dp,
    onClick = onClick,
    modifier = modifier.testTag("grid_q_$questionNumber")
  )
}
