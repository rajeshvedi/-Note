package com.palnote.diary.ai

import android.content.ContentResolver
import android.database.SQLException
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.book.ContentsScreen
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.MAX_PHOTOS
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.data.PendingQuestion
import com.palnote.diary.editor.PhotosNotAddedDialog
import com.palnote.diary.media.PREVIEW_SIZE
import com.palnote.diary.media.PhotoException
import com.palnote.diary.media.PhotoNotAdded
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.addPhotos
import com.palnote.diary.media.capturedDay
import com.palnote.diary.media.openPhoto
import com.palnote.diary.media.readUpright
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.raised
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where a shared item went. */
class SharedActions(
    /** A page of the diary has it now. */
    val onAdded: (pageId: String) -> Unit,
    /** An answer still has to be checked by the user. */
    val onAnswer: (AnswerDraft) -> Unit,
    /** The user goes on writing on a new page. */
    val onNewPage: (SharedItem) -> Unit,
    val onClose: () -> Unit,
)

/** The user chooses the page for what another app shared. [hasDraft] is true when a memory is still unfinished. */
@Composable
fun SharedScreen(
    item: SharedItem,
    hasDraft: Boolean,
    pages: PageStore,
    reader: PhotoReader,
    actions: SharedActions,
    modifier: Modifier = Modifier,
) {
    val adder = rememberAdder(pages)
    val pending by produceState<PendingQuestion?>(null, item) { value = if (item.text == null) null else pages.pendingQuestion() }
    var isAnswer by rememberSaveable { mutableStateOf(false) }
    var isChoosingPage by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pending) { if (pending != null) isAnswer = true }

    fun answerFor(pageId: String?, answerId: String?) =
        actions.onAnswer(AnswerDraft(pageId, answerId, item.text, CaptureMethod.Share))

    if (isChoosingPage) {
        BackHandler { isChoosingPage = false }
        ContentsScreen(
            pages,
            reader,
            onOpen = { pageId, _ ->
                if (isAnswer) answerFor(pageId, answerId = null) else adder.addTo(pageId, item, actions.onAdded)
            },
            modifier,
            heading = { PageHeading({ isChoosingPage = false }) },
        )
    } else {
        BackHandler(onBack = actions.onClose)
        BookPage(modifier, header = { PageHeading(actions.onClose) }) {
            PageTitle(stringResource(R.string.put_in_diary))
            SharedContent(item)
            Column(Modifier.padding(4.dp, 14.dp), Arrangement.spacedBy(14.dp)) {
                pending?.let { question ->
                    MainButton(stringResource(R.string.answer_to, question.text), { answerFor(question.pageId, question.answerId) }, Modifier.fillMaxWidth())
                }
                if (item.text != null) WhoseWords(isAnswer) { isAnswer = it }
                RaisedButton(
                    stringResource(R.string.on_new_page),
                    {
                        when {
                            isAnswer -> answerFor(pageId = null, answerId = null)
                            hasDraft -> adder.addToNewPages(item, isAnswer = false, actions.onAdded)
                            else -> actions.onNewPage(item)
                        }
                    },
                    Modifier.fillMaxWidth(),
                    R.drawable.ic_write,
                    enabled = !adder.isBusy,
                )
                RaisedButton(
                    stringResource(R.string.on_existing_page),
                    { isChoosingPage = true },
                    Modifier.fillMaxWidth(),
                    R.drawable.ic_contents,
                    enabled = !adder.isBusy,
                )
            }
        }
    }
    AdderMessages(adder)
}

/** While the diary is locked, only the shared item is shown. It can go on a new page without unlocking. */
@Composable
fun LockedSharedScreen(item: SharedItem, pages: PageStore, onUnlock: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val adder = rememberAdder(pages)
    var isAnswer by rememberSaveable { mutableStateOf(false) }
    var isAdded by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    BookPage(modifier, header = { PageHeading(onClose) }) {
        PageTitle(stringResource(if (isAdded) R.string.added_to_diary else R.string.put_in_diary))
        SharedContent(item)
        Column(Modifier.padding(4.dp, 14.dp), Arrangement.spacedBy(14.dp)) {
            if (isAdded) {
                MainButton(stringResource(R.string.done), onClose, Modifier.fillMaxWidth())
            } else {
                if (item.text != null) WhoseWords(isAnswer) { isAnswer = it }
                MainButton(
                    stringResource(R.string.on_new_page),
                    { adder.addToNewPages(item, isAnswer) { isAdded = true } },
                    Modifier.fillMaxWidth(),
                    enabled = !adder.isBusy,
                )
                RaisedButton(stringResource(R.string.unlock_for_page), onUnlock, Modifier.fillMaxWidth(), R.drawable.ic_lock, enabled = !adder.isBusy)
            }
        }
    }
    AdderMessages(adder)
}

