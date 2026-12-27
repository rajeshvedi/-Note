package com.palnote.diary

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.room3.useWriterConnection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.backup.BackupException
import com.palnote.diary.backup.DiaryData
import com.palnote.diary.backup.readData
import com.palnote.diary.backup.toBytes
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Memory
import com.palnote.diary.media.Grip
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.media.dragged
import com.palnote.diary.media.gripAt
import com.palnote.diary.media.tilts
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** What the first version of the database had, see app/schemas. */
private const val FIRST_VERSION = "5e28010d1d85b157e22a3a62e8696c01"
private const val SECOND_VERSION = "fd6a9346c9d8316a00beab1291eb058a"

@RunWith(AndroidJUnit4::class)
class CropTest {

    private val diary = TestDiary(InstrumentationRegistry.getInstrumentation().targetContext)
    private val pages get() = diary.pages
    private val photoSize = Size(1000f, 500f)
    private val middle = Crop(0.2f, 0.2f, 0.8f, 0.8f)

    @Before
    fun open() = diary.start()

    @After
    fun delete() = diary.delete()

    @Test
    fun theNearestCornerOrSideMoves() {
        assertEquals(Grip(left = true, top = true), gripAt(middle, Offset(210f, 90f), photoSize, reach = 40f))
        assertEquals(Grip(right = true, bottom = true), gripAt(middle, Offset(820f, 410f), photoSize, reach = 40f))
        assertEquals(Grip(right = true), gripAt(middle, Offset(790f, 250f), photoSize, reach = 40f))
        assertTrue(gripAt(middle, Offset(500f, 250f), photoSize, reach = 40f).isInside)
    }

    @Test
    fun theFrameStaysOnThePhotoAndNeverGetsTooSmall() {
        assertEquals(Crop(0f, 0.2f, 0.8f, 0.8f), middle.dragged(Grip(left = true), -5f, 5f))
        assertEquals(0.7f, middle.dragged(Grip(left = true), 5f, 0f).left, 0.001f)
        val moved = middle.dragged(Grip(), 5f, -5f)
        assertEquals(1f, moved.right, 0.001f)
        assertEquals(0f, moved.top, 0.001f)
        assertEquals(middle.width, moved.width, 0.001f)
    }

    @Test
    fun aPhotoAlwaysLeansTheSameWayAndTwoLeanApart() {
        val many = List(40) { listOf("photo $it", "other $it") }.map(::tilts)
        for ((first, second) in many) {
            assertTrue(first * second < 0)
            for (tilt in listOf(first, second)) assertTrue("$tilt", abs(tilt) in 1.5f..4f)
        }
        assertTrue(many.map { it.first() }.distinct().size > 10)
        assertEquals(tilts(listOf("photo 1", "other 1")), many[1])
    }

    @Test
    fun aCropIsKeptChangedAndRemoved() = runBlocking {
        val photo = photo()
        val id = pages.publish(pages.startDraft(Memory(DAY, photos = listOf(photo), crops = mapOf(photo.id to middle))))
        assertEquals(middle, pages.read(id)?.crops?.get(photo.id))
        assertEquals(middle, pages.rows().first().single().coverCrop)

        val whole = pages.read(id)!!.copy(crops = emptyMap())
        pages.publish(pages.startDraft(whole, id))

        assertEquals(emptyMap<String, Crop>(), pages.read(id)?.crops)
        assertNull(pages.rows().first().single().coverCrop)
    }

    @Test
    fun theSamePhotoIsShownInDifferentParts() = runBlocking {
        val photo = photo()
        val reader = PhotoReader(pages.photos)

        assertEquals(400 to 300, reader.preview(photo)?.run { width to height })
        assertEquals(240 to 180, reader.preview(photo, middle)?.run { width to height })
        assertEquals(240 to 180, reader.full(photo, middle)?.run { width to height })
        assertEquals(400 to 300, reader.preview(photo)?.run { width to height })
        assertEquals(200 to 300, PhotoReader(pages.photos).full(photo, Crop(0f, 0f, 0.5f, 1f))?.run { width to height })
    }

    @Test
    fun aBackupKeepsTheCropAndOldBackupsHaveNone() = runBlocking {
        val photo = photo()
        pages.addPage(Memory(DAY, photos = listOf(photo), crops = mapOf(photo.id to middle)))
        val records = diary.database.backup().everything()

        val bytes = DiaryData(records, "en", false).toBytes()
        assertEquals(middle, readData(bytes).records.pagePhotos.single().crop)

        val old = String(bytes).replace(Regex(",?\"crop\":\\[[^]]*]"), "")
        assertNull(readData(old.toByteArray()).records.pagePhotos.single().crop)
        val damaged = String(bytes).replace(Regex("\"crop\":\\[[^]]*]"), "\"crop\":[0.9,0,0.1,1]")
        assertThrows(BackupException::class.java) { readData(damaged.toByteArray()) }
        Unit
    }

    /** The diary of an app version without crops is opened with everything in it. */
    @Test
    fun anOlderDiaryIsOpened() = runBlocking {
        val photo = photo()
        val id = pages.addPage(Memory(DAY, "Trip", "To the river", photos = listOf(photo)))
        val earlier = pages.addPage(Memory(DAY.minusDays(1), "Before the trip"))
        goBackTo(1, FIRST_VERSION, listOf("left", "top", "right", "bottom").map { "ALTER TABLE page_photos DROP COLUMN crop_$it" })

        diary.openAgain()

        assertEquals(listOf(earlier, id), pages.pages().first().map { it.id })
        pages.move(id, after = null, before = earlier)
        assertEquals(listOf(id, earlier), pages.pages().first().map { it.id })
        val memory = pages.read(id)
        assertEquals("Trip" to "To the river", memory?.run { title to note })
        assertEquals(listOf(photo), memory?.photos)
        assertEquals(emptyMap<String, Crop>(), memory?.crops)
        pages.change(id, memory!!.copy(crops = mapOf(photo.id to middle)))
        assertEquals(middle, pages.read(id)?.crops?.get(photo.id))
    }

    /** Before version 1.3 pages were in the order of their days, and could not be moved. */
    @Test
    fun aDiaryFromBeforePagesCouldBeMovedIsOpened() = runBlocking {
        val photo = photo()
        val id = pages.addPage(Memory(DAY, "Trip", photos = listOf(photo), crops = mapOf(photo.id to middle)))
        val earlier = pages.addPage(Memory(DAY.minusDays(1), "Before the trip"))
        goBackTo(2, SECOND_VERSION)

        diary.openAgain()

        assertEquals(listOf(earlier, id), pages.pages().first().map { it.id })
        assertEquals(middle, pages.read(id)?.crops?.get(photo.id))
        val between = pages.addPage(Memory(DAY.minusDays(1), "In the evening"))
        assertEquals(id, pages.pages().first().last().id)
        pages.move(id, after = null, before = earlier)
        assertEquals(listOf(id, earlier, between), pages.pages().first().map { it.id })
    }

    private suspend fun goBackTo(version: Int, hash: String, more: List<String> = emptyList()) = diary.database.useWriterConnection { connection ->
        val back = more + "DROP INDEX index_pages_orderKey" + "UPDATE pages SET orderKey = '000001798300000'" +
            "UPDATE room_master_table SET identity_hash = '$hash'" + "PRAGMA user_version = $version"
        for (sql in back) connection.usePrepared(sql) { it.step() }
    }

    private suspend fun photo() = pages.keep(pages.photos.add(testPhoto(1).inputStream()))
}

private val DAY = LocalDate.of(2026, 12, 27)
