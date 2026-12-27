package com.palnote.diary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Memory
import com.palnote.diary.ui.DiaryTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TornOutPagesTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)
    private var taps = 0

    @Before
    fun openDiaryWithOnePage() {
        diary.start()
        diary.time = System.currentTimeMillis()
        runBlocking { diary.pages.publish(diary.pages.startDraft(Memory(LocalDate.now(), "Trip"))) }
        compose.setContent { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }
        waitForText("Trip")
    }

    @After
    fun delete() = diary.delete()

    @Test
    fun aDeletedPageComesBackInThreeTaps() {
        tearOut()

        taps = 0
        tap("Settings")
        tap("Torn-out pages")
        waitForText("30 days left")
        tap("Restore")
        assertEquals(3, taps)

        waitForText("Deleted pages stay here for 30 days")
        tap("Diary")
        waitForText("Trip")
    }

    @Test
    fun undoBringsThePageBackAtOnce() {
        tearOut()
        waitForText("Page torn out")

        tap("Undo")

        waitForText("Trip")
        assertTrue(runBlocking { diary.pages.tornOut().first().isEmpty() })
        assertTrue(compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun deletingForGoodAsksFirst() {
        tearOut()
        tap("Settings")
        tap("Torn-out pages")
        tap("Delete permanently")
        compose.onNodeWithText("This cannot be undone.").assertIsDisplayed()
        tap("Cancel")
        assertEquals(1, runBlocking { diary.pages.tornOut().first().size })

        tap("Delete permanently")
        compose.onAllNodesWithText("Delete permanently")[1].performClick()
        waitForText("Deleted pages stay here for 30 days")
        assertTrue(runBlocking { diary.pages.tornOut().first().isEmpty() })
    }

    private fun tearOut() {
        compose.onNodeWithContentDescription("More").performClick()
        tap("Delete")
        waitForText("Your diary is empty")
    }

    private fun tap(text: String) {
        waitForText(text)
        compose.onAllNodesWithText(text)[0].performClick()
        taps++
    }

    private fun waitForText(text: String) =
        compose.waitUntil("\"$text\" on the screen", 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
