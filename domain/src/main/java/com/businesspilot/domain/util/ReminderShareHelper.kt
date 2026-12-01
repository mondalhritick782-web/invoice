package com.businesspilot.domain.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object ReminderShareHelper {

    fun sanitizePhoneNumber(rawPhone: String?): String {
        if (rawPhone.isNullOrBlank()) return ""
        val digits = rawPhone.replace(Regex("[^0-9+]"), "")
        return digits.removePrefix("+")
    }

    fun buildWhatsAppUrlString(phoneNumber: String?, message: String): String {
        val cleanPhone = sanitizePhoneNumber(phoneNumber)
        val encodedMsg = try {
            URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        } catch (_: Exception) {
            message
        }
        return if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encodedMsg"
        } else {
            "https://wa.me/?text=$encodedMsg"
        }
    }

    fun buildWhatsAppUri(phoneNumber: String?, message: String): Uri {
        return Uri.parse(buildWhatsAppUrlString(phoneNumber, message))
    }

    fun sendViaEmail(context: Context, email: String, subject: String, body: String): Boolean {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return try {
            context.startActivity(Intent.createChooser(mailIntent, "Send Email"))
            true
        } catch (_: ActivityNotFoundException) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Send Email"))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun sendViaWhatsApp(context: Context, phoneNumber: String?, body: String): Boolean {
        val waUri = buildWhatsAppUri(phoneNumber, body)
        val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            setPackage("com.whatsapp")
        }
        return try {
            context.startActivity(waIntent)
            true
        } catch (_: Exception) {
            val genericWaIntent = Intent(Intent.ACTION_VIEW, waUri)
            try {
                context.startActivity(genericWaIntent)
                true
            } catch (_: Exception) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                try {
                    context.startActivity(Intent.createChooser(shareIntent, "Share Reminder"))
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    fun sendViaSms(context: Context, phoneNumber: String?, body: String): Boolean {
        val cleanPhone = sanitizePhoneNumber(phoneNumber)
        val smsUri = Uri.parse("smsto:$cleanPhone")
        val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", body)
        }
        return try {
            context.startActivity(smsIntent)
            true
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
            }
            try {
                context.startActivity(Intent.createChooser(shareIntent, "Send SMS"))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun copyToClipboard(context: Context, label: String = "Reminder Message", text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard?.setPrimaryClip(clip)
    }
}
