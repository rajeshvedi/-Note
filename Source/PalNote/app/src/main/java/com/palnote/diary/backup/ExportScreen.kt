package com.palnote.diary.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.raised
import java.io.FileNotFoundException
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The whole diary in one file, and back again, without a cloud account. */
@Composable
fun ExportScreen(backup: DiaryBackup, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val resolver = LocalContext.current.contentResolver
    var isWarned by rememberSaveable { mutableStateOf(false) }
    val chooseTarget = rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) backup.exportTo(chosenFile(uri, resolver))
    }
    val chooseSource = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) backup.importFrom(chosenFile(uri, resolver))
    }

    BookPage(modifier, header = { PageHeading(onBack) }) {
        PageTitle(stringResource(R.string.export_and_import))
        if (backup.progress is Progress.None) {
            Section(R.string.export_title, R.string.export_text)
            MainButton(stringResource(R.string.export_button), { isWarned = true }, Modifier.fillMaxWidth().padding(4.dp))
            Section(R.string.import_title, R.string.import_text)
            RaisedButton(
                stringResource(R.string.import_button),
                { chooseSource.launch(arrayOf("*/*")) },
                Modifier.fillMaxWidth().padding(4.dp),
                R.drawable.ic_file,
            )
        } else {
            ProgressOfBackup(backup)
        }
    }
    if (isWarned) {
        PaperDialog(
            title = stringResource(R.string.not_encrypted_title),
            text = stringResource(R.string.not_encrypted_text),
            onDismiss = { isWarned = false },
            confirm = stringResource(R.string.continue_writing),
            onConfirm = {
                isWarned = false
                chooseTarget.launch("PalNote ${LocalDate.now()}.palnote")
            },
        )
    }
}

