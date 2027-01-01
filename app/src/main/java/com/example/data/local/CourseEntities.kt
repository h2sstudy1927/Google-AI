package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlin.math.max
import kotlin.math.round

/**
 * Room entity representing an exam course plan managed exclusively by the Developer / Faculty.
 * Supports independent pricing, percent or flat discount, optional promo coupon, validity, and details.
 */
@Entity(
  tableName = "courses",
  indices = [Index(value = ["categoryId"])]
)
data class CourseEntity(
  @PrimaryKey val id: String,
  val categoryId: String, // e.g., "OPSC", "OSSC", "OSSSC", "OUSSSC", "TEACHING", "BANKING"
  val title: String,
  val subtitle: String = "",
  val description: String = "",
  val features: String = "", // Newline-separated bullet points decided by Developer
  val originalPrice: Double = 0.0, // MRP in INR
  val discountType: String = "PERCENT", // "PERCENT" or "FLAT"
  val discountValue: Double = 0.0, // % (0-100) or Flat INR amount
  val couponCode: String = "", // Optional promo coupon code (uppercase)
  val couponDiscountPercent: Double = 0.0, // Extra % discount when coupon is applied
  val validityDays: Int = 180,
  val isPublished: Boolean = true,
  val updatedAt: Long = System.currentTimeMillis()
) {
  /** Base discounted price after applying the course's primary discount (never negative). */
  val discountedPrice: Double
    get() {
      val safeMrp = max(0.0, originalPrice)
      val off = when (discountType.uppercase()) {
        "FLAT" -> discountValue.coerceIn(0.0, safeMrp)
        else -> safeMrp * (discountValue.coerceIn(0.0, 100.0) / 100.0)
      }
      return round(max(0.0, safeMrp - off))
    }

  /** Total primary savings in INR. */
  val primarySavings: Double
    get() = max(0.0, round(originalPrice - discountedPrice))

  /** Effective primary discount percentage rounded to whole number for badges. */
  val effectiveDiscountPercent: Int
    get() {
      if (originalPrice <= 0.0 || primarySavings <= 0.0) return 0
      return round((primarySavings / originalPrice) * 100.0).toInt().coerceIn(0, 100)
    }

  /** Calculates authoritative final payable price & coupon discount given an optional user-entered coupon. */
  fun calculateFinalPricing(enteredCoupon: String): CoursePriceBreakdown {
    val safeMrp = max(0.0, originalPrice)
    val basePrice = discountedPrice
    val cleanCoupon = enteredCoupon.trim().uppercase()
    val validCoupon = couponCode.trim().uppercase()
    val couponMatched = validCoupon.isNotEmpty() &&
      cleanCoupon == validCoupon &&
      couponDiscountPercent > 0.0

    val couponSavings = if (couponMatched) {
      round(basePrice * (couponDiscountPercent.coerceIn(0.0, 100.0) / 100.0))
    } else {
      0.0
    }
    val finalPayable = round(max(0.0, basePrice - couponSavings))
    return CoursePriceBreakdown(
      originalPrice = safeMrp,
      baseDiscountedPrice = basePrice,
      primarySavings = primarySavings,
      couponApplied = if (couponMatched) validCoupon else "",
      couponSavings = couponSavings,
      finalPrice = finalPayable,
      totalSavings = max(0.0, round(safeMrp - finalPayable))
    )
  }

  fun featureLines(): List<String> =
    features.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotEmpty() }
}

data class CoursePriceBreakdown(
  val originalPrice: Double,
  val baseDiscountedPrice: Double,
  val primarySavings: Double,
  val couponApplied: String,
  val couponSavings: Double,
  val finalPrice: Double,
  val totalSavings: Double
)

/**
 * Room entity tracking a student's course purchase order and UPI verification status.
 * Orders always begin in PENDING status and are unlocked only after Developer approval.
 */
