package com.palnote.diary.data

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Transaction
import androidx.room3.Upsert
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver

@Database(
    entities = [
        Page::class, Note::class, Category::class, Tag::class, PageTag::class, MediaFile::class, PagePhoto::class,
        AiAnswer::class, OwnerProfile::class, Device::class, PageSearch::class,
    ],
    version = 3,
    // 2 has the crop of a photo. In 3 the user can move pages.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3, spec = PagesCanMove::class)],
)
abstract class DiaryDatabase : RoomDatabase() {

    abstract fun pages(): PageDao

    abstract fun backup(): BackupDao

    companion object {
        fun open(context: Context, name: String = "diary.db", keys: DiaryKeys = DiaryKeys(context)): DiaryDatabase {
            System.loadLibrary("sqlcipher")
            return Room.databaseBuilder(context, DiaryDatabase::class.java, name)
                .setDriver(SQLCipherDriver(keys.databaseKey(), null, null))
                .build()
        }
    }
}

/** Until version 2 the pages were always in the order of their days. */
class PagesCanMove : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) =
        connection.execSQL("UPDATE pages SET orderKey = day || ' ' || orderKey || ' ' || id")
}

/** Enough to show the diary in order. [updatedAt] changes when the page has to be read again. */
data class PageRef(val id: String, val day: String, val updatedAt: Long)

/** A page as it is listed. [firstWords] stand in for a title that is empty. */
data class PageRow(
    val id: String,
    val day: String,
    val title: String,
    val firstWords: String?,
    val coverPath: String?,
    @Embedded(prefix = "crop_") val coverCrop: Crop?,
)

data class TornOutPage(val id: String, val trashedAt: Long)

@Dao
interface PageDao {

    @Upsert
    suspend fun save(page: Page)

    @Upsert
    suspend fun save(note: Note)

    @Upsert
    suspend fun save(category: Category)

    @Upsert
    suspend fun save(tag: Tag)

    @Upsert
    suspend fun save(pageTag: PageTag)

    @Upsert
    suspend fun save(photo: MediaFile)

    @Upsert
    suspend fun save(pagePhoto: PagePhoto)

    @Upsert
    suspend fun save(owner: OwnerProfile)

    @Upsert
    suspend fun save(answer: AiAnswer)

    @Query("SELECT * FROM ai_answers WHERE pageId = :pageId AND deletedAt IS NULL ORDER BY createdAt, id")
    suspend fun answers(pageId: String): List<AiAnswer>

    /** Only of a page that is in the diary. */
    @Query(
        "SELECT ai_answers.* FROM ai_answers JOIN pages ON pages.id = ai_answers.pageId " +
            "WHERE ai_answers.state = 'waiting' AND ai_answers.deletedAt IS NULL " +
            "AND pages.trashedAt IS NULL AND pages.deletedAt IS NULL ORDER BY ai_answers.createdAt DESC LIMIT 1",
    )
    suspend fun waitingAnswer(): AiAnswer?

    @Query("SELECT * FROM owner_profile WHERE deletedAt IS NULL LIMIT 1")
    fun owner(): Flow<OwnerProfile?>

    @Insert
    suspend fun insert(device: Device)

    @Insert
    suspend fun insert(words: PageSearch)

    @Query("SELECT id FROM devices LIMIT 1")
    suspend fun deviceId(): String?

    @Query("SELECT * FROM pages WHERE id = :id AND deletedAt IS NULL")
    suspend fun find(id: String): Page?

    /** Pages of the diary, as they follow each other in the book. */
    @Query(
        "SELECT id, day, updatedAt FROM pages WHERE isDraft = 0 AND trashedAt IS NULL AND deletedAt IS NULL " +
            "ORDER BY orderKey, id",
    )
    fun pages(): Flow<List<PageRef>>

    /** The same pages in the same order as [pages], with what a list shows of them. */
    @Query(
        "SELECT pages.id, pages.day, pages.title, substr(notes.content, 1, 80) AS firstWords, media_files.path AS coverPath, " +
            "page_photos.crop_left, page_photos.crop_top, page_photos.crop_right, page_photos.crop_bottom " +
            "FROM pages LEFT JOIN notes ON notes.pageId = pages.id AND notes.aiAnswerId IS NULL AND notes.deletedAt IS NULL " +
            "LEFT JOIN page_photos ON page_photos.id = pages.coverPagePhotoId " +
            "LEFT JOIN media_files ON media_files.id = page_photos.mediaFileId " +
            "WHERE pages.isDraft = 0 AND pages.trashedAt IS NULL AND pages.deletedAt IS NULL " +
            "ORDER BY pages.orderKey, pages.id",
    )
    fun rows(): Flow<List<PageRow>>

