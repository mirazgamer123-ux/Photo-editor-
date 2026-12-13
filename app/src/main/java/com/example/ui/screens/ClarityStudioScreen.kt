package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PhotoProcessor
import com.example.model.EnhancementStage
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.viewmodel.ClarityViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClarityStudioScreen(viewModel: ClarityViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stage by viewModel.stage.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()

    var showSourceSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadPhotoFromUri(uri, "Gallery Photo")
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.loadPhotoFromUri(uri, "Camera Shot")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val outputUri = PhotoProcessor.createCameraOutputUri(context)
            pendingCameraUri = outputUri
            cameraLauncher.launch(outputUri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.camera_permission_denied)
                )
            }
        }
    }

    fun launchGalleryPicker() {
        showSourceSheet = false
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchCameraCapture() {
        showSourceSheet = false
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val outputUri = PhotoProcessor.createCameraOutputUri(context)
            pendingCameraUri = outputUri
            cameraLauncher.launch(outputUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(enabled = stage !is EnhancementStage.Idle) {
        when (val current = stage) {
            is EnhancementStage.Processing -> viewModel.cancelEnhancement()
            is EnhancementStage.ComparisonReady -> viewModel.returnToWorkspace()
            is EnhancementStage.Error -> {
                if (current.previousPhoto != null) viewModel.returnToWorkspace()
                else viewModel.resetToHome()
            }
            else -> viewModel.resetToHome()
        }
    }

    val exportMessage = (stage as? EnhancementStage.ComparisonReady)?.exportMessage
    LaunchedEffect(exportMessage) {
        if (!exportMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(exportMessage)
            viewModel.clearExportMessage()
        }
    }

    Scaffold(
        containerColor = ObsidianCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            StudioTopBar(
                stage = stage,
                onBackClick = {
                    when (stage) {
                        is EnhancementStage.Processing -> viewModel.cancelEnhancement()
                        is EnhancementStage.ComparisonReady -> viewModel.returnToWorkspace()
                        else -> viewModel.resetToHome()
                    }
                },
                onNewPhotoClick = { showSourceSheet = true }
            )
        },
        bottomBar = {
            StudioBottomActionBar(
                stage = stage,
                options = options,
                onUploadClick = { showSourceSheet = true },
                onEnhanceClick = { viewModel.enhanceCurrentPhoto() },
                onCancelProcessing = { viewModel.cancelEnhancement() },
                onSaveClick = { viewModel.saveEnhancedPhoto() },
                onShareClick = {
                    scope.launch {
                        val shareUri = viewModel.createShareUri()
                        if (shareUri != null) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Share Enhanced Photo")
                            )
                        } else {
                            Toast.makeText(
                                context,
                                "Unable to prepare share file.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onRetryClick = { viewModel.enhanceCurrentPhoto() },
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianCanvas, ObsidianSurface, ObsidianCanvas)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                val isWide = maxWidth >= 600.dp

                when (val current = stage) {
                    is EnhancementStage.Idle -> {
                        WelcomeStudioView(
                            onGalleryClick = { launchGalleryPicker() },
                            onCameraClick = { launchCameraCapture() },
                            onDemoClick = { viewModel.loadDemoPhoto() },
                        )
                    }

                    is EnhancementStage.LoadingPhoto -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = LuminousCyan)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Loading photo...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }

                    is EnhancementStage.PhotoLoaded -> {
                        WorkspaceView(
                            photo = current.photo,
                            options = options,
                            isWide = isWide,
                            onSelectTier = viewModel::selectResolutionTier,
                            onToggleFaces = viewModel::toggleRestoreFaces,
                            onToggleSharpen = viewModel::toggleSharpenDetails,
                            onToggleDenoise = viewModel::toggleReduceNoise,
                            onToggleLighting = viewModel::toggleEnhanceLightingColor,
                            onChangePhoto = { showSourceSheet = true },
                        )
                    }

                    is EnhancementStage.Processing -> {
                        ProcessingView(
                            photo = current.photo,
                            progress = current.progress,
                            statusMessage = current.statusMessage,
                            tier = current.tier,
                        )
                    }

                    is EnhancementStage.ComparisonReady -> {
                        ComparisonResultView(
                            state = current,
                            onReEnhance = { viewModel.returnToWorkspace() },
                            onOpenSavedPhoto = { uri ->
                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "image/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(viewIntent) }
                            }
                        )
                    }

                    is EnhancementStage.Error -> {
                        ErrorStudioView(
                            message = current.message,
                            hasPhoto = current.previousPhoto != null,
                            onBackToPhoto = { viewModel.returnToWorkspace() },
                            onChooseAnother = { showSourceSheet = true },
                        )
                    }
                }
            }
        }
    }

    if (showSourceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSourceSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianCard,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            PhotoSourceSheetContent(
                onGalleryClick = { launchGalleryPicker() },
                onCameraClick = { launchCameraCapture() },
                onDemoClick = {
                    showSourceSheet = false
                    viewModel.loadDemoPhoto()
                },
            )
        }
    }
}
