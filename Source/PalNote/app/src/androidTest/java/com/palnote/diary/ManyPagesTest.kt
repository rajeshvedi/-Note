package com.palnote.diary

import android.util.Log
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.search.SearchFilters
import com.palnote.diary.search.searchQuery
import com.palnote.diary.ui.DiaryTheme
import kotlin.time.measureTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PAGES = 10_000
private const val MOST_MS = 2_000L
private const val MOST_SEARCH_MS = 500L

/** NFR-009 asks for this on a phone. The times are also written to the phone's log, without any diary content. */
@RunWith(AndroidJUnit4::class)
class ManyPagesTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)

    @Before
    fun fillDiary() {
        diary.start()
        runBlocking {
            diary.addManyPages(PAGES)
            diary.pages.cleanUp()
        }
        diary.openAgain()
    }

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun diaryAndContentsOpenWithinTwoSeconds() {
        val diaryTime = measureTime {
            compose.setContent { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }
            waitForText("Page $PAGES of $PAGES")
            waitForText("Page title ${PAGES - 1}")
        }.inWholeMilliseconds
        val contentsTime = measureTime {
            compose.onNode(hasText("Contents") and isSelectable()).performClick()
            waitForText("Go to date")
            waitForText("Page title ${PAGES - 1}")
        }.inWholeMilliseconds

        Log.i("PalNoteSpeed", "Diary $diaryTime ms, Contents $contentsTime ms")
        assertTrue("Diary took $diaryTime ms", diaryTime < MOST_MS)
        assertTrue("Contents took $contentsTime ms", contentsTime < MOST_MS)
    }

    @Test
    fun searchAnswersWithinHalfASecond() = runBlocking {
        // The first word is on every page, the second on one.
        for (words in listOf("नदी", "9876")) {
            val found: Int
            val time = measureTime { found = diary.pages.search(searchQuery(words), SearchFilters()).size }.inWholeMilliseconds

            Log.i("PalNoteSpeed", "Search $time ms for $found pages")
            assertTrue(found > 0)
            assertTrue("Search took $time ms for $found pages", time < MOST_SEARCH_MS)
        }
    }

    private fun waitForText(text: String) =
        compose.waitUntil(text, 20_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
