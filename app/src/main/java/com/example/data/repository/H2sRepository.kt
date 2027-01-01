package com.example.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.CourseEntity
import com.example.data.local.CourseOrderEntity
import com.example.data.local.ExamCategoryEntity
import com.example.data.local.MockTestEntity
import com.example.data.local.PaymentSettingsEntity
import com.example.data.local.PreloadedData
import com.example.data.local.UserEntity
import com.example.data.local.UserResultEntity
import com.example.data.model.ClassChatMessage
import com.example.data.model.ExamAttemptResult
import com.example.data.model.ExamTest
import com.example.data.model.TeacherApprovalRequest
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.example.util.SecurityManager

/**
 * Concrete Data Repository implementation that abstracts the Room database operations
 * and provides a clean API for ViewModels to fetch exam categories, list available mock tests,
 * and save user results.
 */
class H2sRepository private constructor(context: Context) : ExamDataRepository {

  private val database = Room.databaseBuilder(
    context.applicationContext,
    AppDatabase::class.java,
    "h2s_study_db"
  ).addMigrations(MIGRATION_3_4, MIGRATION_4_5).fallbackToDestructiveMigration().build()

  private val categoryDao = database.examCategoryDao()
  private val testDao = database.mockTestDao()
  private val resultDao = database.userResultDao()
  private val userDao = database.userDao()
  private val courseDao = database.courseDao()
  private val courseOrderDao = database.courseOrderDao()
  private val paymentSettingsDao = database.paymentSettingsDao()

  // Live in-memory requests and chats (synchronized across views)
  private val _approvalRequests = MutableStateFlow(
    listOf(
      TeacherApprovalRequest(
        id = "req_demo_1",
        name = "Deepak Rout",
        mobile = "9861998877",
        district = "Cuttack",
        roleRequested = "teacher",
        timestamp = "5 mins ago",
        status = "pending"
      )
    )
  )
  val approvalRequests = _approvalRequests.asStateFlow()

  private val _liveChatMessages = MutableStateFlow(
    listOf(
      ClassChatMessage(
        id = "msg_1",
        senderName = "H2S Odisha Exam Moderator",
        senderRole = "moderator",
        message = "Welcome aspirants to today's OPSC/OSSSC live class. Ask your doubts directly to Prof. Mohapatra below.",
        isDoubt = false,
        timeFormatted = "09:25 AM"
      ),
      ClassChatMessage(
        id = "msg_2",
        senderName = "Chinmayee Sahoo",
        senderRole = "candidate",
        district = "Puri",
        message = "Sir, who was the first Prime Minister / Premier of Odisha in 1937?",
        isDoubt = true,
        timeFormatted = "09:26 AM"
      ),
      ClassChatMessage(
        id = "msg_3",
        senderName = "Hemanand Hans (Faculty)",
        senderRole = "faculty",
        district = "Kalahandi",
        message = "Krushna Chandra Gajapati (Maharaja of Paralakhemundi) formed the first ministry in April 1937, followed by Biswanath Das. Note this down for OPSC/OSSSC!",
        isDoubt = false,
        timeFormatted = "09:27 AM"
      )
    )
  )
  val liveChatMessages = _liveChatMessages.asStateFlow()

  // ==================== 1. DATABASE INITIALIZATION ====================

