package com.palnote.diary.book

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoView
import com.palnote.diary.media.shape
import com.palnote.diary.media.tilts
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.writingLines
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * One memory as it is read. Parts that are empty leave no gap. [answers] of AI apps stay apart from the note. The date
 * ends the page, in the corner beside the [button]. [corner] is at the top right, in the line of the title.
 */
@Composable
fun DiaryPage(
    memory: Memory,
    reader: PhotoReader,
    answers: @Composable () -> Unit = {},
    button: @Composable () -> Unit = {},
    corner: @Composable () -> Unit = {},
    onOpenPhoto: (photoId: String, crop: Crop?) -> Unit,
) {
    val colors = LocalDiaryColors.current
    SelectionContainer {
        Column {
            Row {
                Text(memory.title, Modifier.weight(1f), color = colors.pen, style = MaterialTheme.typography.headlineMedium)
                corner()
            }
            PagePhotos(memory, reader, onOpenPhoto)
            if (memory.note.isNotBlank()) {
                val style = MaterialTheme.typography.headlineSmall
                Text(memory.note, Modifier.fillMaxWidth().writingLines(style), color = colors.pen, style = style)
            }
        }
    }
    answers()
    PageLabels(memory)
    Row(Modifier.fillMaxWidth().padding(top = 24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        button()
        PageDate(memory.day, Modifier.weight(1f), TextAlign.End)
    }
}

/** Two photos share the width by their shapes, so that the page stays short. */
@Composable
private fun PagePhotos(memory: Memory, reader: PhotoReader, onOpen: (photoId: String, crop: Crop?) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        val tilts = tilts(memory.photos.map { it.id })
        memory.photos.forEachIndexed { index, photo ->
            val crop = memory.crops[photo.id]
            PhotoView(photo, crop, tilts[index], reader, { onOpen(photo.id, crop) }, Modifier.weight(photo.shape(crop).coerceIn(0.7f, 1.4f)))
        }
    }

/** One quiet line, because the memory matters more than its date. */
@Composable
fun PageDate(day: LocalDate, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    val locale = currentLocale()
    val spoken = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(day)
    Text(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(day),
        modifier.semantics { contentDescription = spoken },
        color = LocalDiaryColors.current.quiet,
        textAlign = textAlign,
        style = MaterialTheme.typography.labelMedium,
    )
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
