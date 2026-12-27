package com.palnote.diary.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.palnote.diary.BuildConfig
import com.palnote.diary.R
import com.palnote.diary.backup.DiaryBackup
import com.palnote.diary.backup.rememberNeedsBackup
import com.palnote.diary.data.PageStore
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.media.PhotoReader
import com.palnote.diary.owner.OwnerPhoto
import com.palnote.diary.ui.BookPage
import com.palnote.diary.ui.ChoiceButton
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.PageTitle
import com.palnote.diary.ui.PaperDialog

/** The pages that Settings opens. */
enum class SettingsPage { Owner, Lock, Backup, Export, TornOut, Privacy }

@Composable
fun SettingsScreen(
    pages: PageStore,
    reader: PhotoReader,
    lock: DiaryLock,
    backup: DiaryBackup,
    onOpen: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) = BookPage(modifier) {
    val context = LocalContext.current
    val isHindi = LocalConfiguration.current.locales[0].language == HINDI
    val isDark = isSystemInDarkTheme()

    PageTitle(stringResource(R.string.settings))
    OwnerRow(pages, reader) { onOpen(SettingsPage.Owner) }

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

    SettingLink(R.string.diary_lock, R.drawable.ic_lock, stringResource(if (lock.isOn) R.string.on else R.string.off)) { onOpen(SettingsPage.Lock) }
    val needsBackup = rememberNeedsBackup(backup)
    SettingLink(R.string.backup_and_restore, R.drawable.ic_cloud, stringResource(R.string.not_backed_up).takeIf { needsBackup }, isUrgent = needsBackup) {
        onOpen(SettingsPage.Backup)
    }
    SettingLink(R.string.export_and_import, R.drawable.ic_file) { onOpen(SettingsPage.Export) }
    SettingLink(R.string.torn_out_pages, R.drawable.ic_torn_out) { onOpen(SettingsPage.TornOut) }
    SettingLink(R.string.privacy, R.drawable.ic_privacy) { onOpen(SettingsPage.Privacy) }

    About()
}

/** Who made the app, and how to reach them. */
@Composable
private fun About() {
    val context = LocalContext.current
    val colors = LocalDiaryColors.current
    var hasNoMailApp by rememberSaveable { mutableStateOf(false) }
    val write = { hasNoMailApp = !writeFeedback(context) }

    SettingTitle(R.string.about, R.drawable.ic_about, Modifier.padding(top = 16.dp))
    Column(Modifier.padding(start = 37.dp)) {
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), color = colors.quiet, style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.developer, DEVELOPER), color = colors.quiet, style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.clickable(role = Role.Button, onClick = write).heightIn(min = 48.dp), Alignment.CenterStart) {
            Text(DEVELOPER_MAIL, color = colors.primary, textDecoration = TextDecoration.Underline, style = MaterialTheme.typography.bodyLarge)
        }
    }
    SettingLink(R.string.feedback, R.drawable.ic_feedback, onOpen = write)
    if (hasNoMailApp) {
        PaperDialog(
            title = stringResource(R.string.no_mail_app),
            text = stringResource(R.string.no_mail_app_text, DEVELOPER_MAIL),
            onDismiss = { hasNoMailApp = false },
            confirm = stringResource(R.string.ok),
            onConfirm = { hasNoMailApp = false },
            dismiss = null,
        )
    }
}

/** The owner's photo and name, which open the page "This diary belongs to". */
@Composable
private fun OwnerRow(pages: PageStore, reader: PhotoReader, onOpen: () -> Unit) {
    val owner by remember(pages) { pages.owner() }.collectAsState(null)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 20.dp).clickable(role = Role.Button, onClick = onOpen).heightIn(min = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OwnerPhoto(owner?.photoId, pages, reader, 56.dp)
        Text(
            owner?.let { it.name ?: stringResource(R.string.belongs_to) }.orEmpty(),
            Modifier.weight(1f),
            color = LocalDiaryColors.current.pen,
            style = MaterialTheme.typography.headlineSmall,
        )
        OpenSign()
    }
}

@Composable
private fun SettingLink(@StringRes text: Int, @DrawableRes icon: Int, value: String? = null, isUrgent: Boolean = false, onOpen: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingTitle(text, icon, Modifier.weight(1f))
        if (isUrgent) Box(Modifier.size(10.dp).background(LocalDiaryColors.current.error, CircleShape))
        if (value != null) Text(value, color = LocalDiaryColors.current.quiet, style = MaterialTheme.typography.labelLarge)
        OpenSign()
    }

@Composable
private fun OpenSign() = Icon(painterResource(R.drawable.ic_next), null, Modifier.size(20.dp), tint = LocalDiaryColors.current.quiet)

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
fun Choices(choices: @Composable RowScope.() -> Unit) =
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
fun RowScope.Choice(@StringRes text: Int, selected: Boolean, onChoose: () -> Unit) =
    ChoiceButton(stringResource(text), selected, Role.RadioButton, onChoose, Modifier.weight(1f).fillMaxHeight())
