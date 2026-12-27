package com.palnote.diary

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.backup.BackupException
import com.palnote.diary.backup.BackupProblem
import com.palnote.diary.backup.ChosenFile
import com.palnote.diary.backup.DiaryData
import com.palnote.diary.backup.DiaryExport
import com.palnote.diary.backup.DiaryImport
import com.palnote.diary.backup.ExportResult
import com.palnote.diary.backup.ExportScreen
import com.palnote.diary.backup.Preferences
import com.palnote.diary.backup.Progress
import com.palnote.diary.backup.PutBack
import com.palnote.diary.backup.readData
import com.palnote.diary.backup.toBytes
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Gender
import com.palnote.diary.data.Memory
import com.palnote.diary.data.Owner
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.ui.DiaryTheme
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** [diary] stands for the first phone and [other] for the second. */
@RunWith(AndroidJUnit4::class)
class BackupTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val other = TestDiary(context, "other")
    private val day = LocalDate.of(2026, 12, 27)
    private val preferences = Preferences("hi", isDark = true)
    private val wasWelcomed = isWelcomed(context)

    @Before
    fun openDiaries() {
        diary.start()
        other.start()
    }

    @After
    fun deleteDiaries() {
        diary.delete()
        other.delete()
        setWelcomed(context, wasWelcomed)
    }

    @Test
    fun aDiaryIsTheSameOnTheSecondPhone() = runBlocking {
        fillDiary()

        val file = export()
        assertEquals(3 to 3, file.result.pageCount to file.result.photoCount)
        val backup = importer(other).read(file.bytes.inputStream())
        assertEquals("hi" to true, backup.data.language to backup.data.isDark)
        importer(other).apply(backup, PutBack.Merge, useOtherOwner = false)
        other.pages.indexMissingPages()

        assertEquals(contentOf(diary), contentOf(other))
        assertEquals(diary.photoFiles(), other.photoFiles())
        assertEquals(diary.pages.tornOut().first(), other.pages.tornOut().first())
        val river = other.pages.pages().first().first().id
        assertEquals("यह नर्मदा है।", other.pages.answers(river).single().text)
        assertEquals("हिन्दी में खोज", listOf(river), other.search("हिंदी"))
        val photo = diary.pages.read(river)!!.photos.first()
        val copy = other.pages.read(river)!!.photos.first()
        assertTrue(diary.pages.photos.open(photo.path).use { it.readBytes() }.contentEquals(other.pages.photos.open(copy.path).use { it.readBytes() }))
        assertEquals("half a memory", other.pages.read(other.pages.draftId().first()!!)?.note)
    }

    @Test
    fun puttingTheSameFileBackTwiceAddsNothing() = runBlocking {
        fillDiary()
        val file = export()
        val before = contentOf(diary)

        repeat(2) { putBack(diary, file, PutBack.Merge) }

        assertEquals(before, contentOf(diary))
        assertEquals(3, diary.photoFiles())
    }

    @Test
    fun theOrderOfThePagesIsKeptAndOldBackupsAreInTheOrderOfTheirDays() = runBlocking {
        val (first, second) = (1..2).map { diary.pages.addPage(Memory(LocalDate.of(2026, 12, it), "Page $it")) }
        diary.pages.move(second, after = null, before = first)
        putBack(other, export(), PutBack.Replace)
        assertEquals(listOf(second, first), other.pages.pages().first().map { it.id })

        val old = String(DiaryData(diary.database.backup().everything(), "en", false).toBytes()).replace(Regex("\"orderKey\":\"[^\"]*\""), "\"orderKey\":\"000001798300000\"")
        assertEquals(listOf(first, second), readData(old.toByteArray()).records.pages.sortedBy { it.orderKey }.map { it.id })
    }

    @Test
    fun aMergeKeepsBothVersionsOfAPage() = runBlocking {
        val id = diary.pages.addPage(Memory(day, "River", "First", "Family", listOf("a"), listOf(photo(diary, 1), photo(diary, 2))))
        putBack(other, export(), PutBack.Merge)
        diary.pages.change(id, diary.pages.read(id)!!.copy(note = "Changed on the first phone"))
        other.pages.change(id, other.pages.read(id)!!.copy(note = "Changed on the second phone"))
        val mine = other.pages.addPage(Memory(day, "Mine", category = "family"))
        val file = export()

        repeat(2) { putBack(other, file, PutBack.Merge) }

        val all = other.pages.pages().first().map { other.pages.read(it.id)!! }
        assertEquals(setOf("Changed on the first phone", "Changed on the second phone", ""), all.map { it.note }.toSet())
        assertEquals(3, all.size)
        assertTrue(all.filter { it.title == "River" }.all { it.photos.size == 2 && it.tags == listOf("a") })
        assertEquals("One category for both spellings", 1, other.pages.categories().size)
        assertEquals("Mine", other.pages.read(mine)?.title)
        assertEquals("Each photo is stored once", 2, other.photoFiles())
    }

    @Test
    fun anOlderFileDoesNotBringBackAnOlderVersion() = runBlocking {
        val id = diary.pages.addPage(Memory(day, note = "Old"))
        val file = export()
        diary.pages.change(id, Memory(day, note = "New"))

        putBack(diary, file, PutBack.Merge)

        assertEquals(listOf("New"), contentOf(diary).map { it.note })
    }

    @Test
    fun aDeletedPageComesBackFromAFile() = runBlocking {
        val id = diary.pages.addPage(Memory(day, "River", photos = listOf(photo(diary, 1))))
        val file = export()
        diary.pages.tearOut(id)
        diary.pages.deleteForGood(listOf(id))
        assertEquals(0, diary.photoFiles())

        putBack(diary, file, PutBack.Merge)

        assertEquals(1, diary.pages.read(id)?.photos?.size)
        assertEquals(1, diary.photoFiles())
    }

    @Test
    fun replaceRemovesWhatWasThere() = runBlocking {
        fillDiary()
        other.pages.addPage(Memory(day, "Gone", photos = listOf(photo(other, 5))))
        other.pages.saveOwner(Owner("Other"))

        putBack(other, export(), PutBack.Replace)

        assertEquals(contentOf(diary), contentOf(other))
        assertEquals("राजेश", other.pages.owner().first().name)
        assertEquals(3, other.photoFiles())
    }

    @Test
    fun theUserChoosesWhoseDetailsStay() = runBlocking {
        diary.pages.saveOwner(Owner("First", gender = Gender.Other))
        val file = export()
        assertFalse(importer(other).run { hasOtherOwner(read(file.bytes.inputStream())) })
        other.pages.saveOwner(Owner("Second"))
        assertTrue(importer(other).run { hasOtherOwner(read(file.bytes.inputStream())) })

        putBack(other, file, PutBack.Merge)
        assertEquals("Second", other.pages.owner().first().name)
        putBack(other, file, PutBack.Merge, useOtherOwner = true)
        assertEquals(Owner("First", gender = Gender.Other), other.pages.owner().first())
    }

    @Test
    fun aBrokenFileChangesNothing() {
        runBlocking { fillDiary() }
        val file = runBlocking { export() }.bytes
        runBlocking { other.pages.addPage(Memory(day, "Mine")) }

        for (part in listOf(0.1, 0.5, 0.8)) assertRefused(null, file.copyOf((file.size * part).toInt()))
        assertRefused(BackupProblem.NOT_A_DIARY, "Not a diary".toByteArray())
        assertRefused(BackupProblem.NOT_A_DIARY, zip("photo.jpg" to testPhoto(1)))
        val parts = unzip(file)
        assertRefused(BackupProblem.DAMAGED, zip(*parts.dropLast(1).toTypedArray()))
        assertRefused(BackupProblem.DAMAGED, zip(*parts.filterNot { it.first.startsWith("media/") }.toTypedArray()))
        assertRefused(BackupProblem.DAMAGED, zip(*(parts + ("../../databases/diary.db" to byteArrayOf(1))).toTypedArray()))
        val changed = parts.map { (name, bytes) -> name to if (name == "data.json") String(bytes).replace("River", "Lake!").toByteArray() else bytes }
        assertRefused(BackupProblem.DAMAGED, zip(*changed.toTypedArray()))
        val newer = parts.map { (name, bytes) -> name to if (name == "format.json") """{"app":"PalNote","format":2}""".toByteArray() else bytes }
        assertRefused(BackupProblem.TOO_NEW, zip(*newer.toTypedArray()))
    }

    @Test
    fun aFileThatStopsHalfwayChangesNothing() {
        runBlocking { fillDiary() }
        val bytes = runBlocking { export() }.bytes
        var left = bytes.size / 2
        val broken = object : FilterInputStream(ByteArrayInputStream(bytes)) {
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                left -= length
                if (left < 0) throw IOException("The card was taken out")
                return super.read(buffer, offset, length)
            }
        }
        assertThrows(IOException::class.java) { runBlocking { importer(other).read(broken) } }
        assertEquals(0, other.photoFiles())
        assertTrue(runBlocking { other.pages.pages().first() }.isEmpty())
    }

    @Test
    fun aDamagedPhotoDoesNotStopTheOthers() = runBlocking {
        fillDiary()
        val damaged = diary.pages.read(diary.pages.pages().first().first().id)!!.photos.first()
        diary.damage(damaged)

        val file = export()
        assertEquals(1, file.result.missingCount)
        putBack(other, file, PutBack.Merge)

        assertEquals(2, other.photoFiles())
        assertEquals(contentOf(diary), contentOf(other))
    }

    @Test
    fun theUserSavesAndBringsBackOnTheScreen() {
        runBlocking { fillDiary() }
        var bytes = ByteArray(0)
        val target = object : ByteArrayOutputStream() {
            override fun close() {
                bytes = toByteArray()
            }
        }
        val file = ChosenFile({ target }, { bytes.inputStream() })
        compose.setContent { DiaryTheme { ExportScreen(diary.backup, onBack = {}) } }
        compose.onNodeWithText("Save in a file").performScrollTo().performClick()
        waitForText("Anyone can read this file")
        compose.onNodeWithText("Cancel").performClick()

        compose.runOnUiThread { diary.backup.exportTo(file) }
        waitForText("Saved and checked")
        compose.onNodeWithText("OK").performClick()
        val before = runBlocking { contentOf(diary) }
        compose.runOnUiThread { diary.backup.importFrom(file) }
        waitForText("Replace")
        compose.onAllNodesWithText("Replace").onLast().performScrollTo().performClick()
        waitForText("Replace the diary on this phone?")
        assertEquals(before, runBlocking { contentOf(diary) })
        compose.onAllNodesWithText("Replace").onLast().performClick()

        waitForText("Your diary is back")
        assertEquals(before, runBlocking { contentOf(diary) })
        assertEquals("hi", diary.usedPreferences?.language)
    }

    @Test
    fun aFileThatCannotBeWrittenIsRemoved() {
        runBlocking { fillDiary() }
        var isDeleted = false
        val full = ChosenFile({ throw IOException("The card is full") }, { throw IOException() }, { isDeleted = true })

        compose.setContent { DiaryTheme { ExportScreen(diary.backup, onBack = {}) } }
        compose.runOnUiThread { diary.backup.exportTo(full) }
        waitForText("That did not work")

        assertEquals(BackupProblem.CANNOT_WRITE, (diary.backup.progress as Progress.Failed).problem)
        assertTrue(isDeleted)
    }

    @Test
    fun deleteAllRemovesEverythingAndNeedsTheOwner() {
        runBlocking { fillDiary() }
        setWelcomed(context, true)
        val check = TestCheck()
        runBlocking { diary.lock.turn(on = true, check) }
        runBlocking { diary.lock.unlock(check) }
        check.answer = false
        compose.setContent { DiaryTheme { Diary(diary.pages, diary.lock, check, diary.backup) } }
        tap("Open diary")
        tap("Settings")
        tap("Privacy")
        tap("Delete all diary data")
        tap("Delete permanently")
        compose.waitForIdle()
        assertEquals(3, diary.photoFiles())

        check.answer = true
        tap("Delete all diary data")
        tap("Delete permanently")

        waitForText("Open diary")
        assertTrue(runBlocking { contentOf(diary) }.isEmpty())
        assertEquals(Owner(), runBlocking { diary.pages.owner().first() })
        assertEquals(0, diary.photoFiles())
        assertFalse(diary.lock.isOn)
        assertFalse(isWelcomed(context))

        compose.onNodeWithText("Open diary").performClick()
        for ((page, button) in listOf("Next" to "Next", "This diary belongs to" to "Skip", "Turn on diary lock" to "Skip", "Set up Google Drive" to "Skip")) {
            waitForText(page)
            compose.onNodeWithText(button).performClick()
        }
        waitForText("Your diary is empty")
    }

    private class Exported(val bytes: ByteArray, val result: ExportResult)

    private suspend fun fillDiary() = diary.pages.run {
        val river = addPage(Memory(day.minusDays(5), "River", "हिन्दी और English", "परिवार", listOf("नदी", "b"), listOf(photo(diary, 1), photo(diary, 2))))
        saveAnswer(river, ask(river, read(river)!!.photos.first().id, "Which river?", "ChatGPT"), "यह नर्मदा है।", CaptureMethod.Paste)
        addPage(Memory(day, "", "Second"))
        tearOut(addPage(Memory(day, "Torn out", photos = listOf(photo(diary, 1)))))
        saveOwner(Owner("राजेश", LocalDate.of(1980, 5, 4), Gender.Male, photo(diary, 3).id))
        startDraft(Memory(day, note = "half a memory"))
    }

    private suspend fun export(): Exported {
        val target = ByteArrayOutputStream()
        val file = ChosenFile({ target }, { target.toByteArray().inputStream() })
        val result = DiaryExport(diary.database, diary.pages.photos).writeAndCheck(file, preferences) { _, _ -> }
        return Exported(target.toByteArray(), result)
    }

    private fun importer(target: TestDiary) = DiaryImport(target.database, target.pages.photos)

    private suspend fun putBack(target: TestDiary, file: Exported, how: PutBack, useOtherOwner: Boolean = false) =
        importer(target).run { apply(read(file.bytes.inputStream()), how, useOtherOwner) }

    private suspend fun photo(target: TestDiary, number: Int) = target.pages.run { keep(photos.add(testPhoto(number).inputStream())) }

    /** What the user sees on each page. The name of a photo file is different on each phone. */
    private suspend fun contentOf(target: TestDiary) = target.pages.pages().first().map { ref ->
        target.pages.read(ref.id)!!.let { page -> page.copy(photos = page.photos.map { it.copy(path = "") }) }
    }

    private fun assertRefused(problem: BackupProblem?, file: ByteArray) {
        val refused = assertThrows(BackupException::class.java) { runBlocking { importer(other).read(file.inputStream()) } }
        if (problem != null) assertEquals(problem, refused.problem)
        assertEquals("No photo stays behind", 0, other.photoFiles())
        assertEquals(listOf("Mine"), runBlocking { contentOf(other) }.map { it.title })
    }

    private fun zip(vararg parts: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((name, content) in parts) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
            }
        }
        return bytes.toByteArray()
    }

    private fun unzip(bytes: ByteArray) = ZipInputStream(bytes.inputStream()).use { zip ->
        generateSequence { zip.nextEntry }.map { it.name to zip.readBytes() }.toList()
    }

    private fun tap(text: String) {
        waitForText(text)
        compose.onAllNodesWithText(text).onLast().run {
            if (text !in listOf("Settings", "Delete permanently")) performScrollTo()
            performClick()
        }
    }

    private fun waitForText(text: String) =
        compose.waitUntil(text, 10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
