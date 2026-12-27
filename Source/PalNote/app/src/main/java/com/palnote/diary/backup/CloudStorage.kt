package com.palnote.diary.backup

import android.content.Intent
import android.content.IntentSender
import java.io.InputStream
import java.io.OutputStream

/** [sha256] is worked out by the provider from what it received. [created] can be sorted as text. */
class CloudFile(val id: String, val name: String, val size: Long, val sha256: String, val created: String)

/** The few things that a backup needs from a folder in the cloud. The diary does not know which provider it is. */
interface CloudStorage {
    suspend fun account(): String?
    suspend fun list(): List<CloudFile>

    /** The file appears in [list] only when all of it has arrived. */
    suspend fun upload(name: String, size: Long, write: suspend (OutputStream) -> Unit): CloudFile
    suspend fun download(file: CloudFile, read: suspend (InputStream) -> Unit)
    suspend fun delete(file: CloudFile)
}

/** Lets the user give or take back access. */
interface CloudAccess {
    /** [ask] shows the provider's own question, and returns null when the user said no. */
    suspend fun open(ask: suspend (IntentSender) -> Intent?): CloudStorage

    suspend fun disconnect()
}
