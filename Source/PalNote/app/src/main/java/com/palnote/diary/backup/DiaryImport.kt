package com.palnote.diary.backup

import android.database.SQLException
import androidx.room3.withWriteTransaction
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.DiaryRecords
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.OwnerProfile
import com.palnote.diary.data.Page
import com.palnote.diary.data.keyBetween
import com.palnote.diary.media.MAX_PHOTO_BYTES
import com.palnote.diary.media.PhotoException
import com.palnote.diary.media.PhotoProblem
import com.palnote.diary.media.PhotoStore
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** A backup that was read and checked. Its photos are on the phone, but not yet in the diary. */
class CheckedBackup(val data: DiaryData, val manifest: Manifest, val newPhotos: Map<String, String>)

/** What the user decides when the diary already has pages. */
enum class PutBack { Merge, Replace }

/** Brings a backup into the diary. Until everything has been checked, nothing in the diary changes. */
class DiaryImport(private val database: DiaryDatabase, private val photos: PhotoStore) {

    private val dao = database.backup()

    suspend fun hasPages() = dao.pageCount() > 0

    /** True when both diaries name an owner and the details are not the same. */
    suspend fun hasOtherOwner(backup: CheckedBackup): Boolean {
        val here = dao.owner()
        val there = backup.data.records.owner
        return here.hasDetails && there.hasDetails && detailsOf(here, dao.photos()) != detailsOf(there, backup.data.records.photos)
    }

