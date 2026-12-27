package com.palnote.diary.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.R

private const val DISABLED = 0.45f

@Composable
fun RaisedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) = ButtonContent(
    text,
    icon,
    LocalDiaryColors.current.ink,
    modifier.alpha(if (enabled) 1f else DISABLED).raised().clip(ButtonShape).clickable(enabled, role = Role.Button, onClick = onClick),
)

/** The one main action of a screen. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = LocalDiaryColors.current
    ButtonContent(
        text,
        icon = null,
        colors.onPrimary,
        modifier
            .alpha(if (enabled) 1f else DISABLED)
            .background(colors.primary, ButtonShape)
            .clip(ButtonShape)
            .clickable(enabled, role = Role.Button, onClick = onClick),
    )
}

/** The clasp of the strap on the cover. */
@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDiaryColors.current
    ButtonContent(
        text,
        icon = null,
        colors.onGold,
        modifier
            .fillMaxWidth()
            .background(colors.gold, ButtonShape)
            .clip(ButtonShape)
            .clickable(role = Role.Button, onClick = onClick),
    )
}

/** One of several choices. A selected one is pressed in and has a tick, or another [icon]. */
@Composable
fun ChoiceButton(
    text: String,
    selected: Boolean,
    role: Role,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_tick,
) {
    val colors = LocalDiaryColors.current
    ButtonContent(
        text,
        icon.takeIf { selected },
        if (selected) colors.primary else colors.ink,
        modifier
            .then(if (selected) Modifier.pressedIn() else Modifier.raised())
            .clip(ButtonShape)
            .selectable(selected, role = role, onClick = onChoose),
    )
}

@Composable
private fun ButtonContent(text: String, @DrawableRes icon: Int?, color: Color, modifier: Modifier) =
    Row(
        modifier.heightIn(min = 52.dp).widthIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(20.dp), tint = color)
        Text(
            text,
            Modifier.weight(1f, fill = false),
            color = color,
            // Next to an icon, words on two lines stay close to it.
            textAlign = if (icon == null) TextAlign.Center else TextAlign.Start,
            style = MaterialTheme.typography.labelLarge,
        )
    }

/** A button without words on the screen. [label] is read by TalkBack. */
@Composable
fun IconAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalDiaryColors.current.primary,
) = IconButton(onClick, modifier.size(48.dp)) { Icon(painterResource(icon), label, tint = color) }

/** A question or message. [dismiss] is the second button, which closes it unless [onSecond] says otherwise. */
@Composable
fun PaperDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String? = stringResource(R.string.cancel),
    onSecond: () -> Unit = onDismiss,
    content: @Composable () -> Unit = { Text(text, style = MaterialTheme.typography.bodyLarge) },
) = AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { MainButton(confirm, onConfirm) },
    dismissButton = dismiss?.let { { TextButton(onSecond, Modifier.heightIn(min = 52.dp)) { Text(it, style = MaterialTheme.typography.labelLarge) } } },
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = { Column(Modifier.verticalScroll(rememberScrollState())) { content() } },
    containerColor = LocalDiaryColors.current.paper,
    titleContentColor = LocalDiaryColors.current.ink,
    textContentColor = LocalDiaryColors.current.ink,
)

/** A place to type, with a hint while it is empty. */
@Composable
fun PaperField(
    state: TextFieldState,
    hint: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = LocalDiaryColors.current
    BasicTextField(
        state,
        modifier.fillMaxWidth().semantics { contentDescription = hint },
        textStyle = style.copy(color = colors.pen),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
        cursorBrush = SolidColor(colors.primary),
        decorator = { field ->
            // The field is as wide as its place, because handwriting reaches over the end of a word.
            Box(contentAlignment = Alignment.CenterStart) {
                if (state.text.isEmpty()) Text(hint, color = colors.quiet, style = style)
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { field() }
            }
        },
    )
}
