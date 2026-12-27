package com.palnote.diary.data

import android.os.Build
import androidx.room3.withWriteTransaction
import com.palnote.diary.BuildConfig
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.media.StoredPhoto
import com.palnote.diary.search.SearchFilters
import com.palnote.diary.search.normalizeForSearch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

const val MAX_PHOTOS = 2
const val DAYS_IN_TORN_OUT = 30L

/** What the user puts on one page. The first photo is the cover. */
data class Memory(
    val day: LocalDate,
    val title: String = "",
    val note: String = "",
    val category: String? = null,
    val tags: List<String> = emptyList(),
    val photos: List<MediaFile> = emptyList(),
    /** By the id of the photo. Without one the whole photo is shown. */
    val crops: Map<String, Crop> = emptyMap(),
) {
    val isEmpty get() = title.isBlank() && note.isBlank() && photos.isEmpty()
}

enum class Gender { Female, Male, Other, NotSaid }

enum class CaptureMethod { Paste, Share }

/** A question to an AI app and its answer. Without [text] the answer has not come back yet. */
data class Answer(
    val id: String,
    val question: String,
    val text: String?,
    val provider: String?,
    val photoId: String?,
    val askedAt: Long,
)

data class PendingQuestion(val answerId: String, val pageId: String, val text: String)

private const val WAITING = "waiting"
private const val SAVED = "saved"

/** Whose diary it is. Every detail is optional. */
data class Owner(
    val name: String? = null,
    val birthday: LocalDate? = null,
    val gender: Gender? = null,
    val photoId: String? = null,
)