@Entity(
  tableName = "course_orders",
  indices = [Index(value = ["courseId"]), Index(value = ["studentMobile"]), Index(value = ["status"])]
)
data class CourseOrderEntity(
  @PrimaryKey val orderId: String,
  val courseId: String,
  val courseTitle: String,
  val categoryId: String,
  val studentName: String,
  val studentMobile: String,
  val studentDistrict: String = "",
  val originalPrice: Double,
  val discountAmount: Double,
  val couponCode: String = "",
  val finalAmount: Double,
  val paymentMethod: String = "UPI",
  val utrReference: String = "", // 12-digit UPI UTR / Transaction ID submitted by student
  val status: String = ORDER_STATUS_PENDING, // PENDING, APPROVED, REJECTED
  val developerNote: String = "",
  val validityDays: Int = 180,
  val createdAt: Long = System.currentTimeMillis(),
  val reviewedAt: Long? = null,
  val expiresAt: Long? = null
) {
  companion object {
    const val ORDER_STATUS_PENDING = "PENDING"
    const val ORDER_STATUS_APPROVED = "APPROVED"
    const val ORDER_STATUS_REJECTED = "REJECTED"
  }
}

/**
 * Single-row merchant payment configuration managed exclusively by the Developer.
 * Never hardcoded with fake UPI details — developer enters their real UPI ID in Studio.
 */
@Entity(tableName = "payment_settings")
data class PaymentSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val upiId: String = "",
  val payeeName: String = "H2S STUDY",
  val supportContact: String = "",
  val paymentInstructions: String = "Pay the exact amount using any UPI app (GPay, PhonePe, Paytm, BHIM), then enter your 12-digit UTR / Reference Number for fast verification.",
  val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface CourseDao {
  @Query("SELECT * FROM courses ORDER BY categoryId ASC, updatedAt DESC")
  fun getAllCourses(): Flow<List<CourseEntity>>

  @Query("SELECT * FROM courses WHERE isPublished = 1 ORDER BY categoryId ASC, updatedAt DESC")
  fun getPublishedCourses(): Flow<List<CourseEntity>>

  @Query("SELECT * FROM courses WHERE categoryId = :categoryId AND isPublished = 1 ORDER BY updatedAt DESC")
  fun getPublishedCoursesByCategory(categoryId: String): Flow<List<CourseEntity>>

  @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
  suspend fun getCourseById(courseId: String): CourseEntity?

  @Query("SELECT COUNT(*) FROM courses")
  suspend fun getCourseCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCourse(course: CourseEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCourses(courses: List<CourseEntity>)

  @Update
  suspend fun updateCourse(course: CourseEntity)

  @Delete
  suspend fun deleteCourse(course: CourseEntity)

  @Query("DELETE FROM courses WHERE id = :courseId")
  suspend fun deleteCourseById(courseId: String)
}

@Dao
interface CourseOrderDao {
  @Query("SELECT * FROM course_orders ORDER BY createdAt DESC")
  fun getAllOrders(): Flow<List<CourseOrderEntity>>

  @Query("SELECT * FROM course_orders WHERE studentMobile = :mobile ORDER BY createdAt DESC")
  fun getOrdersForStudent(mobile: String): Flow<List<CourseOrderEntity>>

  @Query("SELECT * FROM course_orders WHERE status = :status ORDER BY createdAt DESC")
  fun getOrdersByStatus(status: String): Flow<List<CourseOrderEntity>>

  @Query("SELECT COUNT(*) FROM course_orders WHERE status = 'PENDING'")
  fun observePendingOrderCount(): Flow<Int>

  @Query("SELECT * FROM course_orders WHERE orderId = :orderId LIMIT 1")
  suspend fun getOrderById(orderId: String): CourseOrderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOrder(order: CourseOrderEntity)

  @Query(
    """
    UPDATE course_orders
    SET status = :status, developerNote = :note, reviewedAt = :reviewedAt, expiresAt = :expiresAt
    WHERE orderId = :orderId
    """
  )
  suspend fun updateOrderStatus(
    orderId: String,
    status: String,
    note: String,
    reviewedAt: Long,
    expiresAt: Long?
  )

  @Query("UPDATE course_orders SET utrReference = :utr WHERE orderId = :orderId AND status = 'PENDING'")
  suspend fun updatePendingUtr(orderId: String, utr: String)
}

@Dao
interface PaymentSettingsDao {
  @Query("SELECT * FROM payment_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<PaymentSettingsEntity?>

  @Query("SELECT * FROM payment_settings WHERE id = 1 LIMIT 1")
  suspend fun getSettingsOnce(): PaymentSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: PaymentSettingsEntity)
}