    /** Pages that contain [words] and pass every filter that is not null, the newest first. */
    @Query(
        "SELECT pages.id, pages.day, pages.title, substr(notes.content, 1, 80) AS firstWords, media_files.path AS coverPath, " +
            "page_photos.crop_left, page_photos.crop_top, page_photos.crop_right, page_photos.crop_bottom " +
            "FROM pages LEFT JOIN notes ON notes.pageId = pages.id AND notes.aiAnswerId IS NULL AND notes.deletedAt IS NULL " +
            "LEFT JOIN page_photos ON page_photos.id = pages.coverPagePhotoId " +
            "LEFT JOIN media_files ON media_files.id = page_photos.mediaFileId " +
            "LEFT JOIN categories ON categories.id = pages.categoryId " +
            "WHERE pages.isDraft = 0 AND pages.trashedAt IS NULL AND pages.deletedAt IS NULL " +
            "AND (:words IS NULL OR pages.id IN (SELECT pageId FROM page_search WHERE page_search MATCH :words)) " +
            "AND (:from IS NULL OR pages.day >= :from) AND (:until IS NULL OR pages.day <= :until) " +
            "AND (:category IS NULL OR categories.name = :category) " +
            "AND (:tag IS NULL OR pages.id IN (SELECT pageId FROM page_tags JOIN tags ON tags.id = page_tags.tagId " +
            "WHERE tags.name = :tag AND page_tags.deletedAt IS NULL)) " +
            "ORDER BY pages.day DESC, pages.orderKey DESC, pages.id DESC",
    )
    suspend fun find(words: String?, from: String?, until: String?, category: String?, tag: String?): List<PageRow>

    @Query("SELECT id FROM pages WHERE isDraft = 1 AND deletedAt IS NULL ORDER BY createdAt DESC LIMIT 1")
    fun draftId(): Flow<String?>

    @Query("SELECT id, trashedAt FROM pages WHERE trashedAt IS NOT NULL AND deletedAt IS NULL ORDER BY trashedAt DESC")
    fun tornOut(): Flow<List<TornOutPage>>

    @Query("SELECT * FROM notes WHERE pageId = :pageId AND aiAnswerId IS NULL AND deletedAt IS NULL")
    suspend fun note(pageId: String): Note?

    /** Also the removed ones, so that one that is added again keeps its record. */
    @Query("SELECT * FROM page_photos WHERE pageId = :pageId ORDER BY orderKey")
    suspend fun pagePhotos(pageId: String): List<PagePhoto>

    @Query("SELECT * FROM page_tags WHERE pageId = :pageId")
    suspend fun pageTags(pageId: String): List<PageTag>

    @Query(
        "SELECT media_files.* FROM media_files JOIN page_photos ON page_photos.mediaFileId = media_files.id " +
            "WHERE page_photos.pageId = :pageId AND page_photos.deletedAt IS NULL ORDER BY page_photos.orderKey",
    )
    suspend fun photos(pageId: String): List<MediaFile>

    @Query(
        "SELECT tags.name FROM tags JOIN page_tags ON page_tags.tagId = tags.id " +
            "WHERE page_tags.pageId = :pageId AND page_tags.deletedAt IS NULL ORDER BY tags.name COLLATE NOCASE",
    )
    suspend fun tagNames(pageId: String): List<String>

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    suspend fun categories(): List<Category>

    @Query("SELECT * FROM tags WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    suspend fun tags(): List<Tag>

    @Query("SELECT * FROM media_files WHERE id = :id AND deletedAt IS NULL")
    suspend fun photo(id: String): MediaFile?

    @Query("SELECT * FROM media_files WHERE sha256 = :sha256 AND deletedAt IS NULL LIMIT 1")
    suspend fun photoWithHash(sha256: String): MediaFile?

    /** Photos that no page, draft, torn-out page, AI answer or profile uses. */
    @Query(
        "SELECT * FROM media_files WHERE deletedAt IS NULL AND createdAt < :before " +
            "AND id NOT IN (SELECT mediaFileId FROM page_photos WHERE deletedAt IS NULL) " +
            "AND id NOT IN (SELECT mediaFileId FROM ai_answers WHERE mediaFileId IS NOT NULL AND deletedAt IS NULL) " +
            "AND id NOT IN (SELECT photoId FROM owner_profile WHERE photoId IS NOT NULL AND deletedAt IS NULL)",
    )
    suspend fun unusedPhotos(before: Long): List<MediaFile>

    @Query("DELETE FROM notes WHERE pageId = :pageId")
    suspend fun eraseNotes(pageId: String)

    @Query("DELETE FROM page_photos WHERE pageId = :pageId")
    suspend fun erasePhotos(pageId: String)

    @Query("DELETE FROM page_tags WHERE pageId = :pageId")
    suspend fun eraseTags(pageId: String)

    @Query("DELETE FROM pages WHERE id = :pageId")
    suspend fun erasePage(pageId: String)

    @Query("DELETE FROM page_search WHERE pageId = :pageId")
    suspend fun eraseWords(pageId: String)

    @Query("SELECT id FROM pages WHERE isDraft = 0 AND deletedAt IS NULL AND id NOT IN (SELECT pageId FROM page_search)")
    suspend fun pagesWithoutWords(): List<String>

    @Query("SELECT pageId FROM page_search WHERE page_search MATCH :query")
    suspend fun search(query: String): List<String>
}

/** A state of the diary. It changes with every page that is written, changed or deleted, but not with a draft. */
data class DiaryMark(val pageCount: Int, val newestChange: Long?, val ownerChange: Long?)

/** Everything in the diary that is not deleted for good. */
class DiaryRecords(
    val pages: List<Page>,
    val notes: List<Note>,
    val categories: List<Category>,
    val tags: List<Tag>,
    val pageTags: List<PageTag>,
    val photos: List<MediaFile>,
    val pagePhotos: List<PagePhoto>,
    val answers: List<AiAnswer>,
    val owner: OwnerProfile?,
)

/** For backups, which read and write whole tables. */
@Dao
interface BackupDao {

