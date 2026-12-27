package com.palnote.diary.backup

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task as GoogleTask
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val FOLDER_NAME = "PalNote"
private const val FOLDER_TYPE = "application/vnd.google-apps.folder"
private const val FILE_FIELDS = "id,name,size,sha256Checksum,createdTime"

/** Google asks for the other way of uploading above this size. */
private const val LARGE_BYTES = 5L * 1024 * 1024
private const val TIMEOUT_MS = 30_000
private val WAIT_BEFORE_RETRY_MS = listOf(1_000L, 4_000L)

/** With this scope the app sees only the files that it made itself, and nothing else in the user's Drive. */
private val DRIVE_FILE = Scope("https://www.googleapis.com/auth/drive.file")

/** Access that the user gives to पलNote in Google's own window. No password reaches the app. */
class GoogleAccess(private val context: Context) : CloudAccess {

    private val client get() = Identity.getAuthorizationClient(context)
    private val request = AuthorizationRequest.builder().setRequestedScopes(listOf(DRIVE_FILE)).build()

    override suspend fun open(ask: suspend (IntentSender) -> Intent?): CloudStorage =
        GoogleDrive(tokenOf(authorize(ask))) { old ->
            // Google hands out a token that it no longer accepts until the app reports it.
            forget(old)
            tokenOf(authorize { null })
        }

    override suspend fun disconnect() {
        val token = tokenOf(authorize { null })
        withContext(Dispatchers.IO) {
            val connection = URL("https://oauth2.googleapis.com/revoke").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.outputStream.use { it.write("token=${URLEncoder.encode(token, "UTF-8")}".toByteArray()) }
                connection.responseCode
            } finally {
                connection.disconnect()
            }
        }
        forget(token)
    }

    private suspend fun authorize(ask: suspend (IntentSender) -> Intent?): AuthorizationResult =
        try {
            val result = client.authorize(request).await()
            val question = result.pendingIntent
            if (!result.hasResolution() || question == null) result
            else client.getAuthorizationResultFromIntent(ask(question.intentSender) ?: throw BackupException(BackupProblem.SIGN_IN))
        } catch (e: ApiException) {
            throw BackupException(BackupProblem.SIGN_IN, e)
        }

    private fun tokenOf(result: AuthorizationResult) = result.accessToken ?: throw BackupException(BackupProblem.SIGN_IN)

    private suspend fun forget(token: String) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await()
    }
}

private suspend fun <T> GoogleTask<T>.await(): T = suspendCancellableCoroutine { waiting ->
    addOnSuccessListener { waiting.resume(it) }
    addOnFailureListener { waiting.resumeWithException(it) }
    addOnCanceledListener { waiting.cancel() }
}

