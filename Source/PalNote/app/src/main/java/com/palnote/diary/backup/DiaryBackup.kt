package com.palnote.diary.backup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.PageStore
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Task { Export, Import, PutBack }

sealed interface Progress {
    data object None : Progress

    /** [total] is 0 when it is not known. */
    data class Running(val task: Task, val done: Int = 0, val total: Int = 0) : Progress

    data class Exported(val result: ExportResult) : Progress

    /** The backup is good. The user may still have to choose what happens to the pages on the phone. */
    data class Checked(val backup: CheckedBackup, val hasPages: Boolean, val hasOtherOwner: Boolean) : Progress

    data class PutBack(val pageCount: Int, val missingCount: Int) : Progress

    data class Failed(val task: Task, val problem: BackupProblem) : Progress
}

/** A file that the user chose in another app of the phone. */
class ChosenFile(val write: () -> OutputStream, val read: () -> InputStream, val delete: () -> Unit = {})

/**
 * Runs one export or import at a time. There is one for the whole app, so the work goes on when the phone is turned or
 * the diary locks itself.
 */
class DiaryBackup(
    private val pages: PageStore,
    database: DiaryDatabase,
    private val readPreferences: () -> Preferences,
    private val usePreferences: (Preferences) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val exporting = DiaryExport(database, pages.photos)
    private val importing = DiaryImport(database, pages.photos)
    private var job: Job? = null

    var progress by mutableStateOf<Progress>(Progress.None)
        private set

    fun exportTo(file: ChosenFile) = run(Task.Export, BackupProblem.CANNOT_WRITE) { onProgress ->
        try {
            Progress.Exported(exporting.writeAndCheck(file, readPreferences(), onProgress))
        } catch (e: Throwable) {
            // Half a file would look like a good one.
            file.delete()
            throw e
        }
    }

    /** Only reads and checks the file. [putBack] follows when the user has chosen. */
    fun importFrom(file: ChosenFile) = run(Task.Import, BackupProblem.CANNOT_READ) { onProgress ->
        checked(file.read().use { importing.read(it, onProgress) })
    }

    private suspend fun checked(backup: CheckedBackup) =
        Progress.Checked(backup, importing.hasPages(), importing.hasOtherOwner(backup))

    fun putBack(checked: Progress.Checked, how: PutBack, useOtherOwner: Boolean) = run(Task.PutBack, BackupProblem.NO_SPACE) {
        importing.apply(checked.backup, how, useOtherOwner)
        pages.indexMissingPages()
        val data = checked.backup.data
        if (how == PutBack.Replace || !checked.hasPages) {
            withContext(Dispatchers.Main) { usePreferences(Preferences(data.language, data.isDark)) }
        }
        Progress.PutBack(data.pageCount, checked.backup.manifest.missing.size)
    }

    fun cancel() {
        job?.cancel()
    }

    /** The user has read the result, or does not want the backup that was read. */
    fun close() {
        (progress as? Progress.Checked)?.let { checked -> scope.launch(Dispatchers.IO) { importing.discard(checked.backup) } }
        progress = Progress.None
    }

    private fun run(task: Task, otherProblem: BackupProblem, action: suspend (OnProgress) -> Progress) {
        if (progress is Progress.Running) return
        progress = Progress.Running(task)
        job = scope.launch {
            progress = try {
                withContext(Dispatchers.IO) {
                    action { done, total -> scope.launch { if (progress is Progress.Running) progress = Progress.Running(task, done, total) } }
                }
            } catch (_: CancellationException) {
                Progress.None
            } catch (e: BackupException) {
                Progress.Failed(task, e.problem)
            } catch (_: IOException) {
                Progress.Failed(task, otherProblem)
            } catch (_: SecurityException) {
                Progress.Failed(task, otherProblem)
            }
        }
    }
}
