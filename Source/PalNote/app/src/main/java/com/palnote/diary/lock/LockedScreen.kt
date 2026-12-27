package com.palnote.diary.lock

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.palnote.diary.R
import com.palnote.diary.owner.Cover
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PaperDialog
import kotlinx.coroutines.launch

/** Only the closed cover and the name can be seen. The phone asks at once, and again when Unlock is tapped. */
@Composable
fun LockedScreen(ownerName: String?, lock: DiaryLock, check: OwnerCheck, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var hasNoScreenLock by remember { mutableStateOf(false) }

    suspend fun unlock() {
        hasNoScreenLock = !check.isPossible()
        if (!hasNoScreenLock) lock.unlock(check)
    }
    LaunchedEffect(Unit) {
        lifecycle.withResumed {}
        unlock()
    }
    Cover(ownerName, stringResource(R.string.unlock), { scope.launch { unlock() } }, modifier) {
        Text(
            stringResource(R.string.diary_locked),
            Modifier.fillMaxWidth(),
            color = LocalDiaryColors.current.gold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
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
