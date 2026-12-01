package com.businesspilot.feature.invoices.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

data class PickedContact(
    val name: String,
    val phoneNumber: String
)

fun normalizePickedPhoneNumber(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    if (trimmed.isEmpty()) return ""
    val hasPlus = trimmed.startsWith("+")
    val digitsOnly = trimmed.filter { it.isDigit() }
    return if (hasPlus) "+$digitsOnly" else digitsOnly
}

@Composable
fun rememberContactPickerLauncher(
    onContactPicked: (PickedContact) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            if (uri != null) {
                try {
                    val cursor = context.contentResolver.query(
                        uri,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        null
                    )
                    cursor?.use { c ->
                        if (c.moveToFirst()) {
                            val nameIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                            val name = if (nameIndex >= 0) c.getString(nameIndex) ?: "" else ""
                            val rawPhone = if (numberIndex >= 0) c.getString(numberIndex) ?: "" else ""
                            val normalizedPhone = normalizePickedPhoneNumber(rawPhone)

                            onContactPicked(PickedContact(name = name, phoneNumber = normalizedPhone))
                        } else {
                            onError("Unable to open contacts")
                        }
                    } ?: onError("Unable to open contacts")
                } catch (e: Exception) {
                    onError("Unable to open contacts")
                }
            } else {
                onError("Unable to open contacts")
            }
        }
    }

    return {
        try {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            onError("Unable to open contacts")
        } catch (e: Exception) {
            onError("Unable to open contacts")
        }
    }
}
