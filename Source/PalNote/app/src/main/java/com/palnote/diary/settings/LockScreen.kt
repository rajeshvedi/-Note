package com.palnote.diary.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.LockAfter
import com.palnote.diary.lock.NoScreenLockDialog
import com.palnote.diary.lock.OwnerCheck
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import kotlinx.coroutines.launch

/** On or off, and how soon the diary locks. */
@Composable
fun LockScreen(lock: DiaryLock, check: OwnerCheck, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val turn = rememberLockSwitch(lock, check)
    BookPage(modifier, header = { PageHeading(onBack) }) {
        PageTitle(stringResource(R.string.diary_lock))
        LockText()
        Choices {
            Choice(R.string.on, lock.isOn) { turn(true) }
            Choice(R.string.off, !lock.isOn) { turn(false) }
        }
        if (lock.isOn) {
            Text(stringResource(R.string.lock_when), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.titleMedium)
            Column(Modifier.padding(4.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                for (after in LockAfter.entries) {
                    val isChosen = lock.lockAfter == after
                    ChoiceButton(stringResource(after.label), isChosen, Role.RadioButton, { lock.choose(after) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun LockText() = Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(R.string.lock_not_drive), style = MaterialTheme.typography.bodyLarge)
}

/** Turns the lock on or off after the phone has checked its owner. Explains it when the phone has no screen lock. */
@Composable
fun rememberLockSwitch(lock: DiaryLock, check: OwnerCheck): (on: Boolean) -> Unit {
    val scope = rememberCoroutineScope()
    var hasNoScreenLock by rememberSaveable { mutableStateOf(false) }
    if (hasNoScreenLock) NoScreenLockDialog { hasNoScreenLock = false }
    return remember(lock, check) {
        { on ->
            if (on != lock.isOn) {
                if (check.isPossible()) scope.launch { lock.turn(on, check) } else hasNoScreenLock = true
            }
        }
    }
}
