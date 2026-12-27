package com.palnote.diary

import android.content.Intent
import android.content.IntentSender
import android.security.NetworkSecurityPolicy
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.backup.BackupException
import com.palnote.diary.backup.BackupProblem
import com.palnote.diary.backup.BackupScreen
import com.palnote.diary.backup.CloudAccess
import com.palnote.diary.backup.CloudFile
import com.palnote.diary.backup.CloudStorage
import com.palnote.diary.backup.DiaryExport
import com.palnote.diary.backup.DiaryImport
import com.palnote.diary.backup.DriveBackup
import com.palnote.diary.backup.GoogleDrive
import com.palnote.diary.backup.Preferences
import com.palnote.diary.backup.PutBack
import com.palnote.diary.backup.RecoveryKey
import com.palnote.diary.backup.sha256
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Memory
import com.palnote.diary.ui.DiaryTheme
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Stands in for Google Drive. The real one is tried by hand. */
class PretendDrive(private val now: () -> Long) : CloudAccess, CloudStorage {
    val files = mutableMapOf<CloudFile, ByteArray>()
    var uploads = 0

    /** After this many uploads or downloads the network is gone. */
    var worksFor = Int.MAX_VALUE
    var isRefused = false
    private var lastId = 0

    override suspend fun open(ask: suspend (IntentSender) -> Intent?): CloudStorage =
        if (isRefused) throw BackupException(BackupProblem.SIGN_IN) else this

    override suspend fun disconnect() {}

    override suspend fun account() = "someone@example.com"

    override suspend fun list() = files.keys.toList()

    override suspend fun upload(name: String, size: Long, write: suspend (OutputStream) -> Unit): CloudFile {
        use()
        val bytes = ByteArrayOutputStream().also { write(it) }.toByteArray()
        assertEquals("The size is told before", size, bytes.size.toLong())
        uploads++
        return CloudFile("${++lastId}", name, size, sha256(bytes), Instant.ofEpochMilli(now()).toString()).also { files[it] = bytes }
    }

    override suspend fun download(file: CloudFile, read: suspend (InputStream) -> Unit) {
        use()
        read(files.getValue(file).inputStream())
    }

    override suspend fun delete(file: CloudFile) {
        files.remove(file)
    }

    fun names(start: String) = files.keys.map { it.name }.filter { it.startsWith(start) }

    private fun use() {
        if (--worksFor < 0) throw BackupException(BackupProblem.NO_NETWORK)
    }
}

