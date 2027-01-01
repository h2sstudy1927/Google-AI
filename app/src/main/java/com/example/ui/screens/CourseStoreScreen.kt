package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CourseEntity
import com.example.data.local.CourseOrderEntity
import com.example.data.local.ExamCategoryEntity
import com.example.data.local.PaymentSettingsEntity
import com.example.data.model.UserSession
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber700
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Purple200
import com.example.ui.theme.Purple50
import com.example.ui.theme.Purple700
import com.example.ui.theme.Purple800
import com.example.ui.theme.Purple900
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.viewmodel.CoursePaymentViewModel
import com.example.util.PaymentHelper

/**
 * Student-facing Course Store & UPI Checkout screen.
 * Students browse exam-specific courses, apply promo coupons, launch a real UPI app,
 * submit their UTR reference number, and track order verification status in My Purchases.
 */
@Composable
fun CourseStoreScreen(
  currentUser: UserSession,
  categories: List<ExamCategoryEntity>,
  initialCategoryFilter: String = "ALL",
  courseViewModel: CoursePaymentViewModel,
  onBack: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val courses by courseViewModel.publishedCourses.collectAsStateWithLifecycle()
  val settings by courseViewModel.paymentSettings.collectAsStateWithLifecycle()
  val myOrders by remember(currentUser.mobile) {
    courseViewModel.observeStudentOrders(currentUser.mobile)
  }.collectAsStateWithLifecycle(initialValue = emptyList())

  var activeTab by remember { mutableIntStateOf(0) } // 0=All Courses, 1=My Purchases
  var selectedCategory by remember { mutableStateOf(initialCategoryFilter) }
  var checkoutCourse by remember { mutableStateOf<CourseEntity?>(null) }

  val ordersByCourse = remember(myOrders) {
    myOrders.groupBy { it.courseId }
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(listOf(Purple950, Purple900))
        )
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("← Back", color = Purple200, fontWeight = FontWeight.Bold)
      }
      Text(
        text = "Exam Courses & Batches",
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Black
      )
      Spacer(modifier = Modifier.padding(horizontal = 24.dp))
    }

    TabRow(
      selectedTabIndex = activeTab,
      containerColor = Color.White,
      contentColor = Purple900
    ) {
      Tab(
        selected = activeTab == 0,
        onClick = { activeTab = 0 },
        text = { Text("Courses (${courses.size})", fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("student_tab_courses")
      )
      Tab(
        selected = activeTab == 1,
        onClick = { activeTab = 1 },
        text = { Text("My Purchases (${myOrders.size})", fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("student_tab_purchases")
      )
    }

    when (activeTab) {
      0 -> {
        val chipList = listOf("ALL" to "All Exams") + categories.map { it.id to it.id }
        val filteredCourses = courses.filter {
          selectedCategory == "ALL" || it.categoryId.equals(selectedCategory, ignoreCase = true)
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
          contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(chipList, key = { it.first }) { (id, label) ->
                FilterChip(
                  selected = selectedCategory.equals(id, ignoreCase = true),
                  onClick = { selectedCategory = id },
                  label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Purple900,
                    selectedLabelColor = Color.White
                  ),
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }
          }

          if (filteredCourses.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
              ) {
                Text(
                  text = "No courses available for this exam yet. Check back soon!",
                  fontSize = 13.sp,
                  color = Slate600,
                  modifier = Modifier.padding(24.dp)
                )
              }
            }
          } else {
            items(filteredCourses, key = { it.id }) { course ->
              val courseOrders = ordersByCourse[course.id].orEmpty()
              val activeOrder = courseOrders.firstOrNull { it.status == CourseOrderEntity.ORDER_STATUS_APPROVED }
              val pendingOrder = courseOrders.firstOrNull { it.status == CourseOrderEntity.ORDER_STATUS_PENDING }

              StudentCourseCard(
                course = course,
                activeOrder = activeOrder,
                pendingOrder = pendingOrder,
                onBuyClick = { checkoutCourse = course },
                onViewPurchases = { activeTab = 1 }
              )
            }
          }
        }
      }

      1 -> {
        StudentPurchasesTab(
          orders = myOrders,
          onUpdateUtr = { orderId, newUtr ->
            courseViewModel.updatePendingOrderUtr(orderId, newUtr) { res ->
              res.fold(
                onSuccess = { onShowToast("UTR updated for verification.") },
                onFailure = { onShowToast(it.localizedMessage ?: "Invalid UTR.") }
              )
            }
          }
        )
      }
    }
  }

  checkoutCourse?.let { course ->
    CourseCheckoutDialog(
      course = course,
      settings = settings ?: PaymentSettingsEntity(),
      currentUser = currentUser,
      onSubmitOrder = { coupon, utr, onDone ->
        courseViewModel.submitPurchaseOrder(
          course = course,
          user = currentUser,
          enteredCoupon = coupon,
          utrReference = utr
        ) { res ->
          res.fold(
            onSuccess = { order ->
              checkoutCourse = null
              activeTab = 1
              onShowToast("Order ${order.orderId} submitted! Waiting for faculty verification.")
              onDone()
            },
            onFailure = {
              onShowToast(it.localizedMessage ?: "Could not submit order.")
              onDone()
            }
          )
        }
      },
      onShowToast = onShowToast,
      onDismiss = { checkoutCourse = null }
    )
  }
}

