package com.palnote.diary.backup

import com.palnote.diary.data.AiAnswer
import com.palnote.diary.data.Category
import com.palnote.diary.data.Crop
import com.palnote.diary.data.DiaryRecords
import com.palnote.diary.data.Gender
import com.palnote.diary.data.MAX_PHOTOS
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Note
import com.palnote.diary.data.OwnerProfile
import com.palnote.diary.data.Page
import com.palnote.diary.data.PagePhoto
import com.palnote.diary.data.PageTag
import com.palnote.diary.data.SyncFields
import com.palnote.diary.data.Tag
import com.palnote.diary.data.orderKey
import java.io.IOException
import java.security.MessageDigest
import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// A diary file, and a backup in the cloud, hold the same parts:
//   format.json     the version, so that an older app can say that it is too old
//   data.json       everything except the photos
//   media/<sha256>  each original photo once, exactly as it was added
//   manifest.json   size and hash of every part. It is written last, so without it the backup is not complete.

const val FORMAT = 1
const val FORMAT_NAME = "format.json"
const val DATA_NAME = "data.json"
const val MANIFEST_NAME = "manifest.json"
const val MEDIA_FOLDER = "media/"
val MEDIA_NAME = Regex("""media/([0-9a-f]{64})""")

/** Far more than a diary needs. It keeps a wrong file from filling the memory. */
const val MOST_DATA_BYTES = 100L * 1024 * 1024

enum class BackupProblem { DAMAGED, TOO_NEW, NOT_A_DIARY, NO_SPACE, CANNOT_WRITE, CANNOT_READ, NO_NETWORK, CLOUD_FULL, SIGN_IN, WRONG_KEY }

class BackupException(val problem: BackupProblem, cause: Throwable? = null) : IOException(problem.name, cause)

/** Everything that a backup holds except the photos. */
class DiaryData(val records: DiaryRecords, val language: String? = null, val isDark: Boolean? = null)

class Part(val name: String, val size: Long, val sha256: String)

/** [missing] are photos that this phone could not read any more, so the rest of the diary is still saved. */
class Manifest(val createdAt: Long, val pageCount: Int, val parts: List<Part>, val missing: List<String>, val encryption: JSONObject? = null) {

    fun toBytes(): ByteArray = JSONObject()
        .put("format", FORMAT)
        .put("createdAt", createdAt)
        .put("pageCount", pageCount)
        .put("encryption", encryption ?: JSONObject.NULL)
        .put("parts", JSONArray(parts.map { JSONObject().put("name", it.name).put("size", it.size).put("sha256", it.sha256) }))
        .put("missing", JSONArray(missing))
        .toString().toByteArray()
}

fun formatBytes(): ByteArray = JSONObject().put("app", "PalNote").put("format", FORMAT).toString().toByteArray()

fun checkFormat(bytes: ByteArray) = parsed(BackupProblem.NOT_A_DIARY) {
    val json = JSONObject(String(bytes))
    if (json.getString("app") != "PalNote") throw BackupException(BackupProblem.NOT_A_DIARY)
    if (json.getInt("format") > FORMAT) throw BackupException(BackupProblem.TOO_NEW)
}

fun readManifest(bytes: ByteArray): Manifest = parsed {
    val json = JSONObject(String(bytes))
    if (json.getInt("format") > FORMAT) throw BackupException(BackupProblem.TOO_NEW)
    Manifest(
        json.getLong("createdAt"),
        json.getInt("pageCount"),
        json.getJSONArray("parts").objects { Part(getString("name"), getLong("size"), getString("sha256")) },
        json.getJSONArray("missing").let { array -> List(array.length()) { array.getString(it) } },
        json.optJSONObject("encryption"),
    )
}

fun DiaryData.toBytes(): ByteArray = records.run {
    JSONObject()
        .put("language", language)
        .put("isDark", isDark)
        .put("pages", array(pages) {
            json(it.sync, "id" to it.id, "title" to it.title, "day" to it.day, "orderKey" to it.orderKey, "categoryId" to it.categoryId,
                "coverPagePhotoId" to it.coverPagePhotoId, "isDraft" to it.isDraft, "draftOfPageId" to it.draftOfPageId, "trashedAt" to it.trashedAt)
        })
        .put("notes", array(notes) {
            json(it.sync, "id" to it.id, "pageId" to it.pageId, "content" to it.content, "source" to it.source, "aiAnswerId" to it.aiAnswerId)
        })
        .put("categories", array(categories) { json(it.sync, "id" to it.id, "name" to it.name) })
        .put("tags", array(tags) { json(it.sync, "id" to it.id, "name" to it.name) })
        .put("pageTags", array(pageTags) { json(it.sync, "pageId" to it.pageId, "tagId" to it.tagId) })
        .put("photos", array(photos) {
            json(it.sync, "id" to it.id, "mimeType" to it.mimeType, "sizeBytes" to it.sizeBytes, "sha256" to it.sha256,
                "width" to it.width, "height" to it.height, "capturedAt" to it.capturedAt)
        })
        .put("pagePhotos", array(pagePhotos) {
            json(it.sync, "id" to it.id, "pageId" to it.pageId, "mediaFileId" to it.mediaFileId, "orderKey" to it.orderKey,
                "crop" to it.crop?.run { JSONArray(listOf(left, top, right, bottom).map(Float::toDouble)) })
        })
        .put("answers", array(answers) {
            json(it.sync, "id" to it.id, "pageId" to it.pageId, "mediaFileId" to it.mediaFileId, "providerLabel" to it.providerLabel,
                "question" to it.question, "answer" to it.answer, "captureMethod" to it.captureMethod, "state" to it.state)
        })
        .put("owner", owner?.let {
            json(it.sync, "id" to it.id, "name" to it.name, "dateOfBirth" to it.dateOfBirth, "gender" to it.gender, "photoId" to it.photoId)
        })
        .toString().toByteArray()
}

