package com.palnote.diary.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.palnote.diary.R

private val Handwriting = FontFamily(Font(R.font.kalam_regular))
private val Plain = FontFamily(
    Font(R.font.mukta_regular, FontWeight.Normal),
    Font(R.font.mukta_semibold, FontWeight.SemiBold),
)

/** Lines are high enough for the marks above and below Hindi letters. */
private fun style(font: FontFamily, size: TextUnit, weight: FontWeight = FontWeight.Normal) =
    TextStyle(
        fontFamily = font,
        fontSize = size,
        fontWeight = weight,
        lineHeight = 1.6.em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )

/** For the owner's name on the cover. */
val CoverName = style(FontFamily(Font(R.font.tiro_devanagari_hindi_italic)), 32.sp)

val DiaryTypography = Typography(
    displaySmall = style(Handwriting, 44.sp),
    headlineMedium = style(Handwriting, 30.sp),
    headlineSmall = style(Handwriting, 22.sp),
    titleMedium = style(Plain, 17.sp, FontWeight.SemiBold),
    bodyLarge = style(Plain, 17.sp),
    labelLarge = style(Plain, 16.sp, FontWeight.SemiBold),
    labelMedium = style(Plain, 13.sp, FontWeight.SemiBold),
)
