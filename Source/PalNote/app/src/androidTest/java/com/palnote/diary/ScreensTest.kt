package com.palnote.diary

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.ai.AnswerDraft
import com.palnote.diary.ai.AnswerScreen
import com.palnote.diary.ai.LockedSharedScreen
import com.palnote.diary.ai.SharedActions
import com.palnote.diary.ai.SharedItem
import com.palnote.diary.ai.SharedScreen
import com.palnote.diary.backup.ChosenFile
import com.palnote.diary.backup.ExportScreen
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.Crop
import com.palnote.diary.data.Gender
import com.palnote.diary.data.Memory
import com.palnote.diary.data.Owner
import com.palnote.diary.lock.ClosedDiary
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.owner.WelcomeScreen
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.settings.ENGLISH
import com.palnote.diary.settings.HINDI
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import com.palnote.diary.ui.LocalDiaryColors
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Shows every screen in both languages, light and dark, at normal and 200% text size. */
@RunWith(AndroidJUnit4::class)
class ScreensTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @get:Rule
    val screen = ActivityScenarioRule(ComponentActivity::class.java)

    private data class Version(val language: String, val dark: Boolean, val textSize: Float) {
        val name get() = "$language-${if (dark) "dark" else "light"}-${(textSize * 100).toInt()}"
    }

    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(appContext)

    /** False for a photo that is still being read. */
    private val isPicture = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image)
    private var version = Version(ENGLISH, dark = false, textSize = 1f)

    @Before
    fun openDiary() = diary.start()

    @After
    fun deleteDiary() {
        diary.delete()
        appContext.deleteSharedPreferences("${diary.lockName}-locked")
    }

    @Test
    fun everyScreenOfAnEmptyDiary() = inEveryVersion {
        for (tab in IndexTab.entries) checkTab(tab, "Empty")
        compose.onNode(hasText(text(R.string.write)) and hasClickAction()).performClick()
        waitFor(R.string.text_only)
        saveScreenshot("${version.name}-Write-menu", compose.onNode(isDialog()))
        compose.onNode(hasText(text(R.string.text_only)) and hasClickAction()).performClick()
        waitFor(R.string.write_something)
        check("New-page")
        tapDescription(R.string.back)
        waitFor(R.string.write)
    }

    @Test
    fun everyScreenWithMemories() {
        diary.time = System.currentTimeMillis()
        runBlocking { addMemories() }
        inEveryVersion { checkDiaryWithMemories() }
    }

    private suspend fun addMemories() {
        val pages = diary.pages
        val wide = pages.keep(pages.photos.add(testPhoto(1, 1200, 800).inputStream()))
        val tall = pages.keep(pages.photos.add(testPhoto(3, 800, 1200).inputStream()))
        val note = "नदी के किनारे हम सब बैठे थे। The water was cold and the children did not want to go home.\n\nहिन्दी और English दोनों।"
        val owner = pages.keep(pages.photos.add(testPhoto(4, 600, 600).inputStream()))
        pages.saveOwner(Owner("माँ की राधिका", LocalDate.of(1980, 5, 4), Gender.Female, owner.id))
        val old = pages.publish(pages.startDraft(Memory(LocalDate.of(2025, 1, 5), "Old page")))
        val river = pages.publish(pages.startDraft(Memory(LocalDate.of(2026, 9, 28), "माँ के साथ नदी पर", note, "परिवार", listOf("नदी", "Summer trip"), listOf(wide, tall), mapOf(tall.id to Crop(0.1f, 0.1f, 0.9f, 0.6f)))))
        val asked = pages.ask(river, wide.id, "यह कौन सी नदी है?", "ChatGPT")
        pages.saveAnswer(river, asked, "यह नर्मदा नदी है।", CaptureMethod.Paste)
        pages.ask(river, tall.id, "How old is this bridge?", "Gemini")
        pages.tearOut(pages.publish(pages.startDraft(Memory(LocalDate.of(2026, 10, 2), "", note))))
        check(old.isNotEmpty())
    }

    private fun checkDiaryWithMemories() {
        waitForPage(2)
        waitForPhotos(2)
        val (first, second) = compose.onAllNodes(hasContentDescription(text(R.string.photo)) and isPicture, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        assertTrue("two photos side by side", first.center.x < second.left && first.center.y in second.top..second.bottom)
        check("Page")
        checkSlider()
        checkTear()

        checkAskAi()

        tapDescription(R.string.more)
        waitFor(R.string.edit)
        saveScreenshot("${version.name}-More", compose.onNode(isPopup()))
        compose.onNode(hasText(text(R.string.ask_ai)) and hasAnyAncestor(isPopup())).assertDoesNotExist()
        compose.onNode(hasText(text(R.string.edit)) and hasClickAction()).performClick()
        waitFor(R.string.use_as_cover)
        waitForPhotos(2)
        check("Editor")
        compose.onAllNodesWithText(text(R.string.crop)).onLast().performScrollTo().performClick()
        waitFor(R.string.crop_title)
        waitForPhotos(1)
        check("Crop", hasTabs = false)
        compose.onNodeWithText(text(R.string.done)).performClick()
        waitFor(R.string.use_as_cover)
        compose.onNodeWithContentDescription(text(R.string.note_hint)).performScrollTo()
        check("Editor-end")
        compose.onNode(hasText(text(R.string.tags)) and hasClickAction()).performClick()
        waitFor(R.string.cancel)
        saveScreenshot("${version.name}-Tags", compose.onNode(isDialog()))
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.onNode(hasText(text(R.string.date)) and hasClickAction()).performClick()
        compose.onNode(isDialog()).assertExists()
        saveScreenshot("${version.name}-Date", compose.onNode(isDialog()))
        compose.onNode(hasText(text(R.string.done)) and hasAnyAncestor(isDialog())).performClick()
        tapDescription(R.string.back)

        waitFor(R.string.draft_title)
        waitForPhotos(2)
        check("Draft")
        compose.onNode(hasText(text(R.string.discard)) and hasClickAction()).performClick()
        waitFor(R.string.draft_text)
        saveScreenshot("${version.name}-Discard", compose.onNode(isDialog()))
        compose.onNode(hasText(text(R.string.discard)) and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text(R.string.draft_title)).fetchSemanticsNodes().isEmpty() }

        checkContents()

        checkSearch()
        checkTab(IndexTab.Settings, "Used")
        compose.onNodeWithText(text(R.string.torn_out_pages)).performScrollTo().performClick()
        waitFor(R.string.restore)
        check("Torn-out")
        tapDescription(R.string.back)
        compose.onNodeWithText(text(R.string.export_and_import)).performScrollTo().performClick()
        waitFor(R.string.import_button)
        check("Export")
        tapDescription(R.string.back)
        compose.onNodeWithText(text(R.string.privacy)).performScrollTo().performClick()
        check("Privacy")
        compose.onNodeWithText(text(R.string.privacy_policy)).performClick()
        waitFor(R.string.privacy_policy)
        check("Privacy-policy")
        tapDescription(R.string.back)
        tapDescription(R.string.back)
        compose.onNodeWithText(text(R.string.diary_lock)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.on)).performScrollTo().performClick()
        waitFor(R.string.lock_immediately)
        check("Lock")
        compose.onNodeWithText(text(R.string.off)).performScrollTo().performClick()
        tapDescription(R.string.back)
        compose.waitUntil("the owner", 5_000) { compose.onAllNodesWithText("माँ की राधिका").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("माँ की राधिका").performScrollTo().performClick()
        waitFor(R.string.gender)
        check("Owner")
        compose.onNodeWithText(text(R.string.not_said)).performScrollTo()
        check("Owner-end")
        tapDescription(R.string.back)
        waitFor(R.string.settings)
        compose.onNode(hasText(text(IndexTab.Diary.label)) and isSelectable()).performClick()
    }

    @Test
    fun coverAndWelcome() {
        val wasWelcomed = isWelcomed(appContext)
        inEveryVersion {
            setWelcomed(appContext, false)
            show { Diary(diary.pages, diary.lock, TestCheck(), diary.backup) }
            check("Cover", hasTabs = false)
            compose.onNodeWithText(text(R.string.open_diary)).performClick()
            waitFor(R.string.next)
            check("Welcome", hasTabs = false)
            compose.onNodeWithText(text(R.string.next)).performClick()
            waitFor(R.string.gender)
            check("Welcome-owner", hasTabs = false)
            compose.onNodeWithText(text(R.string.skip)).performClick()
            waitFor(R.string.lock_later)
            check("Welcome-lock", hasTabs = false)
            compose.onNodeWithText(text(R.string.skip)).performClick()
            waitFor(R.string.set_up_backup)
            check("Welcome-backup", hasTabs = false)

            show { WelcomeScreen(diary.pages, DiaryLock(appContext, "${diary.lockName}-locked", isOnAtFirst = true), TestCheck(), onDone = {}) }
            compose.onNodeWithText(text(R.string.open_diary)).performScrollTo().performClick()
            repeat(2) {
                waitFor(R.string.next)
                compose.onNodeWithText(text(R.string.next)).performClick()
            }
            waitFor(R.string.lock_is_on)
            check("Welcome-lock-on", hasTabs = false)

            show { ClosedDiary("राजेश Chaturvedi", DiaryLock(appContext, "${diary.lockName}-locked", isOnAtFirst = true), TestCheck(answer = false), onOpen = {}) }
            check("Locked", hasTabs = false)
        }
        setWelcomed(appContext, wasWelcomed)
    }

    private fun checkAskAi() {
        compose.onNode(hasText(text(R.string.ai_answer)) and hasClickAction()).performScrollTo().performClick()
        compose.onAllNodesWithText(text(R.string.remove_photo)).onLast().performScrollTo()
        check("Answers")
        compose.onNode(hasText(text(R.string.ai_answer)) and hasClickAction()).performScrollTo().performClick()
        val button = compose.onNodeWithText(text(R.string.ask_ai)).performScrollTo().fetchSemanticsNode().boundsInRoot
        val date = compose.onNode(hasContentDescription("2026", substring = true)).fetchSemanticsNode().boundsInRoot
        assertTrue("the date beside Ask AI", date.right <= button.left && date.center.y in button.top..button.bottom)
        check("Page-end")
        compose.onNodeWithText(text(R.string.ask_ai)).performClick()
        waitFor(R.string.choose_photo)
        compose.onNodeWithContentDescription(text(R.string.your_question)).performTextInput("यह कौन सी नदी है? Which river is this?")
        check("Ask", hasTabs = false)
        compose.onNodeWithText(text(R.string.next)).performClick()
        waitFor(R.string.check_before_sending)
        compose.waitForIdle()
        check("Ask-check", hasTabs = false)
        compose.onNodeWithText(text(R.string.cancel)).performScrollTo()
        check("Ask-check-end", hasTabs = false)
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        waitForPhotos(2)
    }

    @Test
    fun answersAndSharedItems() {
        val question = "Which river is this, and how old is the bridge?"
        val long = "This is the Narmada at Bhedaghat. The bridge was built long ago. ".repeat(5).trim()
        val pageId = runBlocking { diary.pages.addPage(Memory(LocalDate.of(2026, 9, 28), "River")) }
        val answerId = runBlocking { diary.pages.ask(pageId, photo().id, question, "ChatGPT") }
        inEveryVersion {
            show { Page { AnswerScreen(AnswerDraft(pageId, answerId, long, CaptureMethod.Paste), diary.pages, {}, {}) } }
            waitFor(R.string.keep_first_lines)
            check("Answer", hasTabs = false)
            val actions = SharedActions({}, {}, {}, {})
            show { Page { SharedScreen(SharedItem("Shared words", emptyList()), false, diary.pages, PhotoReader(diary.pages.photos), actions) } }
            waitFor(R.string.answer_to, question)
            check("Shared", hasTabs = false)
            compose.onNodeWithText(text(R.string.on_existing_page)).performScrollTo().performClick()
            compose.waitUntil("the pages", 5_000) { compose.onAllNodesWithText("River").fetchSemanticsNodes().isNotEmpty() }
            check("Choose-page", hasTabs = false)
            tapDescription(R.string.go_to_date)
            saveScreenshot("${version.name}-Go-to-date", compose.onNode(isDialog()))
            show { Page { LockedSharedScreen(SharedItem("Shared words", emptyList()), diary.pages, {}, {}) } }
            check("Shared-locked", hasTabs = false)
        }
    }

    @Test
    fun bringingADiaryBack() {
        runBlocking {
            addMemories()
            diary.pages.saveOwner(Owner("राजेश"))
        }
        val target = ByteArrayOutputStream()
        val file = ChosenFile({ target }, { target.toByteArray().inputStream() })
        inEveryVersion {
            runBlocking { diary.pages.saveOwner(Owner("राजेश")) }
            target.reset()
            compose.runOnUiThread { diary.backup.exportTo(file) }
            show { Page { ExportScreen(diary.backup, {}) } }
            waitFor(R.string.export_done)
            check("Export-done", hasTabs = false)
            compose.onNodeWithText(text(R.string.ok)).performClick()
            runBlocking { diary.pages.saveOwner(Owner("Radha")) }
            compose.runOnUiThread { diary.backup.importFrom(file) }
            waitFor(R.string.which_owner)
            check("Import-choice", hasTabs = false)
            compose.onNodeWithText(text(R.string.cancel)).performScrollTo()
            check("Import-choice-end", hasTabs = false)
            compose.onNodeWithText(text(R.string.cancel)).performClick()
            compose.runOnUiThread { diary.backup.importFrom(ChosenFile({ target }, { "no diary".toByteArray().inputStream() })) }
            waitFor(R.string.did_not_work)
            check("Import-failed", hasTabs = false)
            compose.onNodeWithText(text(R.string.ok)).performClick()
        }
    }

    @Test
    fun googleDrive() {
        diary.time = System.currentTimeMillis()
        runBlocking {
            diary.pages.addPage(Memory(LocalDate.of(2026, 12, 1), "River"))
            diary.time += 8 * 24 * 60 * 60 * 1000L
        }
        inEveryVersion {
            diary.status.forget()
            show { Book(diary.pages, diary.lock, TestCheck(), diary.backup) }
            waitFor(R.string.reminder_title)
            check("Reminder")
            compose.onNodeWithText(text(R.string.back_up_now)).performClick()
            waitFor(R.string.connect_drive)
            check("Drive", hasTabs = false)
            compose.onNodeWithText(text(R.string.connect_drive)).performClick()
            waitFor(R.string.not_backed_up)
            check("Drive-connected", hasTabs = false)
            compose.onNodeWithText(text(R.string.back_up_now)).performClick()
            waitFor(R.string.ok)
            compose.onNodeWithText(text(R.string.ok)).performClick()
            waitFor(R.string.backed_up)
            check("Drive-safe", hasTabs = false)
            compose.onNodeWithText(text(R.string.disconnect_text)).performScrollTo()
            check("Drive-safe-end", hasTabs = false)
            compose.onAllNodesWithText(text(R.string.on)).onFirst().performScrollTo().performClick()
            waitFor(R.string.key_is_kept)
            check("Recovery-key", hasTabs = false)
            tapDescription(R.string.back)
            waitFor(R.string.restore_my_diary)
            compose.onNodeWithText(text(R.string.restore_my_diary)).performScrollTo().performClick()
            waitFor(R.string.choose_backup)
            check("Drive-choose", hasTabs = false)
            tapDescription(R.string.back)
        }
    }

    private fun photo() = runBlocking { diary.pages.run { keep(photos.add(testPhoto(6).inputStream())) } }

    @Composable
    private fun Page(content: @Composable () -> Unit) =
        Box(Modifier.background(LocalDiaryColors.current.cover).padding(top = 8.dp, end = 10.dp)) { content() }

    private fun checkContents() {
        compose.onNode(hasText(text(IndexTab.Contents.label)) and isSelectable()).performClick()
        compose.waitUntil("the pages", 5_000) { compose.onAllNodesWithText("Old page").fetchSemanticsNodes().isNotEmpty() }
        check("Used-Contents")
        tapDescription(R.string.search_hint)
        waitFor(R.string.search_help)
        check("Search-typing")
        compose.onNode(hasText(text(IndexTab.Contents.label)) and isSelectable()).performClick()
        compose.waitUntil("the pages", 5_000) { compose.onAllNodesWithText("Old page").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("माँ", substring = true).performClick()
        waitForPage(2)
    }

    private fun waitForPage(number: Int) = compose.waitUntil("page $number", 5_000) { compose.onAllNodes(isAtPage(number)).fetchSemanticsNodes().isNotEmpty() }

    private fun isAtPage(number: Int) = hasStateDescription(text(R.string.page_number, number, 2))

    @OptIn(ExperimentalTestApi::class)
    private fun checkSlider() {
        compose.onNode(isAtPage(2)).performTouchInput {
            down(centerRight - Offset(12f, 0f))
            repeat(8) { moveBy(Offset(-width / 8f, 0f), delayMillis = 40) }
        }
        compose.waitUntil("the title on the card", 5_000) { compose.onAllNodesWithText("Old page").fetchSemanticsNodes().isNotEmpty() }
        // The first page at the left end, and the page that would open above the pointer.
        compose.onAllNodesWithText("1").assertCountEquals(2)
        compose.onAllNodesWithText("2").assertCountEquals(1)
        check("Slider")
        compose.onNode(isAtPage(2)).performTouchInput { up() }
        waitForPage(1)
        compose.onNode(isAtPage(1)).performCustomAccessibilityActionWithLabel(text(R.string.next_page))
        waitForPage(2)
        waitForPhotos(2)
    }

    private fun checkTear() {
        tapDescription(R.string.more)
        waitFor(R.string.delete)
        compose.onNode(hasText(text(R.string.delete)) and hasAnyAncestor(isPopup())).performClick()
        waitFor(R.string.page_torn_out)
        // One page is left, and it needs no slider.
        compose.waitUntil("the page is gone", 5_000) { compose.onAllNodes(isAtPage(2)).fetchSemanticsNodes().isEmpty() }
        check("Torn")
        compose.onNodeWithText(text(R.string.undo)).performClick()
        waitForPage(2)
        waitForPhotos(2)
    }

    private fun checkSearch() {
        compose.onNode(hasText(text(IndexTab.Search.label)) and isSelectable()).performClick()
        waitFor(R.string.category)
        check("Used-Search")
        compose.onNodeWithContentDescription(text(R.string.search_hint)).performTextInput("हिंदी cold")
        compose.onNode(hasText(text(R.string.category)) and hasClickAction()).performClick()
        saveScreenshot("${version.name}-Choose-category", compose.onNode(isDialog()))
        compose.onNodeWithText("परिवार").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("परिवार", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        check("Search-results")
    }

    private fun inEveryVersion(check: () -> Unit) {
        for (language in listOf(ENGLISH, HINDI)) for (dark in listOf(false, true)) for (textSize in listOf(1f, 2f)) {
            version = Version(language, dark, textSize)
            show { Book(diary.pages, diary.lock, TestCheck(), diary.backup) }
            check()
        }
    }

    private fun show(content: @Composable () -> Unit) {
        screen.scenario.onActivity { it.setContentView(asChosen(it, content)) }
        compose.waitForIdle()
    }

    /** The [content] as it looks on a phone with the settings of [version]. */
    private fun asChosen(activity: ComponentActivity, content: @Composable () -> Unit): ComposeView {
        val night = if (version.dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val configuration = Configuration(activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(version.language))
            uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or night
            fontScale = version.textSize
        }
        val context = ContextThemeWrapper(activity, activity.theme).apply { applyOverrideConfiguration(configuration) }
        return ComposeView(context).apply { setContent { DiaryTheme(content) } }
    }

    private fun checkTab(tab: IndexTab, name: String) {
        compose.onNode(hasText(text(tab.label)) and isSelectable()).performClick()
        if (tab == IndexTab.Diary) waitFor(R.string.add_first_memory)
        check("$name-$tab")
        if (tab == IndexTab.Settings) {
            compose.onNodeWithText(text(R.string.feedback)).performScrollTo()
            saveScreenshot("${version.name}-$name-$tab-end")
        }
    }

    private fun check(name: String, hasTabs: Boolean = true) {
        saveScreenshot("${version.name}-$name")
        checkEverythingCanBeReadAndTapped("${version.name}-$name", hasTabs)
    }

    private fun tapDescription(id: Int) = compose.onNodeWithContentDescription(text(id)).performClick()

    private fun waitFor(id: Int, vararg values: Any) = compose.waitUntil(text(id, *values), 5_000) {
        compose.onAllNodesWithText(text(id, *values)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForPhotos(count: Int) = compose.waitUntil("$count photos", 10_000) {
        compose.onAllNodes(hasContentDescription(text(R.string.photo)) and isPicture, useUnmergedTree = true).fetchSemanticsNodes().size == count
    }

    private fun checkEverythingCanBeReadAndTapped(screen: String, hasTabs: Boolean) {
        val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        assertTrue(screen, texts.fetchSemanticsNodes().size > if (hasTabs) IndexTab.entries.size else 0)
        repeat(texts.fetchSemanticsNodes().size) { assertNotCutOff(screen, texts[it]) }

        val buttons = compose.onAllNodes(hasClickAction())
        repeat(buttons.fetchSemanticsNodes().size) {
            buttons[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val words = buttons[it].fetchSemanticsNode().config.run {
                getOrElseNullable(SemanticsProperties.Text) { null }.orEmpty() +
                    getOrElseNullable(SemanticsProperties.ContentDescription) { null }.orEmpty()
            }
            assertFalse("$screen: a button without words", words.isEmpty())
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
        assertTrue("$screen: a word of \"$text\" is broken", lines.drop(1).all { text[result.getLineStart(it) - 1].isWhitespace() })
    }

    private fun saveScreenshot(name: String, node: SemanticsNodeInteraction = compose.onRoot()) =
        savePicture(name, node.captureToImage().asAndroidBitmap())

    private fun text(id: Int, vararg values: Any): String {
        val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(version.language)) }
        return appContext.createConfigurationContext(configuration).getString(id, *values)
    }
}