@RunWith(AndroidJUnit4::class)
class DriveTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val other = TestDiary(context, "other")
    private val drive get() = diary.drive
    private val day = LocalDate.of(2026, 12, 27)
    private val preferences = Preferences("hi", isDark = true)

    @Before
    fun openDiaries() {
        diary.start()
        other.start()
        runBlocking { fillDiary() }
    }

    @After
    fun deleteDiaries() {
        diary.delete()
        other.delete()
    }

    @Test
    fun aBackupComesBackOnAnotherPhone() = runBlocking {
        backUp()
        val backup = drive(other).find().single()
        assertEquals(2, backup.pageCount)
        assertNull(backup.keyId)

        restore(other, null)

        assertEquals(contentOf(diary), contentOf(other))
        assertEquals("Narmada", other.pages.answers(other.pages.pages().first().first().id).single().text)
    }

    @Test
    fun onlyWhatIsNewIsUploaded() = runBlocking {
        backUp()
        assertEquals("2 photos, the pages and the list", 4, drive.uploads)
        diary.pages.addPage(Memory(day, "New", photos = listOf(photo(3))))
        later()
        backUp()

        assertEquals("1 photo, the pages and the list", 7, drive.uploads)
    }

    @Test
    fun aBackupThatStoppedHalfwayCanBeRepeated() = runBlocking {
        for (parts in listOf(0, 1, 1, 1)) {
            drive.worksFor = parts
            assertThrows(BackupException::class.java) { runBlocking { backUp() } }
            drive.worksFor = Int.MAX_VALUE
            assertTrue("It does not count as a backup", drive(other).find().isEmpty())
            later()
        }
        backUp()
        assertEquals("No photo twice", 2, drive.names("photo-").size)
        restore(other, null)
        assertEquals(contentOf(diary), contentOf(other))
    }

    @Test
    fun aRestoreThatStoppedHalfwayChangesNothing() = runBlocking {
        backUp()
        other.pages.addPage(Memory(day, "Mine"))
        for (parts in 1..4) {
            drive.worksFor = parts
            assertThrows(BackupException::class.java) { runBlocking { restore(other, null) } }
            assertEquals(listOf("Mine"), contentOf(other).map { it.title })
            assertEquals(0, other.photoFiles())
        }
    }

    @Test
    fun aPhotoThatWasChangedInTheCloudIsRefused() = runBlocking {
        backUp()
        val photo = drive.files.entries.first { it.key.name.startsWith("photo-") }
        photo.setValue(testPhoto(9))

        val refused = assertThrows(BackupException::class.java) { runBlocking { restore(other, null) } }

        assertEquals(BackupProblem.DAMAGED, refused.problem)
        assertEquals(0, other.photoFiles())
    }

    @Test
    fun anEncryptedBackupOpensOnlyWithItsKey() = runBlocking {
        val key = RecoveryKey.create()
        backUp()
        val hash = diary.pages.read(diary.pages.pages().first().first().id)!!.photos.first().sha256
        assertTrue("photo-$hash" in drive.names("photo-"))
        later()

        backUp(key)

        val all = drive.files.entries.joinToString { it.key.name + String(it.value, Charsets.ISO_8859_1) }
        for (secret in listOf("River", "Narmada", hash, "JFIF")) assertFalse(secret, secret in all)
        assertEquals("The backup that was not encrypted is gone", 1, drive(diary).find().size)
        assertEquals(key.id, drive(other).find().single().keyId)
        for (wrong in listOf(null, RecoveryKey.create())) {
            val refused = assertThrows(BackupException::class.java) { runBlocking { restore(other, wrong) } }
            assertEquals(BackupProblem.WRONG_KEY, refused.problem)
        }
        restore(other, RecoveryKey.read(key.text))
        assertEquals(contentOf(diary), contentOf(other))
    }

    @Test
    fun theLastFiveBackupsOfAPhoneAreKept() = runBlocking {
        drive(other).backUp(preferences, null) { _, _ -> }
        repeat(8) { number ->
            val id = diary.pages.addPage(Memory(day, "Page $number", photos = listOf(photo(20 + number))))
            later(days = 2)
            backUp()
            diary.pages.tearOut(id)
            diary.pages.deleteForGood(listOf(id))
        }

        assertEquals("5 of this phone and 1 of the other", 6, drive.files.keys.count { it.name.endsWith("-manifest.json") })
        assertEquals(6, drive.files.keys.count { it.name.endsWith("-data.json") })
        assertEquals("2 on every page, and 1 for each backup", 7, drive.names("photo-").size)
        assertEquals("One of each phone is offered", 2, drive(diary).find().size)
    }

    @Test
    fun aRecoveryKeyIsReadAsPeopleTypeIt() {
        val key = RecoveryKey.create()
        assertTrue(Regex("([0-9A-Z]{4}-){6}[0-9A-Z]{4}").matches(key.text))
        for (typed in listOf(key.text, key.text.lowercase().replace("-", " "), key.text.replace("0", "O").replace("1", "l"))) {
            assertEquals(key.id, RecoveryKey.read(typed)?.id)
        }
        val wrong = (if (key.text.first() == 'A') "B" else "A") + key.text.drop(1)
        assertNull(RecoveryKey.read(wrong))
        assertNull(RecoveryKey.read(key.text.dropLast(1)))
        assertNull(RecoveryKey.read(""))
    }

    @Test
    fun theReminderComesAfterSevenDaysWithoutBackup() = runBlocking {
        suspend fun isNeeded() = diary.backup.run { needsReminder(mark().first()) }
        assertFalse(isNeeded())
        later(days = 6)
        assertFalse(isNeeded())
        later(days = 1)
        assertTrue(isNeeded())

        diary.backup.remindLater()
        assertFalse(isNeeded())
        later(days = 7)
        assertTrue(isNeeded())
        diary.status.turnReminder(on = false)
        assertFalse(isNeeded())
        diary.status.turnReminder(on = true)

        diary.status.savedInDrive(diary.backup.mark().first(), diary.time)
        assertEquals(diary.backup.mark().first().toString(), diary.status.driveMark)
        later(days = 30)
        assertFalse("Nothing changed since the backup", isNeeded())
        diary.status.encryptWith(RecoveryKey.create())
        assertNull("The new key needs a new backup", diary.status.driveMark)
        assertFalse("The memories are still safe", isNeeded())
        diary.pages.startDraft(Memory(day, "Draft"))
        later(days = 8)
        assertFalse("A draft is not a memory yet", isNeeded())
        diary.pages.addPage(Memory(day, "New"))
        later(days = 7)
        assertTrue(isNeeded())
    }

    @Test
    fun theUserConnectsBacksUpAndSeesThatTheDiaryIsSafe() {
        compose.setContent { DiaryTheme { BackupScreen(diary.backup, onBack = {}) } }
        drive.isRefused = true
        tap("Connect Google Drive")
        waitForText("Google did not give access", isPart = true)
        drive.isRefused = false
        tap("Try again")
        waitForText("someone@example.com")
        waitForText("Not backed up")

        drive.worksFor = 1
        tap("Back up now")
        waitForText("Google Drive could not be reached", isPart = true)
        assertNull(diary.status.driveTime)
        drive.worksFor = Int.MAX_VALUE
        tap("Try again")
        waitForText("OK")
        tap("OK")
        waitForText("Everything is backed up")

        runBlocking { diary.pages.addPage(Memory(day, "New")) }
        waitForText("Newer changes are not backed up")
        tap("Disconnect Google Drive", isLast = true)
        waitForText("Connect Google Drive")
        assertFalse(drive.files.isEmpty())
    }

    @Test
    fun theUserRestoresAnEncryptedBackupWithTheKey() {
        val key = RecoveryKey.create()
        runBlocking { backUp(key) }
        val onNewPhone = other.backupWith(drive)
        compose.setContent { DiaryTheme { BackupScreen(onNewPhone, onBack = {}) } }

        tap("Restore my diary")
        waitForText("another phone", isPart = true)
        compose.onNodeWithText("another phone", substring = true).performClick()
        waitForText("This backup is encrypted. Type its recovery key.")
        compose.onNode(hasSetTextAction()).performTextInput("wrong")
        tap("Restore")
        waitForText("This recovery key does not open the backup", isPart = true)
        compose.onNode(hasSetTextAction()).performTextReplacement(key.text)
        tap("Restore")
        waitForText("Saved on", isPart = true)
        tap("Restore")

        waitForText("Your diary is back")
        assertEquals(runBlocking { contentOf(diary) }, runBlocking { contentOf(other) })
        assertEquals("Later backups use the same key", key.id, onNewPhone.status.key?.id)
    }

    /** A small server on the phone itself that answers like Google Drive. */
    @Test
    fun theAppSpeaksToGoogleDriveAsGoogleDescribesIt() = runBlocking {
        assumeTrue("This phone refuses plain connections", NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted)
        val content = ByteArray(6 * 1024 * 1024) { it.toByte() }
        val hash = sha256(content)
        val file = """{"id":"f1","name":"photo-1","size":"${content.size}","sha256Checksum":"$hash","createdTime":"2026-12-27T00:00:00Z"}"""
        val seen = mutableListOf<String>()
        var failures = 1
        val server = PretendServer { request ->
            seen += "${request.method} ${request.path.substringBefore('?')} ${request.token}"
            when {
                request.token == "old" -> Answer(401, """{"error":{"errors":[{"reason":"authError"}]}}""")
                failures-- > 0 -> Answer(503, "Busy")
                request.path.startsWith("/upload") -> Answer(200, "{}", "Location: http://127.0.0.1:${request.port}/session\r\n")
                request.path == "/session" -> Answer(200, if (sha256(request.body) == hash) file else "{}")
                request.path.contains("alt=media") -> Answer(200, "photo")
                request.method == "DELETE" -> Answer(404, "")
                request.path.contains("mimeType") -> Answer(200, """{"files":[]}""")
                request.method == "POST" -> Answer(200, """{"id":"folder"}""")
                request.path.contains("pageToken") -> Answer(200, """{"files":[$file]}""")
                else -> Answer(200, """{"files":[$file],"nextPageToken":"more"}""")
            }
        }
        server.use {
            val google = GoogleDrive("old", "http://127.0.0.1:${server.port}") { "new" }

            val uploaded = google.upload("photo-1", content.size.toLong()) { it.write(content) }
            assertEquals(hash, uploaded.sha256)
            assertEquals(2, google.list().size)
            var read = ""
            google.download(uploaded) { read = it.reader().readText() }
            assertEquals("photo", read)
            google.delete(uploaded)
        }
        assertEquals(listOf("GET /drive/v3/files old", "GET /drive/v3/files new", "GET /drive/v3/files new", "POST /drive/v3/files new"), seen.take(4))
        assertTrue("PUT /session new" in seen)
    }

    private suspend fun fillDiary() = diary.pages.run {
        val river = addPage(Memory(day.minusDays(5), "River", "नदी", "परिवार", listOf("a"), listOf(photo(1), photo(2))))
        saveAnswer(river, null, "Narmada", CaptureMethod.Paste)
        addPage(Memory(day, "Second"))
    }

    private suspend fun photo(number: Int) = diary.pages.run { keep(photos.add(testPhoto(number).inputStream())) }

    private fun later(days: Long = 0) {
        diary.time += TimeUnit.DAYS.toMillis(days) + 1
    }

    /** The backups of [phone] in the one Google Drive. */
    private suspend fun drive(phone: TestDiary) = phone.run {
        DriveBackup(drive(), DiaryExport(database, pages.photos), DiaryImport(database, pages.photos), pages.photos, pages.deviceId()) { diary.time }
    }

    private fun drive(): CloudStorage = diary.drive

    private suspend fun backUp(key: RecoveryKey? = null) = drive(diary).backUp(preferences, key) { _, _ -> }

    private suspend fun restore(target: TestDiary, key: RecoveryKey?) {
        val drive = drive(target)
        val checked = drive.download(drive.find().first(), key) { _, _ -> }
        DiaryImport(target.database, target.pages.photos).apply(checked, PutBack.Merge, useOtherOwner = false)
    }

    private suspend fun contentOf(target: TestDiary) = target.pages.pages().first().map { ref ->
        target.pages.read(ref.id)!!.let { page -> page.copy(photos = page.photos.map { it.copy(path = "") }) }
    }

    private fun tap(text: String, isLast: Boolean = false) {
        waitForText(text)
        compose.onAllNodesWithText(text).run { if (isLast) get(fetchSemanticsNodes().size - 1) else onFirst() }.performScrollTo().performClick()
    }

    private fun waitForText(text: String, isPart: Boolean = false) =
        compose.waitUntil(text, 10_000) { compose.onAllNodesWithText(text, substring = isPart).fetchSemanticsNodes().isNotEmpty() }
}

