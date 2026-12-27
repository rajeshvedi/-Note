package com.palnote.diary.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The named colours of section 12 of the UI requirements. */
@Immutable
data class DiaryColors(
    val paper: Color,
    val slip: Color,
    val darkShadow: Color,
    val lightShadow: Color,
    val ink: Color,
    val pen: Color,
    val quiet: Color,
    val primary: Color,
    val onPrimary: Color,
    val error: Color,
    val writingLine: Color,
    val cover: Color,
    val gold: Color,
    val onGold: Color,
    val highlighter: Color,
    val onHighlighter: Color,
    val diaryTab: Color,
    val contentsTab: Color,
    val searchTab: Color,
    val settingsTab: Color,
)

val LightColors = DiaryColors(
    paper = Color(0xFFF1E9DA),
    slip = Color(0xFFF8F2E6),
    darkShadow = Color(0xFFCDC1AC),
    lightShadow = Color(0xFFFFFDF7),
    ink = Color(0xFF3A2C33),
    pen = Color(0xFF25356F),
    quiet = Color(0xFF66555A),
    primary = Color(0xFF6A2C54),
    onPrimary = Color(0xFFFFF6E8),
    error = Color(0xFFA1261C),
    writingLine = Color(0xFFD3C7B4),
    cover = Color(0xFF54273F),
    gold = Color(0xFFE3BF7C),
    onGold = Color(0xFF3A1929),
    highlighter = Color(0xFFF7D667),
    onHighlighter = Color(0xFF3A2C33),
    diaryTab = Color(0xFFEBC3AE),
    contentsTab = Color(0xFFE6C79F),
    searchTab = Color(0xFFC5D3C4),
    settingsTab = Color(0xFFDCC2D2),
)

val DarkColors = DiaryColors(
    paper = Color(0xFF2E2724),
    slip = Color(0xFF38302C),
    darkShadow = Color(0xFF1A1513),
    lightShadow = Color(0xFF423934),
    ink = Color(0xFFF3E9DA),
    pen = Color(0xFFCFDAFF),
    quiet = Color(0xFFC9B9AB),
    primary = Color(0xFFEDB9D3),
    onPrimary = Color(0xFF3B1229),
    error = Color(0xFFFFB4A6),
    writingLine = Color(0xFF4A403A),
    cover = Color(0xFF371A2A),
    gold = Color(0xFFE3BF7C),
    onGold = Color(0xFF3A1929),
    highlighter = Color(0xFFE9C45A),
    onHighlighter = Color(0xFF2E2724),
    diaryTab = Color(0xFF5E3A33),
    contentsTab = Color(0xFF5A4430),
    searchTab = Color(0xFF3B4A3F),
    settingsTab = Color(0xFF533A4B),
)

val LocalDiaryColors = staticCompositionLocalOf { LightColors }
