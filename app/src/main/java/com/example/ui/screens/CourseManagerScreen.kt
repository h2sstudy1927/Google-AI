package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CourseEntity
import com.example.data.local.CourseOrderEntity
import com.example.data.local.ExamCategoryEntity
import com.example.data.local.PaymentSettingsEntity
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber700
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
import com.example.ui.viewmodel.CoursePaymentViewModel
import com.example.util.PaymentHelper

/**
 * Exclusive Developer Studio screen to control exam course pricing, discounts, coupons,
 * course details, merchant UPI ID, and verify/approve student course payments.
 */
@Composable
fun CourseManagerScreen(
  categories: List<ExamCategoryEntity>,
  courseViewModel: CoursePaymentViewModel,
  onBack: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
  initialTab: Int = 0
) {
  val courses by courseViewModel.allCourses.collectAsStateWithLifecycle()
  val orders by courseViewModel.allOrders.collectAsStateWithLifecycle()
  val settings by courseViewModel.paymentSettings.collectAsStateWithLifecycle()

  var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) } // 0=Courses, 1=Orders, 2=Payment Settings
  LaunchedEffect(initialTab) {
    activeTab = initialTab.coerceIn(0, 2)
  }
  var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }
  var isCreatingNew by remember { mutableStateOf(false) }
  var orderToReview by remember { mutableStateOf<Pair<CourseOrderEntity, Boolean>?>(null) }
  var courseToDelete by remember { mutableStateOf<CourseEntity?>(null) }

  val pendingCount = orders.count { it.status == CourseOrderEntity.ORDER_STATUS_PENDING }
  val approvedRevenue = orders
    .filter { it.status == CourseOrderEntity.ORDER_STATUS_APPROVED }
    .sumOf { it.finalAmount }

  Column(modifier = modifier.fillMaxSize()) {
    // Header Banner
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFF140B2D))
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(
          onClick = onBack,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("← Studio", color = Purple200, fontWeight = FontWeight.Bold)
        }
        Text(
          text = "Payment Settings & Courses",
          color = Amber400,
          fontSize = 15.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF451A03))
            .border(1.dp, Amber400, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text("DEV", color = Amber400, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        StudioMiniKpi("Verified Revenue", PaymentHelper.formatInr(approvedRevenue), Color(0xFF4ADE80), Modifier.weight(1f))
        StudioMiniKpi("Pending Orders", "$pendingCount", Amber400, Modifier.weight(1f))
        StudioMiniKpi("Courses", "${courses.size}", Purple200, Modifier.weight(1f))
      }
    }

    TabRow(
      selectedTabIndex = activeTab,
      containerColor = Color.White,
      contentColor = Purple900
    ) {
      Tab(
        selected = activeTab == 0,
        onClick = { activeTab = 0 },
        text = { Text("Courses (${courses.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("dev_tab_courses")
      )
      Tab(
        selected = activeTab == 1,
        onClick = { activeTab = 1 },
        text = {
          Text(
            text = if (pendingCount > 0) "Orders ($pendingCount!)" else "Orders",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (pendingCount > 0) Amber700 else Purple900
          )
        },
        modifier = Modifier.testTag("dev_tab_orders")
      )
      Tab(
        selected = activeTab == 2,
        onClick = { activeTab = 2 },
        text = { Text("Payment Settings", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
        modifier = Modifier.testTag("dev_tab_upi")
      )
    }

    when (activeTab) {
      0 -> {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
          contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item {
            Button(
              onClick = {
                isCreatingNew = true
                editingCourse = CourseEntity(
                  id = "",
                  categoryId = categories.firstOrNull()?.id ?: "OPSC",
                  title = "",
                  subtitle = "",
                  description = "",
                  features = "Full-length mock tests\nLive doubt-clearing classes\nPDF scorecards & analysis",
                  originalPrice = 999.0,
                  discountType = "PERCENT",
                  discountValue = 40.0,
                  validityDays = 180,
                  isPublished = true
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = Purple900),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("dev_add_course_btn")
            ) {
              Text("+ Add New Exam Course", color = Amber400, fontWeight = FontWeight.Bold)
            }
          }

          if (settings?.upiId.isNullOrBlank()) {
            item {
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB))
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeTab = 2 }
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "Set your UPI ID in 'Payment Settings' so students can pay directly to your account.",
                    fontSize = 11.5.sp,
                    color = Amber700,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Open →", fontSize = 11.5.sp, color = Purple900, fontWeight = FontWeight.Black)
                }
              }
            }
          }

          items(courses, key = { it.id }) { course ->
            DevCourseCard(
              course = course,
              onEdit = {
                isCreatingNew = false
                editingCourse = course
              },
              onDelete = { courseToDelete = course }
            )
          }
        }
      }

      1 -> {
        DeveloperOrdersTab(
          orders = orders,
          onApprove = { order -> orderToReview = order to true },
          onReject = { order -> orderToReview = order to false }
        )
      }

      2 -> {
        DeveloperUpiSettingsTab(
          settings = settings ?: PaymentSettingsEntity(),
          onSave = { upi, payee, contact, note ->
            courseViewModel.savePaymentSettings(
              isDeveloper = true,
              upiId = upi,
              payeeName = payee,
              supportContact = contact,
              instructions = note
            ) { res ->
              res.fold(
                onSuccess = { onShowToast("UPI payment settings saved!") },
                onFailure = { onShowToast(it.localizedMessage ?: "Invalid UPI settings.") }
              )
            }
          }
        )
      }
    }
  }

  // Add / Edit Course Dialog
  editingCourse?.let { draft ->
    CourseEditorDialog(
      initialCourse = draft,
      isNew = isCreatingNew,
      categories = categories,
      onSave = { updated ->
        courseViewModel.saveCourse(isDeveloper = true, course = updated) { res ->
          res.fold(
            onSuccess = {
              editingCourse = null
              onShowToast(if (isCreatingNew) "Course created!" else "Course pricing updated!")
            },
            onFailure = { onShowToast(it.localizedMessage ?: "Could not save course.") }
          )
        }
      },
      onDismiss = { editingCourse = null }
    )
  }

  // Confirm Delete Course
  courseToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { courseToDelete = null },
      containerColor = Color.White,
      title = { Text("Delete Course?", fontWeight = FontWeight.Bold) },
      text = { Text("Remove \"${target.title}\" from the course store? Existing student orders remain preserved.") },
      confirmButton = {
        Button(
          onClick = {
            courseViewModel.deleteCourse(isDeveloper = true, courseId = target.id) { res ->
              res.fold(
                onSuccess = { onShowToast("Course removed.") },
                onFailure = { onShowToast(it.localizedMessage ?: "Delete failed.") }
              )
              courseToDelete = null
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Rose600)
        ) {
          Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { courseToDelete = null }) { Text("Cancel") }
      }
    )
  }

  // Approve / Reject Order Dialog
  orderToReview?.let { (order, approve) ->
    var note by remember { mutableStateOf(if (approve) "Payment verified. Full course access unlocked!" else "") }
    AlertDialog(
      onDismissRequest = { orderToReview = null },
      containerColor = Color.White,
      title = {
        Text(
          text = if (approve) "Approve & Unlock Course?" else "Reject Payment Order?",
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${order.studentName} (${order.studentMobile})\n${order.courseTitle}\nAmount: ${PaymentHelper.formatInr(order.finalAmount)} • UTR: ${order.utrReference}",
            fontSize = 12.5.sp,
            color = Slate700
          )
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(if (approve) "Note for student (optional)" else "Reason for rejection") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            courseViewModel.reviewOrder(
              isDeveloper = true,
              orderId = order.orderId,
              approve = approve,
              note = note
            ) { res ->
              res.fold(
                onSuccess = {
                  onShowToast(if (approve) "Order approved & course unlocked!" else "Order rejected.")
                },
                onFailure = { onShowToast(it.localizedMessage ?: "Update failed.") }
              )
              orderToReview = null
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (approve) Emerald700 else Rose600
          )
        ) {
          Text(if (approve) "Approve & Unlock" else "Reject", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { orderToReview = null }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun StudioMiniKpi(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(Color.White.copy(alpha = 0.08f))
      .padding(horizontal = 8.dp, vertical = 7.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(value, color = valueColor, fontSize = 13.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
    Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp, maxLines = 1)
  }
}

@Composable
private fun DevCourseCard(
  course: CourseEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Slate200, RoundedCornerShape(16.dp)),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White)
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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
              .background(if (course.isPublished) Color(0xFFECFDF5) else Color(0xFFF1F5F9))
              .padding(horizontal = 7.dp, vertical = 3.dp)
          ) {
            Text(
              text = if (course.isPublished) "LIVE" else "HIDDEN",
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (course.isPublished) Emerald700 else Slate600
            )
          }
        }
        Text("${course.validityDays} days", fontSize = 11.sp, color = Slate500, fontWeight = FontWeight.SemiBold)
      }

      Text(course.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Slate900)
      if (course.subtitle.isNotBlank()) {
        Text(course.subtitle, fontSize = 12.sp, color = Slate600)
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = PaymentHelper.formatInr(course.discountedPrice),
          fontSize = 18.sp,
          fontWeight = FontWeight.Black,
          color = Purple900
        )
        if (course.primarySavings > 0) {
          Text(
            text = PaymentHelper.formatInr(course.originalPrice),
            fontSize = 12.5.sp,
            color = Slate500,
            textDecoration = TextDecoration.LineThrough
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(Color(0xFFECFDF5))
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = if (course.discountType == "FLAT") "₹${course.discountValue.toInt()} OFF"
              else "${course.effectiveDiscountPercent}% OFF",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = Emerald700
            )
          }
        }
      }

      if (course.couponCode.isNotBlank() && course.couponDiscountPercent > 0) {
        Text(
          text = "Coupon: ${course.couponCode} (Extra ${course.couponDiscountPercent.toInt()}% off)",
          fontSize = 11.sp,
          color = Amber700,
          fontWeight = FontWeight.SemiBold
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onEdit,
          colors = ButtonDefaults.buttonColors(containerColor = Purple800),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
        ) {
          Text("Edit Fee & Details", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        OutlinedButton(
          onClick = onDelete,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Rose600)
        }
      }
    }
  }
}

