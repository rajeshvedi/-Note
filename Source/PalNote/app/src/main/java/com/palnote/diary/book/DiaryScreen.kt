package com.palnote.diary.book

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.ai.AnswerDraft
import com.palnote.diary.ai.AnswerSlip
import com.palnote.diary.ai.QuestionSlip
import com.palnote.diary.ai.copiedText
import com.palnote.diary.data.Answer
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageRef
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.ScreenSwipe
import com.palnote.diary.ui.lineGap
import com.palnote.diary.ui.raised
import com.palnote.diary.ui.writingLines
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val EMPTY_LINES_ABOVE = 4

/** What the user can do from the diary. The draft is an unfinished memory, if there is one. */
class DiaryActions(
    val onShow: (pageId: String) -> Unit,
    val onWrite: () -> Unit,
    val onEdit: (pageId: String, memory: Memory) -> Unit,
    val onOpenPhoto: (photoId: String, crop: Crop?) -> Unit,
    val onAsk: (pageId: String) -> Unit,
    val onAnswer: (AnswerDraft) -> Unit,
    val onContinueDraft: () -> Unit,
    val onDiscardDraft: () -> Unit,
)

/**
 * The diary, open at [pageId] or at the last page. [notice] is shown on that page until it is turned, and
 * [reminder] on every page. After the last page a drag goes on with [swipe].
 */
@Composable
fun DiaryScreen(
    pageId: String?,
    hasDraft: Boolean,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
    swipe: ScreenSwipe,
    modifier: Modifier = Modifier,
    notice: String? = null,
    reminder: (@Composable () -> Unit)? = null,
) {
    val refs by remember(pages) { pages.pages() }.collectAsState(null)
    var lastIndex by rememberSaveable { mutableIntStateOf(0) }
    val all = refs
    val index = when {
        all.isNullOrEmpty() -> -1
        pageId == null -> all.lastIndex
        // After a page is deleted, the one that took its place is shown.
        else -> all.indexOfFirst { it.id == pageId }.takeIf { it >= 0 } ?: lastIndex.coerceAtMost(all.lastIndex)
    }
    LaunchedEffect(index) { if (index >= 0) lastIndex = index }
    val scope = rememberCoroutineScope()
    var tornOut by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier) {
        when {
            all == null -> BookPage {}
            index < 0 -> EmptyDiary(hasDraft, actions)
            else -> PageTurn(
                index,
                all.size,
                keyOf = { all[it].id },
                onTurned = { actions.onShow(all[it].id) },
                onTorn = {
                    val id = all[it].id
                    tornOut = id
                    scope.launch { pages.tearOut(id) }
                },
                beyond = swipe,
            ) { at, turner ->
                OpenPage(
                    all[at],
                    pages,
                    reader,
                    actions,
                    onDelete = turner::tearOut,
                    slider = {
                        if (all.size > 1) {
                            PageSlider(
                                at,
                                all.size,
                                card = { PageCard(all[it], pages, reader) },
                                onOpen = { if (abs(it - at) == 1) turner.turnBy(it - at) else actions.onShow(all[it].id) },
                            )
                        }
                    },
                    above = {
                        if (hasDraft) DraftSlip(actions)
                        if (at == index) reminder?.invoke()
                        if (notice != null && at == index) Notice(notice)
                    },
                )
            }
        }
        tornOut?.let { id ->
            TornOutSlip(
                Modifier.align(Alignment.BottomCenter),
                id,
                onUndo = {
                    tornOut = null
                    scope.launch {
                        pages.restore(id)
                        actions.onShow(id)
                    }
                },
                onGone = { tornOut = null },
            )
        }
    }
}

private const val UNDO_MS = 7_000L

/** Shown for some seconds after a page was torn out. TalkBack users who need more time get it. */
@Composable
private fun TornOutSlip(modifier: Modifier, pageId: String, onUndo: () -> Unit, onGone: () -> Unit) {
    val time = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(UNDO_MS, containsText = true, containsControls = true) ?: UNDO_MS
    LaunchedEffect(pageId) {
        delay(time)
        onGone()
    }
    Row(
        modifier
            .padding(start = 34.dp, end = 22.dp, bottom = 72.dp)
            .fillMaxWidth()
            .raised()
            .background(LocalDiaryColors.current.slip, ButtonShape)
            .padding(start = 14.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.page_torn_out), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.page_torn_out_kept), color = LocalDiaryColors.current.quiet, style = MaterialTheme.typography.labelMedium)
        }
        RaisedButton(stringResource(R.string.undo), onUndo)
    }
}

