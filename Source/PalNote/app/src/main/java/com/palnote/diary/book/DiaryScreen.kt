package com.palnote.diary.book

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.writingLines

@Composable
fun DiaryScreen(modifier: Modifier = Modifier) = BookPage(modifier) {
    Box(Modifier.weight(1f).fillMaxWidth().writingLines(), Alignment.Center) {
        Text(
            stringResource(R.string.diary_empty),
            Modifier.padding(16.dp),
            color = LocalDiaryColors.current.quiet,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}
