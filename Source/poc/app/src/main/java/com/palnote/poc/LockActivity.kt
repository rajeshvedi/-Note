package com.palnote.poc

import android.app.Activity
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Random
import kotlin.concurrent.thread
import kotlin.system.measureTimeMillis

private const val PAGE_COUNT = 10_000
private const val PHOTO_SIZE = 10 * 1024 * 1024
private val SEARCHES = listOf("हिंदी", "जिंदगी", "संबंध", "मां", "family", "पहाड़ नदी", "happy birthday", "Page 5000", "दल")

/** One plain screen for the lock and speed test. */
class LockActivity : Activity() {

    private val diary by lazy { SecureDiary(File(filesDir, "secure-diary")) }
    private lateinit var status: TextView
    private lateinit var unlockButton: Button
    private lateinit var content: LinearLayout
    private lateinit var speedButton: Button
    private lateinit var speed: TextView
    private lateinit var notes: TextView

    private var locked = true
    private var asking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        buildScreen()
    }

    override fun onStart() {
        super.onStart()
        if (locked && !asking) askToUnlock()
    }

    override fun onStop() {
        super.onStop()
        // The phone's own PIN screen also stops this one.
        if (!asking) lock()
    }

    private fun buildScreen() {
        status = TextView(this).apply { textSize = 18f }
        unlockButton = button("Unlock") { askToUnlock() }
        speedButton = button("Run the speed test") { runSpeedTest() }
        speed = TextView(this).apply { setTextIsSelectable(true) }
        notes = TextView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(speedButton)
            addView(speed)
            addView(notes)
        }
        val padding = (16 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            addView(status)
            addView(unlockButton)
            addView(content)
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
        lock()
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun lock() {
        locked = true
        status.text = "The diary is locked"
        unlockButton.visibility = View.VISIBLE
        content.visibility = View.GONE
    }

    private fun askToUnlock() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            status.text = "This lock test needs Android 11 or later"
            return
        }
        asking = true
        BiometricPrompt.Builder(this)
            .setTitle("Open the diary")
            .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
            .build()
            .authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    asking = false
                    unlock()
                }

                override fun onAuthenticationError(errorCode: Int, message: CharSequence) {
                    asking = false
                    status.text = "The diary is locked. $message"
                }
            })
    }

    private fun unlock() {
        locked = false
        status.text = "The diary is open"
        unlockButton.visibility = View.GONE
        content.visibility = View.VISIBLE
        showNewestNotes()
    }

    private fun showNewestNotes() {
        notes.text = if (diary.exists) {
            diary.open().use { db -> diary.newest(db, 5) }.joinToString("\n\n", "\nNewest notes:\n\n") { "${it.day}\n${it.note}" }
        } else {
            "No notes yet. Run the speed test to make them."
        }
    }

    private fun runSpeedTest() {
        speedButton.isEnabled = false
        speed.text = "Making $PAGE_COUNT pages. This can take a minute..."
        thread {
            val report = speedReport()
            runOnUiThread {
                speed.text = report
                speedButton.isEnabled = true
                showNewestNotes()
            }
        }
    }

    private fun speedReport(): String {
        val fill = measureTimeMillis { diary.fill(PAGE_COUNT) }
        var shown = 0
        // A new object also has to unlock its keys, as after starting the app.
        val list = measureTimeMillis {
            val restarted = SecureDiary(File(filesDir, "secure-diary"))
            restarted.open().use { shown = restarted.newest(it).size }
        }
        val searches = diary.open().use { db ->
            SEARCHES.map { words ->
                var found = 0
                val time = measureTimeMillis { found = diary.search(db, words).size }
                Triple(words, found, time)
            }
        }
        val photo = ByteArray(PHOTO_SIZE).also { Random(1).nextBytes(it) }
        var same = false
        val photoTime = measureTimeMillis {
            val file = diary.savePhoto(photo)
            same = diary.readPhoto(file).contentEquals(photo)
            file.delete()
        }
        val slowest = searches.maxOf { it.third }
        return buildString {
            appendLine("${verdict(list < 2000)}: list of $shown pages opened in $list ms (limit 2000)")
            appendLine("${verdict(slowest < 500)}: slowest search took $slowest ms (limit 500)")
            appendLine("${verdict(same)}: 10 MB photo locked and opened in $photoTime ms")
            appendLine("Made $PAGE_COUNT pages in $fill ms")
            searches.forEach { (words, found, time) -> appendLine("  $words: $found shown, $time ms") }
        }
    }

    private fun verdict(passed: Boolean) = if (passed) "PASS" else "FAIL"
}
