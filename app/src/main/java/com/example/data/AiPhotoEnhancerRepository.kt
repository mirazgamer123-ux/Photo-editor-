package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.EnhancementOptions
import com.example.model.ResolutionTier
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiPhotoEnhancerRepo"
private const val PRIMARY_IMAGE_TIMEOUT_MS = 45_000L
private const val FALLBACK_IMAGE_TIMEOUT_MS = 45_000L
private const val MAX_AI_INPUT_EDGE = 1536

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiPhotoEnhancerRepository {

    private fun buildModel(
        modelName: String,
        aspectRatio: AspectRatio,
        imageSize: ImageSize,
    ): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio)
                .setImageSize(imageSize)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config,
        )
    }

    suspend fun enhancePhoto(
        inputBitmap: Bitmap,
        options: EnhancementOptions,
    ): Bitmap {
        val preparedInput = prepareInputForAi(inputBitmap)
        val aspectRatio = matchAspectRatio(inputBitmap.width, inputBitmap.height)
        val imageSize = when (options.selectedTier) {
            ResolutionTier.RES_2K -> ImageSize.SIZE_2K
            ResolutionTier.RES_4K,
            ResolutionTier.RES_8K,
            ResolutionTier.RES_12K -> ImageSize.SIZE_4K
        }
        val promptText = buildEnhancementPrompt(options)

        val primaryModel = buildModel(
            modelName = "gemini-nano-banana-2.1",
            aspectRatio = aspectRatio,
            imageSize = imageSize,
        )
        val fallbackModel = buildModel(
            modelName = "gemini-3.1-flash-lite-image",
            aspectRatio = aspectRatio,
            imageSize = imageSize,
        )

        val rawOutput = try {
            runWithFallback(primaryModel, fallbackModel) { model ->
                val response = model.generateContent(
                    content {
                        image(preparedInput)
                        text(promptText)
                    }
                )
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
                    ?: throw IllegalStateException(
                        "The AI model completed without returning an enhanced image."
                    )
            }
        } finally {
            if (preparedInput !== inputBitmap) {
                preparedInput.recycle()
            }
        }

        // Align dimensions smoothly to match the input preview's exact aspect ratio
        // so the Before/After comparison slider aligns pixel-for-pixel.
        return alignAspectToPreview(rawOutput, inputBitmap.width, inputBitmap.height)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_IMAGE_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary image model timed out; trying fallback model", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary image model hit transient error; trying fallback model", e)
        }
        return withTimeout(FALLBACK_IMAGE_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildEnhancementPrompt(options: EnhancementOptions): String {
        val enhancements = buildList {
            add("Upscale and remaster this exact photograph to ultra-high-definition ${options.selectedTier.label} studio quality.")
            if (options.sharpenDetails) {
                add("Sharpen blurry details, fine hair strands, eyes, fabric textures, and natural edges without artificial halos.")
            }
            if (options.restoreFaces) {
                add("Restore any faces naturally with realistic skin pores, sharp irises, and natural expressions.")
            }
            if (options.reduceNoise) {
                add("Remove digital noise, grain, motion softness, and JPEG compression artifacts cleanly.")
            }
            if (options.enhanceLightingColor) {
                add("Improve lighting balance, dynamic range, color clarity, and micro-contrast while keeping tones true to life.")
            }
        }.joinToString(" ")

        return "$enhancements " +
            "CRITICAL IDENTITY & COMPOSITION LOCK: Preserve the exact person's face, facial structure, skin tone, hair, clothes, pose, objects, background layout, and framing identically. " +
            "Do not add or remove any objects, do not change clothing or ethnicity or skin tone, and do not add any watermarks, logos, text, or borders."
    }

    private fun prepareInputForAi(source: Bitmap): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= MAX_AI_INPUT_EDGE) return source
        val scale = MAX_AI_INPUT_EDGE.toFloat() / longest.toFloat()
        val w = max(1, (source.width * scale).roundToInt())
        val h = max(1, (source.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun alignAspectToPreview(
        output: Bitmap,
        previewWidth: Int,
        previewHeight: Int,
    ): Bitmap {
        if (previewWidth <= 0 || previewHeight <= 0) return output
        val targetAspect = previewWidth.toFloat() / previewHeight.toFloat()
        val outAspect = output.width.toFloat() / output.height.toFloat()
        if (abs(targetAspect - outAspect) < 0.02f) {
            return output
        }

        // Center-crop output to match input preview's exact aspect ratio
        val cropW: Int
        val cropH: Int
        if (outAspect > targetAspect) {
            cropH = output.height
            cropW = max(1, (cropH * targetAspect).roundToInt())
        } else {
            cropW = output.width
            cropH = max(1, (cropW / targetAspect).roundToInt())
        }
        val x = max(0, (output.width - cropW) / 2)
        val y = max(0, (output.height - cropH) / 2)
        val cropped = Bitmap.createBitmap(output, x, y, cropW, cropH)
        if (cropped !== output) {
            output.recycle()
        }
        return cropped
    }

    private fun matchAspectRatio(width: Int, height: Int): AspectRatio {
        val ratio = width.toFloat() / max(1, height).toFloat()
        val candidates = listOf(
            AspectRatio.SQUARE_1x1 to 1f,
            AspectRatio.PORTRAIT_3x4 to (3f / 4f),
            AspectRatio.LANDSCAPE_4x3 to (4f / 3f),
            AspectRatio.PORTRAIT_9x16 to (9f / 16f),
            AspectRatio.LANDSCAPE_16x9 to (16f / 9f),
        )
        return candidates.minByOrNull { (_, target) -> abs(ratio - target) }?.first
            ?: AspectRatio.SQUARE_1x1
    }
}
