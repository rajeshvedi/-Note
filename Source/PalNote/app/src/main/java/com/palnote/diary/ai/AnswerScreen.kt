package com.palnote.diary.ai

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Answer
import com.palnote.diary.data.CaptureMethod
import com.palnote.diary.data.PageStore
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PageHeading
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperField
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.pressedIn
import java.io.Serializable
import kotlinx.coroutines.launch

/** What the AI app is asked for. A longer answer is kept whole unless the user shortens it. */
const val SHORT_ANSWER = 160

/** An answer on its way to a page, or without [pageId] to a new one. Without [text] it is the saved answer [answerId], which the user changes. */
data class AnswerDraft(val pageId: String?, val answerId: String?, val text: String?, val method: CaptureMethod?) : Serializable

/** The user checks an answer, and may change it, before it is saved. */
@Composable
fun AnswerScreen(draft: AnswerDraft, pages: PageStore, onSaved: (pageId: String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val text = rememberTextFieldState(draft.text.orEmpty())
    var isFilled by rememberSaveable { mutableStateOf(draft.text != null) }
    val answer by produceState<Answer?>(null, draft) { value = draft.pageId?.let { pages.answers(it) }?.find { it.id == draft.answerId } }
    LaunchedEffect(answer) {
        val saved = answer?.text
        if (!isFilled && saved != null) {
            text.setTextAndPlaceCursorAtEnd(saved)
            isFilled = true
        }
    }
    BackHandler(onBack = onClose)

    BookPage(
        modifier.imePadding(),
        header = {
            PageHeading(onClose) {
                MainButton(
                    stringResource(R.string.save),
                    {
                        scope.launch {
                            onSaved(pages.saveAnswer(draft.pageId, draft.answerId, text.text.toString(), draft.method))
                        }
                    },
                    enabled = text.text.isNotBlank(),
                )
            }
        },
        footer = {
            if (draft.text != null) RaisedButton(stringResource(R.string.discard), onClose, Modifier.padding(4.dp, 10.dp).fillMaxWidth())
        },
    ) {
        PageTitle(stringResource(R.string.ai_answer))
        answer?.question?.takeIf { it.isNotEmpty() }?.let {
            Text(it, Modifier.padding(bottom = 12.dp), color = LocalDiaryColors.current.pen, style = MaterialTheme.typography.headlineSmall)
        }
        if (isOnlyLink(text.text)) Warning(stringResource(R.string.answer_is_link))
        Column(Modifier.padding(4.dp).fillMaxWidth().pressedIn().padding(14.dp)) {
            PaperField(
                text,
                stringResource(R.string.ai_answer),
                MaterialTheme.typography.bodyLarge,
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
            )
        }
        val length = text.text.trim().length
        if (length > SHORT_ANSWER) {
            Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
                Warning(stringResource(R.string.answer_is_long, length, SHORT_ANSWER))
                RaisedButton(
                    stringResource(R.string.keep_first_lines),
                    { text.setTextAndPlaceCursorAtEnd(shortened(text.text.toString())) },
                    Modifier.padding(4.dp),
                )
            }
        }
        Text(
            stringResource(R.string.ai_mistakes),
            Modifier.padding(top = 14.dp),
            color = LocalDiaryColors.current.quiet,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun Warning(text: String) =
    Text(
        text,
        Modifier.padding(bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        color = LocalDiaryColors.current.primary,
        style = MaterialTheme.typography.bodyLarge,
    )

private val SENTENCE_END = Regex("""[.!?।॥](?=\s|$)|\n""")

/** Whole sentences that fit in [limit], or else whole words. */
fun shortened(answer: String, limit: Int = SHORT_ANSWER): String {
    val text = answer.trim()
    if (text.length <= limit) return text
    val start = text.take(limit + 1)
    val sentences = SENTENCE_END.findAll(start).lastOrNull { it.range.last < limit }?.let { start.take(it.range.last + 1).trim() }
    if (!sentences.isNullOrEmpty()) return sentences
    val lastSpace = start.indexOfLast { it.isWhitespace() }
    // One long word, such as a link, is cut between whole characters.
    val end = if (lastSpace > 0) lastSpace else limit - if (start[limit - 1].isHighSurrogate()) 1 else 0
    return text.take(end).trim()
}

/** ChatGPT shares a link to the chat in place of the answer. */
fun isOnlyLink(text: CharSequence) = Regex("""\s*https?://\S+\s*""").matches(text)