    /** Reads a diary file from start to end. */
    suspend fun read(source: InputStream, onProgress: OnProgress = { _, _ -> }): CheckedBackup = collect { collector ->
        try {
            ZipInputStream(source.buffered()).use { zip ->
                var count = 0
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (count == 0 && entry.name != FORMAT_NAME) throw BackupException(BackupProblem.NOT_A_DIARY)
                    collector.take(entry.name, zip)
                    onProgress(++count, 0)
                }
                if (count == 0) throw BackupException(BackupProblem.NOT_A_DIARY)
            }
        } catch (e: ZipException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        } catch (e: EOFException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        }
    }

    /** Takes the parts from [fill], and checks them against the manifest. The photos are removed again if anything is wrong. */
    suspend fun collect(fill: suspend (Collector) -> Unit): CheckedBackup {
        val collector = Collector()
        try {
            fill(collector)
            return collector.checked()
        } catch (e: Throwable) {
            collector.newPhotos.values.forEach { photos.discardStaged(it) }
            throw e
        }
    }

    inner class Collector {
        private val small = mutableMapOf<String, ByteArray>()
        private val sizes = mutableMapOf<String, Part>()
        val newPhotos = mutableMapOf<String, String>()

        suspend fun take(name: String, content: InputStream) {
            if (name in sizes) throw BackupException(BackupProblem.DAMAGED)
            val hash = MEDIA_NAME.matchEntire(name)?.groupValues?.get(1)
            when {
                hash != null -> takePhoto(name, hash, content)
                name in listOf(FORMAT_NAME, DATA_NAME, MANIFEST_NAME) -> {
                    val bytes = ByteArrayOutputStream().also { copy(content, it, MOST_DATA_BYTES) }.toByteArray()
                    if (name == FORMAT_NAME) checkFormat(bytes)
                    small[name] = bytes
                    sizes[name] = Part(name, bytes.size.toLong(), sha256(bytes))
                }
                else -> throw BackupException(BackupProblem.DAMAGED)
            }
        }

        private suspend fun takePhoto(name: String, hash: String, content: InputStream) {
            val staged = UUID.randomUUID().toString()
            newPhotos[hash] = staged
            val size = try {
                photos.stage(staged).use { copy(content, it, MAX_PHOTO_BYTES) }
            } catch (e: PhotoException) {
                throw BackupException(if (e.problem == PhotoProblem.NO_SPACE) BackupProblem.NO_SPACE else BackupProblem.DAMAGED, e)
            } catch (e: IOException) {
                // The network stopped halfway. The same photo can be taken again.
                newPhotos -= hash
                photos.discardStaged(staged)
                throw e
            }
            // The copy on the phone is read again, so a photo that was written wrongly is noticed here.
            if (photos.stagedHash(staged) != hash) throw BackupException(BackupProblem.DAMAGED)
            sizes[name] = Part(name, size, hash)
        }

        fun checked(): CheckedBackup {
            val manifest = readManifest(small[MANIFEST_NAME] ?: throw BackupException(BackupProblem.DAMAGED))
            val expected = manifest.parts.associateBy { it.name }
            val received = sizes - MANIFEST_NAME
            val isWhole = expected.keys == received.keys &&
                expected.values.all { part -> received.getValue(part.name).let { it.size == part.size && it.sha256 == part.sha256 } }
            if (!isWhole) throw BackupException(BackupProblem.DAMAGED)
            val data = readData(small[DATA_NAME] ?: throw BackupException(BackupProblem.DAMAGED))
            if (data.records.photos.any { it.sha256 !in newPhotos && it.sha256 !in manifest.missing }) throw BackupException(BackupProblem.DAMAGED)
            return CheckedBackup(data, manifest, newPhotos)
        }
    }

    fun discard(backup: CheckedBackup) = backup.newPhotos.values.forEach { photos.discardStaged(it) }

    /**
     * Puts the pages in the diary in one step. When it fails, the diary is as it was. [useOtherOwner] decides whose
     * details stay when both diaries name an owner.
     */
    suspend fun apply(backup: CheckedBackup, how: PutBack, useOtherOwner: Boolean) {
        val before = dao.photos()
        try {
            backup.newPhotos.values.forEach { photos.acceptStaged(it) }
            write(backup, how, useOtherOwner)
        } catch (e: Throwable) {
            backup.newPhotos.values.forEach { photos.delete(it) }
            throw when (e) {
                // A record that points to nothing, or a full phone.
                is SQLException -> BackupException(if ("constraint" in e.message.orEmpty().lowercase()) BackupProblem.DAMAGED else BackupProblem.NO_SPACE, e)
                is NoSuchElementException -> BackupException(BackupProblem.DAMAGED, e)
                else -> e
            }
        }
        val used = dao.photos().map { it.path }.toSet()
        (backup.newPhotos.values + before.map { it.path }).filter { it !in used }.forEach { photos.delete(it) }
    }

    private suspend fun write(backup: CheckedBackup, how: PutBack, useOtherOwner: Boolean) = database.withWriteTransaction {
        if (how == PutBack.Replace) dao.eraseEverything()
        Merge(backup, useOtherOwner).run()
    }

    /** Records are matched by id. A page that differs on both sides is kept twice, so nothing is lost. */
    private inner class Merge(private val backup: CheckedBackup, private val useOtherOwner: Boolean) {
        private val there = backup.data.records

        suspend fun run() {
            val here = dao.everything()
            val photoIds = addPhotos(here)
            val categoryIds = there.categories.associate { new ->
                val known = here.categories.find { it.id == new.id || it.name.equals(new.name, ignoreCase = true) }
                if (known == null) dao.saveCategories(listOf(new))
                new.id to (known ?: new).id
            }
            val tagIds = there.tags.associate { new ->
                val known = here.tags.find { it.id == new.id || it.name.equals(new.name, ignoreCase = true) }
                if (known == null) dao.saveTags(listOf(new))
                new.id to (known ?: new).id
            }

            val hereById = here.pages.associateBy { it.id }
            val hereWhole = WholePages(here)
            val thereWhole = WholePages(there)
            for (page in there.pages) {
                val known = hereById[page.id]
                when {
                    known == null -> add(page, page.id, thereWhole, photoIds, categoryIds, tagIds, here)
                    thereWhole.contentOf(page) == hereWhole.contentOf(known) -> {}
                    // Both are versions from the same phone, so the one with more changes is the newer one.
                    page.sync.lastModifiedDeviceId == known.sync.lastModifiedDeviceId && page.sync.revision < known.sync.revision -> {}
                    else -> {
                        // The same backup always gives the same id, so putting it back twice adds nothing.
                        val otherId = UUID.nameUUIDFromBytes("${page.id} ${thereWhole.contentOf(page)}".toByteArray()).toString()
                        if (otherId !in hereById) add(page, otherId, thereWhole, photoIds, categoryIds, tagIds, here)
                    }
                }
            }
            mergeOwner(here.owner, photoIds)
        }

        private suspend fun addPhotos(here: DiaryRecords): Map<String, String> {
            val known = here.photos.associateBy { it.sha256 }
            return there.photos.associate { new ->
                val same = known[new.sha256]
                if (same == null) dao.savePhotos(listOf(new.copy(path = backup.newPhotos[new.sha256] ?: UUID.randomUUID().toString())))
                new.id to (same ?: new).id
            }
        }

        private suspend fun add(
            page: Page,
            id: String,
            whole: WholePages,
            photoIds: Map<String, String>,
            categoryIds: Map<String, String>,
            tagIds: Map<String, String>,
            here: DiaryRecords,
        ) {
            val isCopy = id != page.id
            fun newId(old: String) = if (isCopy) UUID.nameUUIDFromBytes("$id $old".toByteArray()).toString() else old
            // There is one unfinished memory at a time, so another one becomes a page.
            val becomesPage = page.isDraft && here.pages.any { it.isDraft }
            dao.savePages(
                listOf(
                    page.copy(
                        id = id,
                        // Both versions of a page follow each other.
                        orderKey = if (isCopy) keyBetween(page.orderKey, null, id) else page.orderKey,
                        categoryId = page.categoryId?.let { categoryIds.getValue(it) },
                        coverPagePhotoId = page.coverPagePhotoId?.let(::newId),
                        isDraft = page.isDraft && !becomesPage,
                        draftOfPageId = page.draftOfPageId.takeIf { !becomesPage },
                    ),
                ),
            )
            dao.eraseWords(id)
            val answers = whole.answers[page.id].orEmpty()
            dao.saveAnswers(answers.map { it.copy(id = newId(it.id), pageId = id, mediaFileId = it.mediaFileId?.let(photoIds::getValue)) })
            dao.saveNotes(whole.notes[page.id].orEmpty().map { it.copy(id = newId(it.id), pageId = id, aiAnswerId = it.aiAnswerId?.let(::newId)) })
            dao.savePageTags(whole.tags[page.id].orEmpty().map { it.copy(pageId = id, tagId = tagIds.getValue(it.tagId)) })
            dao.savePagePhotos(
                whole.photos[page.id].orEmpty().map { it.copy(id = newId(it.id), pageId = id, mediaFileId = photoIds.getValue(it.mediaFileId)) },
            )
        }

        private suspend fun mergeOwner(here: OwnerProfile?, photoIds: Map<String, String>) {
            val new = there.owner ?: return
            if (here.hasDetails && !useOtherOwner) return
            dao.saveOwners(listOf(new.copy(id = here?.id ?: new.id, photoId = new.photoId?.let { photoIds.getValue(it) })))
        }
    }

    /** The parts of each page, to compare what the user sees on it. */
    private class WholePages(records: DiaryRecords) {
        val notes = records.notes.groupBy { it.pageId }
        val answers = records.answers.groupBy { it.pageId }
        val photos = records.pagePhotos.groupBy { it.pageId }
        val tags = records.pageTags.groupBy { it.pageId }
        private val categoryNames = records.categories.associate { it.id to it.name }
        private val tagNames = records.tags.associate { it.id to it.name }
        private val hashes = records.photos.associate { it.id to it.sha256 }

        fun contentOf(page: Page): List<Any?> = listOf(
            page.day,
            page.title,
            notes[page.id].orEmpty().map { it.content }.filter { it.isNotEmpty() },
            page.categoryId?.let { categoryNames[it]?.lowercase() },
            tags[page.id].orEmpty().mapNotNull { tagNames[it.tagId]?.lowercase() }.sorted(),
            photos[page.id].orEmpty().sortedBy { it.orderKey }.map { hashes[it.mediaFileId] to it.crop },
            answers[page.id].orEmpty().sortedBy { it.id }.map { listOf(it.question, it.answer) },
            page.trashedAt != null,
        )
    }
}

private val OwnerProfile?.hasDetails get() = this != null && listOfNotNull(name, dateOfBirth, gender, photoId).isNotEmpty()

private fun detailsOf(owner: OwnerProfile?, photos: List<MediaFile>) =
    owner?.run { listOf(name, dateOfBirth, gender, photos.find { it.id == photoId }?.sha256) }
