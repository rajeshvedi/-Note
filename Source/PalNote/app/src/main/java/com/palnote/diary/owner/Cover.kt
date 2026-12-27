package com.palnote.diary.owner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palnote.diary.R
import com.palnote.diary.ui.CoverName
import com.palnote.diary.ui.DiaryColors
import com.palnote.diary.ui.LocalDiaryColors
import kotlin.math.roundToInt

private const val OPENING_MS = 700
private const val WIDE_OPEN = -100f
private val SpineWidth = 46.dp
private val BoardShape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 4.dp)
private val PanelShape = RoundedCornerShape(14.dp)
private val StrapShape = RoundedCornerShape(topStart = 35.dp, bottomStart = 35.dp)
private val PanelHeight = 300.dp

// The places on the cover, as parts of its height.
private const val PANEL_TOP = 0.12f
private const val STRAP_TOP = 0.67f

/** The front of the closed diary, with the owner's name and a strap that opens it. The clasp shows whether it is locked. */
@Composable
fun Cover(ownerName: String?, onOpen: () -> Unit, modifier: Modifier = Modifier, isLocked: Boolean = false) {
    val colors = LocalDiaryColors.current
    Box(modifier.fillMaxSize().background(colors.cover).safeDrawingPadding().pagesBehind()) {
        BoxWithConstraints(Modifier.padding(end = 10.dp, bottom = 12.dp).fillMaxSize().leather()) {
            val height = maxHeight
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = height).fillMaxWidth()) {
                Panel(Modifier.padding(start = SpineWidth + 36.dp, top = height * PANEL_TOP, end = 44.dp))
                Spacer(Modifier.height((height * (STRAP_TOP - PANEL_TOP) - PanelHeight).coerceAtLeast(28.dp)))
                Strap(isLocked, onOpen, Modifier.align(Alignment.End))
                Box(
                    Modifier.fillMaxWidth().heightIn(min = (height * (1 - STRAP_TOP) - 70.dp).coerceAtLeast(110.dp)).padding(start = SpineWidth + 30.dp, end = 34.dp, bottom = 20.dp),
                    Alignment.Center,
                ) {
                    if (!ownerName.isNullOrBlank()) Text(ownerName, color = colors.gold, textAlign = TextAlign.Center, style = CoverName)
                }
            }
        }
    }
}

/** The logo, pressed into the leather. */
@Composable
private fun Panel(modifier: Modifier) {
    val colors = LocalDiaryColors.current
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = PanelHeight)
            .background(colors.cover, PanelShape)
            .innerShadow(PanelShape, Shadow(12.dp, colors.leatherShade, offset = DpOffset(5.dp, 5.dp)))
            .innerShadow(PanelShape, Shadow(12.dp, colors.leatherLight, offset = DpOffset(-5.dp, -5.dp)))
            .padding(horizontal = 14.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.cover_logo), stringResource(R.string.app_name), Modifier.widthIn(max = 220.dp))
        Text(stringResource(R.string.cover_motto), color = colors.gold, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Comes round from the back of the diary and closes it with a gold clasp. */
@Composable
private fun Strap(isLocked: Boolean, onOpen: () -> Unit, modifier: Modifier) {
    val colors = LocalDiaryColors.current
    Row(
        modifier
            .dropShadow(StrapShape, Shadow(12.dp, colors.leatherShade, offset = DpOffset(0.dp, 6.dp)))
            .dropShadow(StrapShape, Shadow(6.dp, colors.leatherLight, offset = DpOffset((-3).dp, (-2).dp)))
            .background(Brush.verticalGradient(0f to colors.leatherLight, 0.4f to colors.cover, 1f to colors.leatherShade), StrapShape)
            .clip(StrapShape)
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 70.dp)
            .widthIn(min = 236.dp, max = 300.dp)
            .padding(start = 12.dp, end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .dropShadow(CircleShape, Shadow(5.dp, colors.leatherShade, offset = DpOffset(2.dp, 3.dp)))
                .size(46.dp)
                .background(Brush.linearGradient(0f to ClaspLight, 0.45f to colors.gold, 1f to ClaspShade), CircleShape),
            Alignment.Center,
        ) {
            Icon(painterResource(if (isLocked) R.drawable.ic_lock else R.drawable.ic_diary), null, Modifier.size(24.dp), tint = colors.onGold)
        }
        Text(stringResource(R.string.open_diary), color = colors.gold, style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp))
    }
}

