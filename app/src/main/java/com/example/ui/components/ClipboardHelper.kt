package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * Synchronous plain-text clipboard write helper replacing deprecated Compose LocalClipboardManager.
 */
fun copyPlainTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