/** Every change of a page goes through here, so that its rules hold everywhere. */
class PageStore(
    private val database: DiaryDatabase,
    val photos: PhotoStore,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = database.pages()

    fun pages(): Flow<List<PageRef>> = dao.pages()
    fun rows(): Flow<List<PageRow>> = dao.rows()
    fun draftId(): Flow<String?> = dao.draftId()
    fun tornOut(): Flow<List<TornOutPage>> = dao.tornOut()

    /** [words] as made by searchQuery, or null for every page that passes [filters]. */
    suspend fun search(words: String?, filters: SearchFilters): List<PageRow> =
        filters.run { dao.find(words, from?.toString(), until?.toString(), category, tag) }

    suspend fun note(pageId: String): String = dao.note(pageId)?.content.orEmpty()

    suspend fun categories(): List<String> = dao.categories().map { it.name }
    suspend fun tags(): List<String> = dao.tags().map { it.name }
    suspend fun photo(id: String): MediaFile? = dao.photo(id)

    suspend fun read(pageId: String): Memory? {
        val page = dao.find(pageId) ?: return null
        return Memory(
            day = LocalDate.parse(page.day),
            title = page.title,
            note = dao.note(pageId)?.content.orEmpty(),
            category = dao.categories().find { it.id == page.categoryId }?.name,
            tags = dao.tagNames(pageId),
            photos = dao.photos(pageId),
            crops = dao.pagePhotos(pageId).filter { it.sync.deletedAt == null }.mapNotNull { on -> on.crop?.let { on.mediaFileId to it } }.toMap(),
        )
    }

    /** Starts a new page, or a change of [pageId]. The page itself stays as it is until [publish]. */
    suspend fun startDraft(memory: Memory, pageId: String? = null): String {
        val id = newId()
        database.withWriteTransaction { write(newPage(id, isDraft = true, draftOf = pageId), memory) }
        return id
    }

    suspend fun saveDraft(draftId: String, memory: Memory) = database.withWriteTransaction {
        val draft = dao.find(draftId)
        if (draft != null && draft.isDraft) write(draft, memory)
    }

    /** Puts the draft in the diary and returns the id of its page. */
    suspend fun publish(draftId: String): String {
        val candidates = mutableListOf<PagePhoto>()
        val pageId = database.withWriteTransaction {
            val draft = checkNotNull(dao.find(draftId))
            candidates += dao.pagePhotos(draftId)
            val memory = checkNotNull(read(draftId))
            check(draft.isDraft && !memory.isEmpty)
            val original = draft.draftOfPageId?.let { dao.find(it) }?.takeIf { it.trashedAt == null }
            if (original == null) {
                write(draft.copy(isDraft = false, draftOfPageId = null), memory)
                draftId
            } else {
                candidates += dao.pagePhotos(original.id)
                write(original, memory)
                erase(draftId)
                original.id
            }
        }
        removeUnused(candidates)
        return pageId
    }

    suspend fun discardDraft(draftId: String) {
        val candidates = dao.pagePhotos(draftId)
        database.withWriteTransaction { if (dao.find(draftId)?.isDraft == true) erase(draftId) }
        removeUnused(candidates)
    }

    /** Adds a finished page and returns its id. */
    suspend fun addPage(memory: Memory): String {
        val id = newId()
        database.withWriteTransaction { write(newPage(id, isDraft = false, draftOf = null), memory) }
        return id
    }

    /** Changes a finished page at once. */
    suspend fun change(pageId: String, memory: Memory) = database.withWriteTransaction {
        dao.find(pageId)?.let { write(it, memory) }
    }

    /** Adds finished pages for photos that do not fit on the page being written. */
    suspend fun addPhotoPages(pages: List<Memory>) = database.withWriteTransaction {
        pages.forEach { write(newPage(newId(), isDraft = false, draftOf = null), it) }
    }

    /** Keeps the record of a photo that was just copied. The same photo is stored only once. */
    suspend fun keep(stored: StoredPhoto): MediaFile {
        val known = dao.photoWithHash(stored.sha256)
        if (known != null) {
            photos.delete(stored.name)
            return known
        }
        val photo = MediaFile(
            id = newId(),
            path = stored.name,
            mimeType = stored.info.mimeType,
            sizeBytes = stored.sizeBytes,
            sha256 = stored.sha256,
            width = stored.info.width,
            height = stored.info.height,
            capturedAt = stored.info.capturedAt,
            sync = newSync(),
        )
        dao.save(photo)
        return photo
    }

    suspend fun answers(pageId: String): List<Answer> =
        dao.answers(pageId).map { it.run { Answer(id, question, answer, providerLabel, mediaFileId, sync.createdAt) } }

    /** The newest question whose answer has not come back. */
    suspend fun pendingQuestion(): PendingQuestion? =
        dao.waitingAnswer()?.run { PendingQuestion(id, pageId, question) }

    /** Remembers what was asked, so that the answer finds its page. A page waits for one answer at a time. */
    suspend fun ask(pageId: String, photoId: String, question: String, provider: String?): String {
        val id = newId()
        database.withWriteTransaction {
            dao.answers(pageId).filter { it.state == WAITING }.forEach { dao.save(erased(it)) }
            dao.save(AiAnswer(id, pageId, photoId, provider, question, answer = null, captureMethod = null, WAITING, newSync()))
            touch(pageId)
        }
        return id
    }

    /** Keeps an answer that the user accepted or changed, and returns its page. Without [pageId] it gets a new page. */
    suspend fun saveAnswer(pageId: String?, answerId: String?, text: String, method: CaptureMethod?): String {
        val page = pageId ?: addPage(Memory(LocalDate.now()))
        database.withWriteTransaction {
            val known = answerId?.let { id -> dao.answers(page).find { it.id == id } }
                ?: AiAnswer(newId(), page, null, null, question = "", answer = null, captureMethod = null, WAITING, newSync())
            val captured = method?.name?.lowercase(Locale.ROOT) ?: known.captureMethod
            dao.save(known.copy(answer = text.trim(), captureMethod = captured, state = SAVED, sync = changed(known.sync)))
            touch(page)
        }
        return page
    }

    suspend fun deleteAnswer(pageId: String, answerId: String) {
        val answer = dao.answers(pageId).find { it.id == answerId } ?: return
        database.withWriteTransaction {
            dao.save(erased(answer))
            touch(pageId)
        }
        removeUnused(setOfNotNull(answer.mediaFileId))
    }

    /** The words are gone at once, and only the record of the deletion stays. */
    private suspend fun erased(answer: AiAnswer) = answer.copy(question = "", answer = null, sync = deleted(answer.sync))

    /** Whoever shows the page reads it again. */
    private suspend fun touch(pageId: String) {
        dao.find(pageId)?.let { dao.save(it.copy(sync = changed(it.sync))) }
    }

    fun owner(): Flow<Owner> = dao.owner().map { profile ->
        Owner(
            profile?.name,
            profile?.dateOfBirth?.let(LocalDate::parse),
            profile?.gender?.let(Gender::valueOf),
            profile?.photoId,
        )
    }

    suspend fun saveOwner(owner: Owner) {
        var oldPhotoId: String? = null
        database.withWriteTransaction {
            val known = dao.owner().first()
            oldPhotoId = known?.photoId
            val profile = OwnerProfile(
                id = known?.id ?: newId(),
                name = owner.name?.trim()?.ifEmpty { null },
                dateOfBirth = owner.birthday?.toString(),
                gender = owner.gender?.name,
                photoId = owner.photoId,
                sync = known?.let { changed(it.sync) } ?: newSync(),
            )
            dao.save(profile)
        }
        removeUnused(setOfNotNull(oldPhotoId))
    }

    /** Nothing of the diary stays on the phone. */
    suspend fun deleteEverything() {
        database.backup().eraseEverything()
        photos.deleteEverything()
    }

    suspend fun tearOut(pageId: String) = changePage(pageId) { it.copy(trashedAt = now()) }

    /** Puts a page between two others, or at the start or end of the book. Its day stays. */
    suspend fun move(pageId: String, after: String?, before: String?) = changePage(pageId) {
        it.copy(orderKey = keyBetween(after?.let { id -> dao.find(id) }?.orderKey, before?.let { id -> dao.find(id) }?.orderKey, pageId))
    }

    suspend fun restore(pageId: String) = changePage(pageId) { it.copy(trashedAt = null) }

    suspend fun deleteForGood(pageIds: List<String>) {
        val candidates = pageIds.flatMap { id -> dao.pagePhotos(id).map { it.mediaFileId } + dao.answers(id).mapNotNull { it.mediaFileId } }
        database.withWriteTransaction { pageIds.forEach { deleteTornOut(it) } }
        removeUnused(candidates.toSet())
    }

    /** Done at every start: removes what is past its 30 days, and photos of a copy that was interrupted. */
    suspend fun cleanUp() {
        val lastDay = now() - TimeUnit.DAYS.toMillis(DAYS_IN_TORN_OUT)
        val expired = dao.tornOut().first().filter { it.trashedAt < lastDay }
        deleteForGood(expired.map { it.id })
        // A photo from today may belong to an editor that is just opening again.
        val yesterday = now() - TimeUnit.DAYS.toMillis(1)
        dao.unusedPhotos(before = yesterday).forEach { remove(it) }
        photos.deleteUnfinished(before = yesterday)
        indexMissingPages()
    }

    /** For pages that came from an app version without search, or from a backup. */
    suspend fun indexMissingPages() = database.withWriteTransaction {
        dao.pagesWithoutWords().forEach { id -> dao.find(id)?.let { writeWords(id, it.title, note(id)) } }
    }

    private suspend fun changePage(pageId: String, change: suspend (Page) -> Page) = database.withWriteTransaction {
        dao.find(pageId)?.let { page -> dao.save(change(page).let { it.copy(sync = changed(it.sync)) }) }
    }

    /** Keeps empty records with the time of deletion, which later synchronization needs. */
    private suspend fun deleteTornOut(pageId: String) {
        val page = dao.find(pageId)?.takeIf { it.trashedAt != null } ?: return
        write(page, Memory(LocalDate.parse(page.day)))
        dao.answers(pageId).forEach { dao.save(erased(it)) }
        dao.note(pageId)?.let { dao.save(it.copy(sync = deleted(it.sync))) }
        dao.find(pageId)?.let { dao.save(it.copy(sync = deleted(it.sync))) }
    }

    private suspend fun erase(draftId: String) {
        dao.eraseNotes(draftId)
        dao.erasePhotos(draftId)
        dao.eraseTags(draftId)
        dao.erasePage(draftId)
    }

    /** Only photos that belonged to a changed page, because others may just be on their way to one. */
    private suspend fun removeUnused(candidates: List<PagePhoto>) = removeUnused(candidates.map { it.mediaFileId }.toSet())

    private suspend fun removeUnused(ids: Set<String>) {
        dao.unusedPhotos(before = Long.MAX_VALUE).filter { it.id in ids }.forEach { remove(it) }
    }

    private suspend fun remove(photo: MediaFile) {
        dao.save(photo.copy(sync = deleted(photo.sync)))
        photos.delete(photo.path)
    }

    private suspend fun write(page: Page, memory: Memory) {
        require(memory.photos.size <= MAX_PHOTOS) { "A page has at most $MAX_PHOTOS photos" }
        val day = memory.day.toString()
        dao.save(
            page.copy(
                title = memory.title,
                day = day,
                // A page that was moved stays there until it gets another day.
                orderKey = if (page.day == day) page.orderKey else orderKey(day, now(), page.id),
                categoryId = memory.category?.let { categoryId(it) },
                sync = changed(page.sync),
            ),
        )
        writeNote(page.id, memory.note)
        if (!page.isDraft) writeWords(page.id, memory.title, memory.note)
        val coverId = writePhotos(page.id, memory)
        writeTags(page.id, memory.tags)
        dao.find(page.id)?.let { dao.save(it.copy(coverPagePhotoId = coverId)) }
    }

    /** What search looks in. A page without words has an empty entry, which shows that it was done. */
    private suspend fun writeWords(pageId: String, title: String, note: String) {
        dao.eraseWords(pageId)
        dao.insert(PageSearch(pageId, normalizeForSearch("$title\n$note")))
    }

    private suspend fun writeNote(pageId: String, content: String) {
        val known = dao.note(pageId)
        when {
            known == null -> dao.save(Note(newId(), pageId, content, source = "user", aiAnswerId = null, newSync()))
            known.content != content -> dao.save(known.copy(content = content, sync = changed(known.sync)))
        }
    }

    private suspend fun writePhotos(pageId: String, memory: Memory): String? {
        val photos = memory.photos
        val known = dao.pagePhotos(pageId).associateBy { it.mediaFileId }
        for ((mediaFileId, pagePhoto) in known) {
            val isRemoved = photos.none { it.id == mediaFileId }
            if (isRemoved && pagePhoto.sync.deletedAt == null) dao.save(pagePhoto.copy(sync = deleted(pagePhoto.sync)))
        }
        val written = photos.mapIndexed { index, photo ->
            val orderKey = index.toString()
            val crop = memory.crops[photo.id]
            val old = known[photo.id]
            val new = old?.copy(orderKey = orderKey, crop = crop, sync = changed(old.sync))
                ?: PagePhoto(newId(), pageId, photo.id, orderKey, newSync(), crop)
            if (old == null || old.orderKey != orderKey || old.crop != crop || old.sync.deletedAt != null) dao.save(new)
            new.id
        }
        return written.firstOrNull()
    }

    private suspend fun writeTags(pageId: String, names: List<String>) {
        val wanted = names.map { tagId(it) }.toSet()
        val known = dao.pageTags(pageId).associateBy { it.tagId }
        for ((tagId, pageTag) in known) {
            if (tagId !in wanted && pageTag.sync.deletedAt == null) dao.save(pageTag.copy(sync = deleted(pageTag.sync)))
        }
        for (tagId in wanted) {
            val old = known[tagId]
            if (old == null) dao.save(PageTag(pageId, tagId, newSync()))
            else if (old.sync.deletedAt != null) dao.save(old.copy(sync = changed(old.sync)))
        }
    }

    private suspend fun categoryId(name: String): String =
        dao.categories().find { it.name.equals(name, ignoreCase = true) }?.id
            ?: Category(newId(), name, newSync()).also { dao.save(it) }.id

    private suspend fun tagId(name: String): String =
        dao.tags().find { it.name.equals(name, ignoreCase = true) }?.id
            ?: Tag(newId(), name, newSync()).also { dao.save(it) }.id

    private suspend fun newPage(id: String, isDraft: Boolean, draftOf: String?) = Page(
        id = id,
        title = "",
        day = "",
        orderKey = "",
        categoryId = null,
        coverPagePhotoId = null,
        isDraft = isDraft,
        draftOfPageId = draftOf,
        trashedAt = null,
        sync = newSync(),
    )

    private suspend fun newSync() = SyncFields(now(), now(), revision = 0, deviceId())

    private suspend fun changed(sync: SyncFields) =
        sync.copy(updatedAt = now(), revision = sync.revision + 1, lastModifiedDeviceId = deviceId(), deletedAt = null)

    private suspend fun deleted(sync: SyncFields) = changed(sync).copy(deletedAt = now())

    suspend fun deviceId(): String =
        dao.deviceId() ?: newId().also { dao.insert(Device(it, Build.MODEL, now(), BuildConfig.VERSION_NAME)) }

    private fun newId() = UUID.randomUUID().toString()
}
