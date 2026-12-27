package com.palnote.diary.book

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.PageRow
import com.palnote.diary.data.PageStore
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.SmallPhoto
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.DateDialog
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private class Month(val first: LocalDate, val rows: List<NumberedRow>)

private class NumberedRow(val number: Int, val row: PageRow)

/** Every page by month, the newest first. [onOpen] may get a message to show on the page. */
@Composable
fun ContentsScreen(
    pages: PageStore,
    reader: PhotoReader,
    onOpen: (pageId: String, message: String?) -> Unit,
    modifier: Modifier = Modifier,
    heading: (@Composable () -> Unit)? = null,
) {
    val rows by remember(pages) { pages.rows() }.collectAsState(null)
    val all = rows
    if (all.isNullOrEmpty()) {
        BookPage(modifier, header = heading) {
            PageTitle(stringResource(R.string.contents))
            if (all != null) Text(stringResource(R.string.contents_empty), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    val months = remember(all) { byMonth(all) }
    var isChoosingDate by rememberSaveable { mutableStateOf(false) }
    BookPage(modifier, header = heading, scroll = null) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                PageTitle(stringResource(R.string.contents))
                RaisedButton(
                    stringResource(R.string.go_to_date),
                    { isChoosingDate = true },
                    Modifier.padding(start = 4.dp, bottom = 8.dp),
                    R.drawable.ic_date,
                )
            }
            for (month in months) {
                item(key = month.first.toString()) { MonthTitle(month.first) }
                items(month.rows, key = { it.row.id }) { ContentsRow(it, reader) { onOpen(it.row.id, null) } }
            }
        }
    }
    if (isChoosingDate) {
        val resources = LocalResources.current
        val locale = currentLocale()
        DateDialog(
            LocalDate.parse(all.last().day),
            onChange = { day ->
                val nearest = nearest(all, day)
                val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(day)
                val message = resources.getString(R.string.nearest_page, date).takeIf { nearest.day != day.toString() }
                onOpen(nearest.id, message)
            },
            onClose = { isChoosingDate = false },
        )
    }
}

private fun byMonth(rows: List<PageRow>) =
    rows.mapIndexed { index, row -> NumberedRow(index + 1, row) }
        .asReversed()
        .groupBy { it.row.day.take("2026-12".length) }
        .map { (month, inMonth) -> Month(LocalDate.parse("$month-01"), inMonth) }

/** The first page of [day], or else of the day that is closest to it. */
private fun nearest(rows: List<PageRow>, day: LocalDate) =
    rows.minBy { abs(ChronoUnit.DAYS.between(day, LocalDate.parse(it.day))) }

@Composable
private fun MonthTitle(month: LocalDate) =
    Text(
        DateTimeFormatter.ofPattern("LLLL yyyy", currentLocale()).format(month),
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
        color = LocalDiaryColors.current.primary,
        style = MaterialTheme.typography.titleMedium,
    )

/** Day, cover photo, title and page number, like a line in the contents of a book. */
@Composable
private fun ContentsRow(numbered: NumberedRow, reader: PhotoReader, onOpen: () -> Unit) {
    val colors = LocalDiaryColors.current
    val row = numbered.row
    val day = LocalDate.parse(row.day)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 60.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        row.coverPath?.let { SmallPhoto(it, reader, Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)), row.coverCrop) }
        Column(Modifier.weight(1f)) {
            Text(
                row.title.ifBlank { row.firstWords.orEmpty().trim() }.ifBlank { stringResource(R.string.untitled) },
                color = colors.pen,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                DateTimeFormatter.ofPattern("d MMMM, EEEE", currentLocale()).format(day),
                color = colors.quiet,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Text(numbered.number.toString(), color = colors.quiet, style = MaterialTheme.typography.labelLarge)
    }
}
