package com.palnote.diary.backup

import android.util.Base64
import com.palnote.diary.data.MediaFile
import com.palnote.diary.media.PhotoStore
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterOutputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import org.json.JSONObject

// In the cloud folder, <backup> is the time and the phone:
//   photo-<hash>            each original photo once, for all backups
//   <backup>-data.json      everything except the photos
//   <backup>-manifest.json  written last, so a backup without it does not count

private const val PHOTO = "photo-"
private const val DATA = "-data.json"
private const val MANIFEST = "-manifest.json"
private const val BACKUPS_KEPT = 5
private const val MOST_MANIFEST_BYTES = 20L * 1024 * 1024

class BackupResult(val pageCount: Int, val missingCount: Int)

/** A finished backup in the cloud. With [keyId] it is encrypted. */
class CloudBackup(val name: String, val phone: String, val createdAt: Long, val pageCount: Int, val keyId: String?)

/** Backs up to a folder in the cloud and reads from it. Every step can be repeated after an interruption. */
class DriveBackup(
    private val cloud: CloudStorage,
    private val exporting: DiaryExport,
    private val importing: DiaryImport,
    private val photos: PhotoStore,
    phoneId: String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val phone = phoneId.take(8)

    /** Uploads only the photos that are not there yet. With [key] nothing can be read without it. */
    suspend fun backUp(preferences: Preferences, key: RecoveryKey?, onProgress: OnProgress): BackupResult {
        val time = now()
        val backup = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssSSS").withZone(ZoneOffset.UTC).format(Instant.ofEpochMilli(time)) + "-$phone"
        val data = exporting.data(preferences)
        val media = data.records.photos.distinctBy { it.sha256 }
        val existing = cloud.list().associateBy { it.name }
        val parts = mutableListOf<Part>()
        val missing = mutableListOf<String>()
        media.forEachIndexed { index, photo ->
            onProgress(index, media.size + 1)
            val isThere = existing[photoName(photo.sha256, key)]?.size == sizeInCloud(photo.sizeBytes, key)
            if (isThere || upload(photo, key)) parts += Part(MEDIA_FOLDER + photo.sha256, photo.sizeBytes, photo.sha256)
            else missing += photo.sha256
        }
        onProgress(media.size, media.size + 1)
        val bytes = data.toBytes()
        upload(backup + DATA, bytes, key)
        parts += Part(DATA_NAME, bytes.size.toLong(), sha256(bytes))

        // Another phone may have cleared something meanwhile. Only a backup that is whole gets its manifest.
        val names = cloud.list().map { it.name }.toSet()
        val isWhole = backup + DATA in names && media.all { it.sha256 in missing || photoName(it.sha256, key) in names }
        if (!isWhole) throw BackupException(BackupProblem.NO_NETWORK)
        upload(backup + MANIFEST, wrap(Manifest(time, data.pageCount, parts, missing), key), key = null)
        try {
            clearOld(key)
        } catch (_: BackupException) {
            // The new backup is whole. Old files are cleared the next time.
        }
        onProgress(media.size + 1, media.size + 1)
        return BackupResult(data.pageCount, missing.size)
    }

    /** The newest finished backup of each phone, the newest first. */
    suspend fun find(): List<CloudBackup> =
        finished(cloud.list()).distinctBy { phoneOf(it) }.map { file ->
            val json = JSONObject(String(downloadSmall(file)))
            checkVersion(json)
            CloudBackup(
                file.name.removeSuffix(MANIFEST),
                phoneOf(file),
                json.getLong("createdAt"),
                json.getInt("pageCount"),
                json.optJSONObject("encryption")?.getString("keyId"),
            )
        }

    /** Downloads and checks a whole backup. Nothing in the diary changes yet. */
    suspend fun download(backup: CloudBackup, key: RecoveryKey?, onProgress: OnProgress): CheckedBackup = importing.collect { collector ->
        if (backup.keyId != null && backup.keyId != key?.id) throw BackupException(BackupProblem.WRONG_KEY)
        val used = key.takeIf { backup.keyId != null }
        val files = cloud.list().associateBy { it.name }
        val manifest = unwrap(downloadSmall(files.need(backup.name + MANIFEST)), used)
        collector.take(MANIFEST_NAME, ByteArrayInputStream(manifest.toBytes()))
        manifest.parts.forEachIndexed { index, part ->
            onProgress(index, manifest.parts.size)
            val hash = MEDIA_NAME.matchEntire(part.name)?.groupValues?.get(1)
            val file = files.need(if (hash == null) backup.name + DATA else photoName(hash, used))
            try {
                cloud.download(file) { source -> collector.take(part.name, used?.decrypt(source) ?: source) }
            } catch (e: GeneralSecurityException) {
                throw BackupException(BackupProblem.DAMAGED, e)
            }
        }
    }

    private suspend fun upload(photo: MediaFile, key: RecoveryKey?): Boolean {
        if (!exporting.isWhole(photo)) return false
        upload(photoName(photo.sha256, key), photo.sizeBytes, key) { target -> photos.open(photo.path).use { copy(it, target) } }
        return true
    }

    private suspend fun upload(name: String, bytes: ByteArray, key: RecoveryKey?) = upload(name, bytes.size.toLong(), key) { it.write(bytes) }

    /** The provider's own hash of what arrived has to be the hash of what was sent. */
    private suspend fun upload(name: String, size: Long, key: RecoveryKey?, write: suspend (OutputStream) -> Unit) {
        var sent = ""
        val file = cloud.upload(name, sizeInCloud(size, key)) { target ->
            val hashing = HashingStream(target)
            if (key == null) write(hashing) else key.encrypt(hashing).use { write(it) }
            sent = hashing.hash()
        }
        if (file.sha256 != sent || file.size != sizeInCloud(size, key)) {
            cloud.delete(file)
            throw BackupException(BackupProblem.NO_NETWORK)
        }
    }

    private fun photoName(sha256: String, key: RecoveryKey?) = PHOTO + (key?.nameOf(sha256) ?: sha256)

    private fun sizeInCloud(size: Long, key: RecoveryKey?) = key?.sizeOf(size) ?: size

    private fun finished(files: List<CloudFile>) = files.filter { it.name.endsWith(MANIFEST) }.sortedByDescending { it.name }

    private fun phoneOf(file: CloudFile) = file.name.removeSuffix(MANIFEST).substringAfter('-', "")

    private suspend fun downloadSmall(file: CloudFile): ByteArray {
        val bytes = ByteArrayOutputStream()
        cloud.download(file) { copy(it, bytes, MOST_MANIFEST_BYTES) }
        return bytes.toByteArray()
    }

    private fun Map<String, CloudFile>.need(name: String) = this[name] ?: throw BackupException(BackupProblem.DAMAGED)

    /** The date and the number of pages can always be read. In an encrypted backup the rest is sealed. */
    private fun wrap(manifest: Manifest, key: RecoveryKey?): ByteArray {
        if (key == null) return manifest.toBytes()
        val sealed = ByteArrayOutputStream().also { target -> key.encrypt(target).use { it.write(manifest.toBytes()) } }.toByteArray()
        val encryption = JSONObject().put("type", "AES-256-GCM").put("keyId", key.id).put("manifest", Base64.encodeToString(sealed, Base64.NO_WRAP))
        return Manifest(manifest.createdAt, manifest.pageCount, emptyList(), emptyList(), encryption).toBytes()
    }

    private fun unwrap(bytes: ByteArray, key: RecoveryKey?): Manifest {
        val outer = readManifest(bytes)
        if (key == null) return outer
        val sealed = outer.encryption?.optString("manifest") ?: throw BackupException(BackupProblem.DAMAGED)
        return try {
            readManifest(key.decrypt(Base64.decode(sealed, Base64.DEFAULT).inputStream()).use { it.readBytes() })
        } catch (e: GeneralSecurityException) {
            throw BackupException(BackupProblem.WRONG_KEY, e)
        }
    }

    private fun checkVersion(json: JSONObject) {
        if (json.getInt("format") > FORMAT) throw BackupException(BackupProblem.TOO_NEW)
    }

    /**
     * Keeps the last backups of this phone, and all of other phones. When encryption was turned on or off, the backups
     * made before that go as well. Files of the last day may belong to a backup that is still running somewhere.
     */
    private suspend fun clearOld(key: RecoveryKey?) {
        val files = cloud.list()
        val manifests = finished(files)
        val mine = manifests.filter { phoneOf(it) == phone }
        val outdated = mine.drop(BACKUPS_KEPT) + mine.take(BACKUPS_KEPT).filter { keyIdOf(it) != key?.id }
        if (outdated.isEmpty()) return
        val photosOf = manifests.associateWith { photoNamesOf(it, key) }
        val used = (manifests - outdated.toSet()).map { photosOf[it] }
        // Of a backup with another key it cannot be told which photos it uses, so all photos stay.
        val unused = if (null in used) {
            emptyList()
        } else {
            val outdatedPhotos = outdated.flatMap { photosOf[it].orEmpty() }.toSet()
            val yesterday = Instant.ofEpochMilli(now()).minus(1, ChronoUnit.DAYS).toString()
            val usedPhotos = used.flatMap { it.orEmpty() }.toSet()
            files.filter { it.name.startsWith(PHOTO) && it.name !in usedPhotos && (it.name in outdatedPhotos || it.created < yesterday) }
        }
        deleteAll(outdated, files, unused)
    }

    /** Null when the backup was encrypted with another key. */
    private suspend fun photoNamesOf(manifest: CloudFile, key: RecoveryKey?): List<String>? {
        val keyId = keyIdOf(manifest)
        if (keyId != null && keyId != key?.id) return null
        val used = key.takeIf { keyId != null }
        return unwrap(downloadSmall(manifest), used).parts
            .mapNotNull { part -> MEDIA_NAME.matchEntire(part.name)?.let { photoName(it.groupValues[1], used) } }
    }

    /** The manifests go first, so a backup never looks whole when a part of it is gone. */
    private suspend fun deleteAll(manifests: List<CloudFile>, files: List<CloudFile>, photos: List<CloudFile>) {
        manifests.forEach { cloud.delete(it) }
        val data = manifests.map { it.name.removeSuffix(MANIFEST) + DATA }.toSet()
        (files.filter { it.name in data } + photos).forEach { cloud.delete(it) }
    }

    private suspend fun keyIdOf(file: CloudFile) =
        JSONObject(String(downloadSmall(file))).optJSONObject("encryption")?.optString("keyId")
}

private class HashingStream(target: OutputStream) : FilterOutputStream(target) {
    private val digest = MessageDigest.getInstance("SHA-256")

    override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        digest.update(bytes, offset, length)
        out.write(bytes, offset, length)
    }

    /** Whoever opened the stream closes it. */
    override fun close() = out.flush()

    fun hash() = digest.digest().toHex()
}