  override suspend fun initializeDatabaseIfEmpty() {
    // 1. Seed Exam Categories
    val categoryCount = categoryDao.getCategoryCount()
    if (categoryCount == 0) {
      categoryDao.insertCategories(PreloadedData.getDefaultCategories())
    }

    // 2. Seed Preloaded Mock Tests
    val count = testDao.getTestCount()
    if (count == 0) {
      val defaultEntities = PreloadedData.getDefaultTests().map {
        MockTestEntity.fromDomain(it, isCustom = false)
      }
      testDao.insertAll(defaultEntities)
    }

    // 2b. Ensure newly added RRB & Banking category and RRB Clerk Mains Mock Test 01 exist on existing installs
    if (categoryDao.getCategoryById(com.example.data.local.RrbClerkMockData.CATEGORY_ID).first() == null) {
      categoryDao.insertCategory(com.example.data.local.RrbClerkMockData.createCategoryEntity())
    }
    if (testDao.getTestById(com.example.data.local.RrbClerkMockData.TEST_ID).first() == null) {
      testDao.insertTest(
        MockTestEntity.fromDomain(com.example.data.local.RrbClerkMockData.createMockTest(), isCustom = false)
      )
    }

    // 3. Developer Master Account (Hemanand Hans) & Demo Student
    // IMPORTANT: Never overwrite isCurrentSession if the developer is already logged in!
    val existingDev = userDao.getUserByMobile("8327777148")
    if (existingDev == null) {
      val devUser = UserEntity(
        name = "Hemanand Hans",
        mobile = "8327777148",
        district = "Kalahandi",
        role = "developer",
        password = SecurityManager.hashPassword("8327777148"),
        isApproved = true,
        isAdmin = true,
        isCurrentSession = false
      )
      userDao.insertUser(devUser)
    } else if (!existingDev.isAdmin || existingDev.role != "developer") {
      userDao.insertUser(
        existingDev.copy(
          name = "Hemanand Hans",
          district = "Kalahandi",
          role = "developer",
          isApproved = true,
          isAdmin = true
        )
      )
    }

    val demoStudent = userDao.getUserByMobile("9861012345")
    if (demoStudent == null) {
      userDao.insertUser(
        UserEntity(
          name = "Aarav Mohanty",
          mobile = "9861012345",
          district = "Cuttack",
          role = "student",
          password = "odisha2026",
          isApproved = true,
          isAdmin = false,
          isCurrentSession = false
        )
      )
    }

    // 4. Seed default editable course plans per exam category if none exist yet
    if (courseDao.getCourseCount() == 0) {
      courseDao.upsertCourses(defaultStarterCourses())
    }
    if (paymentSettingsDao.getSettingsOnce() == null) {
      paymentSettingsDao.upsertSettings(PaymentSettingsEntity())
    }
  }

  // ==================== 2. EXAM CATEGORIES API ====================

  override fun getExamCategories(): Flow<List<ExamCategoryEntity>> {
    return categoryDao.getAllCategories()
  }

  override fun getActiveCategories(): Flow<List<ExamCategoryEntity>> {
    return categoryDao.getActiveCategories()
  }

  override fun getCategoryById(id: String): Flow<ExamCategoryEntity?> {
    return categoryDao.getCategoryById(id)
  }

  override suspend fun addCategory(category: ExamCategoryEntity): Long {
    return categoryDao.insertCategory(category)
  }

  override suspend fun updateCategory(category: ExamCategoryEntity) {
    categoryDao.updateCategory(category)
  }

  override suspend fun deleteCategory(id: String) {
    categoryDao.deleteCategoryById(id)
  }

  // ==================== 3. MOCK TESTS API ====================

  override fun getMockTests(categoryFilter: String?): Flow<List<ExamTest>> {
    return if (categoryFilter.isNullOrBlank() || categoryFilter == "ALL") {
      testDao.getAllTests().map { list -> list.map { it.toDomain() } }
    } else {
      testDao.getTestsByCategory(categoryFilter).map { list -> list.map { it.toDomain() } }
    }
  }

  // Backward compatibility alias
  fun getTests(categoryFilter: String? = null): Flow<List<ExamTest>> = getMockTests(categoryFilter)

  override fun getMockTestEntities(categoryFilter: String?): Flow<List<MockTestEntity>> {
    return if (categoryFilter.isNullOrBlank() || categoryFilter == "ALL") {
      testDao.getAllTests()
    } else {
      testDao.getTestsByCategory(categoryFilter)
    }
  }

  override fun getMockTestById(id: String): Flow<ExamTest?> {
    return testDao.getTestById(id).map { it?.toDomain() }
  }

  override fun getCustomMockTests(): Flow<List<ExamTest>> {
    return testDao.getCustomTests().map { list -> list.map { it.toDomain() } }
  }

  override suspend fun addMockTest(test: ExamTest) {
    testDao.insertTest(MockTestEntity.fromDomain(test, isCustom = true))
  }

  // Backward compatibility alias
  suspend fun addCustomTest(test: ExamTest) = addMockTest(test)

  override suspend fun deleteMockTest(testId: String) {
    testDao.deleteTestById(testId)
  }

