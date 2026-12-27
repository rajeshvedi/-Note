package com.palnote.diary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.room3.withWriteTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.backup.BackupStatus
import com.palnote.diary.backup.DiaryBackup
import com.palnote.diary.backup.Preferences
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.DiaryKeys
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.Note
import com.palnote.diary.data.Page
import com.palnote.diary.data.PagePhoto
import com.palnote.diary.data.PageStore
import com.palnote.diary.data.SyncFields
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.OwnerCheck
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.search.SearchFilters
import com.palnote.diary.search.searchQuery
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageStoreTest {

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)
    private val pages get() = diary.pages
    private val day = LocalDate.of(2026, 12, 27)

    @Before
    fun open() = diary.start()

    @After
    fun delete() = diary.delete()

    @Test
    fun aMovedPageStaysWhereItWasPut() = runBlocking {
        val (a, b, c) = (1..3).map { pages.addPage(Memory(day.withDayOfMonth(it), "Page $it")) }

        pages.move(c, after = null, before = a)
        assertEquals(listOf(c, a, b), order())
        pages.move(a, after = b, before = null)
        assertEquals(listOf(c, b, a), order())
        // Its words change, but not its day.
        pages.change(c, pages.read(c)!!.copy(title = "New title"))
        pages.publish(pages.startDraft(pages.read(a)!!.copy(note = "New note"), a))
        diary.openAgain()
        assertEquals(listOf(c, b, a), order())

        val new = pages.addPage(Memory(day.withDayOfMonth(20)))
        assertEquals(listOf(c, b, a, new), order())
        pages.change(c, pages.read(c)!!.copy(day = day.withDayOfMonth(10)))
        assertEquals("It goes where its new day fits", listOf(b, a, c, new), order())
        assertEquals(day.withDayOfMonth(1), pages.read(a)?.day)
    }

    @Test
    fun thereIsAlwaysAPlaceBetweenTwoPages() = runBlocking {
        val all = (1..4).map { pages.addPage(Memory(day, "Page $it")) }
        var expected = order()
        assertEquals(all.toSet(), expected.toSet())
        val random = Random(7)
        repeat(300) {
            val id = expected.random(random)
            val others = expected - id
            val at = random.nextInt(others.size + 1)
            pages.move(id, others.getOrNull(at - 1), others.getOrNull(at))
            expected = others.take(at) + id + others.drop(at)
            assertEquals(expected, order())
        }
    }

    private suspend fun order() = pages.pages().first().map { it.id }

    @Test
    fun aPageWithTwoPhotosIsKeptAfterOpeningAgain() = runBlocking {
        val memory = Memory(day, "माँ के साथ", "नदी के किनारे", "परिवार", listOf("Café", "नदी"), listOf(photo(1), photo(2)))
        val id = pages.publish(pages.startDraft(memory))

        diary.openAgain()

        assertEquals(memory, pages.read(id))
        assertEquals(listOf(id), pages.pages().first().map { it.id })
        assertNull(pages.draftId().first())
    }

    @Test
    fun aDraftIsKeptAfterOpeningAgainAndIsNotInTheDiary() = runBlocking {
        val id = pages.startDraft(Memory(day))
        pages.saveDraft(id, Memory(day, note = "half a sen"))

        diary.openAgain()

        assertEquals(id, pages.draftId().first())
        assertEquals("half a sen", pages.read(id)?.note)
        assertTrue(pages.pages().first().isEmpty())
    }

    @Test
    fun aPageStaysAsItWasUntilTheChangeIsDone() = runBlocking {
        val before = Memory(day, "Before", "Old", "Home", listOf("a", "b"), listOf(photo(1)))
        val after = Memory(day.minusDays(1), "After", "New", null, listOf("b", "c"), listOf(photo(2), photo(1)))
        val id = pages.publish(pages.startDraft(before))

        val draft = pages.startDraft(before, id)
        pages.saveDraft(draft, after)
        assertEquals(before, pages.read(id))

        assertEquals(id, pages.publish(draft))
        assertEquals(after, pages.read(id))
        assertNull(pages.read(draft))
        assertEquals(1, pages.pages().first().size)
    }

    @Test
    fun discardingAChangeKeepsThePageAndItsPhoto() = runBlocking {
        val memory = Memory(day, "Trip", photos = listOf(photo(1)))
        val id = pages.publish(pages.startDraft(memory))

        val draft = pages.startDraft(memory, id)
        pages.saveDraft(draft, memory.copy(title = "Other", photos = emptyList()))
        pages.discardDraft(draft)

        assertEquals(memory, pages.read(id))
        assertEquals(1, diary.photoFiles())
    }

    @Test
    fun aThirdPhotoIsRefused() {
        val photos = runBlocking { listOf(photo(1), photo(2), photo(3)) }

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { pages.startDraft(Memory(day, photos = photos)) }
        }
    }

    @Test
    fun pagesAreInOrderOfTheirDay() = runBlocking {
        val second = pages.publish(pages.startDraft(Memory(day, "second")))
        diary.time++
        val third = pages.publish(pages.startDraft(Memory(day, "third")))
        val first = pages.publish(pages.startDraft(Memory(day.minusYears(1), "first")))

        assertEquals(listOf(first, second, third), pages.pages().first().map { it.id })
    }

    @Test
    fun aTornOutPageComesBackComplete() = runBlocking {
        val memory = Memory(day, "Trip", "Note", "Travel", listOf("sea"), listOf(photo(1), photo(2)))
        val id = pages.publish(pages.startDraft(memory))

        pages.tearOut(id)
        assertTrue(pages.pages().first().isEmpty())
        assertEquals(listOf(id), pages.tornOut().first().map { it.id })
        diary.time += TimeUnit.DAYS.toMillis(29)
        pages.cleanUp()

        pages.restore(id)
        assertEquals(memory, pages.read(id))
        assertEquals(listOf(id), pages.pages().first().map { it.id })
        assertTrue(pages.tornOut().first().isEmpty())
    }

    @Test
    fun aTornOutPageIsGoneAfterThirtyDays() = runBlocking {
        val id = pages.publish(pages.startDraft(Memory(day, "Trip", photos = listOf(photo(1)))))
        pages.tearOut(id)
        diary.time += TimeUnit.DAYS.toMillis(31)

        pages.cleanUp()

        assertNull(pages.read(id))
        assertTrue(pages.tornOut().first().isEmpty())
        assertEquals(0, diary.photoFiles())
    }

    @Test
    fun aPhotoOfTwoPagesStaysWhenOnePageIsDeleted() = runBlocking {
        val first = pages.publish(pages.startDraft(Memory(day, photos = listOf(photo(1)))))
        val second = pages.publish(pages.startDraft(Memory(day, photos = listOf(photo(1)))))
        assertEquals(1, diary.photoFiles())

        pages.tearOut(first)
        pages.deleteForGood(listOf(first))
        assertEquals(1, diary.photoFiles())
        assertEquals(1, pages.read(second)?.photos?.size)

        pages.tearOut(second)
        pages.deleteForGood(listOf(second))
        assertEquals(0, diary.photoFiles())
    }

    @Test
    fun aPageInTheDiaryCannotBeDeletedForGood() = runBlocking {
        val id = pages.publish(pages.startDraft(Memory(day, "Trip")))

        pages.deleteForGood(listOf(id))

        assertEquals("Trip", pages.read(id)?.title)
    }

    @Test
    fun wordsOfAChangeAreKeptWhenItsPageWasTornOut() = runBlocking {
        val id = pages.publish(pages.startDraft(Memory(day, "Old")))
        val draft = pages.startDraft(Memory(day, "New"), id)
        pages.tearOut(id)

        val published = pages.publish(draft)

        assertEquals("New", pages.read(published)?.title)
        assertEquals("Old", pages.read(id)?.title)
        assertEquals(listOf(published), pages.pages().first().map { it.id })
    }

    @Test
    fun anEmptyPageIsNotAdded() {
        val draft = runBlocking { pages.startDraft(Memory(day, category = "Home")) }

        assertThrows(IllegalStateException::class.java) { runBlocking { pages.publish(draft) } }
        assertFalse(runBlocking { pages.draftId().first() } == null)
    }

    private suspend fun photo(number: Int): MediaFile = pages.keep(pages.photos.add(testPhoto(number).inputStream()))
}

