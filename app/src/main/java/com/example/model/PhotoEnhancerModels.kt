package com.example.model

import android.graphics.Bitmap
import android.net.Uri

enum class ResolutionTier(
    val id: String,
    val label: String,
    val shortSaveLabel: String,
    val subtitle: String,
    val longestEdgePx: Int,
    val isFlagship: Boolean = false,
) {
    RES_2K(
        id = "2k",
        label = "2K",
        shortSaveLabel = "Save 2K",
        subtitle = "2048px",
        longestEdgePx = 2048,
    ),
    RES_4K(
        id = "4k",
        label = "4K",
        shortSaveLabel = "Save 4K",
        subtitle = "4096px",
        longestEdgePx = 4096,
    ),
    RES_8K(
        id = "8k",
        label = "8K",
        shortSaveLabel = "Save 8K",
        subtitle = "7680px",
        longestEdgePx = 7680,
    ),
    RES_12K(
        id = "12k",
        label = "12K HD",
        shortSaveLabel = "Save 12K",
        subtitle = "12288px",
        longestEdgePx = 12288,
        isFlagship = true,
    )
}

data class EnhancementOptions(
    val selectedTier: ResolutionTier = ResolutionTier.RES_4K,
    val restoreFaces: Boolean = true,
    val sharpenDetails: Boolean = true,
    val reduceNoise: Boolean = true,
    val enhanceLightingColor: Boolean = true,
)

data class LoadedPhoto(
    val previewBitmap: Bitmap,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val sourceLabel: String,
    val isDemo: Boolean = false,
)

sealed interface EnhancementStage {
    data object Idle : EnhancementStage
    data object LoadingPhoto : EnhancementStage
    data class PhotoLoaded(val photo: LoadedPhoto) : EnhancementStage
    data class Processing(
        val photo: LoadedPhoto,
        val progress: Float,
        val statusMessage: String,
        val tier: ResolutionTier,
    ) : EnhancementStage

    data class ComparisonReady(
        val photo: LoadedPhoto,
        val enhancedPreview: Bitmap,
        val targetWidth: Int,
        val targetHeight: Int,
        val tier: ResolutionTier,
        val processingTimeMs: Long,
        val isSaving: Boolean = false,
        val savedUri: Uri? = null,
        val savedWidth: Int? = null,
        val savedHeight: Int? = null,
        val exportMessage: String? = null,
    ) : EnhancementStage

    data class Error(
        val message: String,
        val previousPhoto: LoadedPhoto? = null,
    ) : EnhancementStage
}