/** The folder "PalNote" in the user's own Google Drive. [renew] gives a new token for one that is no longer accepted. */
class GoogleDrive(
    private var token: String,
    private val server: String = "https://www.googleapis.com",
    private val renew: suspend (old: String) -> String,
) : CloudStorage {

    private class Refused(val status: Int, val reason: String) : IOException("Google Drive answered $status")

    private var folderId: String? = null

    override suspend fun account(): String? = json {
        open("$server/drive/v3/about?fields=user(emailAddress)")
    }.optJSONObject("user")?.optString("emailAddress")?.ifEmpty { null }

    override suspend fun list(): List<CloudFile> = query("'${folder()}' in parents and trashed = false")

    override suspend fun upload(name: String, size: Long, write: suspend (OutputStream) -> Unit): CloudFile {
        val details = JSONObject().put("name", name).put("parents", JSONArray().put(folder())).toString().toByteArray()
        val answer = if (size > LARGE_BYTES) uploadLarge(details, size, write) else uploadSmall(details, size, write)
        return cloudFile(answer)
    }

    private suspend fun uploadSmall(details: ByteArray, size: Long, write: suspend (OutputStream) -> Unit): JSONObject {
        val boundary = "palnote-${UUID.randomUUID()}"
        val start = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray() + details +
            "\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray()
        val end = "\r\n--$boundary--\r\n".toByteArray()
        return json {
            open("$server/upload/drive/v3/files?uploadType=multipart&fields=$FILE_FIELDS").send("POST", "multipart/related; boundary=$boundary", start.size + size + end.size) {
                it.write(start)
                write(it)
                it.write(end)
            }
        }
    }

    private suspend fun uploadLarge(details: ByteArray, size: Long, write: suspend (OutputStream) -> Unit): JSONObject = json {
        // Google gives an address for this one file first. After an interruption it starts again with a new address.
        val first = open("$server/upload/drive/v3/files?uploadType=resumable&fields=$FILE_FIELDS")
        first.setRequestProperty("X-Upload-Content-Length", size.toString())
        first.send("POST", "application/json; charset=UTF-8", details.size.toLong()) { it.write(details) }
        val address = read(first) { first.getHeaderField("Location") } ?: throw IOException("No address for the upload")
        open(address).send("PUT", "application/octet-stream", size, write)
    }

    override suspend fun download(file: CloudFile, read: suspend (InputStream) -> Unit) = retrying {
        read(open("$server/drive/v3/files/${file.id}?alt=media")) { read(it) }
    }

    override suspend fun delete(file: CloudFile) = retrying {
        val connection = open("$server/drive/v3/files/${file.id}").apply { requestMethod = "DELETE" }
        try {
            read(connection) {}
        } catch (e: Refused) {
            // Another phone was faster.
            if (e.status != HttpURLConnection.HTTP_NOT_FOUND) throw e
        }
    }

    private suspend fun folder(): String = folderId ?: (findFolder() ?: createFolder()).also { folderId = it }

    private suspend fun findFolder() =
        query("name = '$FOLDER_NAME' and mimeType = '$FOLDER_TYPE' and trashed = false").minByOrNull { it.created }?.id

    private suspend fun createFolder(): String {
        val details = JSONObject().put("name", FOLDER_NAME).put("mimeType", FOLDER_TYPE).toString().toByteArray()
        return json {
            open("$server/drive/v3/files?fields=id").send("POST", "application/json; charset=UTF-8", details.size.toLong()) { it.write(details) }
        }.getString("id")
    }

    private suspend fun query(query: String): List<CloudFile> {
        val files = mutableListOf<CloudFile>()
        var page: String? = null
        do {
            val address = "$server/drive/v3/files?pageSize=1000&q=${encode(query)}&fields=${encode("nextPageToken,files($FILE_FIELDS)")}" +
                page?.let { "&pageToken=${encode(it)}" }.orEmpty()
            val answer = json { open(address) }
            val found = answer.getJSONArray("files")
            for (index in 0 until found.length()) files += cloudFile(found.getJSONObject(index))
            page = answer.optString("nextPageToken").ifEmpty { null }
        } while (page != null)
        return files
    }

    private fun cloudFile(json: JSONObject) = CloudFile(
        json.getString("id"),
        json.optString("name"),
        json.optLong("size"),
        json.optString("sha256Checksum"),
        json.optString("createdTime"),
    )

    private suspend fun json(request: suspend () -> HttpURLConnection): JSONObject = retrying {
        try {
            JSONObject(read(request()) { it.reader().readText() })
        } catch (e: JSONException) {
            throw IOException("Google Drive sent something else", e)
        }
    }

    /** Tries again when the network or Google has a short problem, and says what is wrong when it does not pass. */
    private suspend fun <T> retrying(action: suspend () -> T): T = withContext(Dispatchers.IO) { repeating(action) }

    private suspend fun <T> repeating(action: suspend () -> T): T {
        var isRenewed = false
        var tries = 0
        while (true) {
            try {
                return action()
            } catch (e: BackupException) {
                throw e
            } catch (e: Refused) {
                when {
                    e.status == HttpURLConnection.HTTP_UNAUTHORIZED && !isRenewed -> {
                        isRenewed = true
                        token = renew(token)
                        continue
                    }
                    e.reason == "storageQuotaExceeded" -> throw BackupException(BackupProblem.CLOUD_FULL, e)
                    e.status == HttpURLConnection.HTTP_UNAUTHORIZED -> throw BackupException(BackupProblem.SIGN_IN, e)
                    e.status == HttpURLConnection.HTTP_FORBIDDEN && "imit" !in e.reason -> throw BackupException(BackupProblem.SIGN_IN, e)
                    ++tries > WAIT_BEFORE_RETRY_MS.size -> throw BackupException(BackupProblem.NO_NETWORK, e)
                }
            } catch (e: IOException) {
                if (++tries > WAIT_BEFORE_RETRY_MS.size) throw BackupException(BackupProblem.NO_NETWORK, e)
            }
            delay(WAIT_BEFORE_RETRY_MS[tries - 1])
        }
    }

    private suspend fun HttpURLConnection.send(method: String, type: String, length: Long, write: suspend (OutputStream) -> Unit) = apply {
        requestMethod = method
        doOutput = true
        setRequestProperty("Content-Type", type)
        setFixedLengthStreamingMode(length)
        outputStream.use { write(it) }
    }

    private fun open(address: String) = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        setRequestProperty("Authorization", "Bearer $token")
    }

    private suspend fun <T> read(connection: HttpURLConnection, use: suspend (InputStream) -> T): T {
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw Refused(status, reasonOf(connection))
            return connection.inputStream.use { use(it) }
        } finally {
            connection.disconnect()
        }
    }

    private fun reasonOf(connection: HttpURLConnection): String {
        val details = connection.errorStream?.use { it.reader().readText() }.orEmpty()
        return try {
            JSONObject(details).getJSONObject("error").getJSONArray("errors").getJSONObject(0).getString("reason")
        } catch (_: JSONException) {
            ""
        }
    }

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")
}
