package com.palnote.diary.editor

import android.content.ContentResolver
import android.database.SQLException
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palnote.diary.data.MAX_PHOTOS
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoException
import com.palnote.diary.media.PhotoProblem
import com.palnote.diary.media.capturedDay
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** At most this much typing can be lost. The requirement is 5 seconds. */
private const val SAVE_EVERY_MS = 1500L

data class PhotoNotAdded(val fileName: String, val problem: PhotoProblem)

/** The draft on the screen. It lives on when the phone is turned, and saves itself while the user writes. */
class EditorState(
    private val pages: PageStore,
    private val draftId: String,
    private val resolver: ContentResolver,
) : ViewModel() {

    val title = TextFieldState()
    val note = TextFieldState()

    /** Everything except [title] and [note]. Null until the draft is read. */
    var details by mutableStateOf<Memory?>(null)
        private set

    /** The draft is already in the diary or discarded, so there is nothing to write on. */
    var isGone by mutableStateOf(false)
        private set
    var isAddingPhotos by mutableStateOf(false)
        private set

    /** Photos that do not fit on this page. The user decides what happens to them. */
    var extraPhotos by mutableStateOf(emptyList<MediaFile>())
        private set
    private var photosBefore = emptyList<MediaFile>()

    /** The phone is full, so the last change is only on the screen. */
    var cannotSave by mutableStateOf(false)
        private set
    var notAdded by mutableStateOf(emptyList<PhotoNotAdded>())

    private var saved by mutableStateOf<Memory?>(null)
    private val saving = Mutex()
    private var isClosing = false

    val memory get() = details?.copy(title = title.text.toString(), note = note.text.toString())
    val isSaved get() = saved != null && saved == memory

    private val reading = viewModelScope.launch {
        val draft = pages.read(draftId)
        if (draft == null) {
            isGone = true
        } else {
            title.setTextAndPlaceCursorAtEnd(draft.title)
            note.setTextAndPlaceCursorAtEnd(draft.note)
            saved = draft
            details = draft
        }
    }

    init {
        viewModelScope.launch {
            snapshotFlow { memory }.conflate().collect {
                save()
                delay(SAVE_EVERY_MS)
            }
        }
    }

    fun change(change: (Memory) -> Memory) {
        details = details?.let(change)
    }

    fun saveNow() {
        viewModelScope.launch { save() }
    }

    /** Puts the page in the diary. */
    fun finish(onDone: (pageId: String) -> Unit) = closeAfter {
        val pageId = pages.publish(draftId)
        isGone = true
        onDone(pageId)
    }

    /** Keeps the draft for later, unless nothing was written. */
    fun leave(onLeft: () -> Unit) = closeAfter {
        if (memory?.isEmpty == true) {
            isGone = true
            pages.discardDraft(draftId)
        }
        onLeft()
    }

    private fun closeAfter(action: suspend () -> Unit) {
        if (isClosing) return
        isClosing = true
        viewModelScope.launch {
            reading.join()
            save()
            if (!cannotSave) cannotSave = !isStored(action)
            isClosing = false
        }
    }

    private suspend fun save() = saving.withLock {
        val current = memory
        if (current != null && current != saved && !isGone) {
            cannotSave = !isStored {
                pages.saveDraft(draftId, current)
                saved = current
            }
        }
    }

    /** False when the phone is full. */
    private suspend fun isStored(change: suspend () -> Unit) =
        try {
            change()
            true
        } catch (_: SQLException) {
            false
        }

    fun addPhotos(uris: List<Uri>, onAdded: () -> Unit) {
        viewModelScope.launch {
            isAddingPhotos = true
            val added = uris.mapNotNull { addPhoto(it) }
            onAdded()
            change { page ->
                val all = (page.photos + added).distinctBy { it.id }
                extraPhotos = all.drop(MAX_PHOTOS)
                photosBefore = page.photos
                val day = added.firstOrNull()?.capturedDay()
                val usePhotoDay = day != null && page.photos.isEmpty() && page.day == LocalDate.now()
                page.copy(photos = all.take(MAX_PHOTOS), day = if (usePhotoDay) day else page.day)
            }
            save()
            isAddingPhotos = false
        }
    }

    /** Takes back the photos that were just chosen, so that the user can choose fewer. */
    fun takeBackPhotos() {
        extraPhotos = emptyList()
        change { it.copy(photos = photosBefore) }
    }

    fun putExtraPhotosOnNewPages() {
        val rest = extraPhotos
        val pagesToAdd = rest.chunked(MAX_PHOTOS)
            .map { Memory(it.first().capturedDay() ?: LocalDate.now(), photos = it) }
        extraPhotos = emptyList()
        viewModelScope.launch {
            cannotSave = !isStored { pages.addPhotoPages(pagesToAdd) }
            if (cannotSave) extraPhotos = rest
        }
    }

    private suspend fun addPhoto(uri: Uri): MediaFile? =
        try {
            val stored = withContext(Dispatchers.IO) { open(uri).use { pages.photos.add(it) } }
            pages.keep(stored)
        } catch (e: PhotoException) {
            notAdded += PhotoNotAdded(fileName(uri), e.problem)
            null
        } catch (_: SQLException) {
            notAdded += PhotoNotAdded(fileName(uri), PhotoProblem.NO_SPACE)
            null
        }

    private fun open(uri: Uri) =
        try {
            resolver.openInputStream(uri) ?: throw PhotoException(PhotoProblem.UNREADABLE)
        } catch (e: IOException) {
            throw PhotoException(PhotoProblem.UNREADABLE, e)
        } catch (e: SecurityException) {
            throw PhotoException(PhotoProblem.UNREADABLE, e)
        }

    private suspend fun fileName(uri: Uri): String = withContext(Dispatchers.IO) {
        val name = try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: SecurityException) {
            null
        }
        name ?: uri.lastPathSegment.orEmpty()
    }
}
