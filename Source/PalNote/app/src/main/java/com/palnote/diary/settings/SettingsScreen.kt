package com.palnote.diary.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.palnote.diary.BuildConfig
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ButtonShape
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.pressedIn
import com.palnote.diary.ui.raised

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) = BookPage(modifier) {
    val context = LocalContext.current
    val isHindi = LocalConfiguration.current.locales[0].language == HINDI
    val isDark = isSystemInDarkTheme()

    PageTitle(stringResource(R.string.settings))

    SettingTitle(R.string.language, R.drawable.ic_language)
    Choices {
        Choice(R.string.english, !isHindi) { setLanguage(ENGLISH) }
        Choice(R.string.hindi, isHindi) { setLanguage(HINDI) }
    }

    SettingTitle(R.string.appearance, R.drawable.ic_appearance)
    Choices {
        Choice(R.string.light_mode, !isDark) { setDarkMode(context, false) }
        Choice(R.string.dark_mode, isDark) { setDarkMode(context, true) }
    }

    SettingTitle(R.string.about, R.drawable.ic_about)
    Text(
        stringResource(R.string.version, BuildConfig.VERSION_NAME),
        Modifier.padding(start = 37.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = LocalDiaryColors.current.quiet,
    )
}

@Composable
private fun SettingTitle(@StringRes text: Int, @DrawableRes icon: Int) =
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), tint = LocalDiaryColors.current.primary)
        Text(stringResource(text), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    }

@Composable
private fun Choices(choices: @Composable RowScope.() -> Unit) =
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 24.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = choices,
    )

/** The selected choice is pressed in and has a tick. */
@Composable
private fun RowScope.Choice(@StringRes text: Int, selected: Boolean, onChoose: () -> Unit) {
    val colors = LocalDiaryColors.current
    val color = if (selected) colors.primary else colors.ink
    Row(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 52.dp)
            .then(if (selected) Modifier.pressedIn() else Modifier.raised())
            .clip(ButtonShape)
            .selectable(selected, role = Role.RadioButton, onClick = onChoose)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) Icon(painterResource(R.drawable.ic_tick), null, Modifier.size(18.dp), tint = color)
        Text(
            stringResource(text),
            Modifier.weight(1f, fill = false),
            color = color,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
