package com.palnote.diary.lock

import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import com.palnote.diary.R
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

private const val SHORT_VISIT_MS = 2 * 60_000L

enum class LockAfter(@StringRes val label: Int, val millis: Long) {
    Immediately(R.string.lock_immediately, 0),
    OneMinute(R.string.lock_after_1, 60_000),
    FiveMinutes(R.string.lock_after_5, 300_000),
}

private const val IS_ON = "isOn"
private const val LOCK_AFTER = "lockAfter"

/**
 * Whether the diary is locked. There is one for the whole app, so the diary is always locked again after the app
 * was closed. It is on until the user turns it off, if the phone has a screen lock: that is [isOnAtFirst]. [now] counts
 * from the start of the phone, because the user can change the clock.
 */
class DiaryLock(
    context: Context,
    name: String = "lock",
    private val isOnAtFirst: Boolean = context.getSystemService(KeyguardManager::class.java).isDeviceSecure,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {

    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    var isOn by mutableStateOf(preferences.getBoolean(IS_ON, isOnAtFirst))
        private set
    var lockAfter by mutableStateOf(LockAfter.entries[preferences.getInt(LOCK_AFTER, 0)])
        private set
    var isLocked by mutableStateOf(isOn)
        private set

    /** The phone's own question covers the app, which is not the same as leaving it. */
    private var isAsking = false
    private var leftAt: Long? = null
    private var isVisitExpected = false

    fun choose(after: LockAfter) {
        lockAfter = after
        preferences.edit { putInt(LOCK_AFTER, after.ordinal) }
    }

    /** The camera or gallery is opened from the diary, so a short visit there does not lock it. */
    fun expectVisit() {
        isVisitExpected = true
    }

    fun left() {
        if (isAsking) return
        leftAt = now()
        lockIfTimeIsUp()
    }

    fun returned() {
        lockIfTimeIsUp()
        leftAt = null
        isVisitExpected = false
    }

    suspend fun unlock(check: OwnerCheck) {
        if (ask(check, R.string.unlock_title)) isLocked = false
    }

    /** For a diary that was just begun. Its owner is still there. */
    fun openNew() {
        isLocked = false
    }

    /** Turning the lock on is also checked, so that nobody locks a diary that this phone cannot open. */
    suspend fun turn(on: Boolean, check: OwnerCheck) {
        if (!ask(check, if (on) R.string.lock_turn_on else R.string.lock_turn_off)) return
        isOn = on
        preferences.edit(commit = true) { putBoolean(IS_ON, on) }
    }

    /** Asks only when the diary is locked with the phone's screen lock. */
    suspend fun confirm(check: OwnerCheck, title: Int) = !isOn || ask(check, title)

    /** After the diary was deleted there is nothing left to lock. The next one starts like a new app. */
    fun forget() {
        isOn = isOnAtFirst
        isLocked = false
        lockAfter = LockAfter.Immediately
        preferences.edit(commit = true) { clear() }
    }

    private fun lockIfTimeIsUp() {
        val left = leftAt ?: return
        val allowed = if (isVisitExpected) maxOf(lockAfter.millis, SHORT_VISIT_MS) else lockAfter.millis
        if (isOn && now() - left >= allowed) isLocked = true
    }

    private suspend fun ask(check: OwnerCheck, title: Int): Boolean {
        isAsking = true
        return try {
            check.ask(title)
        } finally {
            isAsking = false
        }
    }
}

/** Asks the phone whether its owner is there. पलNote never sees a fingerprint, face, PIN or pattern. */
interface OwnerCheck {
    /** False when the phone has no screen lock. */
    fun isPossible(): Boolean

    suspend fun ask(@StringRes title: Int): Boolean
}

private const val ALLOWED = Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL

@Composable
fun rememberOwnerCheck(): OwnerCheck {
    val activity = LocalActivity.current as? FragmentActivity
    return remember(activity) { PhoneCheck(activity) }
}

private class PhoneCheck(private val activity: FragmentActivity?) : OwnerCheck {

    override fun isPossible() =
        activity != null && BiometricManager.from(activity).canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS

    override suspend fun ask(title: Int): Boolean {
        val activity = activity ?: return false
        return suspendCancellableCoroutine { answer ->
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = answer.resume(true)

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = answer.resume(false)
            }
            val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
            answer.invokeOnCancellation { prompt.cancelAuthentication() }
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(activity.getString(title))
                    .setAllowedAuthenticators(ALLOWED)
                    .build(),
            )
        }
    }
}