@Composable
fun Section(@StringRes title: Int, @StringRes text: Int) {
    Text(stringResource(title), Modifier.padding(top = 18.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    Text(stringResource(text), Modifier.padding(top = 4.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyLarge)
}

/** What is going on, what came of it, and the questions in between. */
@Composable
fun ColumnScope.ProgressOfBackup(backup: DiaryBackup) {
    BackHandler(enabled = backup.progress.isResult, onBack = backup::close)
    when (val progress = backup.progress) {
        Progress.None -> {}
        is Progress.Running -> Running(progress.task, progress.done, progress.total, backup::cancel)
        is Progress.Asking -> Running(progress.task, 0, 0, backup::cancel)
        // Only the page for Google Drive finds backups, and shows them itself.
        is Progress.Found -> {}
        is Progress.BackedUp -> progress.result.run {
            Result(R.string.backed_up, pluralStringResource(R.plurals.pages, pageCount, pageCount), missing(missingCount), backup::close)
        }
        is Progress.Checked -> ChoosePutBack(progress, backup)
        is Progress.Exported -> progress.result.run {
            Result(
                R.string.export_done,
                pluralStringResource(R.plurals.pages, pageCount, pageCount) + " · " + pluralStringResource(R.plurals.photos_shared, photoCount, photoCount),
                missing(missingCount),
                backup::close,
            )
        }
        is Progress.PutBack -> progress.run {
            Result(R.string.put_back_done, pluralStringResource(R.plurals.pages, pageCount, pageCount), missing(missingCount), backup::close)
        }
        is Progress.Failed -> {
            Result(R.string.did_not_work, stringResource(progress.problem.message), null, backup::close)
            val again = when (progress.task) {
                Task.Connect -> backup::connect
                Task.BackUp -> backup::backUp
                Task.Find, Task.Download -> backup::find
                else -> null
            }
            if (again != null) {
                RaisedButton(
                    stringResource(R.string.try_again),
                    {
                        backup.close()
                        again()
                    },
                    Modifier.padding(top = 14.dp).padding(4.dp),
                )
            }
        }
    }
}

@Composable
private fun missing(count: Int) = if (count == 0) null else pluralStringResource(R.plurals.photos_missing, count, count)

@Composable
private fun Running(task: Task, done: Int, total: Int, onCancel: () -> Unit) {
    val colors = LocalDiaryColors.current
    val title = when (task) {
        Task.Export -> R.string.exporting
        Task.Import -> R.string.reading_backup
        Task.PutBack -> R.string.putting_back
        Task.Connect, Task.Find -> R.string.asking_google
        Task.BackUp -> R.string.backing_up
        Task.Download -> R.string.downloading
    }
    Text(stringResource(title), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
    val bar = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    if (total > 0) {
        LinearProgressIndicator({ done.toFloat() / total }, bar, colors.primary, colors.writingLine)
    } else {
        LinearProgressIndicator(bar, colors.primary, colors.writingLine)
    }
    // The last step is quick and must not stop halfway.
    if (task != Task.PutBack) RaisedButton(stringResource(R.string.cancel), onCancel, Modifier.padding(4.dp))
}

@Composable
private fun Result(@StringRes title: Int, text: String, warning: String?, onClose: () -> Unit) =
    Column(Modifier.padding(4.dp).fillMaxWidth().raised().padding(14.dp), Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(title),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (warning != null) Text(warning, color = LocalDiaryColors.current.error, style = MaterialTheme.typography.bodyLarge)
        MainButton(stringResource(R.string.ok), onClose)
    }

/** A diary that already has pages is never changed without asking. */
@Composable
private fun ChoosePutBack(checked: Progress.Checked, backup: DiaryBackup) {
    val manifest = checked.backup.manifest
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale())
        .format(Instant.ofEpochMilli(manifest.createdAt).atZone(ZoneId.systemDefault()))
    var useOtherOwner by rememberSaveable { mutableStateOf(false) }
    var isReplacing by rememberSaveable { mutableStateOf(false) }

    Text(
        stringResource(R.string.backup_from, date) + "\n" + pluralStringResource(R.plurals.pages, manifest.pageCount, manifest.pageCount),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyLarge,
    )
    if (checked.hasOtherOwner) {
        Text(stringResource(R.string.which_owner), Modifier.padding(top = 18.dp, bottom = 10.dp), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.padding(4.dp).selectableGroup(), Arrangement.spacedBy(14.dp)) {
            for ((text, other) in listOf(R.string.owner_here to false, R.string.owner_there to true)) {
                ChoiceButton(stringResource(text), useOtherOwner == other, Role.RadioButton, { useOtherOwner = other }, Modifier.fillMaxWidth())
            }
        }
    }
    if (checked.hasPages) {
        Section(R.string.merge, R.string.merge_text)
        MainButton(stringResource(R.string.merge), { backup.putBack(checked, PutBack.Merge, useOtherOwner) }, Modifier.fillMaxWidth().padding(4.dp))
        Section(R.string.replace, R.string.replace_text)
        RaisedButton(stringResource(R.string.replace), { isReplacing = true }, Modifier.fillMaxWidth().padding(4.dp))
    } else {
        MainButton(
            stringResource(R.string.restore),
            { backup.putBack(checked, PutBack.Merge, useOtherOwner) },
            Modifier.padding(top = 14.dp).fillMaxWidth().padding(4.dp),
        )
    }
    RaisedButton(stringResource(R.string.cancel), backup::close, Modifier.padding(top = 14.dp).fillMaxWidth().padding(4.dp))
    if (isReplacing) {
        PaperDialog(
            title = stringResource(R.string.replace_title),
            text = stringResource(R.string.replace_text) + "\n\n" + stringResource(R.string.delete_permanently_text),
            onDismiss = { isReplacing = false },
            confirm = stringResource(R.string.replace),
            onConfirm = {
                isReplacing = false
                backup.putBack(checked, PutBack.Replace, useOtherOwner = true)
            },
        )
    }
}

private fun chosenFile(uri: Uri, resolver: ContentResolver) = ChosenFile(
    write = { resolver.openOutputStream(uri, "wt") ?: throw IOException("The file cannot be written") },
    read = { resolver.openInputStream(uri) ?: throw IOException("The file cannot be read") },
    delete = {
        try {
            DocumentsContract.deleteDocument(resolver, uri)
        } catch (_: FileNotFoundException) {
            // Nothing was written.
        } catch (_: UnsupportedOperationException) {
            // The other app does not let files be deleted. Without its last part the file is refused when it is read.
        }
    },
)

private val BackupProblem.message
    get() = when (this) {
        BackupProblem.DAMAGED -> R.string.backup_damaged
        BackupProblem.TOO_NEW -> R.string.backup_too_new
        BackupProblem.NOT_A_DIARY -> R.string.backup_not_a_diary
        BackupProblem.NO_SPACE -> R.string.backup_no_space
        BackupProblem.CANNOT_WRITE -> R.string.backup_cannot_write
        BackupProblem.CANNOT_READ -> R.string.backup_cannot_read
        BackupProblem.NO_NETWORK -> R.string.backup_no_network
        BackupProblem.CLOUD_FULL -> R.string.backup_cloud_full
        BackupProblem.SIGN_IN -> R.string.backup_sign_in
        BackupProblem.WRONG_KEY -> R.string.backup_wrong_key
    }