@Composable
private fun WhoseWords(isAnswer: Boolean, onChoose: (Boolean) -> Unit) =
    Column(Modifier.selectableGroup(), Arrangement.spacedBy(14.dp)) {
        ChoiceButton(stringResource(R.string.my_own_words), !isAnswer, Role.RadioButton, { onChoose(false) }, Modifier.fillMaxWidth())
        ChoiceButton(stringResource(R.string.ai_answer), isAnswer, Role.RadioButton, { onChoose(true) }, Modifier.fillMaxWidth())
    }

@Composable
private fun SharedContent(item: SharedItem) {
    if (item.text != null) {
        Text(
            item.text,
            Modifier.padding(4.dp).fillMaxWidth().raised().padding(14.dp),
            maxLines = 12,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }
    val context = LocalContext.current
    val first by produceState<Bitmap?>(null, item) {
        value = withContext(Dispatchers.IO) {
            try {
                readUpright({ openPhoto(item.photos.first(), context.contentResolver) }, PREVIEW_SIZE)
            } catch (_: PhotoException) {
                null
            }
        }
    }
    // The place is kept free, so that no button moves when the photo appears.
    Box(Modifier.fillMaxWidth().height(240.dp).padding(4.dp), Alignment.Center) {
        first?.let { Image(it.asImageBitmap(), stringResource(R.string.photo), Modifier.fillMaxSize()) }
    }
    Text(pluralStringResource(R.plurals.photos_shared, item.photos.size, item.photos.size), style = MaterialTheme.typography.bodyLarge)
}

/** Copies a shared item into the diary, and says what went wrong. */
private class Adder(private val pages: PageStore, private val resolver: ContentResolver, private val scope: CoroutineScope) {

    var isBusy by mutableStateOf(false)
        private set
    var notAdded by mutableStateOf(emptyList<PhotoNotAdded>())
        private set
    var problem by mutableStateOf<Int?>(null)
        private set
    private var afterMessage = {}

    fun addToNewPages(item: SharedItem, isAnswer: Boolean, onAdded: (pageId: String) -> Unit) = add(onAdded) {
        val today = LocalDate.now()
        if (item.text == null) {
            addPhotos(item.photos, resolver, pages) { notAdded += it }
                .chunked(MAX_PHOTOS)
                .map { pages.addPage(Memory(it.first().capturedDay() ?: today, photos = it)) }
                .firstOrNull()
        } else if (isAnswer) {
            pages.saveAnswer(pageId = null, answerId = null, item.text, CaptureMethod.Share)
        } else {
            pages.addPage(Memory(today, note = item.text))
        }
    }

    fun addTo(pageId: String, item: SharedItem, onAdded: (pageId: String) -> Unit) = add(onAdded) {
        val memory = pages.read(pageId) ?: return@add null
        if (memory.photos.size + item.photos.size > MAX_PHOTOS) {
            problem = R.string.page_is_full
            return@add null
        }
        val photos = addPhotos(item.photos, resolver, pages) { notAdded += it }
        val note = listOfNotNull(memory.note.ifBlank { null }, item.text).joinToString("\n\n")
        pages.change(pageId, memory.copy(note = note, photos = (memory.photos + photos).distinctBy { it.id }))
        pageId.takeIf { photos.isNotEmpty() || item.text != null }
    }

    fun closeMessage() {
        notAdded = emptyList()
        problem = null
        afterMessage()
        afterMessage = {}
    }

    /** The user reads a message first, and is then brought to the page. */
    private fun add(onAdded: (String) -> Unit, action: suspend () -> String?) {
        if (isBusy) return
        isBusy = true
        scope.launch {
            val pageId = try {
                action()
            } catch (_: SQLException) {
                problem = R.string.not_saved
                null
            }
            isBusy = false
            if (pageId != null) if (notAdded.isEmpty()) onAdded(pageId) else afterMessage = { onAdded(pageId) }
        }
    }
}

@Composable
private fun rememberAdder(pages: PageStore): Adder {
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    return remember(pages) { Adder(pages, resolver, scope) }
}

@Composable
private fun AdderMessages(adder: Adder) {
    if (adder.notAdded.isNotEmpty()) PhotosNotAddedDialog(adder.notAdded, adder::closeMessage)
    adder.problem?.let {
        PaperDialog(
            title = stringResource(R.string.not_added),
            text = stringResource(it),
            onDismiss = adder::closeMessage,
            confirm = stringResource(R.string.ok),
            onConfirm = adder::closeMessage,
            dismiss = null,
        )
    }
}
