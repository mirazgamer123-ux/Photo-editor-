package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PhotoProcessor
import com.example.model.EnhancementOptions
import com.example.model.LoadedPhoto
import com.example.model.ResolutionTier
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.StudioGold
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceView(
    photo: LoadedPhoto,
    options: EnhancementOptions,
    isWide: Boolean,
    onSelectTier: (ResolutionTier) -> Unit,
    onToggleFaces: () -> Unit,
    onToggleSharpen: () -> Unit,
    onToggleDenoise: () -> Unit,
    onToggleLighting: () -> Unit,
    onChangePhoto: () -> Unit,
) {
    val previewImage = remember(photo.previewBitmap) { photo.previewBitmap.asImageBitmap() }
    val aspect = remember(photo.previewBitmap) {
        (photo.previewBitmap.width.toFloat() / max(1, photo.previewBitmap.height).toFloat())
            .coerceIn(0.6f, 1.8f)
    }
    val (targetW, targetH) = remember(photo.previewBitmap, options.selectedTier) {
        PhotoProcessor.calculateTargetDimensions(
            photo.previewBitmap.width,
            photo.previewBitmap.height,
            options.selectedTier,
        )
    }

    val controlsContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.output_resolution_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${targetW}×${targetH} px",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (options.selectedTier.isFlagship) StudioGold else LuminousCyan,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResolutionTier.entries.forEach { tier ->
                        val selected = tier == options.selectedTier
                        val borderColor = when {
                            selected && tier.isFlagship -> StudioGold
                            selected -> LuminousCyan
                            else -> ObsidianBorder
                        }
                        val bgColor = when {
                            selected && tier.isFlagship -> DeepGoldContainer
                            selected -> DeepCyanContainer
                            else -> ObsidianCard
                        }
                        val titleColor = when {
                            selected && tier.isFlagship -> StudioGold
                            selected -> ElectricCyan
                            else -> MaterialTheme.colorScheme.onBackground
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectTier(tier) }
                                .testTag("resolution_option_${tier.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = titleColor,
                                    maxLines = 1,
                                )
                                Text(
                                    text = tier.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = LuminousCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.enhancement_options_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EnhancementChip(
                        label = stringResource(R.string.option_face_restore),
                        icon = Icons.Outlined.FaceRetouchingNatural,
                        selected = options.restoreFaces,
                        onClick = onToggleFaces,
                        testTag = "chip_face_restore",
                    )
                    EnhancementChip(
                        label = stringResource(R.string.option_sharpen),
                        icon = Icons.Outlined.AutoFixHigh,
                        selected = options.sharpenDetails,
                        onClick = onToggleSharpen,
                        testTag = "chip_sharpen",
                    )
                    EnhancementChip(
                        label = stringResource(R.string.option_denoise),
                        icon = Icons.Outlined.Grain,
                        selected = options.reduceNoise,
                        onClick = onToggleDenoise,
                        testTag = "chip_denoise",
                    )
                    EnhancementChip(
                        label = stringResource(R.string.option_lighting),
                        icon = Icons.Outlined.WbSunny,
                        selected = options.enhanceLightingColor,
                        onClick = onToggleLighting,
                        testTag = "chip_lighting",
                    )
                }
            }
        }
    }

    val previewCard: @Composable (Modifier) -> Unit = { cardModifier ->
        Box(
            modifier = cardModifier
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
        ) {
            Image(
                bitmap = previewImage,
                contentDescription = photo.sourceLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ObsidianCanvas.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "${photo.sourceLabel} • ${photo.sourceWidth}×${photo.sourceHeight}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianCanvas.copy(alpha = 0.82f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onChangePhoto)
                    .testTag("change_photo_button")
            ) {
                Text(
                    text = stringResource(R.string.change_photo_button),
                    style = MaterialTheme.typography.labelMedium,
                    color = LuminousCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            previewCard(Modifier.weight(1.1f))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                controlsContent()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            previewCard(Modifier.fillMaxWidth())
            controlsContent()
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EnhancementChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ObsidianCard,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = DeepCyanContainer,
            selectedLabelColor = ElectricCyan,
            selectedLeadingIconColor = ElectricCyan,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ObsidianBorder,
            selectedBorderColor = LuminousCyan,
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    )
}

@Composable
fun ProcessingView(
    photo: LoadedPhoto,
    progress: Float,
    statusMessage: String,
    tier: ResolutionTier,
) {
    val previewImage = remember(photo.previewBitmap) { photo.previewBitmap.asImageBitmap() }
    val aspect = remember(photo.previewBitmap) {
        (photo.previewBitmap.width.toFloat() / max(1, photo.previewBitmap.height).toFloat())
            .coerceIn(0.6f, 1.8f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scan_transition")
    val scanLineFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_line_fraction",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, LuminousCyan.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
        ) {
            Image(
                bitmap = previewImage,
                contentDescription = photo.sourceLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianCanvas.copy(alpha = 0.42f))
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * scanLineFraction
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, LuminousCyan, StudioGold, LuminousCyan, Color.Transparent)
                    ),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 3.dp.toPx(),
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianCanvas.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(1.dp, LuminousCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = LuminousCyan,
                    )
                    Text(
                        text = "AI Enhancing • ${tier.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                .testTag("processing_status_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.processing_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioGold,
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = LuminousCyan,
                    trackColor = ObsidianElevated,
                )

                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ErrorStudioView(
    message: String,
    hasPhoto: Boolean,
    onBackToPhoto: () -> Unit,
    onChooseAnother: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CoralContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CoralError.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = CoralError,
                    modifier = Modifier.size(38.dp),
                )
                Text(
                    text = "Enhancement Interrupted",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasPhoto) {
                        OutlinedButton(onClick = onBackToPhoto) {
                            Text("Edit Options")
                        }
                    }
                    Button(onClick = onChooseAnother) {
                        Text("Pick Photo")
                    }
                }
            }
        }
    }
}
