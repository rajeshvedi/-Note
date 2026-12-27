package com.palnote.diary

import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.LockedScreen
import com.palnote.diary.lock.OwnerCheck
import com.palnote.diary.lock.rememberOwnerCheck
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoViewer
import com.palnote.diary.media.rememberPhotoSources
import com.palnote.diary.owner.OpeningCover
import com.palnote.diary.owner.OwnerScreen
import com.palnote.diary.owner.WelcomeScreen
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.search.SearchScreen
import com.palnote.diary.settings.LockScreen
import com.palnote.diary.settings.SettingsPage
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
        val app = application as PalNoteApp
        hideFromRecents(app.lock.isOn)
        setContent {
            DiaryTheme {
                LaunchedEffect(app.lock.isOn) { hideFromRecents(app.lock.isOn) }
                Diary(app.pages, app.lock, rememberOwnerCheck())
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lock.returned()
    }

    override fun onStop() {
        super.onStop()
        // Turning the phone also stops the screen for a moment.
        if (!isChangingConfigurations) lock.left()
    }

    private val lock get() = (application as PalNoteApp).lock

    /** The list of recent apps shows nothing of a diary that can be locked. */
    private fun hideFromRecents(isHidden: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!isHidden)
        } else if (isHidden) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/** The welcome pages at the first start, the closed cover while the diary is locked, or else the open book. */
@Composable
fun Diary(pages: PageStore, lock: DiaryLock, check: OwnerCheck) {
    val context = LocalContext.current
    val kept = rememberSaveableStateHolder()
    val owner by remember(pages) { pages.owner() }.collectAsState(null)
    var isWelcomed by rememberSaveable { mutableStateOf(isWelcomed(context)) }

    if (!isWelcomed) {
        WelcomeScreen(
            pages,
            lock,
            check,
            onDone = {
                setWelcomed(context, true)
                isWelcomed = true
            },
        )
        return
    }
    OpeningCover(isClosed = lock.isLocked, cover = { LockedScreen(owner?.name, lock, check) }) {
        // What the user was doing is still there after unlocking.
        kept.SaveableStateProvider("book") { Book(pages, lock, check) }
    }
}

/** The whole diary: one page of the book at a time, and what lies over it. */
@Composable
fun Book(pages: PageStore, lock: DiaryLock, check: OwnerCheck) {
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
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var isWriteMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isDraftAsked by rememberSaveable { mutableStateOf(false) }
    var hasNoApp by rememberSaveable { mutableStateOf(false) }
    var newPhotos by rememberSaveable(stateSaver = UriSaver) { mutableStateOf(emptyList<Uri>()) }

    fun startDraft(memory: Memory, changedPage: String? = null) {
        scope.launch { editing = pages.startDraft(memory, changedPage) }
    }
    val sources = rememberPhotoSources(
        onPhotos = { newPhotos = it },
        onNoApp = { hasNoApp = true },
    )

    // Also after the diary was locked while the user chose photos.
    LaunchedEffect(newPhotos) { if (newPhotos.isNotEmpty() && editing == null) editing = pages.startDraft(Memory(LocalDate.now())) }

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
    BackHandler(enabled = settingsPage != null) { settingsPage = null }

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
                        settingsPage = null
                    },
                    onLeft = { editing = null },
                    page,
                )
            } else {
                // Lists and what was typed are as they were left.
                val closeSettingsPage = { settingsPage = null }
                val opened = settingsPage
                if (opened != null) {
                    when (opened) {
                        SettingsPage.Owner -> OwnerScreen(pages, reader, closeSettingsPage, page)
                        SettingsPage.Lock -> LockScreen(lock, check, closeSettingsPage, page)
                        SettingsPage.TornOut -> TornOutPagesScreen(pages, closeSettingsPage, page)
                    }
                } else kept.SaveableStateProvider(tab) {
                    when (tab) {
                        IndexTab.Diary -> DiaryScreen(pageId, draftId != null, pages, reader, actions, page, notice)
                        IndexTab.Contents -> ContentsScreen(pages, reader, { id, message -> openPage(id, tab, message) }, page)
                        IndexTab.Search -> SearchScreen(pages, { openPage(it, tab) }, page)
                        IndexTab.Settings -> SettingsScreen(pages, reader, lock, { settingsPage = it }, page)
                    }
                }
                IndexTabs(
                    tab,
                    onOpen = {
                        tab = it
                        openedFrom = null
                        settingsPage = null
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

private val UriSaver = listSaver<List<Uri>, String>(save = { uris -> uris.map { it.toString() } }, restore = { it.map(Uri::parse) })

@Composable
private fun OpenPhoto(id: String, pages: PageStore, reader: PhotoReader, onClose: () -> Unit) {
    val photo by produceState<MediaFile?>(null, id) { value = pages.photo(id) }
    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = LocalDiaryColors.current.cover) {
        photo?.let { PhotoViewer(it, reader, onClose) }
    }
}
