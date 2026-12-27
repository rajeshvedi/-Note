package com.palnote.diary

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.net.MailTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.ui.DiaryTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val ADDRESS = "Rajesh.Vedi@gmail.com"

@RunWith(AndroidJUnit4::class)
class FeedbackTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() = diary.delete()

    @Test
    fun feedbackAndTheAddressOpenAMailThatIsFilledIn() {
        val starts = CaughtStarts()
        showSettings(starts)
        compose.onNodeWithText("Developer: Rajesh Chaturvedi").performScrollTo().assertExists()

        compose.onNodeWithText("Feedback or a problem").performScrollTo().performClick()
        compose.onNodeWithText(ADDRESS).performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(2, starts.caught.size)
        for (start in starts.caught) {
            assertEquals("Only mail apps answer to this", Intent.ACTION_SENDTO, start.action)
            val mail = MailTo.parse(start.dataString!!)
            assertEquals(ADDRESS, mail.to)
            assertEquals("पलNote feedback", mail.subject)
            val lines = mail.body.orEmpty().lines()
            assertEquals("What do you like, or what went wrong?", lines.first())
            val last = lines.last()
            assertTrue(last, last.startsWith("पलNote ${BuildConfig.VERSION_NAME}, ") && Build.MODEL in last && last.endsWith("Android ${Build.VERSION.RELEASE}"))
        }
    }

    @Test
    fun withoutAMailAppTheAddressIsCopied() {
        showSettings(CaughtStarts(refuse = ActivityNotFoundException()))

        compose.onNodeWithText("Feedback or a problem").performScrollTo().performClick()

        compose.onNodeWithText("No mail app found").assertExists()
        compose.runOnUiThread {
            assertEquals(ADDRESS, context.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text)
        }
        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("No mail app found").assertDoesNotExist()
    }

    private fun showSettings(starts: CaughtStarts) {
        compose.setContent {
            starts.Around { DiaryTheme { Book(diary.pages, diary.lock, TestCheck(), diary.backup) } }
        }
        compose.onNode(hasText("Settings") and isSelectable()).performClick()
        compose.waitForIdle()
    }
}
