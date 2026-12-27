package com.palnote.diary.backup

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.DiaryMark
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.pressedIn
import com.palnote.diary.ui.raised
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Opened { NewKey, ShowKey }

/** Google Drive: whether the diary is safe, backing up, and bringing a backup back. */
@Composable
fun BackupScreen(backup: DiaryBackup, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val status = backup.status
    // Read here, so that the page does not start without it and then move under the finger.
    val mark by remember(backup) { backup.mark() }.collectAsState(null)
    var opened by rememberSaveable { mutableStateOf<Opened?>(null) }
    val google = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        backup.answer(result.data.takeIf { result.resultCode == Activity.RESULT_OK })
    }
    LaunchedEffect(backup.progress) {
        (backup.progress as? Progress.Asking)?.takeQuestion()?.let { google.launch(IntentSenderRequest.Builder(it).build()) }
    }
    val back = {
        when {
            opened != null -> opened = null
            backup.progress.isResult -> backup.close()
            else -> onBack()
        }
    }
    BackHandler(onBack = back)

    BookPage(modifier.imePadding(), header = { PageHeading(back) }, scrollKey = opened) {
        PageTitle(stringResource(if (opened == null) R.string.backup_and_restore else R.string.recovery_key))
        val key = status.key
        when {
            opened == Opened.NewKey -> NewKey {
                status.encryptWith(it)
                opened = null
            }
            opened == Opened.ShowKey && key != null -> KeepKey(key)
            backup.progress is Progress.Found -> ChooseBackup(backup, backup.progress as Progress.Found)
            backup.progress != Progress.None -> ProgressOfBackup(backup)
            status.isConnected -> mark?.let { Connected(backup, it, onNewKey = { opened = Opened.NewKey }, onShowKey = { opened = Opened.ShowKey }) }
            else -> NotConnected(backup)
        }
    }
}

