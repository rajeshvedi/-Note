package com.palnote.diary.lock

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.palnote.diary.R
import com.palnote.diary.owner.Cover
import com.palnote.diary.ui.PaperDialog
import kotlinx.coroutines.launch

/** The closed diary. Only its cover and the owner's name can be seen. A locked one asks the phone when the user opens it. */
@Composable
fun ClosedDiary(ownerName: String?, lock: DiaryLock, check: OwnerCheck, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var hasNoScreenLock by remember { mutableStateOf(false) }

    suspend fun open() {
        if (lock.isLocked) {
            hasNoScreenLock = !check.isPossible()
            if (!hasNoScreenLock) lock.unlock(check)
        }
        if (!lock.isLocked) onOpen()
    }
    Cover(ownerName, { scope.launch { open() } }, modifier, isLocked = lock.isLocked)
    if (hasNoScreenLock) NoScreenLockDialog { hasNoScreenLock = false }
}

/** The lock uses the phone's own screen lock, so without one there is nothing to unlock with. */
@Composable
fun NoScreenLockDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    PaperDialog(
        title = stringResource(R.string.no_screen_lock),
        text = stringResource(R.string.no_screen_lock_text),
        onDismiss = onClose,
        confirm = stringResource(R.string.open_phone_settings),
        onConfirm = {
            onClose()
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        },
    )
}