@Composable
private fun OpenPage(
    ref: PageRef,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
    onDelete: () -> Unit,
    slider: @Composable () -> Unit,
    above: @Composable ColumnScope.() -> Unit,
) {
    val page by produceState<Pair<Memory, List<Answer>>?>(null, ref) { value = pages.read(ref.id)?.let { it to pages.answers(ref.id) } }
    val context = LocalContext.current
    var hasNothingToPaste by rememberSaveable { mutableStateOf(false) }

    fun paste(answerId: String?) {
        val text = copiedText(context)
        if (text == null) hasNothingToPaste = true else actions.onAnswer(AnswerDraft(ref.id, answerId, text, CaptureMethod.Paste))
    }

    val scope = rememberCoroutineScope()
    val owner by remember(pages) { pages.owner() }.collectAsState(null)
    var isSharing by remember { mutableStateOf(false) }
    var cannotShare by rememberSaveable { mutableStateOf(false) }

    fun share(memory: Memory) = scope.launch {
        if (isSharing) return@launch
        isSharing = true
        cannotShare = !sharePage(context, memory, owner?.name, reader)
        isSharing = false
    }

    BookPage(
        footer = {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f).padding(start = 4.dp, end = 8.dp)) { slider() }
                PageMenu(
                    onEdit = { page?.let { (memory) -> actions.onEdit(ref.id, memory) } },
                    onPaste = { paste(answerId = null) },
                    onDelete = onDelete,
                )
            }
        },
    ) {
        above()
        page?.let { (memory, answers) ->
            DiaryPage(memory, reader, answers = {
                for (answer in answers) {
                    val delete: () -> Unit = { scope.launch { pages.deleteAnswer(ref.id, answer.id) } }
                    if (answer.text == null) QuestionSlip(answer, { paste(answer.id) }, delete)
                    else AnswerSlip(answer, { actions.onAnswer(AnswerDraft(ref.id, answer.id, text = null, method = null)) }, delete)
                }
            }, button = {
                if (memory.photos.isNotEmpty()) {
                    RaisedButton(stringResource(R.string.ask_ai), { actions.onAsk(ref.id) }, Modifier.padding(start = 4.dp), R.drawable.ic_ask)
                }
            }, corner = {
                IconAction(R.drawable.ic_share, stringResource(R.string.share_page), { share(memory) })
            }, actions.onOpenPhoto)
        }
    }
    if (cannotShare) {
        PaperDialog(
            title = stringResource(R.string.share_page),
            text = stringResource(R.string.share_failed),
            onDismiss = { cannotShare = false },
            confirm = stringResource(R.string.ok),
            onConfirm = { cannotShare = false },
            dismiss = null,
        )
    }
    if (hasNothingToPaste) {
        PaperDialog(
            title = stringResource(R.string.nothing_to_paste),
            text = stringResource(R.string.bring_answer),
            onDismiss = { hasNothingToPaste = false },
            confirm = stringResource(R.string.ok),
            onConfirm = { hasNothingToPaste = false },
            dismiss = null,
        )
    }
}

@Composable
private fun Notice(text: String) =
    Text(
        text,
        Modifier
            .padding(4.dp)
            .fillMaxWidth()
            .raised()
            .padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyLarge,
    )

@Composable
private fun EmptyDiary(hasDraft: Boolean, actions: DiaryActions) = BookPage {
    val style = MaterialTheme.typography.headlineSmall
    val lineGap = with(LocalDensity.current) { lineGap(style) }
    if (hasDraft) DraftSlip(actions)
    Column(
        Modifier.weight(1f).fillMaxWidth().writingLines(style).padding(top = lineGap * EMPTY_LINES_ABOVE),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.diary_empty),
            Modifier.fillMaxWidth().padding(bottom = lineGap),
            color = LocalDiaryColors.current.quiet,
            textAlign = TextAlign.Center,
            style = style,
        )
        if (!hasDraft) MainButton(stringResource(R.string.add_first_memory), actions.onWrite)
    }
}

/** Everything that can be done with the page. It is out of the way of who only wants to read. */
@Composable
private fun PageMenu(onEdit: () -> Unit, onPaste: () -> Unit, onDelete: () -> Unit) {
    var isOpen by remember { mutableStateOf(false) }

    @Composable
    fun Item(@StringRes text: Int, @DrawableRes icon: Int, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(text), style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(painterResource(icon), null) },
        onClick = {
            isOpen = false
            onClick()
        },
    )
    Box {
        IconAction(R.drawable.ic_more, stringResource(R.string.more), { isOpen = true })
        DropdownMenu(isOpen, { isOpen = false }, containerColor = LocalDiaryColors.current.slip) {
            Item(R.string.edit, R.drawable.ic_write, onEdit)
            Item(R.string.paste_ai_answer, R.drawable.ic_text, onPaste)
            Item(R.string.delete, R.drawable.ic_torn_out, onDelete)
        }
    }
}

/** Offers to go on with an unfinished memory. */
@Composable
private fun ColumnScope.DraftSlip(actions: DiaryActions) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.padding(4.dp).fillMaxWidth().raised().padding(14.dp).align(Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.draft_title), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MainButton(stringResource(R.string.continue_writing), actions.onContinueDraft)
            RaisedButton(stringResource(R.string.discard), { isAsking = true })
        }
    }
    if (isAsking) DraftDialog(actions.onContinueDraft, actions.onDiscardDraft) { isAsking = false }
}

@Composable
fun DraftDialog(onContinue: () -> Unit, onDiscard: () -> Unit, onClose: () -> Unit) = PaperDialog(
    title = stringResource(R.string.draft_title),
    text = stringResource(R.string.draft_text),
    onDismiss = onClose,
    confirm = stringResource(R.string.continue_writing),
    onConfirm = {
        onClose()
        onContinue()
    },
    dismiss = stringResource(R.string.discard),
    onSecond = {
        onClose()
        onDiscard()
    },
)
