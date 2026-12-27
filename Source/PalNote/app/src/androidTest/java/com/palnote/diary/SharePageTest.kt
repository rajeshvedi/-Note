package com.palnote.diary

import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.IntentCompat
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.book.sharedText
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Crop
import com.palnote.diary.data.MediaFile
import com.palnote.diary.data.Memory
import com.palnote.diary.data.Owner
import com.palnote.diary.ui.DiaryTheme
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private val DAY = LocalDate.of(2026, 12, 27)

@RunWith(AndroidJUnit4::class)
class SharePageTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val pages get() = diary.pages
    private val starts = CaughtStarts()

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun theTextIsTitleNoteAndFooter() {
        val memory = Memory(DAY, " Day at the river ", "Cold water.\n\nWarm tea.\n")
        assertEquals("Day at the river\n\nCold water.\n\nWarm tea.\n\nRegards,\nRadhika", sharedText(memory, " Radhika ", "Regards,"))
        assertEquals("Without a name nobody signs", "Day at the river\n\nCold water.\n\nWarm tea.", sharedText(memory, null, "Regards,"))
        assertEquals("Regards,\nRadhika", sharedText(Memory(DAY), "Radhika", "Regards,"))
        assertEquals("", sharedText(Memory(DAY), " ", "Regards,"))
    }

    @Test
    fun twoPhotosAreSharedAsThePageShowsThemAndNothingElseIs() {
        val original = photoWithPlace()
        val first = keep(original)
        val second = keep(testPhoto(2, 400, 300))
        runBlocking {
            pages.saveOwner(Owner(name = "राधिका"))
            val memory = Memory(DAY, "River", "Cold water", "Family", listOf("Summer"), listOf(first, second), mapOf(first.id to Crop(0f, 0f, 0.5f, 0.5f)))
            val id = pages.addPage(memory)
            pages.saveAnswer(id, pages.ask(id, first.id, "Which river?", null), "Narmada", CaptureMethod.Paste)
        }

        val share = share()

        assertEquals(Intent.ACTION_SEND_MULTIPLE, share.action)
        assertEquals("River\n\nCold water\n\nRegards,\nराधिका", share.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(share.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val links = IntentCompat.getParcelableArrayListExtra(share, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        assertEquals("Every link can be opened by the other app", links, share.clipData?.run { (0 until itemCount).map { getItemAt(it).uri } })
        val copies = links.map { link -> context.contentResolver.openInputStream(link)!!.use { ExifInterface(it) } }
        assertEquals(listOf(200 to 150, 400 to 300), copies.map { it.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0) to it.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0) })
        assertNull(copies.first().latLong)
        assertArrayEquals("The original is unchanged", original, pages.photos.open(first.path).use { it.readBytes() })
    }

    @Test
    fun theButtonsAreAtTheRightAndTheDateAtTheLeft() {
        runBlocking { pages.addPage(Memory(DAY, "River", photos = listOf(keep(testPhoto(1))))) }
        showPage()

        val date = compose.onNodeWithText("December 27, 2026").fetchSemanticsNode().boundsInRoot
        val ask = compose.onNodeWithText("Ask AI").fetchSemanticsNode().boundsInRoot
        val share = compose.onNodeWithContentDescription("Share this page").fetchSemanticsNode().boundsInRoot
        assertTrue("$date $ask $share", date.right <= ask.left && ask.right <= share.left)
    }

    @Test
    fun withoutAPhotoOnlyShareIsOffered() {
        runBlocking { pages.addPage(Memory(DAY, "River")) }
        showPage()

        compose.onNodeWithText("Ask AI").assertDoesNotExist()
        compose.onNodeWithContentDescription("Share this page").assertExists()
    }

    @Test
    fun onePhotoIsSharedAlone() {
        runBlocking { pages.addPage(Memory(DAY, photos = listOf(keep(testPhoto(1))))) }

        val share = share()

        assertEquals(Intent.ACTION_SEND to "image/jpeg", share.action to share.type)
        assertEquals("image/jpeg", context.contentResolver.getType(IntentCompat.getParcelableExtra(share, Intent.EXTRA_STREAM, Uri::class.java)!!))
        assertFalse(share.hasExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun aPageWithoutPhotosIsSharedAsText() {
        runBlocking { pages.addPage(Memory(DAY, note = "Only words")) }

        val share = share()

        assertEquals(Intent.ACTION_SEND to "text/plain", share.action to share.type)
        assertEquals("Only words", share.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(share.hasExtra(Intent.EXTRA_STREAM))
    }

    @Test
    fun aPageWithADamagedPhotoIsNotShared() {
        val photo = keep(testPhoto(1))
        runBlocking { pages.addPage(Memory(DAY, "River", photos = listOf(photo))) }
        diary.damage(photo)

        tapShare()

        compose.waitUntil("the message", 5_000) { compose.onAllNodesWithText("nothing was shared", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(starts.caught.isEmpty())
    }

    /** What the other app would get. */
    private fun share(): Intent {
        tapShare()
        compose.waitUntil("the share menu", 5_000) { starts.caught.isNotEmpty() }
        val menu = starts.caught.single()
        assertEquals(Intent.ACTION_CHOOSER, menu.action)
        return IntentCompat.getParcelableExtra(menu, Intent.EXTRA_INTENT, Intent::class.java)!!
    }

    private fun tapShare() {
        showPage()
        compose.onNodeWithContentDescription("Share this page").performScrollTo().performClick()
    }

    private fun showPage() {
        compose.setContent {
            starts.Around { DiaryTheme { Book(pages, diary.lock, TestCheck(), diary.backup) } }
        }
        compose.waitUntil("the page", 5_000) { compose.onAllNodesWithContentDescription("Share this page").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private fun keep(photo: ByteArray): MediaFile = runBlocking { pages.keep(pages.photos.add(photo.inputStream())) }

    private fun photoWithPlace(): ByteArray {
        val file = File(context.cacheDir, "with-place.jpg").apply { writeBytes(testPhoto(1, 400, 300)) }
        ExifInterface(file).run {
            setLatLong(23.18, 79.98)
            saveAttributes()
        }
        return file.readBytes().also { file.delete() }
    }
}

/** Keeps what the app wants to open, instead of opening it. */
class CaughtStarts(private val refuse: Exception? = null) {
    val caught = mutableListOf<Intent>()

    @Composable
    fun Around(content: @Composable () -> Unit) {
        val activity = LocalContext.current
        val catching = remember(activity) {
            object : ContextWrapper(activity) {
                override fun startActivity(intent: Intent) {
                    refuse?.let { throw it }
                    caught += intent
                }
            }
        }
        CompositionLocalProvider(LocalContext provides catching, content)
    }
}
