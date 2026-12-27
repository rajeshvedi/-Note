package com.palnote.diary.backup

import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.MediaFile
import com.palnote.diary.media.PhotoStore
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/** [photoCount] are the photos in the file, and [missingCount] those that this phone could not read any more. */
class ExportResult(val pageCount: Int, val photoCount: Int, val missingCount: Int)

typealias OnProgress = (done: Int, total: Int) -> Unit

/** Language and mode go with the diary. The app hands them in, because the database does not hold them. */
class Preferences(val language: String?, val isDark: Boolean?)

/** Reads the diary for a backup. */
class DiaryExport(
    private val database: DiaryDatabase,
    private val photos: PhotoStore,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** The file is read again from start to end, so the user can rely on it. */
    suspend fun writeAndCheck(file: ChosenFile, preferences: Preferences, onProgress: OnProgress): ExportResult {
        val parts = mutableListOf<Part>()
        val result = writeTo(file.write(), preferences, parts, onProgress)
        file.read().use { check(it, parts) }
        return result
    }

    private suspend fun check(source: InputStream, parts: List<Part>) = ZipInputStream(source.buffered()).use { zip ->
        for (part in parts) {
            val digest = MessageDigest.getInstance("SHA-256")
            val name = zip.nextEntry?.name
            val size = copy(DigestInputStream(zip, digest), target = null)
            if (name != part.name || size != part.size || digest.digest().toHex() != part.sha256) throw BackupException(BackupProblem.CANNOT_WRITE)
        }
    }

    suspend fun data(preferences: Preferences) = DiaryData(database.backup().everything(), preferences.language, preferences.isDark)

    /** Writes the whole diary as one ZIP file and notes its [parts]. Only the photo that is being copied is in the memory, part by part. */
    private suspend fun writeTo(target: OutputStream, preferences: Preferences, parts: MutableList<Part>, onProgress: OnProgress): ExportResult {
        val data = data(preferences)
        val media = data.records.photos.distinctBy { it.sha256 }
        val missing = mutableListOf<String>()
        ZipOutputStream(target.buffered()).use { zip ->
            // Photos are already compressed.
            zip.setLevel(Deflater.BEST_SPEED)
            fun write(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
                parts += Part(name, bytes.size.toLong(), sha256(bytes))
            }
            write(FORMAT_NAME, formatBytes())
            write(DATA_NAME, data.toBytes())
            media.forEachIndexed { index, photo ->
                onProgress(index, media.size)
                if (isWhole(photo)) {
                    zip.putNextEntry(ZipEntry(MEDIA_FOLDER + photo.sha256))
                    photos.open(photo.path).use { copy(it, zip) }
                    zip.closeEntry()
                    parts += Part(MEDIA_FOLDER + photo.sha256, photo.sizeBytes, photo.sha256)
                } else {
                    missing += photo.sha256
                }
            }
            write(MANIFEST_NAME, Manifest(now(), data.pageCount, parts.toList(), missing).toBytes())
        }
        onProgress(media.size, media.size)
        return ExportResult(data.pageCount, media.size - missing.size, missing.size)
    }

    /** One damaged photo must not keep the user from saving all the others. */
    suspend fun isWhole(photo: MediaFile): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        return try {
            DigestInputStream(photos.open(photo.path), digest).use { copy(it, target = null) }
            digest.digest().toHex() == photo.sha256
        } catch (_: IOException) {
            false
        } catch (_: GeneralSecurityException) {
            false
        }
    }
}

/** Pages that the user knows of: in the diary or torn out. */
val DiaryData.pageCount get() = records.pages.count { !it.isDraft }

/** Stops in the middle of a large file when the user cancels. */
suspend fun copy(source: InputStream, target: OutputStream?, most: Long = Long.MAX_VALUE): Long {
    val buffer = ByteArray(64 * 1024)
    var size = 0L
    while (true) {
        coroutineContext.ensureActive()
        val count = source.read(buffer)
        if (count < 0) return size
        size += count
        if (size > most) throw BackupException(BackupProblem.DAMAGED)
        target?.write(buffer, 0, count)
    }
}
