package com.palnote.diary.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageRef
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.lineGap
import com.palnote.diary.ui.raised
import com.palnote.diary.ui.writingLines
import kotlinx.coroutines.launch

private const val EMPTY_LINES_ABOVE = 4

/** What the user can do from the diary. The draft is an unfinished memory, if there is one. */
class DiaryActions(
    val onShow: (pageId: String) -> Unit,
    val onWrite: () -> Unit,
    val onEdit: (pageId: String, memory: Memory) -> Unit,
    val onOpenPhoto: (photoId: String) -> Unit,
    val onAsk: (pageId: String) -> Unit,
    val onAnswer: (AnswerDraft) -> Unit,
    val onContinueDraft: () -> Unit,
    val onDiscardDraft: () -> Unit,
)

/** The diary, open at [pageId] or at the newest page. [notice] is shown on that page until it is turned, and [reminder] on every page. */
@Composable
fun DiaryScreen(
    pageId: String?,
    hasDraft: Boolean,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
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

    when {
        all == null -> BookPage(modifier) {}
        index < 0 -> EmptyDiary(hasDraft, actions, modifier)
        else -> PageTurn(index, all.size, { all[it].id }, { actions.onShow(all[it].id) }, modifier) { at, turn ->
            OpenPage(
                all[at],
                pages,
                reader,
                actions,
                footer = { PageTurner(at, all.size, turn) },
                above = {
                    if (hasDraft) DraftSlip(actions)
                    if (at == index) reminder?.invoke()
                    if (notice != null && at == index) Notice(notice)
                },
            )
        }
    }
}

@Composable
private fun OpenPage(
    ref: PageRef,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
    footer: @Composable () -> Unit,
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

    BookPage(
        header = {
            PageHeader(
                onEdit = { page?.let { (memory) -> actions.onEdit(ref.id, memory) } },
                onPaste = { paste(answerId = null) },
                onDelete = { scope.launch { pages.tearOut(ref.id) } },
            )
        },
        footer = footer,
    ) {
        above()
        page?.let { (memory, answers) ->
            DiaryPage(memory, reader, answers = {
                for (answer in answers) {
                    val delete: () -> Unit = { scope.launch { pages.deleteAnswer(ref.id, answer.id) } }
                    if (answer.text == null) QuestionSlip(answer, { paste(answer.id) }, delete)
                    else AnswerSlip(answer, { actions.onAnswer(AnswerDraft(ref.id, answer.id, text = null, method = null)) }, delete)
                }
            }, actions.onOpenPhoto)
            if (memory.photos.isNotEmpty()) {
                RaisedButton(
                    stringResource(R.string.ask_ai),
                    { actions.onAsk(ref.id) },
                    Modifier.padding(start = 4.dp, top = 24.dp),
                    R.drawable.ic_ask,
                )
            }
        }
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
private fun EmptyDiary(hasDraft: Boolean, actions: DiaryActions, modifier: Modifier) = BookPage(modifier) {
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

@Composable
private fun PageHeader(onEdit: () -> Unit, onPaste: () -> Unit, onDelete: () -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RaisedButton(stringResource(R.string.edit), onEdit, icon = R.drawable.ic_write)
        Box {
            IconAction(R.drawable.ic_more, stringResource(R.string.more), { isMenuOpen = true })
            DropdownMenu(isMenuOpen, { isMenuOpen = false }, containerColor = LocalDiaryColors.current.slip) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.paste_ai_answer), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_ask), null) },
                    onClick = {
                        isMenuOpen = false
                        onPaste()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_torn_out), null) },
                    onClick = {
                        isMenuOpen = false
                        isAsking = true
                    },
                )
            }
        }
    }
    if (isAsking) {
        PaperDialog(
            title = stringResource(R.string.tear_out_title),
            text = stringResource(R.string.tear_out_text),
            onDismiss = { isAsking = false },
            confirm = stringResource(R.string.delete),
            onConfirm = {
                isAsking = false
                onDelete()
            },
        )
    }
}

@Composable
private fun PageTurner(index: Int, count: Int, turn: (step: Int) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        TurnButton(R.drawable.ic_previous, R.string.previous_page, isShown = index > 0) { turn(-1) }
        Text(
            stringResource(R.string.page_number, index + 1, count),
            Modifier.weight(1f),
            color = LocalDiaryColors.current.quiet,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
        )
        TurnButton(R.drawable.ic_next, R.string.next_page, isShown = index < count - 1) { turn(1) }
    }

/** An empty place when there is no page on that side. */
@Composable
private fun TurnButton(icon: Int, label: Int, isShown: Boolean, onTurn: () -> Unit) =
    Box(Modifier.padding(4.dp)) {
        if (isShown) IconAction(icon, stringResource(label), onTurn) else Box(Modifier.padding(24.dp))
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
