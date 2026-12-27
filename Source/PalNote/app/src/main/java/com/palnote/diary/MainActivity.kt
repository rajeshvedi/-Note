package com.palnote.diary

import android.content.Intent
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.core.os.BundleCompat
import com.palnote.diary.ai.AnswerDraft
import com.palnote.diary.ai.AnswerScreen
import com.palnote.diary.ai.AskScreen
import com.palnote.diary.ai.LockedSharedScreen
import com.palnote.diary.ai.SharedActions
import com.palnote.diary.ai.SharedItem
import com.palnote.diary.ai.SharedScreen
import com.palnote.diary.ai.sharedItem
import com.palnote.diary.backup.BackupReminder
import com.palnote.diary.backup.BackupScreen
import com.palnote.diary.backup.DiaryBackup
import com.palnote.diary.backup.ExportScreen
import com.palnote.diary.backup.rememberNeedsBackup
import com.palnote.diary.book.ContentsScreen
import com.palnote.diary.book.DiaryActions
import com.palnote.diary.book.DiaryScreen
import com.palnote.diary.book.DraftDialog
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.editor.EditorScreen
import com.palnote.diary.editor.NoAppDialog
import com.palnote.diary.editor.WriteMenu
import com.palnote.diary.lock.ClosedDiary
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.OwnerCheck
import com.palnote.diary.lock.rememberOwnerCheck
import com.palnote.diary.media.LocalPhotoVisit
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
import com.palnote.diary.settings.PrivacyScreen
import com.palnote.diary.settings.SettingsPage
import com.palnote.diary.settings.SettingsScreen
import com.palnote.diary.settings.TornOutPagesScreen
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import com.palnote.diary.ui.IndexTabs
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.Screens
import com.palnote.diary.ui.rememberScreenSwipe
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val SHARED = "shared"

class MainActivity : AppCompatActivity() {

