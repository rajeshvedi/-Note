package com.palnote.diary

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Memory
import com.palnote.diary.ui.DiaryTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenSwipeTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun aSwipeLeadsThroughAllScreensAndPagesAndBack() {
        runBlocking { for (day in 1..2) diary.pages.addPage(Memory(LocalDate.of(2026, 12, day), "Page $day")) }
        show()
        compose.waitForPage(2, 2)

        // The diary turns its pages first.
        back()
        compose.waitForPage(1, 2)
        back()
        waitForScreen("Contents")
        back()
        waitForScreen("Contents")

        forward()
        waitForScreen("Diary")
        compose.waitForPage(1, 2)
        forward()
        compose.waitForPage(2, 2)
        forward()
        waitForScreen("Search")
        forward()
        waitForScreen("Settings")
        forward()
        waitForScreen("Settings")

        back()
        back()
        waitForScreen("Diary")
        compose.waitForPage(2, 2)
    }

    @Test
    fun aShortSwipeFallsBack() {
        show()
        waitForScreen("Diary")

        drag(from = 0.8f, to = 0.5f, duration = 2_000)
        waitForScreen("Diary")
        drag(from = 0.9f, to = 0.2f, duration = 2_000)
        waitForScreen("Search")
    }

    @Test
    fun anEmptyDiaryIsPassedToo() {
        show()
        compose.onNode(hasText("Contents") and isSelectable()).performClick()

        forward()
        waitForScreen("Diary")
        forward()
        waitForScreen("Search")
    }

    @Test
    fun aSwipeDoesNotLeaveAMemoryThatIsBeingWritten() {
        runBlocking { diary.pages.startDraft(Memory(LocalDate.now(), "Trip")) }
        show()
        compose.waitUntil("the draft", 5_000) { compose.onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Continue").performClick()
        compose.waitUntil("the editor", 5_000) { compose.onAllNodesWithText("Done").fetchSemanticsNodes().isNotEmpty() }

        forward()

        compose.onNodeWithText("Done").assertExists()
    }

    private fun show() {
        compose.setContent { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }
        compose.waitForIdle()
    }

    private fun forward() = drag(from = 0.85f, to = 0.35f, duration = 120)

    private fun back() = drag(from = 0.25f, to = 0.75f, duration = 120)

    private fun drag(from: Float, to: Float, duration: Long) {
        // Only a page that has been drawn can be turned.
        compose.onRoot().captureToImage()
        compose.onRoot().performTouchInput { swipe(Offset(width * from, height * 0.6f), Offset(width * to, height * 0.6f), duration) }
        compose.waitForIdle()
    }

    private fun waitForScreen(name: String) = compose.onNode(hasText(name) and isSelectable()).assertIsSelected()
}
