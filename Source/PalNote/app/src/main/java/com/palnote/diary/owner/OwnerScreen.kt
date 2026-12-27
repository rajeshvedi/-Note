package com.palnote.diary.owner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Gender
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Owner
import com.palnote.diary.data.PageStore
import com.palnote.diary.editor.NoAppDialog
import com.palnote.diary.editor.WriteMenu
import com.palnote.diary.media.PhotoException
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.SmallPhoto
import com.palnote.diary.media.deleteCameraPhoto
import com.palnote.diary.media.isFromCamera
import com.palnote.diary.media.readUpright
import com.palnote.diary.media.rememberPhotoSources
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.DateDialog
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.pressedIn
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LONGEST_SIDE = 1600

/** What is on the page "This diary belongs to". It is saved when the user leaves the page. */
class OwnerDraft(name: String = "", birthday: LocalDate? = null, gender: Gender? = null, photoId: String? = null, isRead: Boolean = false) {
    val name = TextFieldState(name)
    var birthday by mutableStateOf(birthday)
    var gender by mutableStateOf(gender)
    var photoId by mutableStateOf(photoId)
    var isRead by mutableStateOf(isRead)
        private set

    val owner get() = Owner(name.text.toString(), birthday, gender, photoId)

    fun read(owner: Owner) {
        name.setTextAndPlaceCursorAtEnd(owner.name.orEmpty())
        birthday = owner.birthday
        gender = owner.gender
        photoId = owner.photoId
        isRead = true
    }

    companion object {
        val Saver: Saver<OwnerDraft, *> = listSaver<OwnerDraft, String?>(
            save = { it.owner.run { listOf(name, birthday?.toString(), gender?.name, photoId, it.isRead.toString()) } },
            restore = { (name, birthday, gender, photoId, isRead) ->
                OwnerDraft(name.orEmpty(), birthday?.let(LocalDate::parse), gender?.let(Gender::valueOf), photoId, isRead.toBoolean())
            },
        )
    }
}

@Composable
fun rememberOwnerDraft(pages: PageStore): OwnerDraft {
    val draft = rememberSaveable(saver = OwnerDraft.Saver) { OwnerDraft() }
    LaunchedEffect(draft) { if (!draft.isRead) draft.read(pages.owner().first()) }
    return draft
}

/** The owner's details, opened from Settings. */
@Composable
fun OwnerScreen(pages: PageStore, reader: PhotoReader, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val draft = rememberOwnerDraft(pages)
    val scope = rememberCoroutineScope()
    val saveAndClose: () -> Unit = {
        scope.launch {
            if (draft.isRead) pages.saveOwner(draft.owner)
            onClose()
        }
    }
    BackHandler(onBack = saveAndClose)
    BookPage(
        modifier,
        header = { PageHeading(saveAndClose) { MainButton(stringResource(R.string.done), saveAndClose) } },
    ) {
        PageTitle(stringResource(R.string.belongs_to))
        OwnerForm(draft, pages, reader)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerForm(draft: OwnerDraft, pages: PageStore, reader: PhotoReader) = Column(
    Modifier.padding(horizontal = 4.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    if (!draft.isRead) return@Column
    var isChoosingDay by rememberSaveable { mutableStateOf(false) }
    var isInFuture by rememberSaveable { mutableStateOf(false) }

    OwnerPhotoChooser(draft, pages, reader)

    PaperField(
        draft.name,
        stringResource(R.string.your_name),
        MaterialTheme.typography.headlineSmall,
        Modifier.pressedIn().padding(horizontal = 14.dp).heightIn(min = 56.dp),
        TextFieldLineLimits.SingleLine,
    )

    Title(R.string.birthday)
    val day = draft.birthday
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale())
        RaisedButton(day?.let(format::format) ?: stringResource(R.string.date), { isChoosingDay = true }, icon = R.drawable.ic_date)
        if (day != null) RaisedButton(stringResource(R.string.clear), { draft.birthday = null }, icon = R.drawable.ic_close)
    }

    Title(R.string.gender)
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (gender in Gender.entries) {
            val isChosen = draft.gender == gender
            ChoiceButton(stringResource(gender.label), isChosen, Role.RadioButton, { draft.gender = if (isChosen) null else gender })
        }
    }

    Text(
        stringResource(R.string.owner_optional),
        Modifier.padding(top = 8.dp),
        color = LocalDiaryColors.current.quiet,
        style = MaterialTheme.typography.bodyLarge,
    )

    if (isChoosingDay) {
        DateDialog(
            day ?: LocalDate.now().minusYears(30),
            onChange = { if (it.isAfter(LocalDate.now())) isInFuture = true else draft.birthday = it },
            onClose = { isChoosingDay = false },
        )
    }
    if (isInFuture) Message(R.string.birthday, R.string.birthday_future) { isInFuture = false }
}

