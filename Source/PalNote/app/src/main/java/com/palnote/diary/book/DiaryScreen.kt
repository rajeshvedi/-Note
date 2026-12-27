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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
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
    val onContinueDraft: () -> Unit,
    val onDiscardDraft: () -> Unit,
)

/** One page of the diary: [pageId], or the newest one. */
@Composable
fun DiaryScreen(
    pageId: String?,
    hasDraft: Boolean,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
    modifier: Modifier = Modifier,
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
        else -> OpenPage(all, index, hasDraft, pages, reader, actions, modifier)
    }
}

@Composable
private fun OpenPage(
    all: List<PageRef>,
    index: Int,
    hasDraft: Boolean,
    pages: PageStore,
    reader: PhotoReader,
    actions: DiaryActions,
    modifier: Modifier,
) {
    val ref = all[index]
    val read by produceState<Pair<PageRef, Memory?>?>(null, ref) { value = ref to pages.read(ref.id) }
    val memory = read?.takeIf { it.first.id == ref.id }?.second
    val scope = rememberCoroutineScope()

    BookPage(
        modifier,
        header = { PageHeader(onEdit = { memory?.let { actions.onEdit(ref.id, it) } }, onDelete = { scope.launch { pages.tearOut(ref.id) } }) },
        footer = { PageTurner(index, all, actions.onShow) },
        scrollKey = ref.id,
    ) {
        if (hasDraft) DraftSlip(actions)
        if (memory != null) DiaryPage(memory, reader, actions.onOpenPhoto)
    }
}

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
private fun PageHeader(onEdit: () -> Unit, onDelete: () -> Unit) {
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
private fun PageTurner(index: Int, all: List<PageRef>, onShow: (String) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        TurnButton(R.drawable.ic_previous, R.string.previous_page, all.getOrNull(index - 1), onShow)
        Text(
            stringResource(R.string.page_number, index + 1, all.size),
            Modifier.weight(1f),
            color = LocalDiaryColors.current.quiet,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
        )
        TurnButton(R.drawable.ic_next, R.string.next_page, all.getOrNull(index + 1), onShow)
    }

/** An empty place when there is no page on that side. */
@Composable
private fun TurnButton(icon: Int, label: Int, page: PageRef?, onShow: (String) -> Unit) =
    Box(Modifier.padding(4.dp)) {
        if (page != null) IconAction(icon, stringResource(label), { onShow(page.id) }) else Box(Modifier.padding(24.dp))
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
