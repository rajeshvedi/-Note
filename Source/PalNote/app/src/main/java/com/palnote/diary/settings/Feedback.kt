package com.palnote.diary.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.palnote.diary.BuildConfig
import com.palnote.diary.R

const val DEVELOPER = "Rajesh Chaturvedi"
const val DEVELOPER_MAIL = "Rajesh.Vedi@gmail.com"

/**
 * Opens a new mail to the developer in the user's own mail app. Its last line names the versions of the app and the phone,
 * and the user can delete it. Without a mail app the address is copied, and the result is false.
 */
fun writeFeedback(context: Context): Boolean {
    val subject = context.getString(R.string.feedback_subject)
    val phone = "${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)} ${Build.MODEL}"
    val text = "${context.getString(R.string.feedback_question)}\n\n\n\nपलNote ${BuildConfig.VERSION_NAME}, $phone, Android ${Build.VERSION.RELEASE}"
    val mail = Uri.parse("mailto:$DEVELOPER_MAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(text)}")
    return try {
        context.startActivity(Intent(Intent.ACTION_SENDTO, mail))
        true
    } catch (_: ActivityNotFoundException) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(subject, DEVELOPER_MAIL))
        false
    }
}
