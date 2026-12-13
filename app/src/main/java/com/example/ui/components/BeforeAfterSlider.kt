package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.StudioGold
import kotlin.math.max
import kotlin.math.roundToInt

private class HorizontalFractionClipShape(private val fraction: Float) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val clamped = fraction.coerceIn(0f, 1f)
        return Outline.Rectangle(
            Rect(
                left = 0f,
                top = 0f,
                right = size.width * clamped,
                bottom = size.height,
            )
        )
    }
}

@Composable
fun BeforeAfterComparisonView(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    afterBadgeText: String,
    modifier: Modifier = Modifier,
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isZoomed by remember { mutableStateOf(false) }

    val beforeImage = remember(beforeBitmap) { beforeBitmap.asImageBitmap() }
    val afterImage = remember(afterBitmap) { afterBitmap.asImageBitmap() }

    val aspect = remember(beforeBitmap) {
        (beforeBitmap.width.toFloat() / max(1, beforeBitmap.height).toFloat()).coerceIn(0.55f, 1.85f)
    }

    val sliderSemanticsDesc = stringResource(R.string.slider_handle_desc)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianCanvas)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            .testTag("before_after_slider")
            .semantics { contentDescription = sliderSemanticsDesc }
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val zoomScale = if (isZoomed) 2.1f else 1f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(containerWidthPx) {
                    detectTapGestures(
                        onDoubleTap = { isZoomed = !isZoomed },
                        onTap = { offset ->
                            splitFraction = (offset.x / containerWidthPx).coerceIn(0.04f, 0.96f)
                        }
                    )
                }
                .pointerInput(containerWidthPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        splitFraction = (splitFraction + dragAmount.x / containerWidthPx)
                            .coerceIn(0.04f, 0.96f)
                    }
                }
        ) {
            // Base layer: Enhanced "AFTER" image (right side)
            Image(
                bitmap = afterImage,
                contentDescription = stringResource(R.string.after_label),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )

            // Top clipped layer: Original "BEFORE" image (left side up to splitFraction)
            Image(
                bitmap = beforeImage,
                contentDescription = stringResource(R.string.before_label),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(HorizontalFractionClipShape(splitFraction))
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )

            // Precision vertical divider line
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * splitFraction
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.25f),
                            LuminousCyan,
                            Color.White,
                            LuminousCyan,
                            Color.White.copy(alpha = 0.25f),
                        )
                    ),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.5.dp.toPx(),
                )
            }

            // Central draggable circular knob
            val handleSize = 48.dp
            val handleSizePx = with(density) { handleSize.toPx() }
            val handleX = (containerWidthPx * splitFraction - handleSizePx / 2f)
                .roundToInt()
                .coerceIn(0, max(0, (containerWidthPx - handleSizePx).roundToInt()))

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .offset { IntOffset(handleX, 0) },
                contentAlignment = Alignment.CenterStart,
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianElevated.copy(alpha = 0.94f),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(handleSize)
                        .border(1.5.dp, LuminousCyan, CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = sliderSemanticsDesc,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // BEFORE & AFTER corner tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (splitFraction > 0.16f) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianCanvas.copy(alpha = 0.78f),
                    ) {
                        Text(
                            text = stringResource(R.string.before_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (splitFraction < 0.84f) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianCanvas.copy(alpha = 0.82f),
                        modifier = Modifier.border(
                            1.dp,
                            StudioGold.copy(alpha = 0.45f),
                            RoundedCornerShape(8.dp)
                        )
                    ) {
                        Text(
                            text = "AFTER • $afterBadgeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Detail 2x zoom button
            Surface(
                shape = CircleShape,
                color = ObsidianCanvas.copy(alpha = 0.82f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clipToBounds()
            ) {
                IconButton(
                    onClick = { isZoomed = !isZoomed },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("zoom_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isZoomed) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                        contentDescription = stringResource(R.string.zoom_toggle_desc),
                        tint = if (isZoomed) LuminousCyan else Color.White,
                    )
                }
            }
        }
    }
}
