package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EnhancementOptions
import com.example.model.EnhancementStage
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.theme.DeepGoldContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StudioGold

@Composable
fun StudioTopBar(
    stage: EnhancementStage,
    onBackClick: () -> Unit,
    onNewPhotoClick: () -> Unit,
) {
    Surface(
        color = ObsidianCanvas.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 10.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (stage !is EnhancementStage.Idle) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(LuminousCyan, StudioGold)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ObsidianCanvas,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.no_watermark_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess,
                    )
                }
            }

            if (stage is EnhancementStage.PhotoLoaded || stage is EnhancementStage.ComparisonReady) {
                TextButton(
                    onClick = onNewPhotoClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("new_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.new_photo_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DeepGoldContainer,
                    modifier = Modifier.border(
                        1.dp,
                        StudioGold.copy(alpha = 0.4f),
                        RoundedCornerShape(50)
                    )
                ) {
                    Text(
                        text = "12K AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ComparisonResultView(
    state: EnhancementStage.ComparisonReady,
    onReEnhance: () -> Unit,
    onOpenSavedPhoto: (Uri) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BeforeAfterComparisonView(
            beforeBitmap = state.photo.previewBitmap,
            afterBitmap = state.enhancedPreview,
            afterBadgeText = state.tier.label,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Drag slider or double-tap to zoom 2×",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${state.tier.label} Output • ${state.targetWidth}×${state.targetHeight} px",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.tier.isFlagship) StudioGold else LuminousCyan,
                    )
                }

                TextButton(
                    onClick = onReEnhance,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("re_enhance_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Adjust")
                }
            }
        }

        AnimatedVisibility(
            visible = state.savedUri != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val savedUri = state.savedUri
            if (savedUri != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Saved to Gallery",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldSuccess,
                                )
                                Text(
                                    text = "${state.savedWidth ?: state.targetWidth}×${state.savedHeight ?: state.targetHeight} • No watermark",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                        TextButton(onClick = { onOpenSavedPhoto(savedUri) }) {
                            Text("View", color = EmeraldSuccess)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun StudioBottomActionBar(
    stage: EnhancementStage,
    options: EnhancementOptions,
    onUploadClick: () -> Unit,
    onEnhanceClick: () -> Unit,
    onCancelProcessing: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onRetryClick: () -> Unit,
) {
    if (stage is EnhancementStage.LoadingPhoto) return

    Surface(
        color = ObsidianSurface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                when (stage) {
                    is EnhancementStage.Idle -> {
                        Button(
                            onClick = onUploadClick,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuminousCyan,
                                contentColor = ObsidianCanvas,
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("upload_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.upload_photo_cta),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    is EnhancementStage.PhotoLoaded -> {
                        val isFlagship = options.selectedTier.isFlagship
                        Button(
                            onClick = onEnhanceClick,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFlagship) StudioGold else LuminousCyan,
                                contentColor = ObsidianCanvas,
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("enhance_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isFlagship) {
                                    "Enhance to 12K HD"
                                } else {
                                    stringResource(R.string.enhance_with_tier, options.selectedTier.label)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    is EnhancementStage.Processing -> {
                        OutlinedButton(
                            onClick = onCancelProcessing,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("cancel_enhance_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.cancel_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    is EnhancementStage.ComparisonReady -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = onShareClick,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 15.dp, horizontal = 18.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_enhanced_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = stringResource(R.string.share_button),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.share_button),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            Button(
                                onClick = onSaveClick,
                                enabled = !stage.isSaving,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (stage.tier.isFlagship) StudioGold else LuminousCyan,
                                    contentColor = ObsidianCanvas,
                                ),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_enhanced_button"),
                            ) {
                                if (stage.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = ObsidianCanvas,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Saving...",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stage.tier.shortSaveLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }

                    is EnhancementStage.Error -> {
                        if (stage.previousPhoto != null) {
                            Button(
                                onClick = onRetryClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LuminousCyan,
                                    contentColor = ObsidianCanvas,
                                ),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("retry_enhance_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.retry_button),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    EnhancementStage.LoadingPhoto -> Unit
                }
            }
        }
    }
}

@Composable
fun PhotoSourceSheetContent(
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onDemoClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.choose_source_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.choose_source_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))

        SourceSheetRow(
            icon = Icons.Outlined.PhotoLibrary,
            title = stringResource(R.string.gallery_source),
            subtitle = stringResource(R.string.gallery_subtitle),
            accent = LuminousCyan,
            onClick = onGalleryClick,
            testTag = "sheet_gallery_button",
        )
        SourceSheetRow(
            icon = Icons.Outlined.CameraAlt,
            title = stringResource(R.string.camera_source),
            subtitle = stringResource(R.string.camera_subtitle),
            accent = StudioGold,
            onClick = onCameraClick,
            testTag = "sheet_camera_button",
        )
        SourceSheetRow(
            icon = Icons.Outlined.AutoFixHigh,
            title = stringResource(R.string.demo_source),
            subtitle = stringResource(R.string.demo_subtitle),
            accent = EmeraldSuccess,
            onClick = onDemoClick,
            testTag = "sheet_demo_button",
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SourceSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianElevated,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