    /** What another app shared, until the user has put it on a page. */
    private var shared by mutableStateOf<SharedItem?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The bars lie over the dark cover in both modes, so their icons are always light.
        val overCover = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(overCover, overCover)
        val app = application as PalNoteApp
        shared = if (savedInstanceState == null) {
            sharedItem(intent, this)
        } else {
            BundleCompat.getSerializable(savedInstanceState, SHARED, SharedItem::class.java)
        }
        hideFromRecents(app.lock.isOn)
        setContent {
            DiaryTheme {
                LaunchedEffect(app.lock.isOn) { hideFromRecents(app.lock.isOn) }
                Diary(app.pages, app.lock, rememberOwnerCheck(), app.backup, shared) { shared = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedItem(intent, this)?.let { shared = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putSerializable(SHARED, shared)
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

/** The welcome pages at the first start, the closed cover at every later start and while the diary is locked, or else the open book. */
@Composable
fun Diary(
    pages: PageStore,
    lock: DiaryLock,
    check: OwnerCheck,
    backup: DiaryBackup,
    shared: SharedItem? = null,
    onSharedDone: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val kept = rememberSaveableStateHolder()
    val owner by remember(pages) { pages.owner() }.collectAsState(null)
    var isWelcomed by rememberSaveable { mutableStateOf(isWelcomed(context)) }
    var startAt by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    // Closed again when the app was closed. Turning the phone or a visit to the camera leaves it open.
    var isOpened by rememberSaveable { mutableStateOf(false) }

    if (!isWelcomed) {
        WelcomeScreen(
            pages,
            lock,
            check,
            onDone = { wantsBackup ->
                startAt = SettingsPage.Backup.takeIf { wantsBackup }
                setWelcomed(context, true)
                lock.openNew()
                isOpened = true
                isWelcomed = true
            },
        )
        return
    }
    if (lock.isLocked && shared != null) {
        Box(Modifier.fillMaxSize().background(LocalDiaryColors.current.cover).safeDrawingPadding().padding(top = 8.dp, end = 10.dp, bottom = 8.dp)) {
            LockedSharedScreen(shared, pages, onUnlock = { scope.launch { lock.unlock(check) } }, onSharedDone)
        }
        return
    }
    // Something shared from another app is why the user came, so it does not wait behind the cover.
    LaunchedEffect(shared != null) { if (shared != null) isOpened = true }
    OpeningCover(isClosed = lock.isLocked || !isOpened && shared == null, cover = { ClosedDiary(owner?.name, lock, check, onOpen = { isOpened = true }) }) {
        // What the user was doing is still there after unlocking.
        kept.SaveableStateProvider("book") {
            CompositionLocalProvider(LocalPhotoVisit provides lock::expectVisit) {
                Book(
                    pages,
                    lock,
                    check,
                    backup,
                    shared,
                    onSharedDone,
                    startAt,
                    onDeleted = {
                        lock.forget()
                        // The next diary opens at its first page, not where this one was left.
                        kept.removeState("book")
                        setWelcomed(context, false)
                        isWelcomed = false
                    },
                )
            }
        }
    }
}

/** The whole diary: one page of the book at a time, and what lies over it. */
@Composable
fun Book(
    pages: PageStore,
    lock: DiaryLock,
    check: OwnerCheck,
    backup: DiaryBackup,
    shared: SharedItem? = null,
    onSharedDone: () -> Unit = {},
    startAt: SettingsPage? = null,
    onDeleted: () -> Unit = {},
) {
    val reader = remember(pages) { PhotoReader(pages.photos) }
    val scope = rememberCoroutineScope()
    val kept = rememberSaveableStateHolder()
    val draftId by remember(pages) { pages.draftId() }.collectAsState(null)
    var tab by rememberSaveable { mutableStateOf(IndexTab.Diary) }
    var pageId by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var openPhoto by rememberSaveable { mutableStateOf<Pair<String, Crop?>?>(null) }
    // The screen that a page was opened from, and to which Back returns.
    var openedFrom by rememberSaveable { mutableStateOf<IndexTab?>(null) }
    var isTypingSearch by rememberSaveable { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf(startAt) }
    val needsBackup = rememberNeedsBackup(backup)
    // The page whose photo the user asks an AI app about, and the answer that is being checked.
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    var answering by rememberSaveable { mutableStateOf<AnswerDraft?>(null) }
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
        onShow = { pageId = it },
        onWrite = write,
        onEdit = { id, memory -> unlessDraft { startDraft(memory, id) } },
        onOpenPhoto = { id, crop -> openPhoto = id to crop },
        onAsk = { asking = it },
        onAnswer = { answering = it },
        onContinueDraft = { editing = draftId },
        onDiscardDraft = discardDraft,
    )

    suspend fun deleteEverything() {
        if (!lock.confirm(check, R.string.delete_diary_title)) return
        backup.forget()
        pages.deleteEverything()
        settingsPage = null
        tab = IndexTab.Diary
        pageId = null
        onDeleted()
    }

    fun openPage(id: String, from: IndexTab) {
        pageId = id
        openedFrom = from
        tab = IndexTab.Diary
    }

    fun searchFrom(from: IndexTab) {
        openedFrom = from
        isTypingSearch = true
        tab = IndexTab.Search
    }

    fun showInDiary(id: String) {
        actions.onShow(id)
        tab = IndexTab.Diary
        openedFrom = null
        settingsPage = null
    }
    val sharedActions = SharedActions(
        onAdded = {
            onSharedDone()
            editing = null
            showInDiary(it)
        },
        onAnswer = {
            onSharedDone()
            editing = null
            asking = null
            answering = it
        },
        onNewPage = {
            onSharedDone()
            if (it.text != null) startDraft(Memory(LocalDate.now(), note = it.text)) else newPhotos = it.photos
        },
        onClose = onSharedDone,
    )

    BackHandler(enabled = tab != IndexTab.Diary || openedFrom != null) {
        tab = openedFrom ?: IndexTab.Diary
        openedFrom = null
    }
    BackHandler(enabled = settingsPage != null) { settingsPage = null }

    val openTab = { to: IndexTab ->
        tab = to
        openedFrom = null
        settingsPage = null
    }
    val swipe = rememberScreenSwipe(tab, openTab)

    Box(Modifier.fillMaxSize().background(LocalDiaryColors.current.cover).safeDrawingPadding()) {
        Column(Modifier.padding(top = 8.dp, end = 10.dp)) {
            val page = Modifier.weight(1f)
            val draft = editing
            val answer = answering
            val asked = asking
            if (shared != null) {
                SharedScreen(shared, draftId != null, pages, reader, sharedActions, page)
            } else if (answer != null) {
                AnswerScreen(
                    answer,
                    pages,
                    onSaved = {
                        answering = null
                        showInDiary(it)
                    },
                    onClose = { answering = null },
                    page,
                )
            } else if (asked != null) {
                AskScreen(
                    asked,
                    pages,
                    reader,
                    onWriteNote = {
                        asking = null
                        unlessDraft { scope.launch { pages.read(asked)?.let { editing = pages.startDraft(it, asked) } } }
                    },
                    onClose = { asking = null },
                    page,
                )
            } else if (draft != null) {
                EditorScreen(
                    draft,
                    pages,
                    reader,
                    newPhotos,
                    onPhotosTaken = { newPhotos = emptyList() },
                    onOpenPhoto = { id, crop -> openPhoto = id to crop },
                    onDone = {
                        editing = null
                        showInDiary(it)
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
                        SettingsPage.Backup -> BackupScreen(backup, closeSettingsPage, page)
                        SettingsPage.Export -> ExportScreen(backup, closeSettingsPage, page)
                        SettingsPage.TornOut -> TornOutPagesScreen(pages, closeSettingsPage, page)
                        SettingsPage.Privacy -> PrivacyScreen(::deleteEverything, closeSettingsPage, page)
                    }
                } else Screens(tab, swipe, page) { shown ->
                    kept.SaveableStateProvider(shown) {
                        when (shown) {
                            IndexTab.Diary -> DiaryScreen(
                                pageId,
                                draftId != null,
                                pages,
                                reader,
                                actions,
                                swipe,
                                reminder = if (needsBackup) {
                                    { BackupReminder(backup) { settingsPage = SettingsPage.Backup } }
                                } else {
                                    null
                                },
                            )
                            IndexTab.Contents -> ContentsScreen(pages, reader, { openPage(it, shown) }, onSearch = { searchFrom(shown) })
                            IndexTab.Search -> SearchScreen(pages, { openPage(it, shown) }, isTyping = isTypingSearch, onTyping = { isTypingSearch = false })
                            IndexTab.Settings -> SettingsScreen(pages, reader, lock, backup, { settingsPage = it })
                        }
                    }
                }
                if (opened != SettingsPage.Backup) IndexTabs(
                    tab,
                    openTab,
                    onWrite = write,
                )
            }
        }
        if (shared == null) openPhoto?.let { (id, crop) -> OpenPhoto(id, crop, pages, reader) { openPhoto = null } }
    }

    if (isWriteMenuOpen) WriteMenu(sources, { isWriteMenuOpen = false }, onText = { startDraft(Memory(LocalDate.now())) })
    if (isDraftAsked) DraftDialog(actions.onContinueDraft, discardDraft) { isDraftAsked = false }
    if (hasNoApp) NoAppDialog { hasNoApp = false }
}

private val UriSaver = listSaver<List<Uri>, String>(save = { uris -> uris.map { it.toString() } }, restore = { it.map(Uri::parse) })

@Composable
private fun OpenPhoto(id: String, crop: Crop?, pages: PageStore, reader: PhotoReader, onClose: () -> Unit) {
    val photo by produceState<MediaFile?>(null, id) { value = pages.photo(id) }
    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = LocalDiaryColors.current.cover) {
        photo?.let { PhotoViewer(it, crop, reader, onClose) }
    }
}
