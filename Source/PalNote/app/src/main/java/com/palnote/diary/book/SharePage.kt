package com.palnote.diary.book

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.palnote.diary.MainActivity
import com.palnote.diary.R
import com.palnote.diary.ai.linkTo
import com.palnote.diary.ai.makeCleanCopies
import com.palnote.diary.ai.makeCopyOrNull
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lets the user pick an app that gets the photos and words of [memory], signed by [owner]. Questions, answers, tags and
 * the date stay in the diary. False when a photo cannot be read.
 */
suspend fun sharePage(context: Context, memory: Memory, owner: String?, reader: PhotoReader): Boolean {
    val copies = withContext(Dispatchers.IO) { makeCopyOrNull { makeCleanCopies(context, memory.photos, memory.crops, reader) } } ?: return false
    val chooser = Intent.createChooser(shareIntent(context, copies, sharedText(memory, owner, context.getString(R.string.regards))), context.getString(R.string.share_page))
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
    context.startActivity(chooser)
    return true
}

/** Without a name there is nobody to sign, so the footer is left out. */
fun sharedText(memory: Memory, owner: String?, regards: String): String =
    listOfNotNull(memory.title, memory.note, owner?.takeIf { it.isNotBlank() }?.let { "$regards\n${it.trim()}" })
        .filter { it.isNotBlank() }
        .joinToString("\n\n") { it.trim() }

private fun shareIntent(context: Context, copies: List<File>, text: String): Intent {
    val links = copies.map { linkTo(context, it) }
    val share = when (links.size) {
        0 -> Intent(Intent.ACTION_SEND).setType("text/plain")
        1 -> Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, links.single())
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/jpeg").putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(links))
    }
    if (links.isNotEmpty()) {
        share.clipData = ClipData.newRawUri(null, links.first()).apply { links.drop(1).forEach { addItem(ClipData.Item(it)) } }
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return if (text.isEmpty()) share else share.putExtra(Intent.EXTRA_TEXT, text)
}
