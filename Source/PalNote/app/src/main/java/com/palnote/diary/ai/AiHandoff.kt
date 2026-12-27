package com.palnote.diary.ai

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.palnote.diary.MainActivity
import com.palnote.diary.R
import java.io.File

private const val PHOTO_TYPE = "image/jpeg"

/** An AI app that takes photos. [readsQuestion] is false when it takes only the photo, so the question is copied. */
class AiApp(val name: String, val readsQuestion: Boolean, val component: ComponentName)

/** ChatGPT and Gemini, if they are on the phone. On some phones Gemini is a part of the Google app. */
fun findAiApps(context: Context): List<AiApp> {
    val takers = context.packageManager.queryIntentActivities(Intent(Intent.ACTION_SEND).setType(PHOTO_TYPE), 0)
        .filter { it.activityInfo.exported }
        .map { it.activityInfo.run { ComponentName(packageName, name) } to it.loadLabel(context.packageManager).toString() }
    val chatGpt = takers.find { (app) -> app.packageName == "com.openai.chatgpt" }
    val gemini = takers.find { (app) -> app.packageName == "com.google.android.apps.bard" }
        ?: takers.find { (app, label) -> app.packageName == "com.google.android.googlequicksearchbox" && "Gemini" in label }
    return listOfNotNull(
        chatGpt?.let { AiApp("ChatGPT", readsQuestion = true, it.first) },
        gemini?.let { AiApp("Gemini", readsQuestion = false, it.first) },
    )
}

/** Sends the copy and the question to [app], or to an app that the user picks. False when no app can take them. */
fun send(context: Context, copy: File, question: String, app: AiApp?): Boolean {
    val link = linkTo(context, copy)
    val share = Intent(Intent.ACTION_SEND)
        .setType(PHOTO_TYPE)
        .putExtra(Intent.EXTRA_STREAM, link)
        .putExtra(Intent.EXTRA_TEXT, question)
        .setComponent(app?.component)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    share.clipData = ClipData.newRawUri(null, link)
    val start = if (app != null) {
        share.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
        Intent.createChooser(share, context.getString(R.string.another_app))
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
    }
    return try {
        context.startActivity(start)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

fun copyQuestion(context: Context, question: String) =
    clipboard(context).setPrimaryClip(ClipData.newPlainText(context.getString(R.string.your_question), question))

/** Read only when the user taps Paste. Null when there is no text. */
fun copiedText(context: Context): String? {
    val clip = clipboard(context).primaryClip ?: return null
    if (!clip.description.hasMimeType("text/*") && !clip.description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.ifEmpty { null }
}

private fun clipboard(context: Context) = context.getSystemService(ClipboardManager::class.java)