@Composable
private fun DeveloperOrdersTab(
  orders: List<CourseOrderEntity>,
  onApprove: (CourseOrderEntity) -> Unit,
  onReject: (CourseOrderEntity) -> Unit
) {
  var filterStatus by remember { mutableStateOf("ALL") }
  val filtered = orders.filter { filterStatus == "ALL" || it.status == filterStatus }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp),
    contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf("ALL" to "All", "PENDING" to "Pending", "APPROVED" to "Approved", "REJECTED" to "Rejected").forEach { (key, label) ->
          FilterChip(
            selected = filterStatus == key,
            onClick = { filterStatus = key },
            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
          Text(
            text = "No payment orders in this status yet.",
            fontSize = 13.sp,
            color = Slate500,
            modifier = Modifier.padding(24.dp)
          )
        }
      }
    } else {
      items(filtered, key = { it.orderId }) { order ->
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(order.studentName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate900)
              OrderStatusBadge(order.status)
            }
            Text("${order.studentMobile} • ${order.studentDistrict}", fontSize = 11.5.sp, color = Slate600)
            Text(order.courseTitle, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Purple900)
            Text(
              text = "Paid: ${PaymentHelper.formatInr(order.finalAmount)} (MRP ${PaymentHelper.formatInr(order.originalPrice)})" +
                if (order.couponCode.isNotBlank()) " • Coupon ${order.couponCode}" else "",
              fontSize = 12.sp,
              color = Slate700
            )
            Text(
              text = "UTR / Ref: ${order.utrReference} • ${PaymentHelper.formatDate(order.createdAt)}",
              fontSize = 11.sp,
              color = Slate500
            )
            if (order.status == CourseOrderEntity.ORDER_STATUS_PENDING) {
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = { onApprove(order) },
                  colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                ) {
                  Text("Approve & Unlock", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                  onClick = { onReject(order) },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.heightIn(min = 48.dp)
                ) {
                  Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Rose600)
                }
              }
            } else if (order.developerNote.isNotBlank()) {
              Text("Note: ${order.developerNote}", fontSize = 11.sp, color = Slate600)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DeveloperUpiSettingsTab(
  settings: PaymentSettingsEntity,
  onSave: (upiId: String, payeeName: String, contact: String, instructions: String) -> Unit
) {
  var upiId by remember(settings) { mutableStateOf(settings.upiId) }
  var payeeName by remember(settings) { mutableStateOf(settings.payeeName) }
  var supportContact by remember(settings) { mutableStateOf(settings.supportContact) }
  var instructions by remember(settings) { mutableStateOf(settings.paymentInstructions) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text("Direct UPI Payment Receiver", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Slate900)
        Text(
          text = "Students paying via GPay, PhonePe, Paytm, or BHIM will send course fees straight to your UPI ID. Every payment stays Pending until you verify the UTR and tap Approve.",
          fontSize = 11.5.sp,
          color = Slate600,
          lineHeight = 16.sp
        )
        OutlinedTextField(
          value = upiId,
          onValueChange = { upiId = it },
          label = { Text("Your Merchant / Personal UPI ID") },
          placeholder = { Text("example@ybl or name@okaxis") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_upi_id_input")
        )
        OutlinedTextField(
          value = payeeName,
          onValueChange = { payeeName = it },
          label = { Text("Payee Display Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = supportContact,
          onValueChange = { supportContact = it },
          label = { Text("Payment Support Mobile / WhatsApp (Optional)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = instructions,
          onValueChange = { instructions = it },
          label = { Text("Instructions shown at checkout") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
        Button(
          onClick = { onSave(upiId, payeeName, supportContact, instructions) },
          colors = ButtonDefaults.buttonColors(containerColor = Purple900),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("dev_save_upi_btn")
        ) {
          Text("Save UPI Settings", color = Amber400, fontWeight = FontWeight.Bold)
        }
      }
    }
    Spacer(modifier = Modifier.height(60.dp))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseEditorDialog(
  initialCourse: CourseEntity,
  isNew: Boolean,
  categories: List<ExamCategoryEntity>,
  onSave: (CourseEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var categoryId by remember { mutableStateOf(initialCourse.categoryId) }
  var title by remember { mutableStateOf(initialCourse.title) }
  var subtitle by remember { mutableStateOf(initialCourse.subtitle) }
  var description by remember { mutableStateOf(initialCourse.description) }
  var features by remember { mutableStateOf(initialCourse.features) }
  var mrpText by remember { mutableStateOf(if (initialCourse.originalPrice > 0) initialCourse.originalPrice.toInt().toString() else "") }
  var discountType by remember { mutableStateOf(initialCourse.discountType) }
  var discountText by remember { mutableStateOf(if (initialCourse.discountValue > 0) initialCourse.discountValue.toInt().toString() else "0") }
  var couponCode by remember { mutableStateOf(initialCourse.couponCode) }
  var couponPctText by remember { mutableStateOf(if (initialCourse.couponDiscountPercent > 0) initialCourse.couponDiscountPercent.toInt().toString() else "0") }
  var validityText by remember { mutableStateOf("${initialCourse.validityDays}") }
  var isPublished by remember { mutableStateOf(initialCourse.isPublished) }

  val previewEntity = initialCourse.copy(
    originalPrice = mrpText.toDoubleOrNull() ?: 0.0,
    discountType = discountType,
    discountValue = discountText.toDoubleOrNull() ?: 0.0,
    couponCode = couponCode,
    couponDiscountPercent = couponPctText.toDoubleOrNull() ?: 0.0
  )
  val catOptions = if (categories.isNotEmpty()) categories.map { it.id } else listOf("OPSC", "OSSC", "OSSSC", "OUSSSC", "TEACHING", "BANKING")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    title = { Text(if (isNew) "Create Exam Course" else "Edit Course & Fee", fontWeight = FontWeight.Black, fontSize = 16.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text("Exam Category", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Slate700)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          catOptions.forEach { cat ->
            FilterChip(
              selected = categoryId.equals(cat, ignoreCase = true),
              onClick = { categoryId = cat },
              label = { Text(cat, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = Purple900,
                selectedLabelColor = Color.White
              ),
              modifier = Modifier.heightIn(min = 48.dp)
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Course Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { subtitle = it },
          label = { Text("Subtitle (short tagline)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Course Description") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = features,
          onValueChange = { features = it },
          label = { Text("What students get (one feature per line)") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth()
        )
        HorizontalDivider(color = Slate200)
        Text("Fee & Discount Setup", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Purple900)
        OutlinedTextField(
          value = mrpText,
          onValueChange = { mrpText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text("Original Fee / MRP (₹)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = discountType == "PERCENT",
            onClick = { discountType = "PERCENT" },
            label = { Text("% Discount", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.heightIn(min = 48.dp)
          )
          FilterChip(
            selected = discountType == "FLAT",
            onClick = { discountType = "FLAT" },
            label = { Text("Flat ₹ Off", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
        OutlinedTextField(
          value = discountText,
          onValueChange = { discountText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text(if (discountType == "FLAT") "Flat Discount (₹)" else "Discount (%)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = couponCode,
            onValueChange = { couponCode = it.uppercase() },
            label = { Text("Coupon Code") },
            singleLine = true,
            modifier = Modifier.weight(1.2f)
          )
          OutlinedTextField(
            value = couponPctText,
            onValueChange = { couponPctText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Extra %") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(0.8f)
          )
        }
        OutlinedTextField(
          value = validityText,
          onValueChange = { validityText = it.filter(Char::isDigit) },
          label = { Text("Validity (Days)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Visible to Students", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
          Switch(checked = isPublished, onCheckedChange = { isPublished = it })
        }

        // Live price preview box
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFECFDF5))
            .padding(10.dp)
        ) {
          Text(
            text = "Student Pays: ${PaymentHelper.formatInr(previewEntity.discountedPrice)}" +
              if (previewEntity.primarySavings > 0) " (Saves ${PaymentHelper.formatInr(previewEntity.primarySavings)})" else "",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            color = Emerald700
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            initialCourse.copy(
              categoryId = categoryId,
              title = title,
              subtitle = subtitle,
              description = description,
              features = features,
              originalPrice = mrpText.toDoubleOrNull() ?: 0.0,
              discountType = discountType,
              discountValue = discountText.toDoubleOrNull() ?: 0.0,
              couponCode = couponCode.trim().uppercase(),
              couponDiscountPercent = couponPctText.toDoubleOrNull() ?: 0.0,
              validityDays = (validityText.toIntOrNull() ?: 180).coerceAtLeast(1),
              isPublished = isPublished
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = Purple900)
      ) {
        Text("Save Course", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
internal fun OrderStatusBadge(status: String) {
  val (bg, fg, label) = when (status) {
    CourseOrderEntity.ORDER_STATUS_APPROVED -> Triple(Color(0xFFECFDF5), Emerald700, "ACTIVE ✓")
    CourseOrderEntity.ORDER_STATUS_REJECTED -> Triple(Color(0xFFFFF1F2), Rose600, "REJECTED")
    else -> Triple(Color(0xFFFFFBEB), Amber700, "PENDING")
  }
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(6.dp))
      .background(bg)
      .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Black)
  }
}
