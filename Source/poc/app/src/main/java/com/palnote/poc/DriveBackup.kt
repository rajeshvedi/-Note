package com.palnote.poc

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

private const val FORMAT = 1
private const val FOLDER_NAME = "PalNote test backup"
private const val TIMEOUT_MS = 30_000
private val SAFE_IMAGE_NAME = Regex("[0-9a-f]{64}\\.bmp")

class RemoteFile(val id: String, val name: String, val size: Long, val sha256: String, val created: String)

/** The few things a backup needs from a cloud folder. The automatic tests use a pretend one. */
interface CloudFolder {
    fun list(): List<RemoteFile>
    fun upload(name: String, content: File): RemoteFile
    fun download(file: RemoteFile, target: File)
}

/** Backs up a diary folder and restores it. The list of contents is uploaded last and makes a backup complete. */
class DriveBackup(private val cloud: CloudFolder, private val diary: File, private val temporary: File) {

    private class Entry(val name: String, val size: Long, val sha256: String)

    /** Uploads only what is missing, so it can be repeated after an interruption. Returns the number of uploads. */
    fun backUp(onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): Int {
        val images = imagesFolder(diary).listFiles().orEmpty().sortedBy { it.name }
        val database = databaseFile(diary)
        val databaseHash = sha256(database)
        val contents = JSONObject()
            .put("format", FORMAT)
            .put("database", describe("diary-$databaseHash.db", database, databaseHash))
            .put("images", JSONArray(images.map { describe(it.name, it, sha256(it)) }))

        temporary.deleteRecursively()
        temporary.mkdirs()
        val list = File(temporary, "contents.json").apply { writeText(contents.toString()) }

        val files = images.map { it.name to it } +
            ("diary-$databaseHash.db" to database) +
            ("backup-${sha256(list)}.json" to list)
        val existing = cloud.list()
        var uploads = 0
        files.forEachIndexed { index, (name, file) ->
            val hash = sha256(file)
            if (existing.none { it.name == name && it.sha256 == hash }) {
                val uploaded = cloud.upload(name, file)
                uploads++
                if (uploaded.sha256 != hash || uploaded.size != file.length()) {
                    throw IOException("$name was changed during the upload")
                }
            }
            onProgress(index + 1, files.size)
        }
        return uploads
    }

    fun newestBackup(): RemoteFile? =
        cloud.list().filter { it.name.startsWith("backup-") && it.name.endsWith(".json") }.maxByOrNull { it.created }

    /** Downloads and checks everything first. The diary on the phone is replaced only after that. */
    fun restore(backup: RemoteFile, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }) {
        temporary.deleteRecursively()
        temporary.mkdirs()
        val list = File(temporary, "contents.json")
        download(backup, Entry(backup.name, backup.size, backup.sha256), list)
        val contents = JSONObject(list.readText())
        if (contents.getInt("format") != FORMAT) throw IOException("This backup needs a newer app")

        val database = entry(contents.getJSONObject("database"))
        val images = contents.getJSONArray("images").let { array -> List(array.length()) { entry(array.getJSONObject(it)) } }
        images.find { !SAFE_IMAGE_NAME.matches(it.name) }?.let { throw IOException("Unexpected file name in the backup") }

        val restored = File(temporary, "diary")
        imagesFolder(restored).mkdirs()
        val downloads = images.map { it to File(imagesFolder(restored), it.name) } + (database to databaseFile(restored))
        val remote = cloud.list().associateBy { it.name to it.sha256 }
        downloads.forEachIndexed { index, (entry, target) ->
            val file = remote[entry.name to entry.sha256] ?: throw IOException("${entry.name} is missing in the backup")
            download(file, entry, target)
            onProgress(index + 1, downloads.size)
        }

        replaceDiary(restored)
    }

    private fun replaceDiary(restored: File) {
        val old = File(diary.parentFile, "${diary.name}-old")
        old.deleteRecursively()
        if (diary.exists() && !diary.renameTo(old)) throw IOException("Could not replace the diary")
        if (!restored.renameTo(diary)) {
            old.renameTo(diary)
            throw IOException("Could not replace the diary")
        }
        old.deleteRecursively()
    }

    private fun download(file: RemoteFile, expected: Entry, target: File) {
        cloud.download(file, target)
        if (target.length() != expected.size || sha256(target) != expected.sha256) {
            throw IOException("${expected.name} is damaged")
        }
    }

    private fun describe(name: String, file: File, hash: String) =
        JSONObject().put("name", name).put("size", file.length()).put("sha256", hash)

    private fun entry(json: JSONObject) = Entry(json.getString("name"), json.getLong("size"), json.getString("sha256"))
}

