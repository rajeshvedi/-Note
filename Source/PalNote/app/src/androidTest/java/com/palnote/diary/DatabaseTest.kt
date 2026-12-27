package com.palnote.diary

import android.database.SQLException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.DiaryKeys
import com.palnote.diary.data.Page
import com.palnote.diary.data.PageSearch
import com.palnote.diary.data.SyncFields
import com.palnote.diary.search.normalizeForSearch
import com.palnote.diary.search.searchQuery
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val NAME = "test.db"

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val keyFile = File(context.cacheDir, "test.key")
    private val otherKeyFile = File(context.cacheDir, "other.key")
    private lateinit var database: DiaryDatabase

    @Before
    fun openDatabase() {
        deleteFiles()
        database = open()
    }

    @After
    fun closeDatabase() {
        database.close()
        deleteFiles()
    }

    @Test
    fun pageIsKeptAfterTheDatabaseIsOpenedAgain() = runBlocking {
        val page = page("1", "माँ की ज़िंदगी, Café")
        database.pages().save(page)

        database.close()
        database = open()

        assertEquals(page, database.pages().find("1"))
    }

    @Test
    fun filesShowNothingOfTheDiary() = runBlocking {
        database.pages().save(page("1", "secret holiday"))
        val files = databaseFiles()

        assertTrue(files.isNotEmpty())
        for (file in files) {
            val content = file.readBytes().toString(Charsets.ISO_8859_1)
            assertFalse(file.name, content.contains("secret holiday"))
            assertFalse(file.name, content.contains("SQLite format 3"))
            assertFalse(file.name, content.contains("CREATE TABLE"))
        }
    }

    @Test
    fun anotherKeyCannotOpenTheDatabase() {
        runBlocking { database.pages().save(page("1", "secret")) }
        database.close()

        val withOtherKey = open(DiaryKeys(context, otherKeyFile, "test-other"))
        assertThrows(SQLException::class.java) { runBlocking { withOtherKey.pages().find("1") } }
        withOtherKey.close()

        database = open()
        assertEquals("secret", runBlocking { database.pages().find("1") }?.title)
    }

    @Test
    fun keyIsNotStoredInPlainForm() {
        val key = DiaryKeys(context, keyFile, "test").databaseKey().toString(Charsets.US_ASCII)
        val stored = keyFile.readBytes().joinToString("") { "%02x".format(it) }

        assertEquals("x'".length + 64 + "'".length, key.length)
        assertFalse(stored.contains(key.removeSurrounding("x'", "'")))
    }

    @Test
    fun hindiSearchFindsWholeWordsOnly() {
        addWords("दल" to "एक दल आया", "दलील" to "यह दलील है")

        assertFinds("दल", "दल")
        assertFinds("दलील", "दलील")
    }

    @Test
    fun searchTreatsSpellingVariantsAsEqual() {
        val variants = listOf(
            "हिन्दी" to "हिंदी",
            "माँ" to "मां",
            "ज़िंदगी" to "जिंदगी",
            "सम्बन्ध" to "संबंध",
            "Café" to "cafe",
            "क्\u200Dया" to "क्या",
        )
        addWords(*variants.flatMap { (first, second) -> listOf("$first 1" to first, "$second 2" to second) }.toTypedArray())

        for ((first, second) in variants) {
            assertFinds(first, "$first 1", "$second 2")
            assertFinds(second, "$first 1", "$second 2")
        }
    }

    @Test
    fun signsInTheSearchDoNoHarm() {
        addWords("1" to "He said \"hello\" (twice)")

        assertFinds("\"hello\"", "1")
        assertFinds("twice)", "1")
        assertFinds("hello OR")
        assertEquals(null, searchQuery("\" * - ("))
    }

    @Test
    fun aGivenKeyIsKeptAndCanBeRemoved() {
        val keys = DiaryKeys(context, otherKeyFile, "test-other")
        val given = ByteArray(16) { it.toByte() }
        keys.save(given)
        assertArrayEquals(given, DiaryKeys(context, otherKeyFile, "test-other").key())
        keys.save(given.reversedArray())
        assertArrayEquals(given.reversedArray(), keys.key())

        keys.delete()
        assertFalse(keys.exists)
    }

    private fun open(keys: DiaryKeys = DiaryKeys(context, keyFile, "test")) = DiaryDatabase.open(context, NAME, keys)

    private fun databaseFiles() = context.getDatabasePath(NAME).run {
        parentFile?.listFiles { file -> file.name.startsWith(name) }.orEmpty().filter { it.length() > 0 && it.extension != "lck" }
    }

    private fun deleteFiles() {
        context.deleteDatabase(NAME)
        keyFile.delete()
        otherKeyFile.delete()
    }

    private fun page(id: String, title: String) = Page(
        id = id,
        title = title,
        day = "2026-12-27",
        orderKey = "a",
        categoryId = null,
        coverPagePhotoId = null,
        isDraft = false,
        draftOfPageId = null,
        trashedAt = null,
        sync = SyncFields(createdAt = 1, updatedAt = 1, revision = 1, lastModifiedDeviceId = "phone"),
    )

    private fun addWords(vararg pages: Pair<String, String>) = runBlocking {
        pages.forEach { (id, words) -> database.pages().insert(PageSearch(id, normalizeForSearch(words))) }
    }

    private fun assertFinds(search: String, vararg ids: String) = runBlocking {
        assertEquals("Search: $search", ids.toSet(), database.pages().search(searchQuery(search)!!).toSet())
    }
}