@Composable
private fun StudentCourseCard(
  course: CourseEntity,
  activeOrder: CourseOrderEntity?,
  pendingOrder: CourseOrderEntity?,
  onBuyClick: () -> Unit,
  onViewPurchases: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = if (activeOrder != null) 1.5.dp else 1.dp,
        color = if (activeOrder != null) Emerald700 else Slate200,
        shape = RoundedCornerShape(18.dp)
      ),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Purple50)
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text(course.categoryId, fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = Purple900)
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFF1F5F9))
            .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
          Text("Valid ${course.validityDays} days", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Slate700)
        }
      }

      Text(course.title, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Slate900)
      if (course.subtitle.isNotBlank()) {
        Text(course.subtitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Purple700)
      }
      if (course.description.isNotBlank()) {
        Text(course.description, fontSize = 12.sp, color = Slate600, lineHeight = 17.sp)
      }

      val bullets = course.featureLines()
      if (bullets.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          bullets.forEach { feat ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
              Text("✓", color = Emerald700, fontWeight = FontWeight.Black, fontSize = 12.sp)
              Text(feat, fontSize = 12.sp, color = Slate700)
            }
          }
        }
      }

      HorizontalDivider(color = Slate200.copy(alpha = 0.7f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = PaymentHelper.formatInr(course.discountedPrice),
              fontSize = 21.sp,
              fontWeight = FontWeight.Black,
              color = Purple900
            )
            if (course.primarySavings > 0) {
              Text(
                text = PaymentHelper.formatInr(course.originalPrice),
                fontSize = 13.sp,
                color = Slate500,
                textDecoration = TextDecoration.LineThrough
              )
            }
          }
          if (course.primarySavings > 0) {
            Text(
              text = "You save ${PaymentHelper.formatInr(course.primarySavings)} (${course.effectiveDiscountPercent}% OFF)",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Emerald700
            )
          }
        }
      }

      if (course.couponCode.isNotBlank() && course.couponDiscountPercent > 0) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFFBEB))
            .border(1.dp, Amber400, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Text(
            text = "Extra ${course.couponDiscountPercent.toInt()}% OFF with code: ${course.couponCode}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Amber700
          )
        }
      }

      when {
        activeOrder != null -> {
          Button(
            onClick = onViewPurchases,
            colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
          ) {
            Text("Enrolled ✓ (Valid till ${PaymentHelper.formatDateShort(activeOrder.expiresAt)})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
          }
        }
        pendingOrder != null -> {
          OutlinedButton(
            onClick = onViewPurchases,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
          ) {
            Text("Verification Pending • View Order", color = Amber700, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
          }
        }
        else -> {
          Button(
            onClick = onBuyClick,
            colors = ButtonDefaults.buttonColors(containerColor = Purple900),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("buy_course_btn_${course.id}")
          ) {
            Text("Enroll & Pay ${PaymentHelper.formatInr(course.discountedPrice)} →", color = Amber400, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun CourseCheckoutDialog(
  course: CourseEntity,
  settings: PaymentSettingsEntity,
  currentUser: UserSession,
  onSubmitOrder: (coupon: String, utr: String, onDone: () -> Unit) -> Unit,
  onShowToast: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var couponInput by remember { mutableStateOf("") }
  var appliedCoupon by remember { mutableStateOf("") }
  var utrInput by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }

  val pricing = remember(course, appliedCoupon) { course.calculateFinalPricing(appliedCoupon) }
  val hasUpiConfigured = PaymentHelper.isValidUpiId(settings.upiId)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = {
      Column {
        Text("Course Checkout", fontWeight = FontWeight.Black, fontSize = 16.sp, color = Slate900)
        Text(course.title, fontSize = 12.sp, color = Purple800, fontWeight = FontWeight.SemiBold)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Coupon Box
        if (course.couponCode.isNotBlank() && course.couponDiscountPercent > 0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            OutlinedTextField(
              value = couponInput,
              onValueChange = { couponInput = it.uppercase() },
              label = { Text("Promo Code (${course.couponCode})") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            Button(
              onClick = {
                if (couponInput.trim().equals(course.couponCode.trim(), ignoreCase = true)) {
                  appliedCoupon = couponInput.trim().uppercase()
                  onShowToast("Coupon ${appliedCoupon} applied!")
                } else {
                  appliedCoupon = ""
                  onShowToast("Invalid coupon code for this course.")
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = Purple800),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Apply", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
          }
        }

        // Price Breakdown
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Purple50)
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          PriceLine("Course MRP", PaymentHelper.formatInr(pricing.originalPrice), Slate700)
          if (pricing.primarySavings > 0) {
            PriceLine("Course Discount", "-${PaymentHelper.formatInr(pricing.primarySavings)}", Emerald700)
          }
          if (pricing.couponSavings > 0) {
            PriceLine("Coupon (${pricing.couponApplied})", "-${PaymentHelper.formatInr(pricing.couponSavings)}", Emerald700)
          }
          HorizontalDivider(color = Purple200)
          PriceLine("Total Payable", PaymentHelper.formatInr(pricing.finalPrice), Purple900, bold = true)
        }

        if (hasUpiConfigured) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Step 1: Pay ${PaymentHelper.formatInr(pricing.finalPrice)} via UPI",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = Slate900
            )
            Button(
              onClick = {
                val res = PaymentHelper.launchUpiApp(
                  context = context,
                  upiId = settings.upiId,
                  payeeName = settings.payeeName,
                  amount = pricing.finalPrice,
                  transactionNote = "${course.categoryId} - ${currentUser.mobile}",
                  orderId = "H2S${System.currentTimeMillis()}"
                )
                res.onFailure { onShowToast(it.localizedMessage ?: "No UPI app installed.") }
              },
              colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("launch_upi_pay_btn")
            ) {
              Text("Open GPay / PhonePe / Paytm →", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }

            OutlinedButton(
              onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("H2S UPI ID", settings.upiId))
                onShowToast("Copied UPI ID: ${settings.upiId}")
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
            ) {
              Text("Copy UPI ID: ${settings.upiId}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Purple800)
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFFFFBEB))
              .border(1.dp, Amber400, RoundedCornerShape(10.dp))
              .padding(10.dp)
          ) {
            Text(
              text = "The institute has not configured its UPI ID yet. Please ask faculty to set their UPI ID in Developer Studio → Courses & Payments → UPI Setup.",
              fontSize = 11.5.sp,
              color = Amber700
            )
          }
        }

        Text(
          text = "Step 2: Enter 12-digit UPI UTR / Reference No.",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = Slate900
        )
        OutlinedTextField(
          value = utrInput,
          onValueChange = { utrInput = it.filter(Char::isLetterOrDigit).uppercase() },
          label = { Text("UTR / Transaction Reference ID") },
          placeholder = { Text("e.g., 423198765432") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("checkout_utr_input")
        )
        Text(
          text = settings.paymentInstructions,
          fontSize = 10.5.sp,
          color = Slate500,
          lineHeight = 14.sp
        )
      }
    },
    confirmButton = {
      Button(
        enabled = !isSubmitting,
        onClick = {
          isSubmitting = true
          onSubmitOrder(appliedCoupon, utrInput) {
            isSubmitting = false
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = Purple900),
        modifier = Modifier.testTag("submit_order_utr_btn")
      ) {
        Text(if (isSubmitting) "Submitting…" else "Submit for Verification", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
private fun PriceLine(label: String, value: String, valueColor: Color, bold: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, fontSize = if (bold) 13.sp else 12.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Medium, color = Slate700)
    Text(value, fontSize = if (bold) 13.5.sp else 12.sp, fontWeight = if (bold) FontWeight.Black else FontWeight.Bold, color = valueColor)
  }
}

@Composable
private fun StudentPurchasesTab(
  orders: List<CourseOrderEntity>,
  onUpdateUtr: (orderId: String, newUtr: String) -> Unit
) {
  var editingOrder by remember { mutableStateOf<CourseOrderEntity?>(null) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp),
    contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (orders.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
          Text(
            text = "You haven't purchased any courses yet. Browse exam batches to get started!",
            fontSize = 13.sp,
            color = Slate600,
            modifier = Modifier.padding(24.dp)
          )
        }
      }
    } else {
      items(orders, key = { it.orderId }) { order ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Slate200, RoundedCornerShape(14.dp)),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(order.categoryId, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Purple800)
              OrderStatusBadge(order.status)
            }
            Text(order.courseTitle, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Slate900)
            Text(
              text = "Amount: ${PaymentHelper.formatInr(order.finalAmount)} • UTR: ${order.utrReference}",
              fontSize = 12.sp,
              color = Slate700
            )
            Text(
              text = "Order ID: ${order.orderId} • ${PaymentHelper.formatDate(order.createdAt)}",
              fontSize = 10.5.sp,
              color = Slate500
            )
            if (order.status == CourseOrderEntity.ORDER_STATUS_APPROVED && order.expiresAt != null) {
              Text(
                text = "Course access active until ${PaymentHelper.formatDateShort(order.expiresAt)}",
                fontSize = 11.5.sp,
                color = Emerald700,
                fontWeight = FontWeight.Bold
              )
            }
            if (order.developerNote.isNotBlank()) {
              Text(
                text = "Faculty note: ${order.developerNote}",
                fontSize = 11.5.sp,
                color = if (order.status == CourseOrderEntity.ORDER_STATUS_REJECTED) Rose600 else Slate600
              )
            }
            if (order.status == CourseOrderEntity.ORDER_STATUS_PENDING) {
              TextButton(
                onClick = { editingOrder = order },
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Update UTR Reference", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Purple800)
              }
            }
          }
        }
      }
    }
  }

  editingOrder?.let { target ->
    var newUtr by remember { mutableStateOf(target.utrReference) }
    AlertDialog(
      onDismissRequest = { editingOrder = null },
      containerColor = Color.White,
      title = { Text("Update UTR Number", fontWeight = FontWeight.Bold) },
      text = {
        OutlinedTextField(
          value = newUtr,
          onValueChange = { newUtr = it.filter(Char::isLetterOrDigit).uppercase() },
          label = { Text("Correct UTR / Reference ID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateUtr(target.orderId, newUtr)
            editingOrder = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = Purple900)
        ) {
          Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingOrder = null }) { Text("Cancel") }
      }
    )
  }
}
