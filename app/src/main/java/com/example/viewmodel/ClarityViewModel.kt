package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiPhotoEnhancerRepository
import com.example.data.PhotoProcessor
import com.example.model.EnhancementOptions
import com.example.model.EnhancementStage
import com.example.model.LoadedPhoto
import com.example.model.ResolutionTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ClarityViewModel"

class ClarityViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository = AiPhotoEnhancerRepository()

    private val _options = MutableStateFlow(EnhancementOptions())
    val options: StateFlow<EnhancementOptions> = _options.asStateFlow()

    private val _stage = MutableStateFlow<EnhancementStage>(EnhancementStage.Idle)
    val stage: StateFlow<EnhancementStage> = _stage.asStateFlow()

    private var activeEnhanceJob: Job? = null

    fun selectResolutionTier(tier: ResolutionTier) {
        _options.update { it.copy(selectedTier = tier) }
    }

    fun toggleRestoreFaces() {
        _options.update { it.copy(restoreFaces = !it.restoreFaces) }
    }

    fun toggleSharpenDetails() {
        _options.update { it.copy(sharpenDetails = !it.sharpenDetails) }
    }

    fun toggleReduceNoise() {
        _options.update { it.copy(reduceNoise = !it.reduceNoise) }
    }

    fun toggleEnhanceLightingColor() {
        _options.update { it.copy(enhanceLightingColor = !it.enhanceLightingColor) }
    }

    fun loadPhotoFromUri(uri: Uri, sourceLabel: String) {
        activeEnhanceJob?.cancel()
        viewModelScope.launch {
            _stage.value = EnhancementStage.LoadingPhoto
            try {
                val loaded = PhotoProcessor.loadPhotoFromUri(
                    context = getApplication(),
                    uri = uri,
                    label = sourceLabel,
                )
                _stage.value = EnhancementStage.PhotoLoaded(loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected photo", e)
                _stage.value = EnhancementStage.Error(
                    message = e.localizedMessage ?: "Unable to read the selected photo."
                )
            }
        }
    }

    fun loadDemoPhoto() {
        activeEnhanceJob?.cancel()
        viewModelScope.launch {
            _stage.value = EnhancementStage.LoadingPhoto
            try {
                val loaded = PhotoProcessor.loadDemoPhoto(getApplication())
                _stage.value = EnhancementStage.PhotoLoaded(loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load demo photo", e)
                _stage.value = EnhancementStage.Error(
                    message = e.localizedMessage ?: "Could not load demo photo."
                )
            }
        }
    }

    fun enhanceCurrentPhoto() {
        val photo = currentLoadedPhoto() ?: return
        val currentOptions = _options.value
        val tier = currentOptions.selectedTier

        activeEnhanceJob?.cancel()
        activeEnhanceJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val progressTicker = launch {
                val stages = listOf(
                    0.16f to "Analyzing blur, noise & facial details...",
                    0.38f to "Restoring natural skin & crisp edges via AI...",
                    0.62f to "Balancing dynamic lighting & color fidelity...",
                    0.84f to "Upscaling textures to ${tier.label} ultra-HD...",
                )
                for ((progress, message) in stages) {
                    _stage.value = EnhancementStage.Processing(
                        photo = photo,
                        progress = progress,
                        statusMessage = message,
                        tier = tier,
                    )
                    delay(2_800L)
                }
            }

            try {
                val enhancedBitmap = aiRepository.enhancePhoto(
                    inputBitmap = photo.previewBitmap,
                    options = currentOptions,
                )
                progressTicker.cancel()

                val (targetW, targetH) = PhotoProcessor.calculateTargetDimensions(
                    width = photo.previewBitmap.width,
                    height = photo.previewBitmap.height,
                    tier = tier,
                )
                val elapsed = System.currentTimeMillis() - startTime
                _stage.value = EnhancementStage.ComparisonReady(
                    photo = photo,
                    enhancedPreview = enhancedBitmap,
                    targetWidth = targetW,
                    targetHeight = targetH,
                    tier = tier,
                    processingTimeMs = elapsed,
                )
            } catch (e: TimeoutCancellationException) {
                progressTicker.cancel()
                Log.e(TAG, "AI enhancement timed out", e)
                _stage.value = EnhancementStage.Error(
                    message = "Enhancement timed out while reaching the AI service. Please try again.",
                    previousPhoto = photo,
                )
            } catch (e: CancellationException) {
                progressTicker.cancel()
                throw e
            } catch (e: Exception) {
                progressTicker.cancel()
                Log.e(TAG, "AI photo enhancement failed", e)
                _stage.value = EnhancementStage.Error(
                    message = formatFriendlyAiError(e),
                    previousPhoto = photo,
                )
            }
        }
    }

    fun cancelEnhancement() {
        val current = _stage.value
        activeEnhanceJob?.cancel()
        activeEnhanceJob = null
        if (current is EnhancementStage.Processing) {
            _stage.value = EnhancementStage.PhotoLoaded(current.photo)
        }
    }

    fun returnToWorkspace() {
        val photo = currentLoadedPhoto()
        if (photo != null) {
            _stage.value = EnhancementStage.PhotoLoaded(photo)
        } else {
            _stage.value = EnhancementStage.Idle
        }
    }

    fun resetToHome() {
        activeEnhanceJob?.cancel()
        activeEnhanceJob = null
        _stage.value = EnhancementStage.Idle
    }

    fun saveEnhancedPhoto() {
        val ready = _stage.value as? EnhancementStage.ComparisonReady ?: return
        if (ready.isSaving) return

        viewModelScope.launch {
            _stage.value = ready.copy(isSaving = true, exportMessage = null)
            try {
                val (uri, savedW, savedH) = PhotoProcessor.saveEnhancedPhotoToGallery(
                    context = getApplication(),
                    enhancedPreview = ready.enhancedPreview,
                    tier = ready.tier,
                )
                _stage.value = ready.copy(
                    isSaving = false,
                    savedUri = uri,
                    savedWidth = savedW,
                    savedHeight = savedH,
                    exportMessage = "Saved ${ready.tier.label} (${savedW}×${savedH}) to Pictures/Clarity Studio",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save enhanced photo", e)
                _stage.value = ready.copy(
                    isSaving = false,
                    exportMessage = "Save failed: ${e.localizedMessage ?: "Unknown error"}",
                )
            }
        }
    }

    suspend fun createShareUri(): Uri? {
        val ready = _stage.value as? EnhancementStage.ComparisonReady ?: return null
        return try {
            PhotoProcessor.createShareUri(
                context = getApplication(),
                enhancedPreview = ready.enhancedPreview,
                tier = ready.tier,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create share URI", e)
            null
        }
    }

    fun clearExportMessage() {
        val ready = _stage.value as? EnhancementStage.ComparisonReady ?: return
        _stage.value = ready.copy(exportMessage = null)
    }

    private fun currentLoadedPhoto(): LoadedPhoto? = when (val s = _stage.value) {
        is EnhancementStage.PhotoLoaded -> s.photo
        is EnhancementStage.Processing -> s.photo
        is EnhancementStage.ComparisonReady -> s.photo
        is EnhancementStage.Error -> s.previousPhoto
        else -> null
    }

    private fun formatFriendlyAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            "403" in raw || "app check" in raw.lowercase() ->
                "App Check attestation failed (HTTP 403). Please relaunch via AI Studio or verify Firebase App Check."
            "quota" in raw.lowercase() || "429" in raw || "billing" in raw.lowercase() ->
                "AI image quota or billing limit reached on the Firebase project. Please check your Firebase Blaze plan or try again shortly."
            else -> raw.ifBlank { "AI enhancement failed. Please try again." }
        }
    }
}
