package com.palnote.diary

import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Memory
import com.palnote.diary.editor.EditorState
import com.palnote.diary.media.PhotoProblem
import com.palnote.diary.ui.DiaryTheme
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val files = File(context.cacheDir, "test-chosen").apply { mkdirs() }
    private var taps = 0

    @Before
    fun open() = diary.start()

    @After
    fun delete() {
        diary.delete()
        files.deleteRecursively()
    }

    @Test
    fun aMemoryInWordsTakesThreeTaps() {
        showDiary()
        tap("Write")
        tap("Text only")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Done").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Done").assertIsNotEnabled()
        write("Write your memory here", "Rain all day")
        tap("Done")

        waitForText("Rain all day")
        assertEquals(3, taps)
    }

    @Test
    fun typingIsSavedWithinFiveSeconds() {
        showDiary()
        tap("Write")
        tap("Text only")
        write("Write your memory here", "half a sen")

        compose.waitUntil(5_000) { draft()?.note == "half a sen" }
    }

    @Test
    fun anUnfinishedMemoryCanBeContinued() {
        runBlocking { diary.pages.startDraft(Memory(LocalDate.now(), "Trip", "We went")) }
        showDiary()

        waitForText("You have an unfinished memory")
        tap("Continue")
        waitForText("We went")
        tap("Done")

        waitForText("Trip")
    }

    @Test
    fun discardingAsksFirst() {
        runBlocking { diary.pages.startDraft(Memory(LocalDate.now(), "Trip")) }
        showDiary()

        waitForText("Discard")
        tap("Discard")
        waitForText("Continue writing, or discard it? A discarded memory cannot be brought back.")
        assertEquals("Trip", draft()?.title)
        compose.onAllNodesWithText("Discard")[1].performClick()

        compose.waitUntil(5_000) { draft() == null }
        waitForText("Add your first memory")
    }

    @Test
    fun leavingAnEmptyPageKeepsNothing() {
        showDiary()
        tap("Write")
        tap("Text only")
        waitForText("Done")
        compose.onNodeWithContentDescription("Back").performClick()

        waitForText("Your diary is empty")
        assertNull(draft())
    }

    @Test
    fun aCategoryAndTagsCanBeAdded() {
        runBlocking { diary.pages.startDraft(Memory(LocalDate.now(), "Trip")) }
        showDiary()
        waitForText("Continue")
        tap("Continue")
        waitForText("Category")

        tap("Category")
        write("New category", "Travel")
        compose.onAllNodesWithText("Done")[1].performClick()
        tap("Tags")
        write("New tags, with commas between them", "sea, नदी, sea")
        compose.onAllNodesWithText("Done")[1].performClick()
        tap("Done")

        waitForDiary()
        waitForText("Travel")
        compose.onNodeWithText("Travel").performScrollTo().assertIsDisplayed()
        val page = runBlocking { diary.pages.run { read(pages().first().single().id) } }
        assertEquals("Travel", page?.category)
        assertEquals(setOf("sea", "नदी"), page?.tags?.toSet())
    }

    @Test
    fun photosThatDoNotFitAreNeverDroppedSilently() {
        val editor = editor()
        editor.add(listOf(chosen(1), chosen(2), chosen(3))) {}
        waitUntilAdded(editor)

        assertEquals(2, editor.details?.photos?.size)
        assertEquals(1, editor.extraPhotos.size)

        editor.putExtraPhotosOnNewPages()
        waitUntilReady(5_000) { runBlocking { diary.pages.pages().first().size } == 1 }
        assertTrue(editor.extraPhotos.isEmpty())
    }

    @Test
    fun choosingAgainKeepsThePhotoThatWasThere() {
        val editor = editor()
        editor.add(listOf(chosen(1))) {}
        waitUntilAdded(editor)
        val first = editor.details?.photos

        editor.add(listOf(chosen(2), chosen(3))) {}
        waitUntilAdded(editor)
        editor.takeBackPhotos()

        assertEquals(first, editor.details?.photos)
    }

    @Test
    fun aNewPhotoCanBeCroppedAndTheOriginalStays() {
        val editor = editor()
        editor.add(listOf(chosen(1))) {}
        waitUntilAdded(editor)
        val photo = editor.details!!.photos.single()
        assertEquals(photo, editor.cropping)

        val half = Crop(0f, 0f, 0.5f, 1f)
        editor.crop(photo, half)
        assertNull(editor.cropping)
        compose.runOnUiThread { editor.saveNow() }
        waitUntilReady(5_000) { editor.isSaved }

        assertEquals(mapOf(photo.id to half), draft()?.crops)
        val original = diary.pages.photos.open(photo.path).use { it.readBytes() }
        assertTrue(testPhoto(1).contentEquals(original))
    }

    @Test
    fun theCropPageIsOpenedFromThePageBeingWritten() {
        val photo = runBlocking {
            diary.pages.run { keep(photos.add(testPhoto(1).inputStream())).also { startDraft(Memory(LocalDate.now(), "Trip", photos = listOf(it))) } }
        }
        showDiary()
        tap("Continue")
        tap("Crop")
        waitForText("Crop photo")
        compose.waitUntil("the photo", 5_000) { compose.onAllNodesWithContentDescription("Photo").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Photo").performTouchInput { swipe(topLeft + Offset(5f, 5f), center, 600) }
        tap("Done")
        waitForText("Category")

        tap("Done")
        waitForDiary()
        val pageId = runBlocking { diary.pages.pages().first().single().id }
        val crop = runBlocking { diary.pages.read(pageId) }!!.crops.getValue(photo.id)
        assertEquals(0.5f, crop.left, 0.12f)
        assertEquals(0.5f, crop.top, 0.12f)
        assertEquals(1f, crop.right)

        compose.onNodeWithContentDescription("More").performClick()
        tap("Edit")
        tap("Crop")
        tap("Use the whole photo")
        tap("Done")
        waitForDiary()
        assertEquals(emptyMap<String, Crop>(), runBlocking { diary.pages.read(pageId) }?.crops)
    }

    @Test
    fun aBadFileIsNamedAndTheOthersAreKept() {
        val bad = File(files, "letter.jpg").apply { writeText("not a photo") }
        val editor = editor()
        editor.add(listOf(Uri.fromFile(bad), chosen(1), Uri.fromFile(File(files, "gone.jpg")))) {}
        waitUntilAdded(editor)

        assertEquals(1, editor.details?.photos?.size)
        assertEquals(
            listOf("letter.jpg" to PhotoProblem.NOT_A_PHOTO, "gone.jpg" to PhotoProblem.UNREADABLE),
            editor.notAdded.map { it.fileName to it.problem },
        )
    }

    @Test
    fun aPageWithAPhotoIsShown() {
        runBlocking {
            val photo = diary.pages.keep(diary.pages.photos.add(testPhoto(1).inputStream()))
            diary.pages.publish(diary.pages.startDraft(Memory(LocalDate.now(), "Trip", photos = listOf(photo))))
        }
        showDiary()

        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Photo").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Photo").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("JPEG", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Edit").assertIsEnabled()
    }

    private fun showDiary() = compose.setContent { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }

    private fun editor(): EditorState {
        val id = runBlocking { diary.pages.startDraft(Memory(LocalDate.now())) }
        lateinit var editor: EditorState
        compose.runOnUiThread { editor = EditorState(diary.pages, id, context.contentResolver) }
        waitUntilReady(5_000) { editor.details != null }
        return editor
    }

    private fun waitUntilAdded(editor: EditorState) = waitUntilReady(10_000) { !editor.isAddingPhotos }

    /** For an [EditorState] without a screen. */
    private fun waitUntilReady(timeoutMillis: Long, isReady: () -> Boolean) = compose.waitUntil(timeoutMillis) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        isReady()
    }

    private fun chosen(number: Int): Uri =
        Uri.fromFile(File(files, "$number.jpg").apply { writeBytes(testPhoto(number)) })

    private fun draft() = runBlocking { diary.pages.run { draftId().first()?.let { read(it) } } }

    private fun tap(text: String) {
        waitForText(text)
        compose.onAllNodesWithText(text)[0].performClick()
        taps++
    }

    private fun write(hint: String, text: String) {
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription(hint).performTextInput(text)
    }

    private fun waitForDiary() =
        compose.waitUntil("a page of the diary", 5_000) { compose.onAllNodesWithContentDescription("More").fetchSemanticsNodes().isNotEmpty() }

    private fun waitForText(text: String) =
        compose.waitUntil("\"$text\" on the screen", 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
