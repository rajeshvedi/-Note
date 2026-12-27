package com.palnote.diary

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.book.ContentsScreen
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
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

private const val HOLD_MS = 1_000L

@RunWith(AndroidJUnit4::class)
class ContentsTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)
    private var taps = 0
    private var back = {}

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

        waitForText("Only a note")
        // Page 1 comes first, and there are no months.
        assertTrue(top("Only a note") < top("Snow"))
        assertTrue(compose.onAllNodesWithText("December", substring = true).fetchSemanticsNodes().isEmpty())
        tap("Only a note")

        compose.waitForPage(1, 2)
        assertTrue(taps <= 2)
    }

    @Test
    fun theSearchIconOpensSearchReadyToType() {
        runBlocking {
            add("2026-12-05", title = "Snow")
            add("2026-12-15", title = "Rain")
        }
        showContents()
        waitForText("Snow")

        compose.onNodeWithContentDescription("Search your memories").performClick()

        compose.waitUntil("the text box", 5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasSetTextAction()).performTextInput("rain")
        waitForText("1 page found")
        compose.runOnUiThread { back() }
        compose.waitForIdle()
        compose.onNode(hasText("Contents") and isSelectable()).assertIsSelected()

        // The tab leaves the keyboard closed.
        compose.onNode(hasText("Search") and isSelectable()).performClick()
        compose.waitUntil("the text box", 5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    @Test
    fun whileAPageIsChosenTheIconOffersADate() {
        val snow = runBlocking {
            add("2026-12-20", title = "Rain")
            add("2026-12-05", title = "Snow")
        }
        var chosen: String? = null
        compose.setContent { DiaryTheme { ContentsScreen(diary.pages, PhotoReader(diary.pages.photos), onOpen = { chosen = it }) } }
        waitForText("Snow")
        compose.onNodeWithContentDescription("Search your memories").assertDoesNotExist()

        chooseDay("9")

        compose.waitForIdle()
        assertEquals("The closest page", snow, chosen)
    }

    @Test
    fun aPageWithOnlyAPhotoShowsItsDate() {
        runBlocking { add("2026-12-05", photos = listOf(diary.pages.run { keep(photos.add(testPhoto(1).inputStream())) })) }
        showContents()

        waitForText("December 5, 2026")
    }

    @Test
    fun aRowThatIsHeldAndDraggedGetsAnotherPageNumber() {
        addFive()
        showContents()
        waitForText("Page A")

        hold("Page D", rows = -2f)
        waitForOrder("ADBCE")
        assertEquals(listOf(4), numbersOf("C"))

        hold("Page A", rows = 4f)
        waitForOrder("DBCEA")

        // The rows were not opened, and a short press still opens one.
        tap("Page B")
        compose.waitForPage(2, 5)
    }

    @Test
    fun aSwipeUpScrollsAndMovesNothing() {
        addFive()
        showContents()
        waitForText("Page A")

        compose.onNodeWithText("Page C").performTouchInput { swipe(center, center - Offset(0f, 300f), 200) }
        compose.waitForIdle()

        assertEquals("ABCDE", order())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun talkBackMovesAPage() {
        addFive()
        showContents()
        waitForText("Page A")

        compose.onNodeWithText("Page B").performCustomAccessibilityActionWithLabel("Move up")
        waitForOrder("BACDE")
        compose.onNodeWithText("Page B").performCustomAccessibilityActionWithLabel("Move down")
        waitForOrder("ABCDE")
    }

    @Test
    fun aLongListMovesOnAtItsEnd() {
        runBlocking { for (day in 1..28) add("2026-11-%02d".format(day), title = "Page $day") }
        showContents()
        waitForText("Page 1")

        val row = compose.onNodeWithText("Page 2")
        val way = compose.onRoot().fetchSemanticsNode().size.height
        row.performTouchInput {
            down(center)
            advanceEventTime(HOLD_MS)
            repeat(10) { moveBy(Offset(0f, way / 10f)) }
        }
        compose.waitUntil("the end of the list", 20_000) { compose.onAllNodesWithText("Page 28").fetchSemanticsNodes().isNotEmpty() }
        compose.mainClock.advanceTimeBy(1_000)
        row.performTouchInput { up() }

        compose.waitUntil("page 2 at the end", 5_000) { runBlocking { diary.pages.rows().first().last().title } == "Page 2" }
    }

    private fun addFive() = runBlocking { "ABCDE".forEachIndexed { index, name -> add("2026-12-0${index + 1}", title = "Page $name") } }

    private fun hold(title: String, rows: Float) {
        val row = compose.onNodeWithText(title)
        val height = row.fetchSemanticsNode().size.height
        row.performTouchInput {
            down(center)
            advanceEventTime(HOLD_MS)
            repeat(20) { moveBy(Offset(0f, height * rows * 1.05f / 20)) }
            up()
        }
    }

    private fun order() = runBlocking { diary.pages.rows().first() }.joinToString("") { it.title.last().toString() }

    private fun waitForOrder(order: String) = compose.waitUntil(order, 5_000) { order() == order }

    private fun numbersOf(name: String) = runBlocking { diary.pages.rows().first() }.withIndex().filter { it.value.title.endsWith(name) }.map { it.index + 1 }

    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    private suspend fun add(day: String, title: String = "", note: String = "", photos: List<MediaFile> = emptyList()) =
        diary.pages.run { publish(startDraft(Memory(LocalDate.parse(day), title, note, photos = photos))) }

    private fun showContents() {
        compose.setContent {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher::onBackPressed
            DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) }
        }
        compose.onNode(hasText("Contents") and isSelectable()).performClick()
        taps++
    }

    private fun chooseDay(day: String) {
        waitForText("Snow")
        compose.onNodeWithContentDescription("Go to date").performClick()
        taps++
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
