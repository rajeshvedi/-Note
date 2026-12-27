package com.palnote.diary.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.PageStore
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.DateDialog
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A page has to pass all of them. Null means that the filter is off. */
data class SearchFilters(
    val from: LocalDate? = null,
    val until: LocalDate? = null,
    val category: String? = null,
    val tag: String? = null,
) {
    val isEmpty get() = this == SearchFilters()

    companion object {
        val Saver = listSaver<SearchFilters, String?>(
            save = { listOf(it.from?.toString(), it.until?.toString(), it.category, it.tag) },
            restore = { (from, until, category, tag) ->
                SearchFilters(from?.let(LocalDate::parse), until?.let(LocalDate::parse), category, tag)
            },
        )
    }
}

private enum class Filter { From, Until, Category, Tag }

/** One button for each filter. One that is on shows its value, and a tap takes it off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterBar(filters: SearchFilters, pages: PageStore, onChange: (SearchFilters) -> Unit) {
    val categories by produceState(emptyList<String>()) { value = pages.categories() }
    val tags by produceState(emptyList<String>()) { value = pages.tags() }
    var choosing by rememberSaveable { mutableStateOf<Filter?>(null) }
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(currentLocale())

    FlowRow(
        Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilterButton(R.string.from_date, filters.from?.let(format::format), { choosing = Filter.From }) { onChange(filters.copy(from = null)) }
        FilterButton(R.string.until_date, filters.until?.let(format::format), { choosing = Filter.Until }) { onChange(filters.copy(until = null)) }
        if (categories.isNotEmpty()) {
            FilterButton(R.string.category, filters.category, { choosing = Filter.Category }) { onChange(filters.copy(category = null)) }
        }
        if (tags.isNotEmpty()) {
            FilterButton(R.string.tag, filters.tag, { choosing = Filter.Tag }) { onChange(filters.copy(tag = null)) }
        }
    }

    val close = { choosing = null }
    when (choosing) {
        Filter.From -> DateDialog(filters.until ?: LocalDate.now(), { onChange(filters.copy(from = it)) }, close)
        Filter.Until -> DateDialog(filters.from ?: LocalDate.now(), { onChange(filters.copy(until = it)) }, close)
        Filter.Category -> NameChooser(R.string.category, categories, { onChange(filters.copy(category = it)) }, close)
        Filter.Tag -> NameChooser(R.string.tag, tags, { onChange(filters.copy(tag = it)) }, close)
        null -> {}
    }
}

@Composable
private fun FilterButton(label: Int, value: String?, onChoose: () -> Unit, onRemove: () -> Unit) {
    val name = stringResource(label)
    if (value == null) RaisedButton(name, onChoose)
    else ChoiceButton("$name: $value", selected = true, Role.Checkbox, onRemove, icon = R.drawable.ic_close)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameChooser(title: Int, names: List<String>, onChoose: (String) -> Unit, onClose: () -> Unit) = PaperDialog(
    title = stringResource(title),
    text = "",
    onDismiss = onClose,
    confirm = stringResource(R.string.cancel),
    onConfirm = onClose,
    dismiss = null,
) {
    FlowRow(
        Modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (name in names) {
            RaisedButton(
                name,
                onClick = {
                    onChoose(name)
                    onClose()
                },
            )
        }
    }
}
