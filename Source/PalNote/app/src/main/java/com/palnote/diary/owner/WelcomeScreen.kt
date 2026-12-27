package com.palnote.diary.owner

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.palnote.diary.R
import com.palnote.diary.data.PageStore
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.OwnerCheck
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.settings.ENGLISH
import com.palnote.diary.settings.HINDI
import com.palnote.diary.settings.LockText
import com.palnote.diary.settings.rememberLockSwitch
import com.palnote.diary.settings.setLanguage
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import kotlinx.coroutines.launch

private const val WELCOMED = "welcomed"

private fun preferences(context: Context) = context.getSharedPreferences("welcome", Context.MODE_PRIVATE)

fun isWelcomed(context: Context) = preferences(context).getBoolean(WELCOMED, false)

fun setWelcomed(context: Context, welcomed: Boolean) = preferences(context).edit { putBoolean(WELCOMED, welcomed) }

private enum class Step { Cover, About, Owner, Lock, Backup }

/** The closed cover and a few short pages, all of which can be skipped. */
@Composable
fun WelcomeScreen(pages: PageStore, lock: DiaryLock, check: OwnerCheck, onDone: (wantsBackup: Boolean) -> Unit) {
    var at by rememberSaveable { mutableIntStateOf(0) }
    val step = Step.entries[at]
    val reader = remember(pages) { PhotoReader(pages.photos) }
    val draft = rememberOwnerDraft(pages)
    val scope = rememberCoroutineScope()
    val next: () -> Unit = { if (step == Step.entries.last()) onDone(false) else at++ }
    val back: () -> Unit = { at-- }
    BackHandler(enabled = at > 0, onBack = back)

    OpeningCover(
        isClosed = step == Step.Cover,
        cover = { Cover(ownerName = null, next) },
    ) {
        Box(Modifier.fillMaxSize().background(LocalDiaryColors.current.cover).safeDrawingPadding()) {
            when (step) {
                Step.Cover -> {}
                Step.About -> WelcomePage(R.string.welcome_title, back, main = R.string.next, onMain = next, onSkip = null) {
                    LanguageSwitch()
                    for (text in listOf(R.string.welcome_diary, R.string.welcome_private, R.string.welcome_ai, R.string.welcome_drive)) {
                        Text(stringResource(text), Modifier.padding(bottom = 14.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Step.Owner -> WelcomePage(
                    R.string.belongs_to,
                    back,
                    main = R.string.next,
                    onMain = {
                        scope.launch {
                            pages.saveOwner(draft.owner)
                            next()
                        }
                    },
                    onSkip = next,
                ) { OwnerForm(draft, pages, reader) }
                Step.Lock -> {
                    val turn = rememberLockSwitch(lock, check)
                    val wasOn = rememberSaveable { lock.isOn }
                    LaunchedEffect(lock.isOn) { if (lock.isOn && !wasOn) next() }
                    if (lock.isOn) {
                        WelcomePage(R.string.diary_lock, back, main = R.string.next, onMain = next, onSkip = { turn(false) }, skip = R.string.lock_turn_off) {
                            LockText()
                            Text(stringResource(R.string.lock_is_on), style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        WelcomePage(R.string.diary_lock, back, main = R.string.lock_turn_on, onMain = { turn(true) }, onSkip = next) {
                            LockText()
                            Text(stringResource(R.string.lock_later), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Step.Backup -> WelcomePage(R.string.welcome_backup, back, main = R.string.set_up_backup, onMain = { onDone(true) }, onSkip = next) {
                    for (text in listOf(R.string.drive_text, R.string.welcome_restore, R.string.backup_later)) {
                        Text(stringResource(text), Modifier.padding(bottom = 14.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(
    title: Int,
    onBack: () -> Unit,
    main: Int,
    onMain: () -> Unit,
    onSkip: (() -> Unit)?,
    skip: Int = R.string.skip,
    content: @Composable () -> Unit,
) =
    BookPage(
        Modifier.padding(top = 8.dp, end = 10.dp, bottom = 8.dp).imePadding(),
        header = { PageHeading(onBack) },
        footer = {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                MainButton(stringResource(main), onMain, Modifier.fillMaxWidth())
                if (onSkip != null) {
                    TextButton(onSkip, Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(skip), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) {
        PageTitle(stringResource(title))
        content()
    }

/** Shows the other language in its own script. It changes at once. */
@Composable
private fun LanguageSwitch() {
    val isHindi = currentLocale().language == HINDI
    RaisedButton(
        stringResource(if (isHindi) R.string.english else R.string.hindi),
        { setLanguage(if (isHindi) ENGLISH else HINDI) },
        Modifier.padding(4.dp),
        R.drawable.ic_language,
    )
}
