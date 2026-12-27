package com.palnote.poc

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchTest {

    private val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "search-test")
    private lateinit var diary: SecureDiary
    private lateinit var db: SQLiteDatabase
    private var nextId = 1L

    @Before
    fun openDiary() {
        folder.deleteRecursively()
        diary = SecureDiary(folder, "poc-search-test")
        db = diary.open()
    }

    @After
    fun deleteDiary() {
        db.close()
        folder.deleteRecursively()
    }

    @Test
    fun wholeHindiWordsOnly() {
        addNotes("एक दल आया", "यह दलील है")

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
            addNotes("$first one", "$second two")
            assertFinds(first, "$first one", "$second two")
            assertFinds(second, "$first one", "$second two")
        }
    }

    @Test
    fun bothWaysOfTypingNuktaAreEqual() {
        addNotes("\u095B\u0930\u093E")

        assertFinds("\u091C\u093C\u0930\u093E", "\u095B\u0930\u093E")
    }

    @Test
    fun englishIgnoresCapitals() {
        addNotes("Family trip")

        assertFinds("fAMILY", "Family trip")
    }

    @Test
    fun everyWordMustBeInTheNote() {
        addNotes("पहाड़ और नदी", "केवल नदी")

        assertFinds("नदी पहाड़", "पहाड़ और नदी")
    }

    @Test
    fun signsInTheSearchDoNoHarm() {
        addNotes("He said \"hello\" (twice)")

        assertFinds("\"hello\"", "He said \"hello\" (twice)")
        assertFinds("hello OR", *emptyArray())
        assertFinds("twice)", "He said \"hello\" (twice)")
        assertFinds("\" * - (", *emptyArray())
        assertFinds("", *emptyArray())
    }

    @Test
    fun storedNoteIsNotChanged() {
        val note = "माँ की ज़िंदगी, सम्बन्ध, Café, क्\u200Dया"
        addNotes(note)

        assertEquals(note, diary.newest(db).single().note)
    }

    private fun addNotes(vararg notes: String) =
        notes.forEach { diary.addPage(db, nextId, "2026-01-01", it).also { nextId++ } }

    private fun assertFinds(search: String, vararg notes: String) =
        assertEquals("Search: $search", notes.toSet(), diary.search(db, search).map { it.note }.toSet())
}
