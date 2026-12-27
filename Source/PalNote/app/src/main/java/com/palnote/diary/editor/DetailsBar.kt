package com.palnote.diary.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Memory
import com.palnote.diary.data.PageStore
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.pressedIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class Detail { Date, Category, Tags }

/** Date, category and tags, always in reach above the keyboard. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailsBar(onOpen: (Detail) -> Unit) =
    FlowRow(
        Modifier.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RaisedButton(stringResource(R.string.date), { onOpen(Detail.Date) }, icon = R.drawable.ic_date)
        RaisedButton(stringResource(R.string.category), { onOpen(Detail.Category) }, icon = R.drawable.ic_category)
        RaisedButton(stringResource(R.string.tags), { onOpen(Detail.Tags) }, icon = R.drawable.ic_tag)
    }

@Composable
fun DetailDialog(detail: Detail, memory: Memory, pages: PageStore, onChange: (Memory) -> Unit, onClose: () -> Unit) =
    when (detail) {
        Detail.Date -> DateDialog(memory.day, { onChange(memory.copy(day = it)) }, onClose)
        Detail.Category -> NamesDialog(
            title = stringResource(R.string.category),
            hint = stringResource(R.string.new_category),
            chosen = listOfNotNull(memory.category),
            readKnown = pages::categories,
            onlyOne = true,
            onDone = { onChange(memory.copy(category = it.lastOrNull())) },
            onClose = onClose,
        )
        Detail.Tags -> NamesDialog(
            title = stringResource(R.string.tags),
            hint = stringResource(R.string.new_tags),
            chosen = memory.tags,
            readKnown = pages::tags,
            onlyOne = false,
            onDone = { onChange(memory.copy(tags = it)) },
            onClose = onClose,
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(day: LocalDate, onChange: (LocalDate) -> Unit, onClose: () -> Unit) {
    val paper = DatePickerDefaults.colors(containerColor = LocalDiaryColors.current.paper)
    val picker = rememberDatePickerState(day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            MainButton(
                stringResource(R.string.done),
                onClick = {
                    picker.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate()) }
                    onClose()
                },
                Modifier.padding(end = 16.dp, bottom = 16.dp),
            )
        },
        colors = paper,
    ) { DatePicker(picker, showModeToggle = false, colors = paper) }
}

/** Known names to tap, and a place to type new ones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NamesDialog(
    title: String,
    hint: String,
    chosen: List<String>,
    readKnown: suspend () -> List<String>,
    onlyOne: Boolean,
    onDone: (List<String>) -> Unit,
    onClose: () -> Unit,
) {
    val known by produceState(emptyList<String>()) { value = readKnown() }
    var selected by rememberSaveable { mutableStateOf(chosen) }
    val typed = rememberTextFieldState()

    PaperDialog(
        title = title,
        text = "",
        onDismiss = onClose,
        confirm = stringResource(R.string.done),
        onConfirm = {
            val new = if (onlyOne) listOf(typed.text.toString()) else typed.text.split(',', '،', '\n')
            val names = selected + new.map { it.trim() }.filter { it.isNotEmpty() }
            onDone(names.distinctBy { it.lowercase() })
            onClose()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FlowRow(
                Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (name in (selected + known).distinct().sortedBy { it.lowercase() }) {
                    val isSelected = name in selected
                    ChoiceButton(name, isSelected, if (onlyOne) Role.RadioButton else Role.Checkbox, onChoose = {
                        selected = if (isSelected) selected - name else if (onlyOne) listOf(name) else selected + name
                    })
                }
            }
            PaperField(
                typed,
                hint,
                MaterialTheme.typography.bodyLarge,
                Modifier.pressedIn().padding(14.dp),
                if (onlyOne) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            )
        }
    }
}