  // ==================== 4. USER RESULTS & OFFLINE PROGRESS API ====================

  override suspend fun saveUserResult(result: ExamAttemptResult): Long {
    // 1. Insert into user_results table
    val attemptId = resultDao.insertResult(UserResultEntity.fromDomain(result))

    // 2. Atomically update MockTestEntity progress (attemptsCount, bestScore, lastAttemptTimestamp)
    testDao.updateTestProgress(
      testId = result.testId,
      score = result.netScore,
      timestamp = result.timestamp
    )

    return attemptId
  }

  // Backward compatibility alias
  suspend fun saveAttempt(result: ExamAttemptResult): Long = saveUserResult(result)

  override fun getAllAttemptResults(): Flow<List<ExamAttemptResult>> {
    return resultDao.getAllResults().map { list -> list.map { it.toDomain() } }
  }

  // Backward compatibility alias
  fun getAllAttempts(): Flow<List<ExamAttemptResult>> = getAllAttemptResults()

  override fun getAllUserResults(): Flow<List<UserResultEntity>> {
    return resultDao.getAllResults()
  }

  override fun getLatestUserResult(): Flow<ExamAttemptResult?> {
    return resultDao.getLatestResult().map { it?.toDomain() }
  }

  // Backward compatibility alias
  fun getLatestAttempt(): Flow<ExamAttemptResult?> = getLatestUserResult()

  override fun getUserResultsForTest(testId: String): Flow<List<UserResultEntity>> {
    return resultDao.getResultsForTest(testId)
  }

  // Backward compatibility alias
  fun getResultsForTest(testId: String): Flow<List<UserResultEntity>> = getUserResultsForTest(testId)

  override fun getUserResultsByCategory(categoryId: String): Flow<List<UserResultEntity>> {
    return resultDao.getResultsByCategory(categoryId)
  }

  override fun getBestResultForTest(testId: String): Flow<UserResultEntity?> {
    return resultDao.getBestResultForTest(testId)
  }

  override fun getTotalTestsAttempted(): Flow<Int> {
    return resultDao.getTotalTestsAttempted()
  }

  override fun getAverageScore(): Flow<Double?> {
    return resultDao.getAverageScore()
  }

  override suspend fun deleteUserResult(id: Long) {
    resultDao.deleteResultById(id)
  }

  suspend fun restoreAttemptResults(results: List<ExamAttemptResult>) {
    if (results.isEmpty()) return
    resultDao.insertResults(results.map { UserResultEntity.fromDomain(it) })
  }

  // ==================== 5. USER SESSIONS & PERMISSIONS ====================

  fun getCurrentSession(): Flow<UserSession?> {
    return userDao.getCurrentSession().map { it?.toDomain() }
  }

  suspend fun getActiveSessionOnce(): UserSession? {
    return userDao.getCurrentSession().first()?.toDomain()
  }

  suspend fun getLocalUserByMobile(mobile: String): UserEntity? = userDao.getUserByMobile(mobile)

  suspend fun signInFromCloud(account: CloudMobileAccount): UserSession {
    val isDeveloper = account.mobile == "8327777148"
    val existing = userDao.getUserByMobile(account.mobile)
    val entity = (existing?.copy(
      name = if (isDeveloper) "Hemanand Hans" else account.name,
      district = if (isDeveloper) "Kalahandi" else account.district,
      role = if (isDeveloper) "developer" else account.role,
      password = account.passwordHash,
      isApproved = if (isDeveloper) true else account.isApproved,
      isAdmin = isDeveloper || account.isAdmin,
      isCurrentSession = true,
      lastActiveTimestamp = System.currentTimeMillis()
    ) ?: UserEntity(
      name = if (isDeveloper) "Hemanand Hans" else account.name,
      mobile = account.mobile,
      district = if (isDeveloper) "Kalahandi" else account.district,
      role = if (isDeveloper) "developer" else account.role,
      password = account.passwordHash,
      isApproved = if (isDeveloper) true else account.isApproved,
      isAdmin = isDeveloper || account.isAdmin,
      isCurrentSession = true,
      createdAt = System.currentTimeMillis(),
      lastActiveTimestamp = System.currentTimeMillis()
    ))
    userDao.clearActiveSessions()
    userDao.insertUser(entity)
    return entity.toDomain()
  }

