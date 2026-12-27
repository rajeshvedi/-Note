package com.palnote.diary.backup

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.palnote.diary.data.DiaryKeys
import com.palnote.diary.data.DiaryMark
import java.io.File
import java.util.concurrent.TimeUnit

private const val CONNECTED = "connected"
private const val ACCOUNT = "account"
private const val DRIVE_MARK = "driveMark"
private const val DRIVE_TIME = "driveTime"
private const val SAFE_MARK = "safeMark"
private const val SAFE_TIME = "safeTime"
private const val REMINDER = "reminder"
private const val REMINDED_TIME = "remindedTime"

val REMIND_AFTER_MS = TimeUnit.DAYS.toMillis(7)

/**
 * What this phone knows about its backups. A mark says which state of the diary was saved, so a later change can be
 * noticed. A diary is safe when it is in Google Drive or in a file.
 */
class BackupStatus(context: Context, name: String = "backup", keyFolder: File = context.noBackupFilesDir) {

    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private val keyFile = DiaryKeys(context, File(keyFolder, "backup.key"), name)

    var isConnected by mutableStateOf(preferences.getBoolean(CONNECTED, false))
        private set
    var account by mutableStateOf(preferences.getString(ACCOUNT, null))
        private set
    var driveMark by mutableStateOf(preferences.getString(DRIVE_MARK, null))
        private set
    var driveTime by mutableStateOf(time(DRIVE_TIME))
        private set
    var safeMark by mutableStateOf(preferences.getString(SAFE_MARK, null))
        private set
    var safeTime by mutableStateOf(time(SAFE_TIME))
        private set
    var isReminderOn by mutableStateOf(preferences.getBoolean(REMINDER, true))
        private set
    var remindedTime by mutableStateOf(time(REMINDED_TIME))
        private set

    /** Null while backups are not encrypted. */
    var key by mutableStateOf(if (keyFile.exists) RecoveryKey.from(keyFile.key()) else null)
        private set

    fun connect(account: String?) {
        isConnected = true
        this.account = account
        preferences.edit { putBoolean(CONNECTED, true).putString(ACCOUNT, account) }
    }

    fun disconnect() {
        isConnected = false
        account = null
        preferences.edit { remove(CONNECTED).remove(ACCOUNT) }
    }

    fun savedInDrive(mark: DiaryMark, time: Long) {
        driveMark = mark.toString()
        driveTime = time
        preferences.edit { putString(DRIVE_MARK, driveMark).putLong(DRIVE_TIME, time) }
        saved(mark, time)
    }

    fun saved(mark: DiaryMark, time: Long) {
        safeMark = mark.toString()
        safeTime = time
        preferences.edit { putString(SAFE_MARK, safeMark).putLong(SAFE_TIME, time) }
    }

    fun turnReminder(on: Boolean) {
        isReminderOn = on
        preferences.edit { putBoolean(REMINDER, on) }
    }

    /** The user has seen the reminder and does not want to back up now. */
    fun reminded(time: Long) {
        remindedTime = time
        preferences.edit { putLong(REMINDED_TIME, time) }
    }

    /** What is in Google Drive then still has the old key or none, so it needs a new backup. */
    fun encryptWith(new: RecoveryKey?) {
        driveMark = null
        preferences.edit { remove(DRIVE_MARK) }
        if (new == null) keyFile.delete() else keyFile.save(new.secret)
        key = new
    }

    fun forget() {
        preferences.edit(commit = true) { clear() }
        encryptWith(null)
        disconnect()
        driveMark = null
        driveTime = null
        safeMark = null
        safeTime = null
        isReminderOn = true
        remindedTime = null
    }

    private fun time(name: String) = preferences.getLong(name, 0).takeIf { it > 0 }
}