/** The edges of the pages at the right and below, with a ribbon between them. */
@Composable
private fun Modifier.pagesBehind(): Modifier {
    val colors = LocalDiaryColors.current
    return drawBehind {
        val line = 1.dp.toPx()
        val start = 6.dp.toPx()
        drawRoundRect(colors.paper, Offset(start, 8.dp.toPx()), Size(size.width - start, size.height - 8.dp.toPx()), CornerRadius(12.dp.toPx()))
        for (at in 1..3) {
            val x = size.width - at * 3 * line
            drawLine(colors.writingLine, Offset(x, 14.dp.toPx()), Offset(x, size.height), line)
            val y = size.height - at * 3 * line
            drawLine(colors.writingLine, Offset(start, y), Offset(size.width, y), line)
        }
        drawRect(Ribbon, Offset(size.width / 2, size.height - 14.dp.toPx()), Size(18.dp.toPx(), 14.dp.toPx()))
    }
}

/** Grained leather with a round spine, its bands, and a stitched edge. */
@Composable
private fun Modifier.leather(): Modifier {
    val colors = LocalDiaryColors.current
    return dropShadow(BoardShape, Shadow(10.dp, Color.Black.copy(alpha = 0.5f), offset = DpOffset(4.dp, 5.dp)))
        .background(colors.cover, BoardShape)
        .clip(BoardShape)
        .drawWithCache {
            val spine = SpineWidth.toPx()
            val round = Brush.horizontalGradient(
                0f to colors.leatherShade,
                0.45f to colors.leatherLight.copy(alpha = 0.53f),
                0.82f to colors.leatherShade.copy(alpha = 0.67f),
                0.92f to colors.leatherShade,
                1f to colors.leatherLight.copy(alpha = 0.4f),
                endX = spine,
            )
            val grain = grain(colors)
            val inset = 18.dp.toPx()
            val stitches = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
            onDrawBehind {
                drawRect(grain)
                drawRect(round, size = Size(spine, size.height))
                for (at in BANDS) {
                    val top = size.height * at
                    val band = Brush.verticalGradient(0f to colors.leatherLight, 0.45f to colors.cover, 1f to colors.leatherShade, startY = top, endY = top + 14.dp.toPx())
                    drawRect(band, Offset(0f, top), Size(42.dp.toPx(), 14.dp.toPx()))
                }
                drawRoundRect(
                    colors.gold.copy(alpha = 0.53f),
                    Offset(60.dp.toPx(), inset),
                    Size(size.width - 60.dp.toPx() - inset, size.height - 2 * inset),
                    CornerRadius(10.dp.toPx()),
                    stitches,
                )
            }
        }
}

private val BANDS = listOf(0.11f, 0.30f, 0.67f, 0.865f)
private val ClaspLight = Color(0xFFF7E2B4)
private val ClaspShade = Color(0xFFA47C3B)
private val Ribbon = Color(0xFFB23A48)

/** A small picture with a light and a dark dot that is repeated over the leather. */
private fun CacheDrawScope.grain(colors: DiaryColors): Brush {
    val side = 6.dp.toPx().roundToInt().coerceAtLeast(2)
    val tile = ImageBitmap(side, side)
    Canvas(tile).run {
        drawCircle(Offset(side * 0.17f, side * 0.17f), 1.dp.toPx() * 0.7f, Paint().apply { color = colors.leatherLight.copy(alpha = 0.4f) })
        drawCircle(Offset(side * 0.55f, side * 0.65f), 1.dp.toPx() * 0.8f, Paint().apply { color = colors.leatherShade.copy(alpha = 0.5f) })
    }
    return ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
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
