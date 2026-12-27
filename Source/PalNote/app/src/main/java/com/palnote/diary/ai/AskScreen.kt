package com.palnote.diary.ai

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PREVIEW_SIZE
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.SmallPhoto
import com.palnote.diary.media.readUpright
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.pressedIn
import com.palnote.diary.ui.raised
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The user writes a question about a photo, sees exactly what will be sent, and chooses the AI app. */
@Composable
fun AskScreen(
    pageId: String,
    pages: PageStore,
    reader: PhotoReader,
    onWriteNote: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val question = rememberTextFieldState()
    val memory by produceState<Memory?>(null, pageId) { value = pages.read(pageId) }
    val photos = memory?.photos.orEmpty()
    val crops = memory?.crops.orEmpty()
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    var copyName by rememberSaveable { mutableStateOf<String?>(null) }
    var isPreparing by remember { mutableStateOf(false) }
    var cannotSend by rememberSaveable { mutableStateOf(false) }
    val copy = copyName?.let { cleanCopy(context, it) }?.takeIf { it.exists() }
    val request = stringResource(R.string.short_answer_request)
    val sent = "${question.text.trim()}\n\n$request"

    fun prepare(photo: MediaFile) = scope.launch {
        isPreparing = true
        copyName = withContext(Dispatchers.IO) { makeCopyOrNull { makeCleanCopy(context, photo, crops[photo.id], reader) } }?.name
        cannotSend = copyName == null
        isPreparing = false
    }

    fun sendTo(app: AiApp?) {
        val photo = photos.getOrNull(chosen)
        if (copy == null || photo == null) return
        scope.launch {
            // Remembered first, because the diary may lock itself as soon as the other app opens.
            val answerId = pages.ask(pageId, photo.id, question.text.trim().toString(), app?.name)
            if (app?.readsQuestion == false) copyQuestion(context, sent)
            if (send(context, copy, sent, app)) {
                onClose()
            } else {
                pages.deleteAnswer(pageId, answerId)
                cannotSend = true
            }
        }
    }

    val back = { if (copy != null) copyName = null else onClose() }
    BackHandler(onBack = back)
    if (copy == null) {
        BookPage(
            modifier.imePadding(),
            header = { PageHeading(back) },
            footer = {
                MainButton(
                    stringResource(R.string.next),
                    { prepare(photos[chosen]) },
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    enabled = question.text.isNotBlank() && photos.isNotEmpty() && !isPreparing,
                )
            },
        ) {
            PageTitle(stringResource(R.string.ask_ai))
            if (photos.size > 1) ChoosePhoto(photos, crops, chosen, reader) { chosen = it }
            Column(Modifier.padding(4.dp).fillMaxWidth().pressedIn().padding(14.dp)) {
                PaperField(
                    question,
                    stringResource(R.string.your_question),
                    MaterialTheme.typography.headlineSmall,
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
                )
            }
        }
    } else {
        val apps = remember { findAiApps(context) }
        BookPage(modifier, header = { PageHeading(back) }, scrollKey = "check") {
            PageTitle(stringResource(R.string.check_before_sending))
            CopyOfPhoto(copy)
            Text(sent, Modifier.padding(4.dp).fillMaxWidth().raised().padding(14.dp), style = MaterialTheme.typography.bodyLarge)
            Column(Modifier.padding(vertical = 14.dp), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.what_is_sent), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.ai_terms), color = LocalDiaryColors.current.quiet, style = MaterialTheme.typography.bodyLarge)
                if (apps.any { !it.readsQuestion }) {
                    Text(stringResource(R.string.question_is_copied), color = LocalDiaryColors.current.quiet, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Column(Modifier.padding(4.dp), Arrangement.spacedBy(14.dp)) {
                for (app in apps) MainButton(stringResource(R.string.send_to, app.name), { sendTo(app) }, Modifier.fillMaxWidth())
                if (apps.isEmpty()) {
                    MainButton(stringResource(R.string.choose_ai_app), { sendTo(null) }, Modifier.fillMaxWidth())
                } else {
                    RaisedButton(stringResource(R.string.another_app), { sendTo(null) }, Modifier.fillMaxWidth())
                }
                RaisedButton(stringResource(R.string.copy_question), { copyQuestion(context, sent) }, Modifier.fillMaxWidth())
                RaisedButton(stringResource(R.string.cancel), onClose, Modifier.fillMaxWidth())
            }
        }
    }
    if (cannotSend) {
        PaperDialog(
            title = stringResource(R.string.not_sent),
            text = stringResource(R.string.not_sent_text),
            onDismiss = { cannotSend = false },
            confirm = stringResource(R.string.write_note),
            onConfirm = onWriteNote,
        )
    }
}

private fun makeCopyOrNull(make: () -> File): File? =
    try {
        make()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    }

@Composable
private fun ChoosePhoto(
    photos: List<MediaFile>,
    crops: Map<String, Crop>,
    chosen: Int,
    reader: PhotoReader,
    onChoose: (Int) -> Unit,
) {
    val colors = LocalDiaryColors.current
    val description = stringResource(R.string.photo)
    Text(stringResource(R.string.choose_photo), style = MaterialTheme.typography.titleMedium)
    Row(Modifier.padding(4.dp, 8.dp, 4.dp, 14.dp).selectableGroup(), Arrangement.spacedBy(14.dp)) {
        photos.forEachIndexed { index, photo ->
            val isChosen = index == chosen
            Column(
                Modifier
                    .weight(1f)
                    .then(if (isChosen) Modifier.pressedIn() else Modifier.raised())
                    .selectable(isChosen, role = Role.RadioButton) { onChoose(index) }
                    .semantics { contentDescription = "$description ${index + 1}" }
                    .padding(8.dp),
            ) {
                SmallPhoto(photo.path, reader, Modifier.fillMaxWidth().aspectRatio(1.3f), crops[photo.id])
                Text(if (isChosen) "✓ ${index + 1}" else "${index + 1}", color = if (isChosen) colors.primary else colors.ink, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** What the AI app gets, read from the very file that is sent. */
@Composable
private fun CopyOfPhoto(copy: File) {
    val bitmap by produceState<Bitmap?>(null, copy) {
        value = withContext(Dispatchers.IO) { readUpright({ copy.inputStream() }, PREVIEW_SIZE) }
    }
    // The place is kept free, so that no button moves when the photo appears.
    Box(Modifier.fillMaxWidth().height(240.dp).padding(bottom = 14.dp), Alignment.Center) {
        bitmap?.let { Image(it.asImageBitmap(), stringResource(R.string.photo), Modifier.fillMaxSize()) }
    }
}
