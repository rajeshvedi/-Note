package com.palnote.diary

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Gender
import com.palnote.diary.data.Owner
import com.palnote.diary.owner.Fit
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.ui.DiaryTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val wasWelcomed = isWelcomed(context)

    @Before
    fun openDiary() {
        diary.start()
        setWelcomed(context, false)
    }

    @After
    fun deleteDiary() {
        diary.delete()
        setWelcomed(context, wasWelcomed)
    }

    @Test
    fun everythingCanBeSkipped() {
        showDiary()

        tap("Open diary")
        tap("Next")
        waitForText("This diary belongs to")
        tap("Skip")
        waitForText("Turn on diary lock")
        tap("Skip")
        waitForText("Keep your diary safe")
        tap("Skip")

        waitForText("Your diary is empty")
        assertTrue(isWelcomed(context))
        assertFalse(diary.lock.isOn)
        assertEquals(Owner(), runBlocking { diary.pages.owner().first() })
    }

    @Test
    fun theNameIsKeptAndShownInSettings() {
        showDiary()

        tap("Open diary")
        tap("Next")
        waitForText("Gender")
        compose.onNodeWithContentDescription("Your name").performScrollTo().performTextInput("राजेश Chaturvedi")
        tap("Prefer not to say")
        tap("Next")
        waitForText("Turn on diary lock")
        tap("Turn on diary lock")
        tap("Set up Google Drive")

        waitForText("Connect Google Drive")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Your diary is empty")
        assertTrue(diary.lock.isOn)
        assertEquals(Owner("राजेश Chaturvedi", gender = Gender.NotSaid), runBlocking { diary.pages.owner().first() })
        compose.onNodeWithText("Settings").performClick()
        waitForText("राजेश Chaturvedi")
        compose.onNodeWithText("राजेश Chaturvedi").assertIsDisplayed()
    }

    @Test
    fun detailsAreKeptChangedAndRemoved() = runBlocking {
        val photo = diary.pages.run { keep(photos.add(testPhoto(1).inputStream())) }
        val owner = Owner("A", LocalDate.of(1980, 5, 4), Gender.Other, photo.id)
        diary.pages.saveOwner(owner)
        diary.openAgain()
        assertEquals(owner, diary.pages.owner().first())
        assertEquals(1, diary.photoFiles())

        diary.pages.saveOwner(Owner(" "))

        assertEquals(Owner(), diary.pages.owner().first())
        assertEquals("The old photo is not needed any more", 0, diary.photoFiles())
    }

    @Test
    fun thePhotoAlwaysFillsTheFrame() {
        val photo = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)

        assertEquals(Rect(100, 0, 300, 200), Fit().partOf(photo))
        // Dragged far to the right, the left edge of the photo is in the frame.
        assertEquals(Rect(0, 0, 200, 200), Fit().moved(1f, Offset(9f, 9f), photo).partOf(photo))
        val larger = Fit().moved(2f, Offset(-9f, -9f), photo).partOf(photo)
        assertEquals(Rect(300, 100, 400, 200), larger)
    }

    private fun showDiary() = compose.setContent { DiaryTheme { Diary(diary.pages, diary.lock, TestCheck(), diary.backup) } }

    private fun tap(text: String) {
        waitForText(text)
        compose.onAllNodesWithText(text).let { it[it.fetchSemanticsNodes().size - 1] }.performClick()
        compose.waitForIdle()
    }

    private fun waitForText(text: String) =
        compose.waitUntil(text, 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
