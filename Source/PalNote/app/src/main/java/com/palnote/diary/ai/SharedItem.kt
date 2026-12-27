package com.palnote.diary.ai

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import java.io.Serializable

/** Text or photos that another app shares with the diary. Links are kept as text, so that they survive turning the phone. */
data class SharedItem(val text: String?, val photoLinks: List<String>) : Serializable {
    val photos get() = photoLinks.map(Uri::parse)
}

/** Null when the app was opened in another way, or when nothing useful was shared. */
fun sharedItem(intent: Intent, context: Context): SharedItem? {
    val isShare = intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE
    // Opening the app again from the recent apps brings back the old intent.
    if (!isShare || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    if (intent.type?.startsWith("image/") == true) {
        val photos = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            else -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty().filterNotNull()
        }.filter { isFromOtherApp(it, context) }
        return if (photos.isEmpty()) null else SharedItem(text = null, photos.map { it.toString() })
    }
    val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()
    return if (text.isNullOrEmpty()) null else SharedItem(text, emptyList())
}

/** Another app must not use the diary to open files that only the diary may read. */
private fun isFromOtherApp(photo: Uri, context: Context) =
    photo.scheme == ContentResolver.SCHEME_CONTENT && photo.authority?.substringAfter('@')?.startsWith(context.packageName) == false
