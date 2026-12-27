package com.palnote.diary.search

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.PageTitle

@Composable
fun SearchScreen(modifier: Modifier = Modifier) = BookPage(modifier) {
    PageTitle(stringResource(R.string.search))
    Text(stringResource(R.string.search_empty), style = MaterialTheme.typography.bodyLarge)
}
