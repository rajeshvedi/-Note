package com.palnote.diary

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.settings.ENGLISH
import com.palnote.diary.settings.HINDI
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import java.io.File
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Shows every screen in both languages, light and dark, at normal and 200% text size. */
@RunWith(AndroidJUnit4::class)
class ScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Version(val language: String, val dark: Boolean, val textSize: Float) {
        val name get() = "$language-${if (dark) "dark" else "light"}-${(textSize * 100).toInt()}"
    }

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    private var version by mutableStateOf(Version(ENGLISH, dark = false, textSize = 1f))

    @Test
    fun everyScreenInEveryVersion() {
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocale(Locale.forLanguageTag(version.language))
                val night = if (version.dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or night
            }
            CompositionLocalProvider(
                LocalConfiguration provides configuration,
                LocalContext provides LocalContext.current.createConfigurationContext(configuration),
                LocalDensity provides Density(LocalDensity.current.density, version.textSize),
            ) {
                key(version) { DiaryTheme { Book() } }
            }
        }

        for (language in listOf(ENGLISH, HINDI)) for (dark in listOf(false, true)) for (textSize in listOf(1f, 2f)) {
            version = Version(language, dark, textSize)
            for (tab in IndexTab.entries) checkScreen(tab)
        }
    }

    private fun checkScreen(tab: IndexTab) {
        compose.onNode(hasText(text(tab.label)) and isSelectable() and hasClickAction()).performClick()
        checkEverythingCanBeReadAndTapped("${version.name}-$tab")
        saveScreenshot("${version.name}-$tab")
        if (tab == IndexTab.Settings) {
            compose.onNodeWithText(text(R.string.version, BuildConfig.VERSION_NAME)).performScrollTo()
            saveScreenshot("${version.name}-$tab-end")
        }
    }

    private fun checkEverythingCanBeReadAndTapped(screen: String) {
        val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        assertTrue(screen, texts.fetchSemanticsNodes().size > IndexTab.entries.size)
        repeat(texts.fetchSemanticsNodes().size) { assertNotCutOff(screen, texts[it]) }

        val buttons = compose.onAllNodes(hasClickAction())
        repeat(buttons.fetchSemanticsNodes().size) {
            buttons[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val words = buttons[it].fetchSemanticsNode().config.getOrElseNullable(SemanticsProperties.Text) { null }
            assertFalse("$screen: a button without words", words.isNullOrEmpty())
        }
    }

    private fun assertNotCutOff(screen: String, node: SemanticsNodeInteraction) {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val result = results.single()
        val text = result.layoutInput.text.text
        val lines = 0 until result.lineCount
        // One pixel of tolerance, because sizes on the screen are rounded.
        assertTrue("$screen: \"$text\" is cut off below", result.multiParagraph.height <= result.size.height + 1)
        assertTrue("$screen: \"$text\" is cut off at the side", result.multiParagraph.getLineWidth(lines.last) <= result.size.width + 1)
        assertTrue("$screen: a word of \"$text\" is broken", lines.drop(1).all { text[result.getLineStart(it) - 1] == ' ' })
    }

    private fun saveScreenshot(name: String) {
        val folder = File(appContext.getExternalFilesDir(null), "screens").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun text(id: Int, vararg values: Any): String {
        val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(version.language)) }
        return appContext.createConfigurationContext(configuration).getString(id, *values)
    }
}