    @Transaction
    suspend fun everything() = DiaryRecords(
        pages(), notes(), categories(), tags(), pageTags(), photos(), pagePhotos(), answers(), owner(),
    )

    @Transaction
    suspend fun eraseEverything() {
        eraseAllWords()
        eraseOwners()
        eraseNotes()
        eraseAnswers()
        erasePagePhotos()
        erasePageTags()
        erasePages()
        eraseTags()
        eraseCategories()
        erasePhotos()
    }

    @Query(
        "SELECT (SELECT count(*) FROM pages WHERE isDraft = 0 AND deletedAt IS NULL) AS pageCount, " +
            "(SELECT max(updatedAt) FROM pages WHERE isDraft = 0) AS newestChange, " +
            "(SELECT max(updatedAt) FROM owner_profile) AS ownerChange",
    )
    fun mark(): Flow<DiaryMark>

    /** The first page that was written or changed after [time], or null. */
    @Query("SELECT min(updatedAt) FROM pages WHERE isDraft = 0 AND updatedAt > :time")
    suspend fun firstChangeAfter(time: Long): Long?

    @Query("SELECT count(*) FROM pages WHERE isDraft = 0 AND deletedAt IS NULL")
    suspend fun pageCount(): Int

    @Query("SELECT * FROM pages WHERE deletedAt IS NULL")
    suspend fun pages(): List<Page>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL AND pageId IN (SELECT id FROM pages WHERE deletedAt IS NULL)")
    suspend fun notes(): List<Note>

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL")
    suspend fun categories(): List<Category>

    @Query("SELECT * FROM tags WHERE deletedAt IS NULL")
    suspend fun tags(): List<Tag>

    @Query("SELECT * FROM page_tags WHERE deletedAt IS NULL AND pageId IN (SELECT id FROM pages WHERE deletedAt IS NULL)")
    suspend fun pageTags(): List<PageTag>

    @Query("SELECT * FROM media_files WHERE deletedAt IS NULL")
    suspend fun photos(): List<MediaFile>

    @Query("SELECT * FROM page_photos WHERE deletedAt IS NULL AND pageId IN (SELECT id FROM pages WHERE deletedAt IS NULL)")
    suspend fun pagePhotos(): List<PagePhoto>

    @Query("SELECT * FROM ai_answers WHERE deletedAt IS NULL AND pageId IN (SELECT id FROM pages WHERE deletedAt IS NULL)")
    suspend fun answers(): List<AiAnswer>

    @Query("SELECT * FROM owner_profile WHERE deletedAt IS NULL LIMIT 1")
    suspend fun owner(): OwnerProfile?

    @Upsert
    suspend fun savePages(pages: List<Page>)

    @Upsert
    suspend fun saveNotes(notes: List<Note>)

    @Upsert
    suspend fun saveCategories(categories: List<Category>)

    @Upsert
    suspend fun saveTags(tags: List<Tag>)

    @Upsert
    suspend fun savePageTags(pageTags: List<PageTag>)

    @Upsert
    suspend fun savePhotos(photos: List<MediaFile>)

    @Upsert
    suspend fun savePagePhotos(pagePhotos: List<PagePhoto>)

    @Upsert
    suspend fun saveAnswers(answers: List<AiAnswer>)

    @Upsert
    suspend fun saveOwners(owners: List<OwnerProfile>)

    @Query("DELETE FROM pages")
    suspend fun erasePages()

    @Query("DELETE FROM notes")
    suspend fun eraseNotes()

    @Query("DELETE FROM categories")
    suspend fun eraseCategories()

    @Query("DELETE FROM tags")
    suspend fun eraseTags()

    @Query("DELETE FROM page_tags")
    suspend fun erasePageTags()

    @Query("DELETE FROM media_files")
    suspend fun erasePhotos()

    @Query("DELETE FROM page_photos")
    suspend fun erasePagePhotos()

    @Query("DELETE FROM ai_answers")
    suspend fun eraseAnswers()

    @Query("DELETE FROM owner_profile")
    suspend fun eraseOwners()

    @Query("DELETE FROM page_search")
    suspend fun eraseAllWords()

    @Query("DELETE FROM page_search WHERE pageId = :pageId")
    suspend fun eraseWords(pageId: String)
}
