package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.LoadedPhoto
import com.example.model.ResolutionTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PhotoProcessor {
    private const val MAX_PREVIEW_LONG_EDGE = 2048

    suspend fun loadPhotoFromUri(context: Context, uri: Uri, label: String): LoadedPhoto =
        withContext(Dispatchers.IO) {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: throw IllegalStateException("Could not open selected image.")

            val rawWidth = boundsOptions.outWidth
            val rawHeight = boundsOptions.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) {
                throw IllegalStateException("Selected file is not a valid image.")
            }

            val sampleSize = calculateInSampleSize(rawWidth, rawHeight, MAX_PREVIEW_LONG_EDGE)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: throw IllegalStateException("Unable to decode image.")

            val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                readExifRotation(stream)
            } ?: 0

            val rotated = if (rotationDegrees != 0) {
                rotateBitmap(decoded, rotationDegrees).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val fitted = scaleToMaxEdge(rotated, MAX_PREVIEW_LONG_EDGE).also {
                if (it !== rotated) rotated.recycle()
            }

            val finalSourceW = if (rotationDegrees == 90 || rotationDegrees == 270) rawHeight else rawWidth
            val finalSourceH = if (rotationDegrees == 90 || rotationDegrees == 270) rawWidth else rawHeight

            LoadedPhoto(
                previewBitmap = fitted,
                sourceWidth = finalSourceW,
                sourceHeight = finalSourceH,
                sourceLabel = label,
                isDemo = false,
            )
        }

    suspend fun loadDemoPhoto(context: Context): LoadedPhoto = withContext(Dispatchers.IO) {
        val original = BitmapFactory.decodeResource(context.resources, R.drawable.img_studio_hero)
            ?: throw IllegalStateException("Demo photo resource could not be loaded.")

        // Create a realistic low-res, slightly soft & flat version as the "Before" input
        // so the user can experience dramatic AI restoration even without gallery photos.
        val downscaleW = max(360, (original.width * 0.28f).roundToInt())
        val downscaleH = max(202, (original.height * 0.28f).roundToInt())
        val soft = Bitmap.createScaledBitmap(original, downscaleW, downscaleH, true)
        val upscaledSoft = Bitmap.createScaledBitmap(soft, original.width, original.height, true)
        soft.recycle()

        val slightlyFlat = Bitmap.createBitmap(
            upscaledSoft.width,
            upscaledSoft.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(slightlyFlat)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val matrix = ColorMatrix().apply {
                setSaturation(0.76f)
            }
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(upscaledSoft, 0f, 0f, paint)
        upscaledSoft.recycle()
        original.recycle()

        LoadedPhoto(
            previewBitmap = slightlyFlat,
            sourceWidth = downscaleW,
            sourceHeight = downscaleH,
            sourceLabel = "Demo Portrait",
            isDemo = true,
        )
    }

    fun calculateTargetDimensions(
        width: Int,
        height: Int,
        tier: ResolutionTier,
    ): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return tier.longestEdgePx to tier.longestEdgePx
        val longest = max(width, height).toFloat()
        val scale = tier.longestEdgePx / longest
        val targetW = max(1, (width * scale).roundToInt())
        val targetH = max(1, (height * scale).roundToInt())
        return targetW to targetH
    }

    /**
     * Upscales the AI-enhanced bitmap to the chosen 2K / 4K / 8K / 12K resolution (bounded safely
     * by available JVM heap if needed) and saves cleanly to MediaStore without watermarks.
     */
    suspend fun saveEnhancedPhotoToGallery(
        context: Context,
        enhancedPreview: Bitmap,
        tier: ResolutionTier,
    ): Triple<Uri, Int, Int> = withContext(Dispatchers.IO) {
        val (desiredW, desiredH) = calculateTargetDimensions(
            enhancedPreview.width,
            enhancedPreview.height,
            tier,
        )

        val (safeW, safeH) = clampToSafeHeapDimensions(desiredW, desiredH)
        val exportBitmap = if (safeW != enhancedPreview.width || safeH != enhancedPreview.height) {
            upscaleHighQuality(enhancedPreview, safeW, safeH)
        } else {
            enhancedPreview
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "Clarity_${tier.id.uppercase()}_$timestamp.jpg"

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Clarity Studio"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("Failed to create MediaStore entry for saving photo.")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                val ok = exportBitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                if (!ok) {
                    throw IllegalStateException("Failed to compress enhanced photo.")
                }
            } ?: throw IllegalStateException("Could not open output stream for saving photo.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val updateValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, updateValues, null, null)
            }

            Triple(uri, exportBitmap.width, exportBitmap.height)
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        } finally {
            if (exportBitmap !== enhancedPreview) {
                exportBitmap.recycle()
            }
        }
    }

    suspend fun createShareUri(
        context: Context,
        enhancedPreview: Bitmap,
        tier: ResolutionTier,
    ): Uri = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(shareDir, "clarity_${tier.id}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            enhancedPreview.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createCameraOutputUri(context: Context): Uri {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Multi-step high-quality scaling preserves micro-edges better than a single huge leap.
     */
    private fun upscaleHighQuality(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        var current = source
        while (current.width * 2 < targetW || current.height * 2 < targetH) {
            val nextW = min(targetW, current.width * 2)
            val nextH = min(targetH, current.height * 2)
            val next = Bitmap.createScaledBitmap(current, nextW, nextH, true)
            if (current !== source) {
                current.recycle()
            }
            current = next
        }
        if (current.width != targetW || current.height != targetH) {
            val finalBitmap = Bitmap.createScaledBitmap(current, targetW, targetH, true)
            if (current !== source) {
                current.recycle()
            }
            return finalBitmap
        }
        return current
    }

    private fun clampToSafeHeapDimensions(desiredW: Int, desiredH: Int): Pair<Int, Int> {
        val runtime = Runtime.getRuntime()
        val maxMemory = runtime.maxMemory()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        val availableBytes = max(32L * 1024L * 1024L, maxMemory - usedMemory)
        // Reserve ~55% of remaining heap for ARGB_8888 output bitmap + JPEG encoder buffers
        val budgetBytes = (availableBytes * 0.55).toLong()
        val requestedBytes = desiredW.toLong() * desiredH.toLong() * 4L

        if (requestedBytes <= budgetBytes) {
            return desiredW to desiredH
        }

        val scaleFactor = kotlin.math.sqrt(budgetBytes.toDouble() / requestedBytes.toDouble())
        val safeW = max(1, (desiredW * scaleFactor).roundToInt())
        val safeH = max(1, (desiredH * scaleFactor).roundToInt())
        return safeW to safeH
    }

    private fun scaleToMaxEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxEdge) {
            inSampleSize *= 2
            longest /= 2
        }
        return inSampleSize
    }

    private fun readExifRotation(stream: java.io.InputStream): Int {
        return try {
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
