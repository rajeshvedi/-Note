package com.palnote.diary.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.DAYS_IN_TORN_OUT
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.data.TornOutPage
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.raised
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

/** Deleted pages, which can be brought back for 30 days. */
@Composable
fun TornOutPagesScreen(pages: PageStore, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val all by remember(pages) { pages.tornOut() }.collectAsState(null)
    val scope = rememberCoroutineScope()
    var toDelete by rememberSaveable { mutableStateOf(emptyList<String>()) }

    BookPage(
        modifier,
        header = {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(R.drawable.ic_previous, stringResource(R.string.back), onBack)
            }
        },
    ) {
        PageTitle(stringResource(R.string.torn_out_pages))
        val found = all
        if (found != null && found.isEmpty()) {
            Text(stringResource(R.string.torn_out_empty), style = MaterialTheme.typography.bodyLarge)
        }
        found?.forEach { page ->
            TornOutSlip(page, pages, { scope.launch { pages.restore(page.id) } }, { toDelete = listOf(page.id) })
        }
        if (found != null && found.size > 1) DeleteButton(R.string.delete_all) { toDelete = found.map { it.id } }
    }

    if (toDelete.isNotEmpty()) {
        PaperDialog(
            title = stringResource(R.string.delete_permanently_title),
            text = stringResource(R.string.delete_permanently_text),
            onDismiss = { toDelete = emptyList() },
            confirm = stringResource(R.string.delete_permanently),
            onConfirm = {
                val chosen = toDelete
                toDelete = emptyList()
                scope.launch { pages.deleteForGood(chosen) }
            },
        )
    }
}

@Composable
private fun TornOutSlip(page: TornOutPage, pages: PageStore, onRestore: () -> Unit, onDelete: () -> Unit) {
    val read by produceState<Memory?>(null, page.id) { value = pages.read(page.id) }
    // Shown only when complete, so that the buttons do not move under the finger.
    val memory = read ?: return
    val colors = LocalDiaryColors.current
    val daysGone = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - page.trashedAt)
    val daysLeft = (DAYS_IN_TORN_OUT - daysGone).coerceIn(1, DAYS_IN_TORN_OUT).toInt()
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale())
    Column(
        Modifier.padding(horizontal = 4.dp, vertical = 10.dp).fillMaxWidth().raised().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            memory.title.ifBlank { memory.note.trim() }.ifBlank { stringResource(R.string.untitled) },
            color = colors.pen,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(format.format(memory.day), color = colors.quiet, style = MaterialTheme.typography.labelLarge)
        Text(pluralStringResource(R.plurals.days_left, daysLeft, daysLeft), color = colors.quiet, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RaisedButton(stringResource(R.string.restore), onRestore)
            DeleteButton(R.string.delete_permanently, onDelete)
        }
    }
}

@Composable
private fun DeleteButton(text: Int, onDelete: () -> Unit) =
    TextButton(onDelete, Modifier.heightIn(min = 52.dp)) {
        Text(stringResource(text), color = LocalDiaryColors.current.error, style = MaterialTheme.typography.labelLarge)
    }
