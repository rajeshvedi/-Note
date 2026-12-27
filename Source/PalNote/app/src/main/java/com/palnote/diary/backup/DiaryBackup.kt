package com.palnote.diary.backup

import android.content.Intent
import android.content.IntentSender
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.DiaryMark
import com.palnote.diary.data.PageStore
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Task { Export, Import, PutBack, Connect, BackUp, Find, Download }

sealed interface Progress {
    data object None : Progress

    /** [total] is 0 when it is not known. */
    data class Running(val task: Task, val done: Int = 0, val total: Int = 0) : Progress

    /** Google wants to ask the user something in its own window. */
    class Asking(val task: Task, private var question: IntentSender?) : Progress {
        /** The window is opened only once, also when the phone is turned. */
        fun takeQuestion() = question.also { question = null }
    }

    data class BackedUp(val result: BackupResult) : Progress

    data class Found(val backups: List<CloudBackup>, val phone: String) : Progress

    data class Exported(val result: ExportResult) : Progress

    /** The backup is good. The user may still have to choose what happens to the pages on the phone. */
    data class Checked(val backup: CheckedBackup, val hasPages: Boolean, val hasOtherOwner: Boolean) : Progress

    data class PutBack(val pageCount: Int, val missingCount: Int) : Progress

    data class Failed(val task: Task, val problem: BackupProblem) : Progress

    /** Something that the user reads or decides, and can leave. */
    val isResult get() = this !is None && this !is Running && this !is Asking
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
    val status: BackupStatus,
    private val access: CloudAccess,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = database.backup()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val exporting = DiaryExport(database, pages.photos)
    private val importing = DiaryImport(database, pages.photos)
    private var job: Job? = null
    private var answer: CompletableDeferred<Intent?>? = null

    var progress by mutableStateOf<Progress>(Progress.None)
        private set

    fun exportTo(file: ChosenFile) = run(Task.Export, BackupProblem.CANNOT_WRITE) { onProgress ->
        try {
            val mark = dao.mark().first()
            val result = exporting.writeAndCheck(file, readPreferences(), onProgress)
            status.saved(mark, now())
            Progress.Exported(result)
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

    fun connect() = run(Task.Connect, BackupProblem.NO_NETWORK) {
        openCloud(Task.Connect)
        Progress.None
    }

    fun disconnect() = run(Task.Connect, BackupProblem.NO_NETWORK) {
        try {
            access.disconnect()
        } catch (_: IOException) {
            // Without a network Google keeps the permission, but this phone does not use it any more.
        }
        status.disconnect()
        Progress.None
    }

    fun backUp() = run(Task.BackUp, BackupProblem.NO_NETWORK) { onProgress ->
        val cloud = openCloud(Task.BackUp)
        val mark = dao.mark().first()
        val result = cloud.backUp(readPreferences(), status.key, onProgress)
        status.savedInDrive(mark, now())
        Progress.BackedUp(result)
    }

    fun find() = run(Task.Find, BackupProblem.NO_NETWORK) { Progress.Found(openCloud(Task.Find).find(), pages.deviceId()) }

    /** Reads and checks the backup. [putBack] follows when the user has chosen. */
    fun download(backup: CloudBackup, key: RecoveryKey?) = run(Task.Download, BackupProblem.NO_NETWORK) { onProgress ->
        val checked = checked(openCloud(Task.Download).download(backup, key, onProgress))
        // Later backups of this phone open with the same key.
        if (backup.keyId != null) status.encryptWith(key)
        checked
    }

    fun isFromThisPhone(backup: CloudBackup, found: Progress.Found) = found.phone.startsWith(backup.phone)

    /** What the user chose in Google's window, or null for no. */
    fun answer(result: Intent?) {
        answer?.complete(result)
    }

    private suspend fun openCloud(task: Task): DriveBackup {
        val cloud = access.open { question ->
            withContext(Dispatchers.Main) {
                val waiting = CompletableDeferred<Intent?>().also { answer = it }
                progress = Progress.Asking(task, question)
                waiting.await().also { progress = Progress.Running(task) }
            }
        }
        if (!status.isConnected) status.connect(cloud.account())
        return DriveBackup(cloud, exporting, importing, pages.photos, pages.deviceId(), now)
    }

    fun mark(): Flow<DiaryMark> = dao.mark()

    /** True when changes have not been saved anywhere for a week. */
    suspend fun needsReminder(mark: DiaryMark): Boolean {
        if (!status.isReminderOn || mark.pageCount == 0 || mark.toString() == status.safeMark) return false
        val since = dao.firstChangeAfter(status.safeTime ?: 0) ?: return false
        val lastReminder = status.remindedTime ?: 0
        return now() - since >= REMIND_AFTER_MS && now() - lastReminder >= REMIND_AFTER_MS
    }

    fun remindLater() = status.reminded(now())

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

    /** For Delete all diary data. What is in Google Drive stays there. */
    fun forget() {
        cancel()
        close()
        status.forget()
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
        if (progress is Progress.Running || progress is Progress.Asking) return
        progress = Progress.Running(task)
        job = scope.launch {
            progress = try {
                withContext(Dispatchers.IO) {
                    action { done, total -> scope.launch { if (progress is Progress.Running) progress = Progress.Running(task, done, total) } }
                }
            } catch (_: CancellationException) {
                answer = null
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
