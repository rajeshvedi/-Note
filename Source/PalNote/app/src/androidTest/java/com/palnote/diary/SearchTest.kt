package com.palnote.diary

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Memory
import com.palnote.diary.search.SearchFilters
import com.palnote.diary.search.foundWords
import com.palnote.diary.search.partAroundFound
import com.palnote.diary.search.searchQuery
import com.palnote.diary.ui.DiaryTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchTest {

    @get:Rule
    val compose = createComposeRule()

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun wholeHindiWordsOnly() {
        add(title = "एक दल आया")
        add(title = "यह दलील है")

        assertFinds("दल", "एक दल आया")
        assertFinds("दलील", "यह दलील है")
    }

    @Test
    fun spellingVariantsAreEqual() {
        val variants = listOf(
            "हिन्दी" to "हिंदी",
            "माँ" to "मां",
            "ज़िंदगी" to "जिंदगी",
            "सम्बन्ध" to "संबंध",
            "Café" to "cafe",
            "क्\u200Dया" to "क्या",
        )
        for ((first, second) in variants) {
            add(title = first)
            add(title = second)

            assertFinds(first, first, second)
            assertFinds(second, first, second)
            assertEquals(listOf(second.indices), foundWords(second, first))
        }
    }

    @Test
    fun titleAndNoteAreSearchedTogether() {
        add(title = "Family trip", note = "पहाड़ और नदी")
        add(title = "River", note = "केवल नदी")

        assertFinds("नदी fAMILY", "Family trip")
    }

    @Test
    fun onlyPagesInTheDiaryAreFound() = runBlocking {
        val torn = add(title = "snow one")
        val changed = add(title = "snow two")
        diary.pages.startDraft(Memory(LocalDate.now(), "snow three"))

        diary.pages.tearOut(torn)
        diary.pages.publish(diary.pages.startDraft(Memory(LocalDate.now(), "rain two"), changed))
        assertFinds("snow")
        assertFinds("rain", "rain two")

        diary.pages.restore(torn)
        assertFinds("snow", "snow one")
    }

    @Test
    fun pagesFromAnOlderVersionAreFoundAfterAStart() = runBlocking {
        diary.addManyPages(3)
        assertFinds("words")

        diary.pages.cleanUp()

        assertFinds("words", "Page title 0", "Page title 1", "Page title 2")
    }

    @Test
    fun filtersWorkAloneAndTogether() {
        add("2026-01-05", "one", "sea", category = "Travel", tags = listOf("summer"))
        add("2026-02-05", "two", "sea", category = "Travel")
        add("2026-03-05", "three", "sea", tags = listOf("summer"))

        assertFinds("", "one", "two", filters = SearchFilters(category = "Travel"))
        assertFinds("sea", "one", "three", filters = SearchFilters(tag = "summer"))
        assertFinds("sea", "two", "three", filters = SearchFilters(from = LocalDate.of(2026, 2, 5)))
        assertFinds("sea", "one", "two", filters = SearchFilters(until = LocalDate.of(2026, 2, 5)))
        assertFinds("sea", "one", filters = SearchFilters(category = "Travel", tag = "summer"))
        assertFinds("hill", filters = SearchFilters(category = "Travel"))
    }

    @Test
    fun aLongNoteIsShownFromTheFoundWord() {
        val note = "एक दो तीन चार पाँच छह सात हिन्दी आठ"

        assertEquals("… चार पाँच छह सात हिन्दी आठ", partAroundFound(note, "हिंदी"))
        assertEquals(note, partAroundFound(note, "दो"))
        assertEquals(note, partAroundFound(note, "none"))
    }

    @Test
    fun aFoundPageOpensAndBackReturnsToTheResults() {
        add("2026-01-05", "Hills", "snow all day", category = "Travel")
        add("2026-02-05", "Home", "rain")
        showSearch()

        compose.onNodeWithContentDescription("Search your memories").performTextInput("snow")
        waitForText("1 page found")
        compose.onNodeWithText("Hills").performClick()
        waitForText("Page 1 of 2")

        compose.runOnUiThread { back() }
        waitForText("1 page found")
        compose.onNodeWithText("snow", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun aFilterIsRemovedWithOneTap() {
        add("2026-01-05", "Hills", "snow", category = "Travel")
        showSearch()

        waitForText("Category")
        compose.onNodeWithText("Category").performClick()
        waitForText("Travel")
        compose.onNodeWithText("Travel").performClick()
        waitForText("1 page found")
        compose.onNode(hasText("Category: Travel") and hasClickAction()).performClick()

        waitForText("Type whole words, in Hindi or English")
    }

    @Test
    fun filtersCanBeClearedWhenNothingIsFound() {
        add("2026-01-05", "Hills", "snow", category = "Travel")
        showSearch()
        waitForText("Category")
        compose.onNodeWithText("Category").performClick()
        waitForText("Travel")
        compose.onNodeWithText("Travel").performClick()
        compose.onNodeWithContentDescription("Search your memories").performTextInput("rain")

        waitForText("Clear filters")
        compose.onNodeWithText("Clear filters").performClick()

        waitForText("Category")
    }

    private lateinit var back: () -> Unit

    private fun showSearch() {
        compose.setContent {
            val dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            back = dispatcher::onBackPressed
            DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) }
        }
        compose.onNode(hasText("Search") and isSelectable()).performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("From").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun add(
        day: String = "2026-12-27",
        title: String = "",
        note: String = "",
        category: String? = null,
        tags: List<String> = emptyList(),
    ) = runBlocking { diary.pages.run { publish(startDraft(Memory(LocalDate.parse(day), title, note, category, tags))) } }

    private fun assertFinds(search: String, vararg titles: String, filters: SearchFilters = SearchFilters()) = runBlocking {
        assertEquals("Search: $search", titles.toSet(), diary.pages.search(searchQuery(search), filters).map { it.title }.toSet())
    }

    private fun waitForText(text: String) =
        compose.waitUntil(text, 5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
