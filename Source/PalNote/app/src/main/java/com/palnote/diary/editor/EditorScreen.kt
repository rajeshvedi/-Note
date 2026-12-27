package com.palnote.diary.editor

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.palnote.diary.R
import com.palnote.diary.book.PageDate
import com.palnote.diary.book.PageLabels
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MAX_PHOTOS
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.CropScreen
import com.palnote.diary.media.PhotoNotAdded
import com.palnote.diary.media.PhotoProblem
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoSources
import com.palnote.diary.media.PhotoView
import com.palnote.diary.media.deleteCameraPhoto
import com.palnote.diary.media.isFromCamera
import com.palnote.diary.media.rememberPhotoSources
import com.palnote.diary.media.tilts
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.writingLines

private const val LINES_TO_WRITE_ON = 8

/** The user writes on the page itself. [newPhotos] were chosen before the page was opened. */
@Composable
fun EditorScreen(
    draftId: String,
    pages: PageStore,
    reader: PhotoReader,
    newPhotos: List<Uri>,
    onPhotosTaken: () -> Unit,
    onOpenPhoto: (photoId: String, crop: Crop?) -> Unit,
    onDone: (pageId: String) -> Unit,
    onLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val editor = viewModel(key = draftId) { EditorState(pages, draftId, context.applicationContext.contentResolver) }
    val memory = editor.details
    var openDetail by rememberSaveable { mutableStateOf<Detail?>(null) }
    var isChoosingPhoto by rememberSaveable { mutableStateOf(false) }
    var hasNoApp by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()

    fun add(photos: List<Uri>) = editor.add(photos) {
        if (photos.any { isFromCamera(context, it) }) deleteCameraPhoto(context)
    }
    val sources = rememberPhotoSources(onPhotos = ::add, onNoApp = { hasNoApp = true })

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { editor.saveNow() }
    LaunchedEffect(editor.isGone) { if (editor.isGone) onLeft() }
    LaunchedEffect(memory != null, newPhotos) {
        if (memory != null && newPhotos.isNotEmpty()) {
            onPhotosTaken()
            add(newPhotos)
        }
    }
    BackHandler { editor.leave(onLeft) }

    val cropping = editor.cropping
    if (cropping != null && memory != null) {
        key(cropping.id) {
            CropScreen(cropping, memory.crops[cropping.id], reader, onDone = { editor.crop(cropping, it) }, onBack = editor::stopCrop, modifier)
        }
        return
    }

    BookPage(
        modifier.imePadding(),
        header = { EditorHeader(editor, onDone, onLeft) },
        footer = { DetailsBar(onOpen = { openDetail = it }) },
        scroll = scroll,
    ) {
        if (memory != null) {
            PaperField(editor.title, stringResource(R.string.title_hint), MaterialTheme.typography.headlineMedium)
            EditorPhotos(memory, editor, reader, onOpenPhoto, onAdd = { isChoosingPhoto = true })
            NoteField(editor, scroll, startHere = memory.photos.isEmpty() && newPhotos.isEmpty())
            PageLabels(memory)
            PageDate(
                memory.day,
                Modifier.fillMaxWidth().clickable(role = Role.Button) { openDetail = Detail.Date }.heightIn(min = 48.dp).wrapContentHeight(),
            )
        }
    }

    if (memory != null) openDetail?.let { detail ->
        DetailDialog(detail, memory, pages, onChange = { new -> editor.change { new } }, onClose = { openDetail = null })
    }
    if (isChoosingPhoto) WriteMenu(sources, onDismiss = { isChoosingPhoto = false })
    if (hasNoApp) NoAppDialog { hasNoApp = false }
    PhotoMessages(editor, sources)
}

