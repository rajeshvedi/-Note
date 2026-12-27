package com.palnote.diary

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.palnote.diary.book.ContentsScreen
import com.palnote.diary.book.DiaryActions
import com.palnote.diary.book.DiaryScreen
import com.palnote.diary.book.DraftDialog
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.editor.EditorScreen
import com.palnote.diary.editor.NoAppDialog
import com.palnote.diary.editor.WriteMenu
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoViewer
import com.palnote.diary.media.rememberPhotoSources
import com.palnote.diary.search.SearchScreen
import com.palnote.diary.settings.SettingsScreen
import com.palnote.diary.settings.TornOutPagesScreen
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import com.palnote.diary.ui.IndexTabs
import com.palnote.diary.ui.LocalDiaryColors
import java.time.LocalDate
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The bars lie over the dark cover in both modes, so their icons are always light.
        val overCover = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(overCover, overCover)
        val pages = (application as PalNoteApp).pages
        setContent { DiaryTheme { Book(pages) } }
    }
}

/** The whole app: one page of the book at a time, and what lies over it. */
@Composable
fun Book(pages: PageStore) {
    val reader = remember(pages) { PhotoReader(pages.photos) }
    val scope = rememberCoroutineScope()
    val kept = rememberSaveableStateHolder()
    val draftId by remember(pages) { pages.draftId() }.collectAsState(null)
    var tab by rememberSaveable { mutableStateOf(IndexTab.Diary) }
    var pageId by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var photoId by rememberSaveable { mutableStateOf<String?>(null) }
    // The screen that a page was opened from, and to which Back returns.
    var openedFrom by rememberSaveable { mutableStateOf<IndexTab?>(null) }
    var isTornOutOpen by rememberSaveable { mutableStateOf(false) }
    var isWriteMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isDraftAsked by rememberSaveable { mutableStateOf(false) }
    var hasNoApp by rememberSaveable { mutableStateOf(false) }
    var newPhotos by remember { mutableStateOf(emptyList<Uri>()) }

    fun startDraft(memory: Memory, changedPage: String? = null) {
        scope.launch { editing = pages.startDraft(memory, changedPage) }
    }
    val sources = rememberPhotoSources(
        onPhotos = {
            newPhotos = it
            startDraft(Memory(LocalDate.now()))
        },
        onNoApp = { hasNoApp = true },
    )

    /** There is one unfinished memory at a time. */
    fun unlessDraft(action: () -> Unit) = if (draftId == null) action() else isDraftAsked = true
    val write = { unlessDraft { isWriteMenuOpen = true } }
    val discardDraft: () -> Unit = { draftId?.let { scope.launch { pages.discardDraft(it) } } }
    val actions = DiaryActions(
        onShow = {
            pageId = it
            notice = null
        },
        onWrite = write,
        onEdit = { id, memory -> unlessDraft { startDraft(memory, id) } },
        onOpenPhoto = { photoId = it },
        onContinueDraft = { editing = draftId },
        onDiscardDraft = discardDraft,
    )

    fun openPage(id: String, from: IndexTab, message: String? = null) {
        pageId = id
        notice = message
        openedFrom = from
        tab = IndexTab.Diary
    }

    BackHandler(enabled = tab != IndexTab.Diary || openedFrom != null) {
        tab = openedFrom ?: IndexTab.Diary
        openedFrom = null
    }
    BackHandler(enabled = isTornOutOpen) { isTornOutOpen = false }

    Box(Modifier.fillMaxSize().background(LocalDiaryColors.current.cover).safeDrawingPadding()) {
        Column(Modifier.padding(top = 8.dp, end = 10.dp)) {
            val page = Modifier.weight(1f)
            val draft = editing
            if (draft != null) {
                EditorScreen(
                    draft,
                    pages,
                    reader,
                    newPhotos,
                    onPhotosTaken = { newPhotos = emptyList() },
                    onOpenPhoto = { photoId = it },
                    onDone = {
                        editing = null
                        actions.onShow(it)
                        tab = IndexTab.Diary
                        isTornOutOpen = false
                    },
                    onLeft = { editing = null },
                    page,
                )
            } else {
                // Lists and what was typed are as they were left.
                if (isTornOutOpen) TornOutPagesScreen(pages, { isTornOutOpen = false }, page)
                else kept.SaveableStateProvider(tab) {
                    when (tab) {
                        IndexTab.Diary -> DiaryScreen(pageId, draftId != null, pages, reader, actions, page, notice)
                        IndexTab.Contents -> ContentsScreen(pages, reader, { id, message -> openPage(id, tab, message) }, page)
                        IndexTab.Search -> SearchScreen(pages, { openPage(it, tab) }, page)
                        IndexTab.Settings -> SettingsScreen({ isTornOutOpen = true }, page)
                    }
                }
                IndexTabs(
                    tab,
                    onOpen = {
                        tab = it
                        openedFrom = null
                        isTornOutOpen = false
                    },
                    onWrite = write,
                )
            }
        }
        photoId?.let { id -> OpenPhoto(id, pages, reader) { photoId = null } }
    }

    if (isWriteMenuOpen) WriteMenu(sources, { isWriteMenuOpen = false }, onText = { startDraft(Memory(LocalDate.now())) })
    if (isDraftAsked) DraftDialog(actions.onContinueDraft, discardDraft) { isDraftAsked = false }
    if (hasNoApp) NoAppDialog { hasNoApp = false }
}

@Composable
private fun OpenPhoto(id: String, pages: PageStore, reader: PhotoReader, onClose: () -> Unit) {
    val photo by produceState<MediaFile?>(null, id) { value = pages.photo(id) }
    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = LocalDiaryColors.current.cover) {
        photo?.let { PhotoViewer(it, reader, onClose) }
    }
}