  suspend fun updateLocalPasswordHash(mobile: String, newHash: String) {
    val existing = userDao.getUserByMobile(mobile) ?: return
    userDao.insertUser(existing.copy(password = newHash))
  }

  suspend fun authenticateStudent(mobile: String, password: String): Result<UserSession> {
    val user = userDao.getUserByMobile(mobile)
      ?: return Result.failure(Exception("No account found with mobile number +91 $mobile. Please Sign Up first as a 1st time user."))

    if (user.password.isNotBlank() && (password.isBlank() || !SecurityManager.verifyPassword(password, user.password))) {
      return Result.failure(Exception("Incorrect password for +91 $mobile. Please check your password and try again."))
    }

    var activeUser = user
    if (mobile == "8327777148") {
      if (!activeUser.isAdmin || activeUser.role != "developer") {
        activeUser = activeUser.copy(isAdmin = true, role = "developer", name = "Hemanand Hans", district = "Kalahandi")
        userDao.insertUser(activeUser)
      }
    }

    userDao.clearActiveSessions()
    userDao.setActiveSession(mobile)
    return Result.success(activeUser.toDomain())
  }

  // Backward compatibility alias
  suspend fun signIn(mobile: String): UserSession? {
    val user = userDao.getUserByMobile(mobile) ?: return null
    userDao.clearActiveSessions()
    userDao.setActiveSession(mobile)
    return user.toDomain()
  }

  suspend fun registerStudent(
    name: String,
    mobile: String,
    district: String,
    role: String,
    password: String = ""
  ): Result<UserSession> {
    val existing = userDao.getUserByMobile(mobile)
    if (existing != null) {
      return Result.failure(Exception("Mobile +91 $mobile is already registered. Please go to Sign In and enter your password."))
    }

    val isDeveloper = mobile == "8327777148"
    val isTeacher = role == "teacher"
    val assignedRole = if (isDeveloper) "developer" else "student"
    val isApproved = isDeveloper || !isTeacher
    val isAdmin = isDeveloper
    val storedPassword = if (password.isNotBlank()) SecurityManager.hashPassword(password) else ""

    val userEntity = UserEntity(
      name = if (isDeveloper) "Hemanand Hans" else name,
      mobile = mobile,
      district = if (isDeveloper) "Kalahandi" else district,
      role = assignedRole,
      password = storedPassword,
      isApproved = isApproved,
      isAdmin = isAdmin,
      isCurrentSession = true,
      createdAt = System.currentTimeMillis()
    )
    userDao.clearActiveSessions()
    userDao.insertUser(userEntity)

    if (isTeacher) {
      val newReq = TeacherApprovalRequest(
        id = "req_${System.currentTimeMillis()}",
        name = name,
        mobile = mobile,
        district = district,
        roleRequested = "teacher",
        timestamp = "Just now",
        status = "pending"
      )
      _approvalRequests.value = listOf(newReq) + _approvalRequests.value
    }

    return Result.success(userEntity.toDomain())
  }

  // Backward compatibility alias
  suspend fun register(
    name: String,
    mobile: String,
    district: String,
    role: String
  ): UserSession {
    val res = registerStudent(name, mobile, district, role, "")
    return res.getOrElse {
      userDao.getUserByMobile(mobile)?.toDomain() ?: UserSession(name, mobile, district, role)
    }
  }

  suspend fun recordStudentWork(mobile: String, netScore: Double, weakTopics: List<String>) {
    val user = userDao.getUserByMobile(mobile) ?: return
    val newTotal = user.totalTestsTaken + 1
    val newAvg = if (newTotal > 1) {
      ((user.avgScore * user.totalTestsTaken) + netScore) / newTotal
    } else {
      netScore
    }
    val newHighest = maxOf(user.highestScore, netScore)
    val tier = when {
      newAvg >= 80.0 -> "EXAM_READY"
      newAvg >= 60.0 -> "ADVANCED"
      newAvg >= 40.0 -> "INTERMEDIATE"
      else -> "BEGINNER"
    }

    val existingWeak = try {
      val arr = org.json.JSONArray(user.weakTopicsJson)
      val list = mutableListOf<String>()
      for (i in 0 until arr.length()) list.add(arr.getString(i))
      list
    } catch (_: Exception) {
      mutableListOf<String>()
    }
    val combinedWeak = (existingWeak + weakTopics).distinct().take(10)
    val weakJson = org.json.JSONArray(combinedWeak).toString()

    userDao.updateStudentTelemetry(
      mobile = mobile,
      totalTests = newTotal,
      avgScore = newAvg,
      highestScore = newHighest,
      weakTopicsJson = weakJson,
      studentTier = tier
    )
  }

