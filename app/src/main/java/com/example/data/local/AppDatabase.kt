package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Main Room Database abstract class defining the database configuration and serving as the app's
 * main access point for persisted relational data across ExamCategories, MockTests, UserResults, and Users.
 */
@Database(
  entities = [
    ExamCategoryEntity::class,
    MockTestEntity::class,
    UserResultEntity::class,
    UserEntity::class,
    CourseEntity::class,
    CourseOrderEntity::class,
    PaymentSettingsEntity::class
  ],
  version = 5,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

  /**
   * Provides access to CRUD operations for examination categories.
   */
  abstract fun examCategoryDao(): ExamCategoryDao

  /**
   * Provides access to CRUD operations for mock tests and offline progress.
   */
  abstract fun mockTestDao(): MockTestDao

  /**
   * Provides access to CRUD operations for mock results and score evaluation.
   */
  abstract fun userResultDao(): UserResultDao

  /**
   * Provides access to user authentication and session operations.
   */
  abstract fun userDao(): UserDao

  /**
   * Provides access to Developer-managed exam courses and pricing.
   */
  abstract fun courseDao(): CourseDao

  /**
   * Provides access to student course purchase orders and payment verification.
   */
  abstract fun courseOrderDao(): CourseOrderDao

  /**
   * Provides access to Developer UPI payment configuration.
   */
  abstract fun paymentSettingsDao(): PaymentSettingsDao

  // Backwards compatibility helper methods
  fun testDao(): MockTestDao = mockTestDao()
  fun attemptDao(): UserResultDao = userResultDao()
}