@Composable
private fun EditorHeader(editor: EditorState, onDone: (String) -> Unit, onLeft: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconAction(R.drawable.ic_previous, stringResource(R.string.back), { editor.leave(onLeft) })
        val status = when {
            editor.cannotSave -> stringResource(R.string.not_saved)
            editor.isAddingPhotos -> stringResource(R.string.adding_photo)
            editor.memory?.isEmpty == true -> stringResource(R.string.write_something)
            editor.isSaved -> stringResource(R.string.draft_saved)
            else -> ""
        }
        Text(
            status,
            Modifier.weight(1f).padding(horizontal = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = LocalDiaryColors.current.run { if (editor.cannotSave) error else quiet },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
        )
        MainButton(
            stringResource(R.string.done),
            { editor.finish(onDone) },
            enabled = editor.memory?.isEmpty == false && !editor.isAddingPhotos,
        )
    }

@Composable
private fun EditorPhotos(
    memory: Memory,
    editor: EditorState,
    reader: PhotoReader,
    onOpenPhoto: (photoId: String, crop: Crop?) -> Unit,
    onAdd: () -> Unit,
) = Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val tilts = tilts(memory.photos.map { it.id })
    memory.photos.forEachIndexed { index, photo ->
        val crop = memory.crops[photo.id]
        PhotoView(
            photo,
            crop,
            tilts[index],
            reader,
            onOpen = { onOpenPhoto(photo.id, crop) },
            maxHeight = if (memory.photos.size > 1) 220.dp else 440.dp,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RaisedButton(stringResource(R.string.crop), { editor.startCrop(photo) }, icon = R.drawable.ic_crop)
            RaisedButton(
                stringResource(R.string.remove_photo),
                { editor.change { it.copy(photos = it.photos - photo, crops = it.crops - photo.id) } },
                icon = R.drawable.ic_close,
            )
            if (index > 0) {
                RaisedButton(
                    stringResource(R.string.use_as_cover),
                    { editor.change { it.copy(photos = it.photos.reversed()) } },
                    icon = R.drawable.ic_swap,
                )
            }
        }
    }
    if (memory.photos.size < MAX_PHOTOS) {
        RaisedButton(stringResource(R.string.add_photo), onAdd, icon = R.drawable.ic_gallery, enabled = !editor.isAddingPhotos)
    }
}

@Composable
private fun NoteField(editor: EditorState, scroll: ScrollState, startHere: Boolean) {
    val style = MaterialTheme.typography.headlineSmall
    val focus = remember { FocusRequester() }
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    PaperField(
        editor.note,
        stringResource(R.string.note_hint),
        style,
        Modifier.writingLines(style).focusRequester(focus),
        TextFieldLineLimits.MultiLine(minHeightInLines = LINES_TO_WRITE_ON),
    )
    // A memory in words opens with the keyboard, once.
    LaunchedEffect(Unit) {
        if (startHere && !hasStarted && editor.note.text.isEmpty()) {
            focus.requestFocus()
            // Focus moves the whole field into view, but the page starts with its title.
            withFrameNanos {}
            scroll.scrollTo(0)
        }
        hasStarted = true
    }
}

@Composable
private fun PhotoMessages(editor: EditorState, sources: PhotoSources) {
    if (editor.notAdded.isNotEmpty()) {
        PhotosNotAddedDialog(editor.notAdded) { editor.notAdded = emptyList() }
    } else if (editor.extraPhotos.isNotEmpty()) {
        PaperDialog(
            title = stringResource(R.string.photo_limit_title),
            text = "",
            onDismiss = {},
            confirm = stringResource(R.string.rest_on_new_pages),
            onConfirm = editor::putExtraPhotosOnNewPages,
            dismiss = stringResource(R.string.choose_again),
            onSecond = {
                editor.takeBackPhotos()
                sources.gallery()
            },
        )
    }
}

@Composable
fun PhotosNotAddedDialog(notAdded: List<PhotoNotAdded>, onClose: () -> Unit) = PaperDialog(
    title = stringResource(R.string.photos_not_added),
    text = notAdded.map { stringResource(it.problem.message, it.fileName) }.joinToString("\n\n"),
    onDismiss = onClose,
    confirm = stringResource(R.string.ok),
    onConfirm = onClose,
    dismiss = null,
)

@Composable
fun NoAppDialog(onClose: () -> Unit) = PaperDialog(
    title = stringResource(R.string.add_photo),
    text = stringResource(R.string.no_app_for_photo),
    onDismiss = onClose,
    confirm = stringResource(R.string.ok),
    onConfirm = onClose,
    dismiss = null,
)

private val PhotoProblem.message
    get() = when (this) {
        PhotoProblem.TOO_LARGE -> R.string.photo_too_large
        PhotoProblem.NOT_A_PHOTO -> R.string.photo_not_a_photo
        PhotoProblem.NO_SPACE -> R.string.photo_no_space
        PhotoProblem.UNREADABLE -> R.string.photo_unreadable
    }
