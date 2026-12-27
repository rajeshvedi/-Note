package com.palnote.diary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.settings.ENGLISH
import com.palnote.diary.settings.HINDI
import com.palnote.diary.settings.setDarkMode
import com.palnote.diary.settings.setLanguage
import com.palnote.diary.settings.startAppearance
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var app: ActivityScenario<MainActivity>
    private var taps = 0
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val wasWelcomed = isWelcomed(context)

    @Before
    fun openInEnglishAndLight() {
        assumeFalse("The diary lock is on, so the test cannot open the app", DiaryLock(context).isOn)
        setWelcomed(context, true)
        app = ActivityScenario.launch(MainActivity::class.java)
        app.onActivity {
            setLanguage(ENGLISH)
            setDarkMode(it, false)
        }
        waitFor(ENGLISH, dark = false)
    }

    @After
    fun backToEnglishAndLight() {
        openInEnglishAndLight()
        app.close()
        setWelcomed(context, wasWelcomed)
    }

    @Test
    fun hindiWithinThreeTapsAndBack() {
        tap("Settings")
        tap("हिन्दी")
        waitFor(HINDI, dark = false)

        assertTrue(taps <= 3)
        // The user stays on the same screen.
        compose.onNodeWithText("डार्क मोड").assertIsDisplayed()
        compose.onNodeWithText("हिन्दी").assertIsSelected()

        tap("English")
        waitFor(ENGLISH, dark = false)
        compose.onNodeWithText("Dark mode").assertIsDisplayed()
    }

    @Test
    fun darkModeWithinThreeTapsAndBack() {
        tap("Settings")
        tap("Dark mode")
        waitFor(ENGLISH, dark = true)

        assertTrue(taps <= 3)
        compose.onNodeWithText("Dark mode").assertIsSelected()

        tap("Light mode")
        waitFor(ENGLISH, dark = false)
    }

    @Test
    fun choicesStayAfterTheAppIsOpenedAgain() {
        tap("Settings")
        tap("हिन्दी")
        waitFor(HINDI, dark = false)
        tap("डार्क मोड")
        waitFor(HINDI, dark = true)

        app.close()
        startAppearance(InstrumentationRegistry.getInstrumentation().targetContext)
        app = ActivityScenario.launch(MainActivity::class.java)

        waitFor(HINDI, dark = true)
        compose.onNodeWithText("डायरी").assertIsSelected()
    }

    @Test
    fun backReturnsToTheDiary() {
        tap("Search")
        compose.onNode(hasText("Search") and isSelectable()).assertIsSelected()
        app.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Diary").assertIsSelected()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        taps++
    }

    private fun waitFor(language: String, dark: Boolean) =
        compose.waitUntil("$language, dark $dark", 10_000) { app.look() == (language to dark) }
}
