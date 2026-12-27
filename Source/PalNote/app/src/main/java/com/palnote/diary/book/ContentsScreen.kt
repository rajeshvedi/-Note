package com.palnote.diary.book

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.PageTitle

@Composable
fun ContentsScreen(modifier: Modifier = Modifier) = BookPage(modifier) {
    PageTitle(stringResource(R.string.contents))
    Text(stringResource(R.string.contents_empty), style = MaterialTheme.typography.bodyLarge)
}
