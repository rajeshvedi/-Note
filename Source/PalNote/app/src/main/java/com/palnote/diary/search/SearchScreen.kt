package com.palnote.diary.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.PageRow
import com.palnote.diary.data.PageStore
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.IconAction
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.pressedIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** [pages] is null when nothing was asked for. [input] is what they were found with. */
private class Results(val input: String, val pages: List<PageRow>?)

/** With [isTyping] the keyboard opens at once. [onTyping] is told when it did, so that it does so only once. */
@Composable
fun SearchScreen(
    pages: PageStore,
    onOpen: (pageId: String) -> Unit,
    modifier: Modifier = Modifier,
    isTyping: Boolean = false,
    onTyping: () -> Unit = {},
) {
    val refs by remember(pages) { pages.pages() }.collectAsState(null)
    val field = rememberTextFieldState()
    var filters by rememberSaveable(stateSaver = SearchFilters.Saver) { mutableStateOf(SearchFilters()) }
    val input = field.text.toString()
    val results by produceState<Results?>(null, input, filters, refs) {
        val words = searchQuery(input)
        val isAsked = words != null || !filters.isEmpty
        value = Results(input, if (isAsked) pages.search(words, filters) else null)
    }

    BookPage(modifier.imePadding(), scroll = null) {
        PageTitle(stringResource(R.string.search))
        when (refs?.isEmpty()) {
            null -> {}
            true -> Text(stringResource(R.string.search_empty), style = MaterialTheme.typography.bodyLarge)
            false -> {
                SearchField(field, isTyping, onTyping)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item { FilterBar(filters, pages, onChange = { filters = it }) }
                    results?.let { shown ->
                        item { ResultCount(shown.pages?.size, !filters.isEmpty, onClearFilters = { filters = SearchFilters() }) }
                        items(shown.pages.orEmpty(), key = { it.id }) { row -> ResultRow(row, shown.input, pages) { onOpen(row.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(field: TextFieldState, isTyping: Boolean, onTyping: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(isTyping) {
        if (!isTyping) return@LaunchedEffect
        focus.requestFocus()
        keyboard?.show()
        onTyping()
    }
    Row(
        Modifier.padding(4.dp).fillMaxWidth().pressedIn().padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaperField(
            field,
            stringResource(R.string.search_hint),
            MaterialTheme.typography.bodyLarge,
            Modifier.weight(1f).heightIn(min = 52.dp).focusRequester(focus),
            TextFieldLineLimits.SingleLine,
            KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { keyboard?.hide() },
        )
        if (field.text.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.clear), field::clearText)
    }
}

@Composable
private fun ResultCount(count: Int?, hasFilters: Boolean, onClearFilters: () -> Unit) =
    Column(Modifier.padding(start = 4.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            when (count) {
                null -> stringResource(R.string.search_help)
                0 -> stringResource(R.string.nothing_found)
                else -> pluralStringResource(R.plurals.pages_found, count, count)
            },
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = LocalDiaryColors.current.quiet,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (count == 0 && hasFilters) RaisedButton(stringResource(R.string.clear_filters), onClearFilters)
    }

@Composable
private fun ResultRow(row: PageRow, input: String, pages: PageStore, onOpen: () -> Unit) {
    val colors = LocalDiaryColors.current
    val note by produceState(row.firstWords.orEmpty(), row, input) { value = partAroundFound(pages.note(row.id), input) }
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale()).format(LocalDate.parse(row.day))
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 4.dp, vertical = 10.dp)) {
        if (row.title.isNotBlank()) {
            Text(marked(row.title, input), color = colors.pen, style = MaterialTheme.typography.headlineSmall)
        }
        Text(date, color = colors.quiet, style = MaterialTheme.typography.labelLarge)
        if (note.isNotBlank()) {
            Text(marked(note, input), maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** The found words look as if they were marked with a highlighter. */
@Composable
private fun marked(text: String, input: String): AnnotatedString {
    val colors = LocalDiaryColors.current
    val marker = SpanStyle(colors.onHighlighter, background = colors.highlighter, fontWeight = FontWeight.Bold)
    return buildAnnotatedString {
        append(text)
        for (word in foundWords(text, input)) addStyle(marker, word.first, word.last + 1)
    }
}
