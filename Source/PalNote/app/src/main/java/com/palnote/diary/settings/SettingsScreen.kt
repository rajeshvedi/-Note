package com.palnote.diary.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.palnote.diary.BuildConfig
import com.palnote.diary.R
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle

@Composable
fun SettingsScreen(onOpenTornOut: () -> Unit, modifier: Modifier = Modifier) = BookPage(modifier) {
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

    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenTornOut).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingTitle(R.string.torn_out_pages, R.drawable.ic_torn_out, Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_next), null, Modifier.size(20.dp), tint = LocalDiaryColors.current.quiet)
    }

    SettingTitle(R.string.about, R.drawable.ic_about, Modifier.padding(top = 16.dp))
    Text(
        stringResource(R.string.version, BuildConfig.VERSION_NAME),
        Modifier.padding(start = 37.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = LocalDiaryColors.current.quiet,
    )
}

@Composable
private fun SettingTitle(@StringRes text: Int, @DrawableRes icon: Int, modifier: Modifier = Modifier) =
    Row(
        modifier,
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

@Composable
private fun RowScope.Choice(@StringRes text: Int, selected: Boolean, onChoose: () -> Unit) =
    ChoiceButton(stringResource(text), selected, Role.RadioButton, onChoose, Modifier.weight(1f).fillMaxHeight())
