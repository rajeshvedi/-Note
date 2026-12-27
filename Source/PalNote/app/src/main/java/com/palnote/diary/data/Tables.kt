package com.palnote.diary.data

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Fts5
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.io.Serializable

// Ids are UUIDs. Times are UTC milliseconds. Days are ISO dates without a time zone, such as 2026-12-27.

/** Kept on every record that may later be synchronized. [deletedAt] means deleted for good. */
data class SyncFields(
    val createdAt: Long,
    val updatedAt: Long,
    val revision: Long,
    val lastModifiedDeviceId: String,
    val deletedAt: Long? = null,
)

/**
 * [trashedAt] means the page is in Torn-out pages and can be restored. A page that is being changed stays as it
 * was: the changes are in a draft, whose [draftOfPageId] is the page. [orderKey] is the place in the book, see PageOrder.kt.
 */
@Entity(
    tableName = "pages",
    foreignKeys = [ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"])],
    indices = [Index("day", "orderKey"), Index("orderKey"), Index("categoryId")],
)
data class Page(
    @PrimaryKey val id: String,
    val title: String,
    val day: String,
    val orderKey: String,
    val categoryId: String?,
    val coverPagePhotoId: String?,
    val isDraft: Boolean,
    val draftOfPageId: String?,
    val trashedAt: Long?,
    @Embedded val sync: SyncFields,
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(entity = Page::class, parentColumns = ["id"], childColumns = ["pageId"]),
        ForeignKey(entity = AiAnswer::class, parentColumns = ["id"], childColumns = ["aiAnswerId"]),
    ],
    indices = [Index("pageId"), Index("aiAnswerId")],
)
data class Note(
    @PrimaryKey val id: String,
    val pageId: String,
    val content: String,
    val source: String,
    val aiAnswerId: String?,
    @Embedded val sync: SyncFields,
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey val id: String,
    val name: String,
    @Embedded val sync: SyncFields,
)

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey val id: String,
    val name: String,
    @Embedded val sync: SyncFields,
)

@Entity(
    tableName = "page_tags",
    primaryKeys = ["pageId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = Page::class, parentColumns = ["id"], childColumns = ["pageId"]),
        ForeignKey(entity = Tag::class, parentColumns = ["id"], childColumns = ["tagId"]),
    ],
    indices = [Index("tagId")],
)
data class PageTag(
    val pageId: String,
    val tagId: String,
    @Embedded val sync: SyncFields,
)

/** An original photo. The file itself is stored outside the database. */
@Entity(tableName = "media_files", indices = [Index("sha256")])
data class MediaFile(
    @PrimaryKey val id: String,
    val path: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val width: Int,
    val height: Int,
    val capturedAt: Long?,
    @Embedded val sync: SyncFields,
)

@Entity(
    tableName = "page_photos",
    foreignKeys = [
        ForeignKey(entity = Page::class, parentColumns = ["id"], childColumns = ["pageId"]),
        ForeignKey(entity = MediaFile::class, parentColumns = ["id"], childColumns = ["mediaFileId"]),
    ],
    indices = [Index("pageId"), Index("mediaFileId")],
)
data class PagePhoto(
    @PrimaryKey val id: String,
    val pageId: String,
    val mediaFileId: String,
    val orderKey: String,
    @Embedded val sync: SyncFields,
    @Embedded(prefix = "crop_") val crop: Crop? = null,
)

/** The part of a photo that a page shows. Each side is a part of the upright photo, from 0 to 1. */
data class Crop(val left: Float, val top: Float, val right: Float, val bottom: Float) : Serializable {
    val width get() = right - left
    val height get() = bottom - top

    init {
        require(left >= 0 && top >= 0 && right <= 1 && bottom <= 1 && left < right && top < bottom) { "Not a part of a photo" }
    }
}

@Entity(
    tableName = "ai_answers",
    foreignKeys = [
        ForeignKey(entity = Page::class, parentColumns = ["id"], childColumns = ["pageId"]),
        ForeignKey(entity = MediaFile::class, parentColumns = ["id"], childColumns = ["mediaFileId"]),
    ],
    indices = [Index("pageId"), Index("mediaFileId")],
)
data class AiAnswer(
    @PrimaryKey val id: String,
    val pageId: String,
    val mediaFileId: String?,
    val providerLabel: String?,
    val question: String,
    val answer: String?,
    val captureMethod: String?,
    val state: String,
    @Embedded val sync: SyncFields,
)

/** The person the diary belongs to. Every detail is optional. */
@Entity(
    tableName = "owner_profile",
    foreignKeys = [ForeignKey(entity = MediaFile::class, parentColumns = ["id"], childColumns = ["photoId"])],
    indices = [Index("photoId")],
)
data class OwnerProfile(
    @PrimaryKey val id: String,
    val name: String?,
    val dateOfBirth: String?,
    val gender: String?,
    val photoId: String?,
    @Embedded val sync: SyncFields,
)

@Entity(tableName = "devices")
data class Device(
    @PrimaryKey val id: String,
    val label: String,
    val lastSeenAt: Long,
    val appVersion: String,
)

/** Words of each page in the simplified form made by normalizeForSearch. It can be rebuilt at any time. */
@Fts5(
    tokenizer = "unicode61",
    tokenizerArgs = ["remove_diacritics 0", "categories 'L* N* Co Mn Mc'"],
    notIndexed = ["pageId"],
)
@Entity(tableName = "page_search")
data class PageSearch(
    val pageId: String,
    val words: String,
)
