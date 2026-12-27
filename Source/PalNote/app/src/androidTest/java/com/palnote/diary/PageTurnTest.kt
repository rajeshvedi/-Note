package com.palnote.diary

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.book.DiaryPage
import com.palnote.diary.book.PageTurn
import com.palnote.diary.data.Memory
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import com.palnote.diary.ui.rememberScreenSwipe
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PAGES = 3
private const val LONG_ENOUGH_NOT_TO_BE_QUICK = 2_000L

@RunWith(AndroidJUnit4::class)
class PageTurnTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var open by mutableIntStateOf(1)
    private var left: IndexTab? = null
    private var torn by mutableStateOf<Int?>(null)

    @Test
    fun aDragPastTheMiddleTurnsAPageBothWays() {
        showPages()

        drag(from = 0.95f, to = 0.15f)
        assertOpen(2)

        drag(from = 0.1f, to = 0.9f)
        assertOpen(1)
    }

    @Test
    fun aShortDragFallsBack() {
        showPages()

        drag(from = 0.9f, to = 0.6f)
        assertOpen(1)

        drag(from = 0.2f, to = 0.5f)
        assertOpen(1)
    }

    @Test
    fun aQuickSwipeIsEnough() {
        showPages()

        drag(from = 0.8f, to = 0.5f, duration = 80)

        assertOpen(2)
    }

    @Test
    fun afterTheLastAndBeforeTheFirstPageComeTheOtherScreens() {
        open = 0
        showPages()
        drag(from = 0.1f, to = 0.9f)
        assertOpen(0)
        assertEquals(IndexTab.Contents, left)

        open = PAGES - 1
        drag(from = 0.95f, to = 0.1f)
        assertOpen(PAGES - 1)
        assertEquals(IndexTab.Search, left)
    }

    @Test
    fun theButtonsTurnThePage() {
        showPages()

        waitUntilDrawn()
        compose.onNodeWithText("Next").performClick()
        assertOpen(2)

        waitUntilDrawn()
        compose.onNodeWithText("Previous").performClick()
        assertOpen(1)
    }

    @Test
    fun upAndDownScrollsALongNoteAndDoesNotTurn() {
        showPages()

        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.8f), Offset(centerX - 40, height * 0.2f), 300) }
        compose.waitForIdle()

        assertEquals(1, open)
        compose.onNodeWithText("Start 1").assertIsNotDisplayed()
    }

    @Test
    fun aBentPageStaysAtTheSpine() {
        showPages()
        val before = compose.onRoot().captureToImage().asAndroidBitmap()

        val halfway = pictureHalfway("bend")

        assertTrue(before.sameLeftEdgeAs(halfway))
        assertOpen(2)
    }

    @Test
    fun withoutAnimationsPagesSlide() {
        showPages(bends = false)
        val before = compose.onRoot().captureToImage().asAndroidBitmap()

        val halfway = pictureHalfway("slide")

        assertFalse(before.sameLeftEdgeAs(halfway))
        assertOpen(2)
    }

    @Test
    fun twoFingersTearThePageOut() {
        showPages()
        val before = compose.onRoot().captureToImage().asAndroidBitmap()

        pullWithTwoFingers(steps = 5)
        // The picture of the page is made beside the screen's own work.
        compose.waitUntil("the page comes off", 5_000) { !before.sameAs(compose.onRoot().captureToImage().asAndroidBitmap()) }
        savePicture("tear", compose.onRoot().captureToImage().asAndroidBitmap())
        assertNull("Still in the hand", torn)
        pullWithTwoFingers(steps = 6)
        letGo()

        compose.waitUntil("page 1 is torn out", 5_000) { torn == 1 }
        assertEquals(1, open)
    }

    @Test
    fun lettingGoEarlyClosesTheTear() {
        showPages()
        val before = compose.onRoot().captureToImage().asAndroidBitmap()

        pullWithTwoFingers(steps = 3)
        letGo()

        compose.waitUntil("the page is closed again", 5_000) { before.sameAs(compose.onRoot().captureToImage().asAndroidBitmap()) }
        assertNull(torn)
        drag(from = 0.95f, to = 0.15f)
        assertOpen(2)
    }

    @Test
    fun fingersThatMoveApartDoNotTear() {
        showPages()
        waitUntilDrawn()

        compose.onRoot().performTouchInput {
            down(0, center - Offset(40f, 0f))
            down(1, center + Offset(40f, 0f))
            repeat(10) {
                updatePointerBy(0, Offset(-width * 0.03f, 0f))
                updatePointerBy(1, Offset(width * 0.03f, 0f))
                move()
            }
        }
        letGo()

        compose.waitForIdle()
        assertNull(torn)
        assertOpen(1)
    }

    @Test
    fun deletePlaysTheSameTear() {
        showPages()
        waitUntilDrawn()

        compose.onNodeWithText("Tear").performClick()

        compose.waitUntil("page 1 is torn out", 5_000) { torn == 1 }
    }

    private fun pullWithTwoFingers(steps: Int) {
        compose.onRoot().performTouchInput {
            if (currentPosition(0) == null) {
                down(0, Offset(width * 0.30f, height * 0.30f))
                down(1, Offset(width * 0.45f, height * 0.35f))
            }
            repeat(steps) {
                updatePointerBy(0, Offset(width * 0.05f, height * 0.01f))
                updatePointerBy(1, Offset(width * 0.05f, height * 0.01f))
                move(delayMillis = 40)
            }
        }
        compose.waitForIdle()
    }

    private fun letGo() = compose.onRoot().performTouchInput {
        up(0)
        up(1)
    }

    /** The stitches at the spine are there. */
    private fun Bitmap.sameLeftEdgeAs(other: Bitmap) =
        (0 until width / 12).all { x -> (height / 3 until height / 2).all { y -> getPixel(x, y) == other.getPixel(x, y) } }

    private fun showPages(bends: Boolean = true) {
        val reader = PhotoReader(PhotoStore(File(context.cacheDir, "turn"), File(context.cacheDir, "turn")) { ByteArray(32) })
        compose.setContent {
            DiaryTheme {
                PageTurn(open, PAGES, { it }, { open = it }, onTorn = { torn = it }, rememberScreenSwipe(IndexTab.Diary) { left = it }, bends = bends) { at, turner ->
                    BookPage(
                        header = { Text("Top of page $at") },
                        footer = {
                            Column {
                                Button({ turner.turnBy(1) }) { Text("Next") }
                                Button({ turner.turnBy(-1) }) { Text("Previous") }
                                Button({ turner.tearOut() }) { Text("Tear") }
                            }
                        },
                    ) {
                        Text("Start $at")
                        DiaryPage(Memory(LocalDate.of(2026, 12, 20 + at), "माँ के साथ $at", "नदी के किनारे हम सब बैठे थे। ".repeat(60)), reader) { _, _ -> }
                    }
                }
            }
        }
    }

    private fun drag(from: Float, to: Float, duration: Long = LONG_ENOUGH_NOT_TO_BE_QUICK) {
        waitUntilDrawn()
        compose.onRoot().performTouchInput { swipe(Offset(width * from, centerY), Offset(width * to, centerY), duration) }
        compose.waitForIdle()
    }

    /** Only a page that has been drawn can be turned. */
    private fun waitUntilDrawn() {
        compose.onRoot().captureToImage()
    }

    private fun assertOpen(page: Int) {
        compose.waitUntil("page $page", 5_000) { open == page && compose.onAllNodesWithText("Start $page").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        assertEquals(page, open)
    }

    /** Holds the page in the middle of a turn, takes a picture, and turns it over. */
    private fun pictureHalfway(name: String): Bitmap {
        compose.onRoot().performTouchInput {
            down(Offset(width * 0.95f, centerY))
            repeat(10) { moveBy(Offset(-width * 0.045f, 0f), delayMillis = 60) }
        }
        compose.waitForIdle()
        val picture = compose.onRoot().captureToImage().asAndroidBitmap()
        savePicture("turn-$name", picture)
        compose.onRoot().performTouchInput {
            repeat(5) { moveBy(Offset(-width * 0.045f, 0f), delayMillis = 60) }
            up()
        }
        return picture
    }
}