/** Checks everything that the app relies on, because the file may come from anywhere. */
fun readData(bytes: ByteArray): DiaryData = parsed {
    val json = JSONObject(String(bytes))
    val records = DiaryRecords(
        pages = json.getJSONArray("pages").objects {
            Page(getString("id"), getString("title"), LocalDate.parse(getString("day")).toString(), pageOrderKey(), text("categoryId"),
                text("coverPagePhotoId"), getBoolean("isDraft"), text("draftOfPageId"), number("trashedAt"), sync())
        },
        notes = json.getJSONArray("notes").objects {
            Note(getString("id"), getString("pageId"), getString("content"), getString("source"), text("aiAnswerId"), sync())
        },
        categories = json.getJSONArray("categories").objects { Category(getString("id"), getString("name"), sync()) },
        tags = json.getJSONArray("tags").objects { Tag(getString("id"), getString("name"), sync()) },
        pageTags = json.getJSONArray("pageTags").objects { PageTag(getString("pageId"), getString("tagId"), sync()) },
        photos = json.getJSONArray("photos").objects {
            // The name of the file on this phone is decided here, never by the backup.
            MediaFile(getString("id"), path = "", getString("mimeType"), getLong("sizeBytes"), getString("sha256"), size("width"), size("height"),
                number("capturedAt"), sync())
        },
        pagePhotos = json.getJSONArray("pagePhotos").objects {
            PagePhoto(getString("id"), getString("pageId"), getString("mediaFileId"), getString("orderKey"), sync(), crop())
        },
        answers = json.getJSONArray("answers").objects {
            AiAnswer(getString("id"), getString("pageId"), text("mediaFileId"), text("providerLabel"), getString("question"), text("answer"),
                text("captureMethod"), getString("state"), sync())
        },
        owner = json.optJSONObject("owner")?.run {
            OwnerProfile(getString("id"), text("name"), text("dateOfBirth")?.let { LocalDate.parse(it).toString() },
                text("gender")?.let { Gender.valueOf(it).name }, text("photoId"), sync())
        },
    )
    if (records.pagePhotos.groupBy { it.pageId }.any { it.value.size > MAX_PHOTOS }) throw BackupException(BackupProblem.DAMAGED)
    DiaryData(records, json.text("language"), if (json.has("isDark")) json.getBoolean("isDark") else null)
}

private fun <T> parsed(problem: BackupProblem = BackupProblem.DAMAGED, read: () -> T): T =
    try {
        read()
    } catch (e: JSONException) {
        throw BackupException(problem, e)
    } catch (e: DateTimeException) {
        throw BackupException(problem, e)
    } catch (e: IllegalArgumentException) {
        throw BackupException(problem, e)
    }

private fun <T> array(records: List<T>, write: (T) -> JSONObject) = JSONArray(records.map(write))

/** Empty values are left out. */
private fun json(sync: SyncFields, vararg fields: Pair<String, Any?>) = JSONObject().apply {
    for ((name, value) in fields) if (value != null) put(name, value)
    put("createdAt", sync.createdAt)
    put("updatedAt", sync.updatedAt)
    put("revision", sync.revision)
    put("deviceId", sync.lastModifiedDeviceId)
}

/** Backups of versions before 1.3 have only a time, without a space. */
private fun JSONObject.pageOrderKey() = getString("orderKey").let { if (' ' in it) it else orderKey(getString("day"), it, getString("id")) }

private fun JSONObject.sync() = SyncFields(getLong("createdAt"), getLong("updatedAt"), getLong("revision"), getString("deviceId"))

private fun JSONObject.text(name: String) = if (has(name)) getString(name) else null

private fun JSONObject.number(name: String) = if (has(name)) getLong(name) else null

/** Files from before photos could be cropped have none. */
private fun JSONObject.crop() = optJSONArray("crop")?.run {
    fun side(at: Int) = getDouble(at).toFloat()
    Crop(side(0), side(1), side(2), side(3))
}

private fun JSONObject.size(name: String) = getInt(name).also { require(it > 0) }

private fun <T> JSONArray.objects(read: JSONObject.() -> T) = List(length()) { getJSONObject(it).read() }

fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
