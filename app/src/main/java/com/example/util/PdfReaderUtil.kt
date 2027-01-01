package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.ai.MAX_PDF_INLINE_BYTES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SelectedPdfMetadata(
  val uri: Uri,
  val displayName: String,
  val sizeBytes: Long,
  val pageCount: Int,
  val previewBitmap: Bitmap?,
  val bytes: ByteArray
) {
  val sizeLabel: String
    get() {
      val kb = sizeBytes / 1024.0
      return if (kb >= 1024.0) String.format("%.2f MB", kb / 1024.0) else String.format("%.0f KB", kb)
    }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is SelectedPdfMetadata) return false
    return uri == other.uri && sizeBytes == other.sizeBytes
  }

  override fun hashCode(): Int = 31 * uri.hashCode() + sizeBytes.hashCode()
}

/**
 * Reads a PDF selected via the zero-permission Android document picker (OpenDocument),
 * extracts page count and a thumbnail preview of page 1 using PdfRenderer, and loads raw bytes.
 */
object PdfReaderUtil {
  suspend fun loadPdfFromUri(context: Context, uri: Uri): Result<SelectedPdfMetadata> =
    withContext(Dispatchers.IO) {
      try {
        val resolver = context.contentResolver
        var displayName = "QuestionPaper.pdf"
        var reportedSize = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
          if (c.moveToFirst()) {
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
            if (sizeIdx >= 0 && !c.isNull(sizeIdx)) reportedSize = c.getLong(sizeIdx)
          }
        }

        if (reportedSize > MAX_PDF_INLINE_BYTES) {
          return@withContext Result.failure(
            IllegalArgumentException("PDF is too large (${String.format("%.1f", reportedSize / 1048576.0)} MB). Maximum supported size is 18 MB.")
          )
        }

        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
          ?: return@withContext Result.failure(IllegalStateException("Unable to read the selected PDF file."))

        if (bytes.isEmpty()) {
          return@withContext Result.failure(IllegalArgumentException("The selected PDF file is empty."))
        }
        if (bytes.size > MAX_PDF_INLINE_BYTES) {
          return@withContext Result.failure(
            IllegalArgumentException("PDF exceeds the 18 MB limit. Please upload a smaller PDF.")
          )
        }

        var pageCount = 0
        var preview: Bitmap? = null
        try {
          resolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
              pageCount = renderer.pageCount
              if (pageCount > 0) {
                renderer.openPage(0).use { page ->
                  val targetWidth = 360
                  val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                  val targetHeight = (page.height * scale).toInt().coerceIn(200, 520)
                  val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                  bmp.eraseColor(Color.WHITE)
                  page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  preview = bmp
                }
              }
            }
          }
        } catch (_: Exception) {
          // Preview thumbnail is optional; bytes remain valid for Gemini PDF ingestion
        }

        Result.success(
          SelectedPdfMetadata(
            uri = uri,
            displayName = displayName,
            sizeBytes = bytes.size.toLong(),
            pageCount = pageCount,
            previewBitmap = preview,
            bytes = bytes
          )
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
}
