package com.palnote.diary.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.data.Answer
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.MainButton
import com.palnote.diary.ui.PaperDialog
import com.palnote.diary.ui.RaisedButton
import com.palnote.diary.ui.currentLocale
import com.palnote.diary.ui.raised
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val Clip = Color(0xFF9A8F8A)

/** A folded paper slip, clipped below the note. A tap opens or folds it. */
@Composable
fun AnswerSlip(answer: Answer, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = LocalDiaryColors.current
    var isOpen by rememberSaveable(answer.id) { mutableStateOf(false) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (isOpen) R.string.slip_open else R.string.slip_folded)
    Column(Modifier.clipped()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isOpen = !isOpen }
                .semantics { stateDescription = state }
                .heightIn(min = 48.dp),
            Arrangement.spacedBy(8.dp),
            Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ai_answer), color = colors.primary, style = MaterialTheme.typography.titleMedium)
                Text(
                    answer.question.ifEmpty { answer.text.orEmpty() },
                    maxLines = if (isOpen) Int.MAX_VALUE else 2,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Icon(painterResource(R.drawable.ic_next), null, Modifier.size(20.dp).rotate(if (isOpen) -90f else 90f), tint = colors.quiet)
        }
        if (isOpen) {
            if (answer.question.isNotEmpty()) {
                SelectionContainer {
                    Text(answer.text.orEmpty(), Modifier.fillMaxWidth().padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(
                listOfNotNull(dateOf(answer), answer.provider).joinToString(" · ") + "\n" + stringResource(R.string.ai_mistakes),
                Modifier.padding(vertical = 8.dp),
                color = colors.quiet,
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(Modifier.padding(4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp)) {
                RaisedButton(stringResource(R.string.edit), onEdit, icon = R.drawable.ic_write)
                RaisedButton(stringResource(R.string.remove_photo), { isAsking = true }, icon = R.drawable.ic_close)
            }
        }
    }
    if (isAsking) {
        PaperDialog(
            title = stringResource(R.string.delete_answer_title),
            text = stringResource(R.string.delete_permanently_text),
            onDismiss = { isAsking = false },
            confirm = stringResource(R.string.delete),
            onConfirm = {
                isAsking = false
                onDelete()
            },
        )
    }
}

@Composable
private fun dateOf(answer: Answer) =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(currentLocale())
        .format(Instant.ofEpochMilli(answer.askedAt).atZone(ZoneId.systemDefault()))

/** A question that was sent. पलNote cannot see the other app, so the user brings the answer back. */
@Composable
fun QuestionSlip(question: Answer, onPaste: () -> Unit, onDelete: () -> Unit) = Column(Modifier.clipped(), Arrangement.spacedBy(10.dp)) {
    Text(stringResource(R.string.you_asked), color = LocalDiaryColors.current.primary, style = MaterialTheme.typography.titleMedium)
    Text(question.question, style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(R.string.bring_answer), color = LocalDiaryColors.current.quiet, style = MaterialTheme.typography.bodyLarge)
    FlowRow(Modifier.padding(4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp)) {
        MainButton(stringResource(R.string.paste_answer), onPaste)
        RaisedButton(stringResource(R.string.remove_photo), onDelete, icon = R.drawable.ic_close)
    }
}

/** Slip paper with a paper clip at its top. */
@Composable
private fun Modifier.clipped(): Modifier {
    val paper = LocalDiaryColors.current.slip
    return padding(4.dp, 18.dp, 4.dp, 4.dp)
        .fillMaxWidth()
        .raised()
        .background(paper, ButtonShape)
        .drawWithContent {
            drawContent()
            val width = 11.dp.toPx()
            val left = size.width - 44.dp.toPx()
            for ((top, length, inset) in listOf(Triple(-9f, 34f, 0f), Triple(-4f, 23f, 2.5f))) {
                drawRoundRect(
                    Clip,
                    Offset(left + inset.dp.toPx(), top.dp.toPx()),
                    Size(width - 2 * inset.dp.toPx(), length.dp.toPx()),
                    CornerRadius(width / 2),
                    Stroke(1.8.dp.toPx()),
                )
            }
        }
        .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 10.dp)
}