@Composable
private fun NotConnected(backup: DiaryBackup) {
    for (text in listOf(R.string.drive_text, R.string.drive_only_own)) {
        Text(stringResource(text), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
    }
    Column(Modifier.padding(4.dp), Arrangement.spacedBy(14.dp)) {
        MainButton(stringResource(R.string.connect_drive), backup::connect, Modifier.fillMaxWidth())
        RaisedButton(stringResource(R.string.restore_my_diary), backup::find, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColumnScope.Connected(backup: DiaryBackup, mark: DiaryMark, onNewKey: () -> Unit, onShowKey: () -> Unit) {
    val status = backup.status
    val isSafe = mark.toString() == status.driveMark
    var isStoppingEncryption by rememberSaveable { mutableStateOf(false) }
    val colors = LocalDiaryColors.current

    status.account?.let { Text(it, Modifier.padding(bottom = 8.dp), color = colors.quiet, style = MaterialTheme.typography.bodyLarge) }
    Row(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(painterResource(if (isSafe) R.drawable.ic_tick else R.drawable.ic_about), null, Modifier.size(24.dp), tint = if (isSafe) colors.primary else colors.error)
        Text(
            stringResource(if (isSafe) R.string.backed_up else if (status.driveTime == null) R.string.not_backed_up else R.string.changes_not_backed_up),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    status.driveTime?.let { Text(stringResource(R.string.last_backup, timeText(it)), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge) }
    Column(Modifier.padding(4.dp, 14.dp), Arrangement.spacedBy(14.dp)) {
        MainButton(stringResource(R.string.back_up_now), backup::backUp, Modifier.fillMaxWidth())
        RaisedButton(stringResource(R.string.restore_my_diary), backup::find, Modifier.fillMaxWidth())
    }

    Section(R.string.encrypt_backup, R.string.encrypt_text)
    OnOff(status.key != null) { on -> if (on) onNewKey() else isStoppingEncryption = true }
    if (status.key != null) RaisedButton(stringResource(R.string.show_key), onShowKey, Modifier.padding(4.dp, 14.dp, 4.dp, 4.dp))
    Section(R.string.reminder, R.string.reminder_text)
    OnOff(status.isReminderOn) { status.turnReminder(it) }
    Section(R.string.disconnect_drive, R.string.disconnect_text)
    RaisedButton(stringResource(R.string.disconnect_drive), backup::disconnect, Modifier.padding(4.dp))

    if (isStoppingEncryption) {
        PaperDialog(
            title = stringResource(R.string.stop_encryption_title),
            text = stringResource(R.string.stop_encryption_text),
            onDismiss = { isStoppingEncryption = false },
            confirm = stringResource(R.string.off),
            onConfirm = {
                isStoppingEncryption = false
                status.encryptWith(null)
            },
        )
    }
}

@Composable
private fun OnOff(isOn: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.padding(4.dp).fillMaxWidth().selectableGroup(), Arrangement.spacedBy(14.dp)) {
        ChoiceButton(stringResource(R.string.on), isOn, Role.RadioButton, { if (!isOn) onChange(true) }, Modifier.weight(1f))
        ChoiceButton(stringResource(R.string.off), !isOn, Role.RadioButton, { if (isOn) onChange(false) }, Modifier.weight(1f))
    }

/** Encryption starts only after the user says that the key is kept somewhere else. */
@Composable
private fun NewKey(onKept: (RecoveryKey) -> Unit) {
    var text by rememberSaveable { mutableStateOf(RecoveryKey.create().text) }
    var isKept by rememberSaveable { mutableStateOf(false) }
    val key = remember(text) { checkNotNull(RecoveryKey.read(text)) }
    KeepKey(key)
    ChoiceButton(stringResource(R.string.key_is_kept), isKept, Role.Checkbox, { isKept = !isKept }, Modifier.padding(4.dp, 14.dp).fillMaxWidth())
    MainButton(stringResource(R.string.encrypt_backup), { onKept(key) }, Modifier.padding(4.dp).fillMaxWidth(), enabled = isKept)
}

@Composable
private fun KeepKey(key: RecoveryKey) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isNotSaved by rememberSaveable { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            scope.launch {
                isNotSaved = !withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write("PalNote: ${key.text}\n".toByteArray()) } != null
                    } catch (_: IOException) {
                        false
                    }
                }
            }
        }
    }
    Text(stringResource(R.string.recovery_key_text), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
    Text(
        key.text.replace("-", " - "),
        Modifier.padding(4.dp).fillMaxWidth().pressedIn().padding(14.dp),
        color = LocalDiaryColors.current.pen,
        style = MaterialTheme.typography.titleMedium,
    )
    FlowRow(Modifier.padding(4.dp, 14.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp)) {
        RaisedButton(stringResource(R.string.copy), { copySecret(context, key.text) })
        RaisedButton(stringResource(R.string.save_in_file), { save.launch("PalNote recovery key.txt") }, icon = R.drawable.ic_file)
    }
    if (isNotSaved) Text(stringResource(R.string.backup_cannot_write), color = LocalDiaryColors.current.error, style = MaterialTheme.typography.bodyLarge)
}

/** Newer phones then do not show the key when it is copied. */
private fun copySecret(context: Context, text: String) {
    val clip = ClipData.newPlainText(context.getString(R.string.recovery_key), text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

@Composable
private fun ChooseBackup(backup: DiaryBackup, found: Progress.Found) {
    val typed = rememberTextFieldState()
    var isWrong by rememberSaveable { mutableStateOf(false) }
    var needsKey by rememberSaveable { mutableStateOf<String?>(null) }
    val asked = found.backups.find { it.name == needsKey }
    if (found.backups.isEmpty()) {
        Text(stringResource(R.string.no_backup_found), Modifier.padding(bottom = 14.dp), style = MaterialTheme.typography.bodyLarge)
        MainButton(stringResource(R.string.ok), backup::close, Modifier.padding(4.dp))
    } else if (asked != null) {
        Text(stringResource(R.string.type_key), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Column(Modifier.padding(4.dp).fillMaxWidth().pressedIn().padding(14.dp)) {
            PaperField(
                typed,
                stringResource(R.string.recovery_key),
                MaterialTheme.typography.titleMedium,
                lineLimits = TextFieldLineLimits.MultiLine(),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            )
        }
        if (isWrong) {
            Text(
                stringResource(R.string.backup_wrong_key),
                Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = LocalDiaryColors.current.error,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        MainButton(
            stringResource(R.string.restore),
            {
                val key = RecoveryKey.read(typed.text.toString())
                if (key?.id == asked.keyId) backup.download(asked, key) else isWrong = true
            },
            Modifier.padding(4.dp, 14.dp).fillMaxWidth(),
            enabled = typed.text.isNotBlank(),
        )
    } else {
        Text(stringResource(R.string.choose_backup), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Column(Modifier.padding(4.dp), Arrangement.spacedBy(14.dp)) {
            for (one in found.backups) {
                val phone = stringResource(if (backup.isFromThisPhone(one, found)) R.string.this_phone else R.string.another_phone)
                RaisedButton(
                    "${timeText(one.createdAt)}\n${pluralStringResource(R.plurals.pages, one.pageCount, one.pageCount)} · $phone",
                    {
                        val key = backup.status.key
                        if (one.keyId == null || one.keyId == key?.id) backup.download(one, key) else needsKey = one.name
                    },
                    Modifier.fillMaxWidth(),
                    icon = if (one.keyId == null) R.drawable.ic_file else R.drawable.ic_lock,
                )
            }
            RaisedButton(stringResource(R.string.cancel), backup::close, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun timeText(time: Long) = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT)
    .withLocale(currentLocale()).format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))

/** True when the diary has changes that have been nowhere else for a week. */
@Composable
fun rememberNeedsBackup(backup: DiaryBackup): Boolean {
    val mark by remember(backup) { backup.mark() }.collectAsState(null)
    val status = backup.status
    val needsBackup by produceState(false, mark, status.safeMark, status.isReminderOn, status.remindedTime) {
        value = mark?.let { backup.needsReminder(it) } == true
    }
    return needsBackup
}

/** Lies on the open page of the diary until the user backs up or puts it aside. */
@Composable
fun BackupReminder(backup: DiaryBackup, onOpen: () -> Unit) =
    Column(Modifier.padding(4.dp).fillMaxWidth().raised().padding(14.dp), Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MainButton(stringResource(R.string.back_up_now), onOpen)
            RaisedButton(stringResource(R.string.not_now), backup::remindLater)
        }
    }
