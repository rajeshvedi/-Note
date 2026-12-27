package com.palnote.diary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.MediaFile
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
class ContentsTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)
    private var taps = 0

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun rowsAreInTheOrderOfThePages() = runBlocking {
        val photo = diary.pages.run { keep(photos.add(testPhoto(1).inputStream())) }
        add("2026-12-05", title = "Snow", photos = listOf(photo))
        add("2026-11-20", note = "Only a note")
        diary.pages.startDraft(Memory(LocalDate.parse("2026-12-06"), "Draft"))
        diary.pages.tearOut(add("2026-12-07", title = "Torn"))

        val rows = diary.pages.rows().first()

        assertEquals(diary.pages.pages().first().map { it.id }, rows.map { it.id })
        assertEquals(listOf("", "Snow"), rows.map { it.title })
        assertEquals("Only a note", rows[0].firstWords)
        assertEquals(listOf(null, photo.path), rows.map { it.coverPath })
    }

    @Test
    fun aPageFromLastMonthIsTwoTapsAway() {
        runBlocking {
            add("2026-11-20", note = "Only a note")
            add("2026-12-05", title = "Snow")
        }
        showContents()

        waitForText("December 2026")
        waitForText("November 2026")
        tap("Only a note")

        waitForText("Page 1 of 2")
        assertTrue(taps <= 2)
    }

    @Test
    fun goToDateOpensThatDay() {
        runBlocking {
            add("2026-12-05", title = "Snow")
            add("2026-12-15", title = "Rain")
        }
        showContents()

        chooseDay("15")

        waitForText("Page 2 of 2")
        assertTrue(taps <= 4)
        assertTrue(compose.onAllNodesWithText("nearest", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun goToDateOpensTheNearestDayAndSaysSo() {
        runBlocking {
            add("2026-12-05", title = "Snow")
            add("2026-12-20", title = "Rain")
        }
        showContents()

        chooseDay("9")

        waitForText("Page 1 of 2")
        compose.onNodeWithText("No page on December 9, 2026. This is the nearest one.").assertIsDisplayed()
    }

    private suspend fun add(day: String, title: String = "", note: String = "", photos: List<MediaFile> = emptyList()) =
        diary.pages.run { publish(startDraft(Memory(LocalDate.parse(day), title, note, photos = photos))) }

    private fun showContents() {
        compose.setContent { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }
        compose.onNode(hasText("Contents") and isSelectable()).performClick()
        taps++
    }

    private fun chooseDay(day: String) {
        waitForText("Go to date")
        tap("Go to date")
        // A day is read out with its weekday and month, such as "Wednesday, December 9, 2026".
        compose.onNode(hasText("December $day, 2026", substring = true) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        taps++
        tap("Done")
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        taps++
    }

    private fun waitForText(text: String) =
        compose.waitUntil(text, 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
