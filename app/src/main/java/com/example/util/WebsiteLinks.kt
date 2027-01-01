package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R

/**
 * Shared helper for opening, copying, and sharing the official H2S STUDY web portal link.
 */
object WebsiteLinks {
  fun getWebsiteUrl(context: Context): String = context.getString(R.string.official_website_url)

  fun openInBrowser(
    context: Context,
    url: String = getWebsiteUrl(context),
    onShowToast: (String) -> Unit
  ) {
    try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      copyToClipboard(
        context = context,
        label = context.getString(R.string.website_link_label),
        text = url,
        onShowToast = onShowToast
      )
      onShowToast(context.getString(R.string.website_open_fallback_toast, url))
    }
  }

  fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    onShowToast: (String) -> Unit
  ) {
    try {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
      clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
      onShowToast(context.getString(R.string.link_copied_toast, label))
    } catch (_: Exception) {
      onShowToast(text)
    }
  }

  fun shareUrl(
    context: Context,
    url: String = getWebsiteUrl(context),
    onShowToast: (String) -> Unit
  ) {
    try {
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.website_share_subject))
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.website_share_message, url))
      }
      val chooser = Intent.createChooser(shareIntent, context.getString(R.string.website_share_chooser))
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
    } catch (_: Exception) {
      copyToClipboard(
        context = context,
        label = context.getString(R.string.website_link_label),
        text = url,
        onShowToast = onShowToast
      )
    }
  }
}
