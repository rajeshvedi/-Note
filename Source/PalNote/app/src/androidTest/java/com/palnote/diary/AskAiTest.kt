package com.palnote.diary

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.ai.SharedItem
import com.palnote.diary.ai.isOnlyLink
import com.palnote.diary.ai.linkTo
import com.palnote.diary.ai.makeCleanCopy
import com.palnote.diary.ai.sharedItem
import com.palnote.diary.ai.shortened
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.ui.DiaryTheme
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Nothing is sent to an AI app here. That is tried by hand on the phone. */
@RunWith(AndroidJUnit4::class)
class AskAiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val pages get() = diary.pages
    private val day = LocalDate.of(2026, 12, 27)
    private val wasWelcomed = isWelcomed(context)

    @Before
    fun openDiary() {
        diary.start()
        setWelcomed(context, true)
    }

    @After
    fun deleteDiary() {
        diary.delete()
        setWelcomed(context, wasWelcomed)
    }

    @Test
    fun theCopyHasNoPlaceAndTheOriginalIsUnchanged() = runBlocking {
        val file = File(context.cacheDir, "with-place.jpg").apply { writeBytes(testPhoto(1, 400, 300)) }
        ExifInterface(file).run {
            setLatLong(23.18, 79.98)
            setAttribute(ExifInterface.TAG_MODEL, "Phone")
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:12:27 10:00:00")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val original = file.readBytes()
        file.delete()
        val photo = pages.keep(pages.photos.add(original.inputStream()))

        val copy = makeCleanCopy(context, photo, crop = null, PhotoReader(pages.photos))

        val details = ExifInterface(copy)
        assertNull(details.latLong)
        for (tag in listOf(ExifInterface.TAG_MODEL, ExifInterface.TAG_DATETIME_ORIGINAL)) assertNull(tag, details.getAttribute(tag))
        assertEquals("The copy is turned the right way up", 300, details.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0))
        assertTrue(pages.photos.open(photo.path).use { it.readBytes() }.contentEquals(original))
        assertEquals("image/jpeg", context.contentResolver.getType(linkTo(context, copy)))

        val part = makeCleanCopy(context, photo, Crop(0f, 0f, 0.5f, 0.25f), PhotoReader(pages.photos))
        assertEquals("Only the part that the page shows", 150 to 100, ExifInterface(part).run { getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0) to getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0) })
        part.delete()
        Unit
    }

    @Test
    fun cancelSendsAndRemembersNothing() {
        val id = addPage(withPhoto = true)
        showDiary()

        waitForText("Ask AI")
        compose.onNodeWithText("Ask AI").performScrollTo().performClick()
        waitForText("Next")
        compose.onNodeWithContentDescription("Your question about the photo").performTextInput("Which river?")
        compose.onNodeWithText("Next").performClick()
        waitForText("Check before sending")
        waitForText("Which river?")
        compose.onNodeWithText("Cancel").performScrollTo().performClick()

        waitForText("Ask AI")
        assertTrue(runBlocking { pages.answers(id) }.isEmpty())
    }

    @Test
    fun aPageWithoutPhotoDoesNotOfferToAsk() {
        addPage()
        showDiary()
        waitForText("My note")

        assertFalse(isShown("Ask AI"))
    }

    @Test
    fun aPastedAnswerIsCheckedAndStaysApartFromTheNote() {
        val id = addPage(withPhoto = true)
        runBlocking { pages.ask(id, pages.read(id)!!.photos.single().id, "Which river?", "ChatGPT") }
        copy("  The Narmada.  ")
        showDiary()

        waitForText("Paste answer")
        compose.onNodeWithText("Paste answer").performScrollTo().performClick()
        waitForText("AI answers may contain mistakes.")
        assertNull(runBlocking { pages.answers(id) }.single().text)
        compose.onNodeWithText("Save").performClick()

        waitForText("Which river?")
        compose.waitUntil("the answer", 5_000) { runBlocking { pages.answers(id) }.single().text == "The Narmada." }
        val answer = runBlocking { pages.answers(id) }.single()
        assertEquals(listOf("Which river?", "ChatGPT"), listOf(answer.question, answer.provider))
        assertEquals("My note", runBlocking { pages.read(id) }?.note)
        waitForText("AI answer")
        compose.onNode(hasText("AI answer", substring = true) and hasClickAction()).performScrollTo().performClick()
        waitForText("The Narmada.")
    }

    @Test
    fun aSavedAnswerCanBeChangedAndDeleted() = runBlocking {
        val id = addPage(withPhoto = true)
        val photo = pages.read(id)!!.photos.single()
        val answerId = pages.ask(id, photo.id, "Which river?", null)
        pages.saveAnswer(id, answerId, "First", CaptureMethod.Paste)
        pages.saveAnswer(id, answerId, "Second", method = null)
        diary.openAgain()
        assertEquals("Second", pages.answers(id).single().text)

        // The answer keeps its photo, also when the page does not show it any more.
        pages.change(id, pages.read(id)!!.copy(photos = emptyList()))
        pages.cleanUp()
        assertEquals(photo, pages.photo(photo.id))

        pages.deleteAnswer(id, answerId)
        assertTrue(pages.answers(id).isEmpty())
        assertNull(pages.photo(photo.id))
        assertEquals(0, diary.photoFiles())
    }

    @Test
    fun answersAreDeletedWithTheirPage() = runBlocking {
        val id = addPage(withPhoto = true)
        val photo = pages.read(id)!!.photos.single()
        pages.saveAnswer(id, pages.ask(id, photo.id, "Which river?", null), "Narmada", CaptureMethod.Share)

        pages.tearOut(id)
        assertEquals("Narmada", pages.answers(id).single().text)
        pages.deleteForGood(listOf(id))

        assertTrue(pages.answers(id).isEmpty())
        assertEquals(0, diary.photoFiles())
    }

    @Test
    fun aLongAnswerIsShortenedAtTheEndOfASentence() {
        assertEquals("Short.", shortened(" Short. "))
        assertEquals("One two. Three four!", shortened("One two. Three four! Five six seven.", limit = 25))
        assertEquals("यह नर्मदा है।", shortened("यह नर्मदा है। यह बहुत लंबी नदी है", limit = 20))
        assertEquals("Version 2.5 of", shortened("Version 2.5 of something", limit = 16))
        assertEquals(10, shortened("a".repeat(50), limit = 10).length)
        assertTrue(isOnlyLink(" https://chatgpt.com/share/abc "))
        assertFalse(isOnlyLink("See https://chatgpt.com/share/abc"))
    }

    @Test
    fun sharedTextWithAQuestionWaitingBecomesItsAnswer() {
        val id = addPage(withPhoto = true)
        runBlocking { pages.ask(id, pages.read(id)!!.photos.single().id, "Which river?", "Gemini") }
        showDiary(SharedItem("Long words", emptyList()))

        waitForText("Answer to: Which river?")
        compose.onNodeWithText("Answer to: Which river?").performScrollTo().performClick()
        waitForText("Save")
        compose.onNode(hasSetTextAction()).performTextReplacement("Shorter")
        compose.onNodeWithText("Save").performClick()

        compose.waitUntil("the answer", 5_000) { runBlocking { pages.answers(id) }.single().text == "Shorter" }
    }

    @Test
    fun sharedTextIsAddedToAnExistingPage() {
        val id = addPage()
        showDiary(SharedItem("Shared words", emptyList()))

        waitForText("On a page you have")
        compose.onNodeWithText("On a page you have").performScrollTo().performClick()
        waitForText("River day")
        compose.onNode(hasText("River day", substring = true) and hasClickAction()).performClick()

        waitForText("Shared words")
        assertEquals("My note\n\nShared words", runBlocking { pages.read(id) }?.note)
    }

    @Test
    fun sharedPhotosOpenANewPageAndAFullPageTakesNoMore() {
        val full = runBlocking { pages.addPage(Memory(day, "River day", photos = listOf(photo(1), photo(2)))) }
        val shared = SharedItem(text = null, listOf(shareablePhoto(3).toString()))
        showDiary(shared)

        waitForText("On a page you have")
        compose.onNodeWithText("On a page you have").performScrollTo().performClick()
        waitForText("River day")
        compose.onNode(hasText("River day", substring = true) and hasClickAction()).performClick()
        waitForText("Not added")
        compose.onNodeWithText("OK").performClick()
        assertEquals(2, runBlocking { pages.read(full) }?.photos?.size)

        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("On a new page")
        compose.onNodeWithText("On a new page").performScrollTo().performClick()
        waitForText("Done")
        compose.waitUntil("the photo in the draft", 10_000) {
            runBlocking { pages.draftId().first()?.let { pages.read(it) } }?.photos?.size == 1
        }
    }

    @Test
    fun whileLockedOnlyTheSharedItemIsShown() {
        addPage(withPhoto = true).let { id -> runBlocking { pages.ask(id, pages.read(id)!!.photos.single().id, "Secret question", null) } }
        runBlocking { diary.lock.turn(on = true, TestCheck()) }
        diary.lock.run {
            left()
            returned()
        }
        showDiary(SharedItem("Shared words", emptyList()), TestCheck(answer = false))

        waitForText("Shared words")
        compose.onNodeWithText("Unlock to choose a page").performScrollTo().performClick()
        compose.waitForIdle()
        for (hidden in listOf("Secret question", "My note", "Contents", "River day")) assertFalse(hidden, isShown(hidden))

        compose.onNodeWithText("On a new page").performScrollTo().performClick()
        waitForText("Added to your diary")
        assertFalse(isShown("My note"))
        assertEquals(2, runBlocking { pages.pages().first() }.size)
        assertTrue(diary.lock.isLocked)
    }

    @Test
    fun aShareIsReadAndALinkIntoTheDiaryIsRefused() {
        val text = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, " Words ")
        assertEquals(SharedItem("Words", emptyList()), sharedItem(text, context))
        assertNull(sharedItem(Intent(text).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY), context))
        assertNull(sharedItem(Intent(Intent.ACTION_MAIN), context))

        val other = Uri.parse("content://media/external/1")
        fun photo(link: Uri) = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, link)
        assertEquals(listOf(other), sharedItem(photo(other), context)?.photos)
        assertNull(sharedItem(photo(Uri.parse("file:///data/data/com.palnote.diary/databases/diary.db")), context))
        assertNull(sharedItem(photo(Uri.parse("content://com.palnote.diary.camera/camera/photo.jpg")), context))
        val many = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(other, other))
        assertEquals(2, sharedItem(many, context)?.photos?.size)
    }

    private fun addPage(withPhoto: Boolean = false) = runBlocking {
        pages.addPage(Memory(day, "River day", "My note", photos = if (withPhoto) listOf(photo(1)) else emptyList()))
    }

    private suspend fun photo(number: Int) = pages.keep(pages.photos.add(testPhoto(number).inputStream()))

    private fun shareablePhoto(number: Int): Uri =
        linkTo(context, File(File(context.cacheDir, "camera").apply { mkdirs() }, "test.jpg").apply { writeBytes(testPhoto(number)) })

    private fun copy(text: String) = InstrumentationRegistry.getInstrumentation().runOnMainSync {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("", text))
    }

    private fun showDiary(shared: SharedItem? = null, check: TestCheck = TestCheck()) {
        val item = mutableStateOf(shared)
        compose.setContent { DiaryTheme { Diary(pages, diary.lock, check, diary.backup, item.value) { item.value = null } } }
        if (shared == null) {
            waitForText("Open diary")
            compose.onNodeWithText("Open diary").performScrollTo().performClick()
        }
    }

    private fun isShown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(text: String) = compose.waitUntil(text, 5_000) { isShown(text) }
}