/** A diary with its own files, that is removed after the test. */
class TestDiary(private val context: Context, private val keys: String = "test") {

    // Each one has its own name, because a screen may still be reading when its test has ended.
    private val name = "test-diary-${UUID.randomUUID()}"
    private val files = File(context.cacheDir, name)
    lateinit var database: DiaryDatabase
        private set
    lateinit var pages: PageStore
    val lockName get() = name
    val lock by lazy { DiaryLock(context, name, isOnAtFirst = false) }
    val drive = PretendDrive { time }
    val status by lazy { BackupStatus(context, "$name-backup", files) }
    val backup by lazy { backupWith(drive) }

    fun backupWith(drive: PretendDrive) =
        DiaryBackup(pages, database, { Preferences("hi", isDark = true) }, { usedPreferences = it }, status, drive, now = { time })

    var usedPreferences: Preferences? = null
        private set
    var time = 1_800_000_000_000

    fun start() = open()

    fun openAgain() {
        database.close()
        open()
    }

    fun delete() {
        context.deleteDatabase("$name.db")
        context.deleteSharedPreferences(name)
        context.deleteSharedPreferences("$name-backup")
        files.deleteRecursively()
    }

    /** Made-up pages with one photo, written directly because the usual way is slow for so many. */
    suspend fun addManyPages(count: Int) {
        val cover = pages.keep(pages.photos.add(testPhoto(1).inputStream()))
        val sync = SyncFields(time, time, 0, "test")
        val first = LocalDate.of(2010, 1, 1)
        val dao = database.pages()
        database.withWriteTransaction {
            repeat(count) { number ->
                val day = first.plusDays(number / 2L).toString()
                dao.save(Page("page-$number", "Page title $number", day, "%015d".format(number), null, "photo-$number", false, null, null, sync))
                dao.save(Note("note-$number", "page-$number", "Words of page $number. नदी के किनारे हम सब बैठे थे।", "user", null, sync))
                dao.save(PagePhoto("photo-$number", "page-$number", cover.id, "0", sync))
            }
        }
    }

