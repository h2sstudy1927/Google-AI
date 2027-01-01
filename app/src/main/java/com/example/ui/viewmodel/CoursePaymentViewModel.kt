package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.CourseEntity
import com.example.data.local.CourseOrderEntity
import com.example.data.local.PaymentSettingsEntity
import com.example.data.model.UserSession
import com.example.data.repository.H2sRepository
import com.example.util.OperationType
import com.example.util.PaymentHelper
import com.example.util.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Manages course fees, discounts, promo coupons, developer UPI settings, and student purchase orders.
 * Enforces role checks and keeps Room as immediate source of truth with optional Firestore cloud sync.
 */
class CoursePaymentViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = H2sRepository.getInstance(application)
  private val auth = FirebaseAuth.getInstance()
  private val firestore: FirebaseFirestore? by lazy {
    try {
      FirebaseFirestore.getInstance(
        application.applicationContext.getString(R.string.firestore_database_id)
      )
    } catch (e: Exception) {
      Log.w("CoursePaymentVM", "Firestore unavailable: ${e.message}")
      null
    }
  }

  val allCourses: StateFlow<List<CourseEntity>> = repository.observeAllCourses()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val publishedCourses: StateFlow<List<CourseEntity>> = repository.observePublishedCourses()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allOrders: StateFlow<List<CourseOrderEntity>> = repository.observeAllOrders()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val pendingOrderCount: StateFlow<Int> = repository.observePendingOrderCount()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val paymentSettings: StateFlow<PaymentSettingsEntity?> = repository.observePaymentSettings()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun observeStudentOrders(mobile: String): Flow<List<CourseOrderEntity>> =
    repository.observeOrdersForStudent(mobile)

  fun saveCourse(
    isDeveloper: Boolean,
    course: CourseEntity,
    onResult: (Result<Unit>) -> Unit
  ) {
    if (!isDeveloper) {
      onResult(Result.failure(SecurityException("Only Developer / Faculty can edit course pricing.")))
      return
    }
    if (course.title.isBlank()) {
      onResult(Result.failure(IllegalArgumentException("Please enter a course title.")))
      return
    }
    if (course.originalPrice < 0.0 || course.discountValue < 0.0) {
      onResult(Result.failure(IllegalArgumentException("Prices and discounts cannot be negative.")))
      return
    }
    if (course.discountType == "PERCENT" && course.discountValue > 100.0) {
      onResult(Result.failure(IllegalArgumentException("Percentage discount must be between 0% and 100%.")))
      return
    }
    if (course.couponDiscountPercent < 0.0 || course.couponDiscountPercent > 100.0) {
      onResult(Result.failure(IllegalArgumentException("Coupon discount must be between 0% and 100%.")))
      return
    }
    if (course.validityDays < 1) {
      onResult(Result.failure(IllegalArgumentException("Validity must be at least 1 day.")))
      return
    }

    val normalized = course.copy(
      id = course.id.ifBlank { "course_${course.categoryId.lowercase()}_${UUID.randomUUID().toString().take(6)}" },
      categoryId = course.categoryId.trim().uppercase(),
      title = course.title.trim(),
      subtitle = course.subtitle.trim(),
      description = course.description.trim(),
      features = course.features.trim(),
      couponCode = course.couponCode.trim().uppercase(),
      updatedAt = System.currentTimeMillis()
    )

    viewModelScope.launch {
      try {
        repository.upsertCourse(normalized)
        syncCourseToFirestore(normalized)
        onResult(Result.success(Unit))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  fun deleteCourse(
    isDeveloper: Boolean,
    courseId: String,
    onResult: (Result<Unit>) -> Unit
  ) {
    if (!isDeveloper) {
      onResult(Result.failure(SecurityException("Only Developer / Faculty can delete courses.")))
      return
    }
    viewModelScope.launch {
      try {
        repository.deleteCourse(courseId)
        try {
          if (auth.currentUser != null) {
            firestore?.collection("courses")?.document(courseId)?.delete()?.await()
          }
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, "courses/$courseId")
        }
        onResult(Result.success(Unit))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  fun savePaymentSettings(
    isDeveloper: Boolean,
    upiId: String,
    payeeName: String,
    supportContact: String,
    instructions: String,
    onResult: (Result<Unit>) -> Unit
  ) {
    if (!isDeveloper) {
      onResult(Result.failure(SecurityException("Only Developer / Faculty can change payment settings.")))
      return
    }
    val cleanUpi = upiId.trim()
    if (cleanUpi.isNotEmpty() && !PaymentHelper.isValidUpiId(cleanUpi)) {
      onResult(Result.failure(IllegalArgumentException("Please enter a valid UPI ID (e.g., yourname@ybl or name@okaxis).")))
      return
    }
    val entity = PaymentSettingsEntity(
      id = 1,
      upiId = cleanUpi,
      payeeName = payeeName.trim().ifBlank { "H2S STUDY" },
      supportContact = supportContact.trim(),
      paymentInstructions = instructions.trim().ifBlank {
        "Pay the exact amount via any UPI app, then enter your 12-digit UTR / Reference Number."
      },
      updatedAt = System.currentTimeMillis()
    )
    viewModelScope.launch {
      try {
        repository.savePaymentSettings(entity)
        try {
          if (auth.currentUser != null) {
            firestore?.collection("payment_settings")?.document("default")?.set(
              mapOf(
                "upiId" to entity.upiId,
                "payeeName" to entity.payeeName,
                "supportContact" to entity.supportContact,
                "paymentInstructions" to entity.paymentInstructions,
                "updatedAt" to FieldValue.serverTimestamp()
              ),
              SetOptions.merge()
            )?.await()
          }
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.WRITE, "payment_settings/default")
        }
        onResult(Result.success(Unit))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  fun submitPurchaseOrder(
    course: CourseEntity,
    user: UserSession,
    enteredCoupon: String,
    utrReference: String,
    onResult: (Result<CourseOrderEntity>) -> Unit
  ) {
    val cleanUtr = utrReference.trim()
    if (!PaymentHelper.isValidUtr(cleanUtr)) {
      onResult(Result.failure(IllegalArgumentException("Enter a valid 6–24 character UPI UTR / Transaction Reference ID.")))
      return
    }
    viewModelScope.launch {
      try {
        val authoritativeCourse = repository.getCourseById(course.id) ?: course
        val order = repository.createPendingOrder(
          course = authoritativeCourse,
          studentName = user.name,
          studentMobile = user.mobile,
          studentDistrict = user.district,
          enteredCoupon = enteredCoupon,
          utrReference = cleanUtr
        )
        syncPendingOrderToFirestore(order)
        onResult(Result.success(order))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  fun updatePendingOrderUtr(
    orderId: String,
    utrReference: String,
    onResult: (Result<Unit>) -> Unit
  ) {
    if (!PaymentHelper.isValidUtr(utrReference)) {
      onResult(Result.failure(IllegalArgumentException("Enter a valid 6–24 character UPI UTR / Transaction Reference ID.")))
      return
    }
    viewModelScope.launch {
      try {
        repository.submitOrderUtr(orderId, utrReference)
        onResult(Result.success(Unit))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  fun reviewOrder(
    isDeveloper: Boolean,
    orderId: String,
    approve: Boolean,
    note: String,
    onResult: (Result<Unit>) -> Unit
  ) {
    if (!isDeveloper) {
      onResult(Result.failure(SecurityException("Only Developer / Faculty can verify payments.")))
      return
    }
    viewModelScope.launch {
      try {
        repository.reviewOrder(orderId, approve, note)
        try {
          if (auth.currentUser != null) {
            firestore?.collection("course_orders")?.document(orderId)?.update(
              mapOf(
                "status" to if (approve) CourseOrderEntity.ORDER_STATUS_APPROVED else CourseOrderEntity.ORDER_STATUS_REJECTED,
                "developerNote" to note.trim(),
                "reviewedAt" to FieldValue.serverTimestamp()
              )
            )?.await()
          }
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.UPDATE, "course_orders/$orderId")
        }
        onResult(Result.success(Unit))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        onResult(Result.failure(e))
      }
    }
  }

  private suspend fun syncCourseToFirestore(course: CourseEntity) {
    if (auth.currentUser == null) return
    try {
      firestore?.collection("courses")?.document(course.id)?.set(
        mapOf(
          "categoryId" to course.categoryId,
          "title" to course.title,
          "subtitle" to course.subtitle,
          "description" to course.description,
          "features" to course.features,
          "originalPrice" to course.originalPrice,
          "discountType" to course.discountType,
          "discountValue" to course.discountValue,
          "couponCode" to course.couponCode,
          "couponDiscountPercent" to course.couponDiscountPercent,
          "validityDays" to course.validityDays,
          "isPublished" to course.isPublished,
          "updatedAt" to FieldValue.serverTimestamp()
        ),
        SetOptions.merge()
      )?.await()
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "courses/${course.id}")
    }
  }

  private suspend fun syncPendingOrderToFirestore(order: CourseOrderEntity) {
    val uid = auth.currentUser?.uid ?: return
    try {
      firestore?.collection("course_orders")?.document(order.orderId)?.set(
        mapOf(
          "userId" to uid,
          "courseId" to order.courseId,
          "courseTitle" to order.courseTitle,
          "categoryId" to order.categoryId,
          "studentName" to order.studentName,
          "studentMobile" to order.studentMobile,
          "originalPrice" to order.originalPrice,
          "discountAmount" to order.discountAmount,
          "finalAmount" to order.finalAmount,
          "couponCode" to order.couponCode,
          "utrReference" to order.utrReference,
          "status" to CourseOrderEntity.ORDER_STATUS_PENDING,
          "createdAt" to FieldValue.serverTimestamp()
        )
      )?.await()
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "course_orders/${order.orderId}")
    }
  }
}
