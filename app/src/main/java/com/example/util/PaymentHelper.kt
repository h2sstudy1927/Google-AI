package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Helper for real UPI deep-link payments, INR currency formatting, and strict input validation.
 * Zero hardcoded merchant UPI IDs — always uses the Developer's configured UPI ID.
 */
object PaymentHelper {

  private val UPI_ID_REGEX = Regex("^[a-zA-Z0-9._\\-]{2,256}@[a-zA-Z]{2,64}$")
  private val UTR_REGEX = Regex("^[a-zA-Z0-9]{6,24}$")

  fun isValidUpiId(upiId: String): Boolean = UPI_ID_REGEX.matches(upiId.trim())

  fun isValidUtr(utr: String): Boolean = UTR_REGEX.matches(utr.trim())

  fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    formatter.minimumFractionDigits = 0
    return formatter.format(amount)
  }

  fun formatDate(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ROOT).format(Date(timestampMs))
  }

  fun formatDateShort(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy", Locale.ROOT).format(Date(timestampMs))
  }

  /**
   * Builds a strictly validated upi://pay URI with URL-encoded parameters.
   * Returns null if merchant UPI ID is missing/invalid or amount is non-positive.
   */
  fun buildUpiPaymentUri(
    upiId: String,
    payeeName: String,
    amount: Double,
    transactionNote: String,
    orderId: String
  ): Uri? {
    val cleanUpi = upiId.trim()
    if (!isValidUpiId(cleanUpi) || amount <= 0.0) return null
    val formattedAmt = String.format(Locale.US, "%.2f", amount)
    val safeName = payeeName.trim().ifBlank { "H2S STUDY" }.take(60)
    val safeNote = transactionNote.trim().ifBlank { "Course Purchase" }.take(80)

    return Uri.Builder()
      .scheme("upi")
      .authority("pay")
      .appendQueryParameter("pa", cleanUpi)
      .appendQueryParameter("pn", safeName)
      .appendQueryParameter("tr", orderId.take(35))
      .appendQueryParameter("tn", safeNote)
      .appendQueryParameter("am", formattedAmt)
      .appendQueryParameter("cu", "INR")
      .build()
  }

  data class UpiAppOption(
    val id: String,
    val label: String,
    val packageName: String?
  )

  val SUPPORTED_UPI_APPS: List<UpiAppOption> = listOf(
    UpiAppOption("phonepe", "PhonePe", "com.phonepe.app"),
    UpiAppOption("gpay", "Google Pay", "com.google.android.apps.nbu.paisa.user"),
    UpiAppOption("paytm", "Paytm", "net.one97.paytm"),
    UpiAppOption("bhim", "BHIM", "in.org.npci.upiapp"),
    UpiAppOption("amazon", "Amazon Pay", "in.amazon.mShop.android.shopping"),
    UpiAppOption("any", "Any UPI App", null)
  )

  /**
   * Launches a specific installed UPI app by package (PhonePe, GPay, Paytm, BHIM, Amazon Pay)
   * or opens the system chooser for "Any UPI App". Falls back to the generic chooser if the
   * targeted app isn't installed.
   */
  fun launchUpiApp(
    context: Context,
    upiId: String,
    payeeName: String,
    amount: Double,
    transactionNote: String,
    orderId: String,
    appOption: UpiAppOption? = null
  ): Result<Unit> {
    val uri = buildUpiPaymentUri(upiId, payeeName, amount, transactionNote, orderId)
      ?: return Result.failure(IllegalArgumentException("Invalid UPI ID or payment amount."))
    val targetPkg = appOption?.packageName
    if (!targetPkg.isNullOrBlank()) {
      val targetedIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage(targetPkg)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(targetedIntent)
        return Result.success(Unit)
      } catch (_: Exception) {
        // Targeted app not installed — report clearly so student can scan QR or pick another app
        return Result.failure(
          IllegalStateException("${appOption.label} is not installed on this device. Try another UPI app or scan the QR code below.")
        )
      }
    }
    return try {
      val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      val chooser = Intent.createChooser(intent, "Pay ${formatInr(amount)} via UPI").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      Result.success(Unit)
    } catch (_: Exception) {
      Result.failure(
        IllegalStateException("No UPI app opened automatically. Please scan the QR code below or pay manually to $upiId.")
      )
    }
  }
}
