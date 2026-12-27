package com.palnote.diary.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palnote.diary.R

enum class IndexTab(@StringRes val label: Int, @DrawableRes val icon: Int, val color: (DiaryColors) -> Color) {
    Diary(R.string.diary, R.drawable.ic_diary, DiaryColors::diaryTab),
    Contents(R.string.contents, R.drawable.ic_contents, DiaryColors::contentsTab),
    Search(R.string.search, R.drawable.ic_search, DiaryColors::searchTab),
    Settings(R.string.settings, R.drawable.ic_settings, DiaryColors::settingsTab),
}

private val TabShape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
private val PageShade = Color(0xFF462D19).copy(alpha = 0.45f)

/** Paper tabs below the page. The open one has the colour of the page and joins it. */
@Composable
fun IndexTabs(open: IndexTab, onOpen: (IndexTab) -> Unit, modifier: Modifier = Modifier) =
    Row(
        modifier.fillMaxWidth().padding(start = 6.dp, end = 14.dp, bottom = 8.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IndexTab.entries.forEach { tab -> PaperTab(tab, tab == open) { onOpen(tab) } }
    }

@Composable
private fun RowScope.PaperTab(tab: IndexTab, isOpen: Boolean, onOpen: () -> Unit) {
    val colors = LocalDiaryColors.current
    val textColor = if (isOpen) colors.primary else colors.ink
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = if (isOpen) 72.dp else 62.dp)
            .background(if (isOpen) colors.paper else tab.color(colors), TabShape)
            .then(if (isOpen) Modifier else Modifier.underPage())
            .clip(TabShape)
            .selectable(isOpen, role = Role.Tab, onClick = onOpen)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(tab.icon), null, Modifier.size(22.dp), tint = textColor)
        // Large text shrinks to the width of the tab instead of being cut off.
        BasicText(
            stringResource(tab.label),
            style = MaterialTheme.typography.labelMedium.copy(color = textColor),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
        )
    }
}

/** The shade of the page that lies over a closed tab. */
private fun Modifier.underPage() =
    innerShadow(RoundedCornerShape(0.dp), Shadow(7.dp, PageShade, spread = (-4).dp, offset = DpOffset(0.dp, 7.dp)))
