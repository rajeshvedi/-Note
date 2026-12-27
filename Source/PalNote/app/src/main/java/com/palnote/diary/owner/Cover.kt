package com.palnote.diary.owner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.ui.CoverName
import com.palnote.diary.ui.GoldButton
import com.palnote.diary.ui.LocalDiaryColors

private const val OPENING_MS = 700
private const val WIDE_OPEN = -100f
private val SpineWidth = 30.dp
private val PanelShape = RoundedCornerShape(18.dp)

/** The front of the closed diary, with a strap that opens it. [extra] stands between the name and the strap. */
@Composable
fun Cover(
    ownerName: String?,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable ColumnScope.() -> Unit = {},
) = BoxWithConstraints(modifier.fillMaxSize().leather().safeDrawingPadding()) {
    val height = maxHeight
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .heightIn(min = height)
            .fillMaxWidth()
            .padding(start = SpineWidth + 26.dp, end = 26.dp, top = 40.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(LocalDiaryColors.current.cover, PanelShape)
                .innerShadow(PanelShape, Shadow(8.dp, Color.Black.copy(alpha = 0.45f), offset = DpOffset(3.dp, 3.dp)))
                .innerShadow(PanelShape, Shadow(6.dp, Color.White.copy(alpha = 0.10f), offset = DpOffset(-2.dp, -2.dp)))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Image(painterResource(R.drawable.cover_logo), stringResource(R.string.app_name), Modifier.widthIn(max = 230.dp))
            if (!ownerName.isNullOrBlank()) {
                Text(ownerName, color = LocalDiaryColors.current.gold, textAlign = TextAlign.Center, style = CoverName)
            }
        }
        extra()
        GoldButton(action, onAction)
    }
}

/** The spine on the left, a stitched edge, and a strap across the lower part. */
@Composable
private fun Modifier.leather(): Modifier {
    val colors = LocalDiaryColors.current
    return background(colors.cover).drawBehind {
        val spine = SpineWidth.toPx()
        drawRect(Color.Black.copy(alpha = 0.22f), size = Size(spine, size.height))
        drawRect(
            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), startX = spine, endX = spine + 12.dp.toPx()),
            Offset(spine, 0f),
            Size(12.dp.toPx(), size.height),
        )
        val inset = 12.dp.toPx()
        drawRoundRect(
            colors.gold.copy(alpha = 0.55f),
            Offset(spine + inset, inset),
            Size(size.width - spine - 2 * inset, size.height - 2 * inset),
            CornerRadius(16.dp.toPx()),
            Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
        )
    }
}

/** Shows [cover] while [isClosed]. Then it swings open to [inside]. Without animations it is gone at once. */
@Composable
fun OpeningCover(isClosed: Boolean, cover: @Composable () -> Unit, inside: @Composable () -> Unit) {
    val opened = remember { Animatable(if (isClosed) 0f else 1f) }
    LaunchedEffect(isClosed) {
        if (isClosed) opened.snapTo(0f) else opened.animateTo(1f, tween(OPENING_MS))
    }
    Box(Modifier.fillMaxSize()) {
        // Nothing of the inside exists while the diary is closed.
        if (!isClosed) inside()
        if (isClosed || opened.value < 1f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = if (isClosed) 0f else WIDE_OPEN * opened.value
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        cameraDistance = 16 * density
                    }
                    // A tap on the cover does not go through it.
                    .pointerInput(Unit) {},
            ) {
                cover()
            }
        }
    }
}