    suspend fun search(words: String) = pages.search(searchQuery(words), SearchFilters()).map { it.id }

    fun damage(photo: MediaFile) = File(File(files, "photos"), photo.path).run { writeBytes(readBytes().also { it[it.size / 2]++ }) }

    fun photoFiles() = File(files, "photos").list().orEmpty().size

    private fun open() {
        files.mkdirs()
        database = DiaryDatabase.open(context, "$name.db", DiaryKeys(context, File(files, "database.key"), "$keys-diary"))
        val photoKeys = DiaryKeys(context, File(files, "photos.key"), "$keys-photos")
        pages = PageStore(database, PhotoStore(File(files, "photos"), File(files, "previews"), photoKeys::key), now = { time })
    }
}

/** Stands in for the phone's fingerprint and PIN screens. */
class TestCheck(var answer: Boolean = true, var possible: Boolean = true) : OwnerCheck {
    override fun isPossible() = possible
    var asked = 0
        private set

    override suspend fun ask(title: Int): Boolean {
        asked++
        return answer
    }
}

/** The slider below a page says which page is open. */
fun ComposeTestRule.waitForPage(number: Int, count: Int) =
    waitUntil("page $number of $count", 5_000) { onAllNodes(hasStateDescription("Page $number of $count")).fetchSemanticsNodes().isNotEmpty() }

/** A JPEG that is different for each [number]. */
fun testPhoto(number: Int, width: Int = 400, height: Int = 300): ByteArray {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(Color.HSVToColor(floatArrayOf(number * 67f % 360, 0.5f, 0.8f)))
    for (i in 0 until minOf(width, height)) bitmap.setPixel(i, i, Color.BLACK)
    return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
}

/** Kept on the phone, to be looked at. */
fun savePicture(name: String, picture: Bitmap) {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    val folder = File(appContext.getExternalFilesDir(null), "screens").apply { mkdirs() }
    File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