private class Request(val method: String, val path: String, val token: String, val port: Int, val body: ByteArray)

private class Answer(val status: Int, val body: String, val headers: String = "")

private class PretendServer(private val answer: (Request) -> Answer) : AutoCloseable {
    private val socket = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
    val port get() = socket.localPort

    init {
        thread {
            try {
                while (true) socket.accept().use(::serve)
            } catch (_: IOException) {
                // The test is over.
            }
        }
    }

    private fun serve(connection: Socket) {
        val input = connection.getInputStream().buffered()
        val lines = generateSequence { input.line().ifEmpty { null } }.toList()
        val headers = lines.drop(1).associate { it.substringBefore(':').lowercase() to it.substringAfter(": ") }
        val (method, path) = lines.first().split(' ')
        val body = ByteArray(headers["content-length"]?.toInt() ?: 0)
        var filled = 0
        while (filled < body.size) filled += input.read(body, filled, body.size - filled)
        val result = answer(Request(method, path, headers["authorization"].orEmpty().substringAfter(' '), port, body))
        val head = "HTTP/1.1 ${result.status} Answer\r\nContent-Length: ${result.body.toByteArray().size}\r\n${result.headers}Connection: close\r\n\r\n"
        connection.getOutputStream().run {
            write((head + result.body).toByteArray())
            flush()
        }
    }

    private fun InputStream.line(): String = buildString {
        while (true) {
            val byte = read()
            if (byte < 0 || byte == '\n'.code) return@buildString
            if (byte != '\r'.code) append(byte.toChar())
        }
    }

    override fun close() = socket.close()
}
