package com.palnote.diary.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.backup.Section
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import kotlinx.coroutines.launch

/** What stays on the phone, and how to remove it. [deleteEverything] returns after the user was checked, or did not pass. */
@Composable
fun PrivacyScreen(deleteEverything: suspend () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var isAsking by rememberSaveable { mutableStateOf(false) }
    BookPage(modifier, header = { PageHeading(onBack) }) {
        PageTitle(stringResource(R.string.privacy))
        for (text in listOf(R.string.welcome_private, R.string.welcome_ai, R.string.welcome_drive)) {
            Text(stringResource(text), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
        }
        Section(R.string.delete_diary, R.string.delete_diary_text)
        RaisedButton(
            stringResource(R.string.delete_diary),
            { isAsking = true },
            Modifier.fillMaxWidth().padding(4.dp),
            R.drawable.ic_torn_out,
        )
    }
    if (isAsking) {
        PaperDialog(
            title = stringResource(R.string.delete_diary_title),
            text = stringResource(R.string.delete_diary_text) + "\n\n" + stringResource(R.string.delete_permanently_text),
            onDismiss = { isAsking = false },
            confirm = stringResource(R.string.delete_permanently),
            onConfirm = {
                isAsking = false
                scope.launch { deleteEverything() }
            },
        )
    }
}