class GoogleDriveException(val status: Int, details: String) : IOException("Google Drive error $status: $details")

/** The folder "PalNote test backup" in Google Drive. It sees only files that this app created. */
class GoogleDriveFolder(
    private val accessToken: String,
    private val server: String = "https://www.googleapis.com",
) : CloudFolder {

    private val folderId by lazy { findFolder() ?: createFolder() }

    override fun list(): List<RemoteFile> = query("'$folderId' in parents and trashed = false")

    override fun upload(name: String, content: File): RemoteFile {
        val boundary = "palnote-${UUID.randomUUID()}"
        val details = JSONObject().put("name", name).put("parents", JSONArray().put(folderId))
        val start = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$details\r\n" +
            "--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n"
        val end = "\r\n--$boundary--\r\n"
        val address = "$server/upload/drive/v3/files?uploadType=multipart&fields=$FILE_FIELDS"
        val length = start.toByteArray().size + content.length() + end.toByteArray().size
        return remoteFile(
            JSONObject(
                send(address, "multipart/related; boundary=$boundary", length) { output ->
                    output.write(start.toByteArray())
                    content.inputStream().use { it.copyTo(output) }
                    output.write(end.toByteArray())
                },
            ),
        )
    }

    override fun download(file: RemoteFile, target: File) {
        val connection = open("$server/drive/v3/files/${file.id}?alt=media")
        read(connection) { input -> target.outputStream().use { input.copyTo(it) } }
    }

    private fun findFolder(): String? =
        query("name = '$FOLDER_NAME' and mimeType = '$FOLDER_TYPE' and trashed = false").minByOrNull { it.created }?.id

    private fun createFolder(): String {
        val details = JSONObject().put("name", FOLDER_NAME).put("mimeType", FOLDER_TYPE).toString().toByteArray()
        val answer = send("$server/drive/v3/files?fields=id", "application/json; charset=UTF-8", details.size.toLong()) {
            it.write(details)
        }
        return JSONObject(answer).getString("id")
    }

    private fun query(query: String): List<RemoteFile> {
        val files = mutableListOf<RemoteFile>()
        var page: String? = null
        do {
            val address = "$server/drive/v3/files?pageSize=1000&q=${encode(query)}" +
                "&fields=${encode("nextPageToken,files($FILE_FIELDS)")}" +
                (page?.let { "&pageToken=${encode(it)}" } ?: "")
            val answer = JSONObject(read(open(address)) { it.reader().readText() })
            val found = answer.getJSONArray("files")
            for (index in 0 until found.length()) files += remoteFile(found.getJSONObject(index))
            page = if (answer.has("nextPageToken")) answer.getString("nextPageToken") else null
        } while (page != null)
        return files
    }

    private fun remoteFile(json: JSONObject) = RemoteFile(
        id = json.getString("id"),
        name = json.getString("name"),
        size = json.optLong("size"),
        sha256 = json.optString("sha256Checksum"),
        created = json.optString("createdTime"),
    )

    private fun send(address: String, type: String, length: Long, write: (OutputStream) -> Unit): String {
        val connection = open(address).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", type)
            setFixedLengthStreamingMode(length)
        }
        connection.outputStream.use(write)
        return read(connection) { it.reader().readText() }
    }

    private fun open(address: String) = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        setRequestProperty("Authorization", "Bearer $accessToken")
    }

    private fun <T> read(connection: HttpURLConnection, use: (InputStream) -> T): T {
        try {
            val status = connection.responseCode
            if (status !in 200..299) {
                val details = connection.errorStream?.use { it.reader().readText() }.orEmpty()
                throw GoogleDriveException(status, details.take(300))
            }
            return connection.inputStream.use(use)
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")

    private companion object {
        const val FILE_FIELDS = "id,name,size,sha256Checksum,createdTime"
        const val FOLDER_TYPE = "application/vnd.google-apps.folder"
    }
}
