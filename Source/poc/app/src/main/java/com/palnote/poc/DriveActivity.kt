package com.palnote.poc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread
import org.json.JSONException

private const val ASK_APPROVAL = 1
private const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

/** One plain screen for the Google Drive backup test. */
class DriveActivity : Activity() {

    private val testDiary = TestDiary()
    private val diary by lazy { File(filesDir, "diary") }
    private val buttons = mutableListOf<Button>()
    private lateinit var approval: TextView
    private lateinit var status: TextView

    /** What to do with the access token once Google has given it. */
    private var afterApproval: ((token: String) -> String)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        approval = TextView(this).apply { text = "Google approval: not checked yet" }
        status = TextView(this).apply {
            text = "Start with button 1"
            textSize = 18f
            setTextIsSelectable(true)
        }
        val padding = (16 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            addView(status)
            addView(approval)
            addView(button("1. Connect Google Drive") { withDrive { connect(it) } })
            addView(button("2. Make the test diary") { work { makeDiary() } })
            addView(button("3. Back up") { withDrive { backUp(it) } })
            addView(button("4. Restore") { withDrive { restore(it) } })
            addView(button("5. Compare") { work { compare() } })
            addView(button("Disconnect") { withDrive { disconnect(it) } })
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
        buttons += this
    }

    private fun connect(token: String): String {
        val backup = driveBackup(token).newestBackup()
        return if (backup == null) "Connected. No finished backup in Drive." else "Connected. A backup was found in Drive."
    }

    private fun makeDiary(): String {
        testDiary.make(diary)
        return "Test diary made. " + compare()
    }

    private fun backUp(token: String): String {
        if (!diary.exists()) return "There is no diary on this phone. Tap button 2 first."
        val uploads = driveBackup(token).backUp { done, total -> show("Backing up: $done of $total") }
        return if (uploads == 0) "Everything was already backed up." else "Backup finished. Files uploaded now: $uploads"
    }

    private fun restore(token: String): String {
        val driveBackup = driveBackup(token)
        val backup = driveBackup.newestBackup() ?: return "No finished backup in Drive."
        driveBackup.restore(backup) { done, total -> show("Restoring: $done of $total") }
        return "Restore finished. " + compare()
    }

    private fun compare(): String {
        val match = testDiary.compare(diary)
        val complete = match == TestDiary.Match(testDiary.pageCount, testDiary.imageCount)
        return (if (complete) "Everything matches: " else "NOT complete: ") +
            "${match.pages} of ${testDiary.pageCount} pages, ${match.images} of ${testDiary.imageCount} pictures."
    }

    private fun disconnect(token: String): String {
        val connection = URL("https://oauth2.googleapis.com/revoke").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.outputStream.use { it.write("token=${URLEncoder.encode(token, "UTF-8")}".toByteArray()) }
            if (connection.responseCode != 200) throw IOException("Google answered ${connection.responseCode}")
        } finally {
            connection.disconnect()
        }
        forget(token)
        return "Disconnected. The backup stays in Google Drive."
    }

    private fun driveBackup(token: String) =
        DriveBackup(GoogleDriveFolder(token), diary, File(filesDir, "temporary"))

    /** Gets an access token, asking the user only when Google requires it, and then runs [task]. */
    private fun withDrive(task: (token: String) -> String) {
        setBusy(true)
        status.text = "Contacting Google..."
        afterApproval = task
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE))).build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    approval.text = "Google approval: Google asked for it now"
                    startIntentSenderForResult(result.pendingIntent!!.intentSender, ASK_APPROVAL, null, 0, 0, 0)
                } else {
                    approval.text = "Google approval: still valid, not asked again"
                    runWithToken(result)
                }
            }
            .addOnFailureListener { finish("Could not connect: ${it.message}") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != ASK_APPROVAL) return
        try {
            runWithToken(Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data))
        } catch (e: ApiException) {
            finish("Not connected: ${e.message}")
        }
    }

    private fun runWithToken(result: AuthorizationResult) {
        val task = afterApproval ?: return finish("Please tap the button again.")
        val token = result.accessToken ?: return finish("Google gave no access. Please try again.")
        afterApproval = null
        work {
            try {
                task(token)
            } catch (e: GoogleDriveException) {
                // Google keeps handing out a token that it no longer accepts until the app reports it.
                if (e.status == 401) forget(token)
                throw e
            }
        }
    }

    private fun forget(token: String) {
        Identity.getAuthorizationClient(this).clearToken(ClearTokenRequest.builder().setToken(token).build())
    }

    private fun work(task: () -> String) {
        setBusy(true)
        status.text = "Working..."
        thread {
            val message = try {
                task()
            } catch (e: IOException) {
                "Stopped: ${e.message ?: e.javaClass.simpleName}. Tap the button again."
            } catch (e: JSONException) {
                "Stopped: Google sent an answer that could not be read. Tap the button again."
            }
            runOnUiThread { finish(message) }
        }
    }

    private fun show(message: String) = runOnUiThread { status.text = message }

    private fun finish(message: String) {
        status.text = message
        setBusy(false)
    }

    private fun setBusy(busy: Boolean) = buttons.forEach { it.isEnabled = !busy }
}
