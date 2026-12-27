package com.palnote.diary.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoView
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.writingLines
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** One memory as it is read. Parts that are empty leave no gap. [answers] of AI apps stay apart from the note. */
@Composable
fun DiaryPage(memory: Memory, reader: PhotoReader, answers: @Composable () -> Unit = {}, onOpenPhoto: (String) -> Unit) {
    val colors = LocalDiaryColors.current
    PageDate(memory.day)
    SelectionContainer {
        Column {
            if (memory.title.isNotBlank()) {
                Text(memory.title, color = colors.pen, style = MaterialTheme.typography.headlineMedium)
            }
            memory.photos.forEachIndexed { index, photo ->
                PhotoView(photo, index, reader, onOpen = { onOpenPhoto(photo.id) })
            }
            if (memory.note.isNotBlank()) {
                val style = MaterialTheme.typography.headlineSmall
                Text(memory.note, Modifier.fillMaxWidth().writingLines(style), color = colors.pen, style = style)
            }
        }
    }
    answers()
    PageLabels(memory)
}

/** A large day number with the weekday and month, as in a dated diary. */
@Composable
fun PageDate(day: LocalDate, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val colors = LocalDiaryColors.current
    val spoken = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(day)
    FlowRow(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(day.dayOfMonth.toString(), color = colors.primary, style = MaterialTheme.typography.displaySmall)
        Column {
            Text(DateTimeFormatter.ofPattern("EEEE", locale).format(day), color = colors.ink, style = MaterialTheme.typography.labelLarge)
            Text(DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(day), color = colors.quiet, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Category and tags as small paper labels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageLabels(memory: Memory) {
    val colors = LocalDiaryColors.current
    if (memory.category == null && memory.tags.isEmpty()) return
    FlowRow(
        Modifier.padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        memory.category?.let { Label(it, colors.settingsTab) }
        memory.tags.forEach { Label(it, colors.searchTab) }
    }
}

@Composable
private fun Label(text: String, color: Color) =
    Text(
        text,
        Modifier.background(color, ButtonShape).padding(horizontal = 12.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelLarge,
    )