  suspend fun signOut() {
    userDao.clearActiveSessions()
  }

  suspend fun approveTeacher(requestId: String, mobile: String) {
    userDao.approveTeacher(mobile)
    _approvalRequests.value = _approvalRequests.value.map { req ->
      if (req.id == requestId) req.copy(status = "approved") else req
    }
  }

  fun declineTeacher(requestId: String) {
    _approvalRequests.value = _approvalRequests.value.map { req ->
      if (req.id == requestId) req.copy(status = "declined") else req
    }
  }

  fun addChatMessage(message: ClassChatMessage) {
    _liveChatMessages.value = _liveChatMessages.value + message
  }

  // ==================== 6. COURSES, PRICING & PAYMENT ORDERS API ====================

  fun observeAllCourses(): Flow<List<CourseEntity>> = courseDao.getAllCourses()

  fun observePublishedCourses(): Flow<List<CourseEntity>> = courseDao.getPublishedCourses()

  suspend fun getCourseById(courseId: String): CourseEntity? = courseDao.getCourseById(courseId)

  suspend fun upsertCourse(course: CourseEntity) {
    courseDao.upsertCourse(course.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun deleteCourse(courseId: String) {
    courseDao.deleteCourseById(courseId)
  }

  fun observeAllOrders(): Flow<List<CourseOrderEntity>> = courseOrderDao.getAllOrders()

  fun observeOrdersForStudent(mobile: String): Flow<List<CourseOrderEntity>> =
    courseOrderDao.getOrdersForStudent(mobile)

  fun observePendingOrderCount(): Flow<Int> = courseOrderDao.observePendingOrderCount()

  suspend fun getOrderById(orderId: String): CourseOrderEntity? = courseOrderDao.getOrderById(orderId)

  /**
   * Always creates orders in PENDING state using authoritative server/DB course pricing.
   * Students can never set their own finalAmount or status.
   */
  suspend fun createPendingOrder(
    course: CourseEntity,
    studentName: String,
    studentMobile: String,
    studentDistrict: String,
    enteredCoupon: String,
    utrReference: String
  ): CourseOrderEntity {
    val pricing = course.calculateFinalPricing(enteredCoupon)
    val order = CourseOrderEntity(
      orderId = "H2S-${System.currentTimeMillis()}-${(100..999).random()}",
      courseId = course.id,
      courseTitle = course.title,
      categoryId = course.categoryId,
      studentName = studentName.trim(),
      studentMobile = studentMobile.trim(),
      studentDistrict = studentDistrict.trim(),
      originalPrice = pricing.originalPrice,
      discountAmount = pricing.totalSavings,
      couponCode = pricing.couponApplied,
      finalAmount = pricing.finalPrice,
      paymentMethod = "UPI",
      utrReference = utrReference.trim().uppercase(),
      status = CourseOrderEntity.ORDER_STATUS_PENDING,
      validityDays = course.validityDays,
      createdAt = System.currentTimeMillis()
    )
    courseOrderDao.upsertOrder(order)
    return order
  }

  suspend fun submitOrderUtr(orderId: String, utr: String) {
    courseOrderDao.updatePendingUtr(orderId, utr.trim().uppercase())
  }

  suspend fun reviewOrder(orderId: String, approve: Boolean, note: String) {
    val existing = courseOrderDao.getOrderById(orderId) ?: return
    val now = System.currentTimeMillis()
    val expiresAt = if (approve) now + (existing.validityDays.coerceAtLeast(1) * 86_400_000L) else null
    courseOrderDao.updateOrderStatus(
      orderId = orderId,
      status = if (approve) CourseOrderEntity.ORDER_STATUS_APPROVED else CourseOrderEntity.ORDER_STATUS_REJECTED,
      note = note.trim(),
      reviewedAt = now,
      expiresAt = expiresAt
    )
  }

  fun observePaymentSettings(): Flow<PaymentSettingsEntity?> = paymentSettingsDao.observeSettings()

  suspend fun savePaymentSettings(settings: PaymentSettingsEntity) {
    paymentSettingsDao.upsertSettings(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
  }

  private fun defaultStarterCourses(): List<CourseEntity> = listOf(
    CourseEntity(
      id = "course_opsc_oas",
      categoryId = "OPSC",
      title = "OPSC OCS / OAS & ASO Complete Batch",
      subtitle = "Prelims + Mains Test Series & Live Classes",
      description = "Structured preparation covering Odisha History, Polity, Economy, GS Papers & CSAT with detailed explanations.",
      features = "Full-length mock tests with real exam timer\nLive doubt-clearing classes & whiteboard notes\nDownloadable PDF scorecards & analysis\nAI performance coaching for weak topics",
      originalPrice = 2999.0,
      discountType = "PERCENT",
      discountValue = 50.0,
      couponCode = "H2SOPSC",
      couponDiscountPercent = 10.0,
      validityDays = 365
    ),
    CourseEntity(
      id = "course_ossc_cgl",
      categoryId = "OSSC",
      title = "OSSC CGL & Technical Prelims Pack",
      subtitle = "Quantitative, Reasoning, Computer & Odisha GK",
      description = "Complete mock series and live classes designed for OSSC Combined Graduate Level and Sub-Inspector aspirants.",
      features = "Topic-wise & full mock tests\nSectional speed & accuracy drills\nLive class recordings & PDF handouts\nNegative marking elimination strategy",
      originalPrice = 1499.0,
      discountType = "PERCENT",
      discountValue = 40.0,
      couponCode = "",
      couponDiscountPercent = 0.0,
      validityDays = 180
    ),
    CourseEntity(
      id = "course_osssc_ri",
      categoryId = "OSSSC",
      title = "OSSSC RI, ARI, Amin & PEO Selection Pack",
      subtitle = "Odia Grammar, Arithmetic & Odisha GK",
      description = "Focused exam batch with Odia Byakarana mastery, arithmetic shortcuts, and full-length mock exams.",
      features = "Odia Grammar & English practice sets\nOdisha GK & Current Affairs updates\nFull mock exams with PDF scorecards\nDirect faculty doubt resolution",
      originalPrice = 999.0,
      discountType = "PERCENT",
      discountValue = 50.0,
      couponCode = "",
      couponDiscountPercent = 0.0,
      validityDays = 180
    ),
    CourseEntity(
      id = "course_ousssc_ja",
      categoryId = "OUSSSC",
      title = "OUSSSC & University Cadre Prep Course",
      subtitle = "Junior Assistant & State Sub-Ordinate Series",
      description = "Targeted practice sets, computer fundamentals, and live strategy sessions for OUSSSC exams.",
      features = "Full-length mock tests\nComputer & Reasoning drills\nDetailed step-by-step solutions\nProgress tracking across attempts",
      originalPrice = 899.0,
      discountType = "FLAT",
      discountValue = 300.0,
      couponCode = "",
      couponDiscountPercent = 0.0,
      validityDays = 180
    ),
    CourseEntity(
      id = "course_teaching_otet",
      categoryId = "TEACHING",
      title = "Teaching Exams Batch (OTET, OSSTET, RHT, JT)",
      subtitle = "Child Pedagogy, Subject Mastery & Mocks",
      description = "Complete preparation for Odisha elementary and secondary teacher recruitment with pedagogy and subject tests.",
      features = "CDP & Pedagogy deep-dive notes\nOTET / OSSTET / RHT mock series\nLive revision & Q&A classes\nDetailed scorecard PDF export",
      originalPrice = 1299.0,
      discountType = "PERCENT",
      discountValue = 45.0,
      couponCode = "",
      couponDiscountPercent = 0.0,
      validityDays = 240
    ),
    CourseEntity(
      id = "course_banking_rrb",
      categoryId = "BANKING",
      title = "IBPS RRB Clerk Mains & Banking Pack",
      subtitle = "Current Affairs, Quant, Reasoning & English",
      description = "High-scoring banking preparation including the full 100-MCQ Current Affairs mock series and sectional speed drills.",
      features = "100-MCQ Current Affairs mocks (Jul–Nov)\nSectional & full-length banking tests\nMath equations & shortcut explanations\nPDF scorecards & accuracy reports",
      originalPrice = 1199.0,
      discountType = "PERCENT",
      discountValue = 50.0,
      couponCode = "BANK10",
      couponDiscountPercent = 10.0,
      validityDays = 180
    )
  )

  companion object {
    val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE mock_tests ADD COLUMN marksPerCorrect REAL NOT NULL DEFAULT 1.0")
        db.execSQL("ALTER TABLE mock_tests ADD COLUMN marksPerWrong REAL NOT NULL DEFAULT 0.25")
        db.execSQL("ALTER TABLE mock_tests ADD COLUMN timingMode TEXT NOT NULL DEFAULT 'TOTAL'")
        db.execSQL("ALTER TABLE mock_tests ADD COLUMN sectionTimingsJson TEXT NOT NULL DEFAULT '{}'")
        db.execSQL("ALTER TABLE user_results ADD COLUMN marksPerCorrect REAL NOT NULL DEFAULT 1.0")
        db.execSQL("ALTER TABLE user_results ADD COLUMN marksPerWrong REAL NOT NULL DEFAULT 0.25")
      }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS courses (
            id TEXT NOT NULL PRIMARY KEY,
            categoryId TEXT NOT NULL,
            title TEXT NOT NULL,
            subtitle TEXT NOT NULL DEFAULT '',
            description TEXT NOT NULL DEFAULT '',
            features TEXT NOT NULL DEFAULT '',
            originalPrice REAL NOT NULL DEFAULT 0.0,
            discountType TEXT NOT NULL DEFAULT 'PERCENT',
            discountValue REAL NOT NULL DEFAULT 0.0,
            couponCode TEXT NOT NULL DEFAULT '',
            couponDiscountPercent REAL NOT NULL DEFAULT 0.0,
            validityDays INTEGER NOT NULL DEFAULT 180,
            isPublished INTEGER NOT NULL DEFAULT 1,
            updatedAt INTEGER NOT NULL DEFAULT 0
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_courses_categoryId ON courses(categoryId)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS course_orders (
            orderId TEXT NOT NULL PRIMARY KEY,
            courseId TEXT NOT NULL,
            courseTitle TEXT NOT NULL,
            categoryId TEXT NOT NULL,
            studentName TEXT NOT NULL,
            studentMobile TEXT NOT NULL,
            studentDistrict TEXT NOT NULL DEFAULT '',
            originalPrice REAL NOT NULL,
            discountAmount REAL NOT NULL,
            couponCode TEXT NOT NULL DEFAULT '',
            finalAmount REAL NOT NULL,
            paymentMethod TEXT NOT NULL DEFAULT 'UPI',
            utrReference TEXT NOT NULL DEFAULT '',
            status TEXT NOT NULL DEFAULT 'PENDING',
            developerNote TEXT NOT NULL DEFAULT '',
            validityDays INTEGER NOT NULL DEFAULT 180,
            createdAt INTEGER NOT NULL DEFAULT 0,
            reviewedAt INTEGER,
            expiresAt INTEGER
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_course_orders_courseId ON course_orders(courseId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_course_orders_studentMobile ON course_orders(studentMobile)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_course_orders_status ON course_orders(status)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS payment_settings (
            id INTEGER NOT NULL PRIMARY KEY,
            upiId TEXT NOT NULL DEFAULT '',
            payeeName TEXT NOT NULL DEFAULT 'H2S STUDY',
            supportContact TEXT NOT NULL DEFAULT '',
            paymentInstructions TEXT NOT NULL DEFAULT '',
            updatedAt INTEGER NOT NULL DEFAULT 0
          )
          """.trimIndent()
        )
      }
    }

    @Volatile
    private var INSTANCE: H2sRepository? = null

    fun getInstance(context: Context): H2sRepository {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: H2sRepository(context).also { INSTANCE = it }
      }
    }
  }
}
