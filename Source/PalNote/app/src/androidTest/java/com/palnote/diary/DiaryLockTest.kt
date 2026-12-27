package com.palnote.diary

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.palnote.diary.data.Memory
import com.palnote.diary.data.Owner
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.lock.LockAfter
import com.palnote.diary.owner.isWelcomed
import com.palnote.diary.owner.setWelcomed
import com.palnote.diary.ui.DiaryTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiaryLockTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val diary = TestDiary(context)
    private val check = TestCheck()
    private val wasWelcomed = isWelcomed(context)
    private var time = 0L

    @Before
    fun openDiary() {
        diary.start()
        setWelcomed(context, true)
    }

    @After
    fun deleteDiary() {
        diary.delete()
        setWelcomed(context, wasWelcomed)
    }

    @Test
    fun itLocksAsSoonAsWasChosen() {
        val lock = lockThatIsOn()

        lock.leaveFor(1)
        assertTrue(lock.isLocked)

        for ((after, millis) in listOf(LockAfter.OneMinute to 60_000L, LockAfter.FiveMinutes to 300_000L)) {
            lock.open()
            lock.choose(after)
            lock.leaveFor(millis - 1)
            assertFalse("$after", lock.isLocked)
            lock.leaveFor(millis)
            assertTrue("$after", lock.isLocked)
        }
    }

    @Test
    fun aShortVisitToTheCameraDoesNotLock() {
        val lock = lockThatIsOn()
        lock.open()

        lock.expectVisit()
        lock.leaveFor(60_000)
        assertFalse(lock.isLocked)

        lock.expectVisit()
        lock.leaveFor(120_000)
        assertTrue("A long one does", lock.isLocked)

        lock.open()
        lock.leaveFor(1)
        assertTrue("The next time it is not a visit", lock.isLocked)
    }

    @Test
    fun itIsLockedAgainAfterTheAppWasClosed() {
        val lock = lockThatIsOn()
        lock.choose(LockAfter.FiveMinutes)

        val opened = DiaryLock(context, diary.lockName, isOnAtFirst = false) { time }

        assertTrue(opened.isLocked)
        assertTrue(opened.lockAfter == LockAfter.FiveMinutes)
    }

    @Test
    fun withoutTheOwnerItStaysAsItIs() = runBlocking {
        val lock = lockThatIsOn()
        lock.leaveFor(1)
        check.answer = false

        lock.unlock(check)
        assertTrue(lock.isLocked)
        lock.turn(on = false, check)
        assertTrue(lock.isOn)
    }

    @Test
    fun aDiaryWithoutLockIsNeverLocked() {
        val lock = DiaryLock(context, diary.lockName, isOnAtFirst = false) { time }

        lock.leaveFor(1_000_000)

        assertFalse(lock.isLocked)
    }

    @Test
    fun onlyTheCoverAndTheNameAreShownWhileLocked() {
        runBlocking {
            diary.pages.saveOwner(Owner("राजेश", LocalDate.of(1980, 5, 4)))
            diary.pages.publish(diary.pages.startDraft(Memory(LocalDate.now(), "Secret")))
        }
        val lock = lockThatIsOn()
        lock.leaveFor(1)
        check.answer = false
        val asked = check.asked
        compose.setContent { DiaryTheme { Diary(diary.pages, lock, check, diary.backup) } }

        waitForText("राजेश")
        waitForText("Open diary")
        for (hidden in listOf("Secret", "1980", "Diary", "Settings")) assertFalse(hidden, isShown(hidden))

        assertEquals("It asks only after the tap", 0, check.asked - asked)
        tapOpen()
        assertFalse(isShown("Secret"))
        assertEquals(1, check.asked - asked)

        check.answer = true
        tapOpen()
        waitForText("Secret")
    }

    @Test
    fun itIsTurnedOnAndOffInSettings() {
        val lock = DiaryLock(context, diary.lockName, isOnAtFirst = false) { time }
        compose.setContent { DiaryTheme { Diary(diary.pages, lock, check, diary.backup) } }
        tapOpen()
        waitForText("Settings")
        compose.onNodeWithText("Settings").performClick()
        waitForText("Diary lock")
        compose.onNodeWithText("Diary lock").performScrollTo().performClick()

        waitForText("On")
        compose.onNodeWithText("On").performClick()
        waitForText("Immediately")
        compose.onNodeWithText("Immediately").assertIsSelected()
        assertTrue(lock.isOn)

        check.answer = false
        compose.onNodeWithText("Off").performClick()
        compose.waitForIdle()
        assertTrue(lock.isOn)
    }

    @Test
    fun aPhoneWithoutScreenLockIsExplained() {
        check.possible = false
        val lock = DiaryLock(context, diary.lockName, isOnAtFirst = false) { time }
        compose.setContent { DiaryTheme { Diary(diary.pages, lock, check, diary.backup) } }
        tapOpen()
        waitForText("Settings")
        compose.onNodeWithText("Settings").performClick()
        waitForText("Diary lock")
        compose.onNodeWithText("Diary lock").performScrollTo().performClick()
        waitForText("On")
        compose.onNodeWithText("On").performClick()

        waitForText("Your phone has no screen lock")
        assertFalse(lock.isOn)
    }

    @Test
    fun aNewDiaryIsLockedFromTheStartAndCanBeOpenedForGood() {
        val lock = DiaryLock(context, diary.lockName, isOnAtFirst = true) { time }
        assertTrue(lock.isOn)
        assertTrue(lock.isLocked)
        lock.openNew()
        assertFalse(lock.isLocked)
        lock.leaveFor(1)
        assertTrue(lock.isLocked)

        lock.open()
        runBlocking { lock.turn(on = false, check) }

        assertFalse(DiaryLock(context, diary.lockName, isOnAtFirst = true) { time }.isLocked)
    }

    @Test
    fun theCoverIsShownEvenWithoutTheLock() {
        runBlocking { diary.pages.publish(diary.pages.startDraft(Memory(LocalDate.now(), "Trip"))) }
        compose.setContent { DiaryTheme { Diary(diary.pages, diary.lock, check, diary.backup) } }
        waitForText("Open diary")
        assertFalse(isShown("Trip"))

        tapOpen()

        waitForText("Trip")
        assertEquals(0, check.asked)
    }

    private fun tapOpen() {
        waitForText("Open diary")
        compose.onNodeWithText("Open diary").performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun lockThatIsOn() = DiaryLock(context, diary.lockName, isOnAtFirst = false) { time }.also { runBlocking { it.turn(on = true, check) } }

    private fun DiaryLock.open() = runBlocking { unlock(check) }

    private fun DiaryLock.leaveFor(millis: Long) {
        left()
        time += millis
        returned()
    }

    private fun isShown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(text: String) = compose.waitUntil(text, 5_000) { isShown(text) }
}
