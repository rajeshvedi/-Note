package com.palnote.diary.book

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.lineGap
import com.palnote.diary.ui.writingLines

private const val EMPTY_LINES_ABOVE = 4

@Composable
fun DiaryScreen(modifier: Modifier = Modifier) = BookPage(modifier) {
    val style = MaterialTheme.typography.headlineSmall
    val lineGap = with(LocalDensity.current) { lineGap(style) }
    Text(
        stringResource(R.string.diary_empty),
        Modifier.weight(1f).fillMaxWidth().writingLines(style).padding(top = lineGap * EMPTY_LINES_ABOVE),
        color = LocalDiaryColors.current.quiet,
        textAlign = TextAlign.Center,
        style = style,
    )
}