private val Gender.label
    get() = when (this) {
        Gender.Female -> R.string.female
        Gender.Male -> R.string.male
        Gender.Other -> R.string.other
        Gender.NotSaid -> R.string.not_said
    }

@Composable
private fun Title(text: Int) = Text(stringResource(text), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun Message(title: Int, text: Int, onClose: () -> Unit) = PaperDialog(
    title = stringResource(title),
    text = stringResource(text),
    onDismiss = onClose,
    confirm = stringResource(R.string.ok),
    onConfirm = onClose,
    dismiss = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerPhotoChooser(draft: OwnerDraft, pages: PageStore, reader: PhotoReader) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    var hasNoApp by rememberSaveable { mutableStateOf(false) }
    var isBad by rememberSaveable { mutableStateOf(false) }
    var toFit by remember { mutableStateOf<Bitmap?>(null) }
    val sources = rememberPhotoSources(
        onPhotos = { photos ->
            scope.launch {
                toFit = open(context, photos.first())
                isBad = toFit == null
            }
        },
        onNoApp = { hasNoApp = true },
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        OwnerPhoto(draft.photoId, pages, reader, 96.dp)
        val hasPhoto = draft.photoId != null
        RaisedButton(stringResource(if (hasPhoto) R.string.change_photo else R.string.add_your_photo), { isChoosing = true })
        if (hasPhoto) RaisedButton(stringResource(R.string.remove_photo), { draft.photoId = null }, icon = R.drawable.ic_close)
    }

    if (isChoosing) WriteMenu(sources, { isChoosing = false })
    if (hasNoApp) NoAppDialog { hasNoApp = false }
    if (isBad) Message(R.string.photos_not_added, R.string.photo_not_opened) { isBad = false }
    toFit?.let { photo ->
        FitPhotoDialog(photo, onClose = { toFit = null }, onDone = { fitted ->
            toFit = null
            scope.launch {
                try {
                    draft.photoId = store(fitted, pages)
                } catch (_: PhotoException) {
                    isBad = true
                }
            }
        })
    }
}

/** The photo in a round frame, or an empty frame. */
@Composable
fun OwnerPhoto(photoId: String?, pages: PageStore, reader: PhotoReader, size: Dp) {
    val colors = LocalDiaryColors.current
    val photo by produceState<MediaFile?>(null, photoId) { value = photoId?.let { pages.photo(it) } }
    Box(Modifier.size(size).clip(CircleShape).background(colors.slip), Alignment.Center) {
        val shown = photo
        if (shown == null) Icon(painterResource(R.drawable.ic_owner), null, Modifier.size(size / 2), tint = colors.quiet)
        else SmallPhoto(shown.path, reader, Modifier.fillMaxSize())
    }
}

private suspend fun open(context: Context, photo: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        readUpright({ context.contentResolver.openInputStream(photo) ?: throw FileNotFoundException() }, LONGEST_SIDE)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } finally {
        if (isFromCamera(context, photo)) deleteCameraPhoto(context)
    }
}

private suspend fun store(photo: Bitmap, pages: PageStore): String {
    val stored = withContext(Dispatchers.IO) {
        val jpeg = ByteArrayOutputStream().also { photo.compress(Bitmap.CompressFormat.JPEG, 92, it) }.toByteArray()
        pages.photos.add(jpeg.inputStream())
    }
    return pages.keep(stored).id
}
