package com.palnote.poc

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import kotlin.concurrent.thread

private const val PICK_PHOTO = 1
private const val COPY_NAME = "copy_name"

/** One plain screen for the AI handoff test: choose a photo, ask, send, and show what comes back. */
class MainActivity : Activity() {

    private lateinit var photo: ImageView
    private lateinit var photoStatus: TextView
    private lateinit var question: EditText
    private lateinit var copyQuestion: CheckBox
    private lateinit var sendButton: Button
    private lateinit var answer: TextView

    private var cleanCopy: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()

        savedInstanceState?.getString(COPY_NAME)
            ?.let { File(cleanCopyFolder(this), it) }
            ?.takeIf { it.exists() }
            ?.let { showCopy(it) }
        if (savedInstanceState == null) showSharedAnswer(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        showSharedAnswer(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        cleanCopy?.let { outState.putString(COPY_NAME, it.name) }
    }

    private fun buildScreen() {
        photoStatus = TextView(this).apply { text = "No photo chosen" }
        photo = ImageView(this).apply {
            adjustViewBounds = true
            maxHeight = dp(240)
        }
        // The ids let Android keep the typed question and the answer when the screen is recreated.
        question = EditText(this).apply {
            id = android.R.id.edit
            hint = "Your question"
        }
        copyQuestion = CheckBox(this).apply {
            id = android.R.id.checkbox
            text = "Also copy the question, to paste it in the AI app"
        }
        sendButton = button("2. Send the photo and question") { send() }.apply { isEnabled = false }
        answer = TextView(this).apply {
            id = android.R.id.text1
            text = "No answer yet"
            freezesText = true
            setTextIsSelectable(true)
        }

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(button("1. Choose a photo") { choosePhoto() })
            addView(photoStatus)
            addView(photo)
            addView(question)
            addView(copyQuestion)
            addView(sendButton)
            addView(button("3. Paste the answer") { pasteAnswer() })
            addView(answer)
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
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun choosePhoto() {
        val picker = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(MediaStore.ACTION_PICK_IMAGES)
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(picker.setType("image/*"), PICK_PHOTO)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val original = data?.data
        if (requestCode == PICK_PHOTO && resultCode == RESULT_OK && original != null) prepareCopy(original)
    }

    private fun prepareCopy(original: Uri) {
        cleanCopy = null
        sendButton.isEnabled = false
        photo.setImageDrawable(null)
        photoStatus.text = "Preparing a copy without location data..."
        thread {
            val result = runCatching { makeCleanCopy(applicationContext, original) }
            runOnUiThread {
                result.onSuccess { showCopy(it) }
                    .onFailure { photoStatus.text = "This photo could not be prepared: ${it.message}" }
            }
        }
    }

    /** Shows the exact file that will be sent. */
    private fun showCopy(copy: File) {
        cleanCopy = copy
        photo.setImageBitmap(BitmapFactory.decodeFile(copy.path, BitmapFactory.Options().apply { inSampleSize = 4 }))
        val hasLocation = ExifInterface(copy.path).getLatLong(FloatArray(2))
        photoStatus.text = "This copy will be sent: ${copy.length() / 1024} KB. " +
            if (hasLocation) "WARNING: it contains a location" else "It has no location data"
        sendButton.isEnabled = !hasLocation
    }

    private fun send() {
        val copy = cleanCopy ?: return
        val text = question.text.toString().trim()
        if (text.isEmpty()) {
            question.error = "Type a question first"
            return
        }
        if (copyQuestion.isChecked) clipboard().setPrimaryClip(ClipData.newPlainText("Question", text))

        val uri = CleanCopyProvider.uriFor(copy)
        val share = Intent(Intent.ACTION_SEND)
            .setType("image/jpeg")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        share.clipData = ClipData.newRawUri(null, uri)
        startActivity(Intent.createChooser(share, "Send to an AI app"))
    }

    private fun showSharedAnswer(intent: Intent) {
        if (intent.action != Intent.ACTION_SEND) return
        showAnswer("Came back by share", intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
    }

    private fun pasteAnswer() {
        showAnswer("Came back by paste", clipboard().primaryClip?.getItemAt(0)?.coerceToText(this))
    }

    private fun showAnswer(how: String, text: CharSequence?) {
        answer.text = if (text.isNullOrBlank()) "$how, but it was empty" else "$how:\n\n$text"
    }

    private fun clipboard() = getSystemService(ClipboardManager::class.java)
}
