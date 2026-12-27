package com.palnote.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

val ButtonShape = RoundedCornerShape(14.dp)

/** Stands out from the paper: it can be tapped, or is a card. */
@Composable
fun Modifier.raised(shape: Shape = ButtonShape): Modifier {
    val colors = LocalDiaryColors.current
    return dropShadow(shape, Shadow(6.dp, colors.darkShadow, offset = DpOffset(3.dp, 3.dp)))
        .dropShadow(shape, Shadow(6.dp, colors.lightShadow, offset = DpOffset(-3.dp, -3.dp)))
        .background(colors.paper, shape)
}

/** Pressed into the paper: it is selected, or a place for content. */
@Composable
fun Modifier.pressedIn(): Modifier {
    val colors = LocalDiaryColors.current
    return background(colors.paper, ButtonShape)
        .innerShadow(ButtonShape, Shadow(5.dp, colors.darkShadow, offset = DpOffset(2.dp, 2.dp)))
        .innerShadow(ButtonShape, Shadow(6.dp, colors.lightShadow, offset = DpOffset(-3.dp, -3.dp)))
}
