package com.palnote.poc

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DriveBackupTest {

    private val root = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "drive-test")
    private val firstPhone = File(root, "first/diary")
    private val secondPhone = File(root, "second/diary")
    private val testDiary = TestDiary(pageCount = 3, imageSide = 20)
    private val everything = TestDiary.Match(3, 6)

    /** 6 pictures, the database and the list of contents. */
    private val fileCount = 8

    @Before
    fun makeDiary() {
        root.deleteRecursively()
        testDiary.make(firstPhone)
    }

    @After
    fun deleteFiles() {
        root.deleteRecursively()
    }

    @Test
    fun restoredDiaryMatches() {
        val drive = PretendDrive()

        assertEquals(fileCount, backupOf(firstPhone, drive).backUp())
        restore(secondPhone, drive)

        assertEquals(everything, testDiary.compare(secondPhone))
    }

    @Test
    fun repeatedBackupUploadsNothing() {
        val drive = PretendDrive()
        backupOf(firstPhone, drive).backUp()

        assertEquals(0, backupOf(firstPhone, drive).backUp())
    }

    @Test
    fun interruptedBackupContinuesWithoutDuplicates() {
        for (stopAt in 1..fileCount) {
            for (fileArrives in listOf(false, true)) {
                val drive = PretendDrive()
                drive.stopAtUpload = stopAt
                drive.fileArrivesBeforeStop = fileArrives
                assertThrows(IOException::class.java) { backupOf(firstPhone, drive).backUp() }

                drive.stopAtUpload = null
                backupOf(firstPhone, drive).backUp()

                val names = drive.files.map { it.name }
                assertEquals("Stopped at $stopAt, arrives: $fileArrives", fileCount, names.size)
                assertEquals(fileCount, names.toSet().size)
                restore(secondPhone, drive)
                assertEquals(everything, testDiary.compare(secondPhone))
            }
        }
    }

    @Test
    fun unfinishedBackupIsNotOffered() {
        val drive = PretendDrive()
        drive.stopAtUpload = fileCount
        assertThrows(IOException::class.java) { backupOf(firstPhone, drive).backUp() }

        assertNull(backupOf(secondPhone, drive).newestBackup())
    }

    @Test
    fun damagedDownloadLeavesTheDiaryUnchanged() {
        val drive = PretendDrive()
        backupOf(firstPhone, drive).backUp()
        val before = contentsOf(firstPhone)

        for (file in drive.files) {
            drive.damagedId = file.id
            assertThrows(IOException::class.java) { restore(firstPhone, drive) }
            assertEquals(before, contentsOf(firstPhone))
        }
    }

    @Test
    fun missingFileLeavesTheDiaryUnchanged() {
        val drive = PretendDrive()
        backupOf(firstPhone, drive).backUp()
        val before = contentsOf(firstPhone)
        drive.files.removeAt(0)

        assertThrows(IOException::class.java) { restore(firstPhone, drive) }

        assertEquals(before, contentsOf(firstPhone))
    }

    @Test
    fun fileNameCannotLeaveTheDiaryFolder() {
        val drive = PretendDrive()
        backupOf(firstPhone, drive).backUp()
        val list = drive.files.last()
        val image = drive.files.first().name
        drive.replace(list, drive.content(list).decodeToString().replace(image, "../../escaped.bmp").encodeToByteArray())

        assertThrows(IOException::class.java) { restore(secondPhone, drive) }

        assertEquals(false, secondPhone.exists())
    }

    private fun backupOf(diary: File, drive: PretendDrive) =
        DriveBackup(drive, diary, File(diary.parentFile, "temporary"))

    private fun restore(diary: File, drive: PretendDrive) {
        val backup = backupOf(diary, drive)
        val newest = backup.newestBackup()
        assertNotNull(newest)
        backup.restore(newest!!)
    }

    private fun contentsOf(diary: File) =
        diary.walk().filter { it.isFile }.associate { it.relativeTo(diary).path to sha256(it) }

    /** Keeps files in memory. It can lose the connection before or after a file arrives, and damage a download. */
    private inner class PretendDrive : CloudFolder {

        val files = mutableListOf<RemoteFile>()
        var stopAtUpload: Int? = null
        var fileArrivesBeforeStop = false
        var damagedId: String? = null

        private val contents = mutableMapOf<String, ByteArray>()
        private var uploads = 0

        override fun list() = files.toList()

        override fun upload(name: String, content: File): RemoteFile {
            uploads++
            val stop = uploads == stopAtUpload
            if (stop && !fileArrivesBeforeStop) throw IOException("Connection lost")
            val file = store("id-$uploads", name, content.readBytes())
            files += file
            if (stop) throw IOException("Connection lost")
            return file
        }

        override fun download(file: RemoteFile, target: File) {
            val bytes = contents.getValue(file.id).copyOf()
            if (file.id == damagedId) bytes[bytes.size / 2] = (bytes[bytes.size / 2] + 1).toByte()
            target.writeBytes(bytes)
        }

        fun content(file: RemoteFile) = contents.getValue(file.id)

        fun replace(file: RemoteFile, content: ByteArray) {
            files[files.indexOf(file)] = store(file.id, file.name, content)
        }

        private fun store(id: String, name: String, bytes: ByteArray): RemoteFile {
            contents[id] = bytes
            val copy = File.createTempFile("remote", null, root).apply { writeBytes(bytes) }
            return RemoteFile(id, name, bytes.size.toLong(), sha256(copy), id).also { copy.delete() }
        }
    }
}
