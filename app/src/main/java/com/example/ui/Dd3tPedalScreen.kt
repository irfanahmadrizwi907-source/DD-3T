package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ControlDeck
import com.example.ui.components.PedalGuideCard
import com.example.ui.components.PedalUnit
import com.example.ui.components.StartOverlay
import com.example.ui.theme.StudioBgCenter
import com.example.ui.theme.StudioBgEdge
import com.example.ui.theme.ToastAmber
import com.example.viewmodel.Dd3tViewModel

private const val INSTAGRAM_URL = "https://www.instagram.com/_irfanrazaalqadri/"

@Composable
fun Dd3tPedalScreen(
    viewModel: Dd3tViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Release mic cleanly when app moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.pauseAudioIfBackgrounded()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshOutputDevices()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startMicInput()
        } else {
            viewModel.onMicPermissionDenied()
        }
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.loadAndPlayAudioFile(uri)
        }
    }

    val handleStartMic = {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            viewModel.startMicInput()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleOpenInstagram = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(INSTAGRAM_URL))
            context.startActivity(intent)
        }
        Unit
    }

    BackHandler(enabled = state.showStartOverlay && state.audioRunning) {
        viewModel.dismissStartOverlay()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(StudioBgCenter, StudioBgEdge),
                    center = Offset.Unspecified,
                    radius = Float.POSITIVE_INFINITY,
                ),
            ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            val isWideScreen = maxWidth >= 680.dp

            if (isWideScreen) {
                // Tablet / Foldable / Landscape canonical two-pane studio layout
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PedalUnit(
                            state = state,
                            onLevelChange = viewModel::setLevel,
                            onFeedbackChange = viewModel::setFeedback,
                            onTimeChange = viewModel::setTime,
                            onSelectMode = viewModel::setMode,
                            onCycleMode = viewModel::cycleMode,
                            onFootswitchTap = viewModel::onFootswitchTap,
                            onFootswitchLongPress = viewModel::onFootswitchLongPress,
                            onOpenInstagram = handleOpenInstagram,
                            modifier = Modifier.fillMaxHeight(0.95f),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PedalGuideCard(activeMode = state.mode)
                        ControlDeck(
                            state = state,
                            onTapTempo = viewModel::tapTempo,
                            onToggleInput = viewModel::toggleInputEnabled,
                            onOpenSource = viewModel::openSourceSheet,
                            onSelectOutput = viewModel::selectOutputDevice,
                            onRefreshOutputs = viewModel::refreshOutputDevices,
                        )
                    }
                }
            } else {
                // Compact portrait handheld layout: 3D pedal centerpiece + docked control deck
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PedalUnit(
                            state = state,
                            onLevelChange = viewModel::setLevel,
                            onFeedbackChange = viewModel::setFeedback,
                            onTimeChange = viewModel::setTime,
                            onSelectMode = viewModel::setMode,
                            onCycleMode = viewModel::cycleMode,
                            onFootswitchTap = viewModel::onFootswitchTap,
                            onFootswitchLongPress = viewModel::onFootswitchLongPress,
                            onOpenInstagram = handleOpenInstagram,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 380.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    ControlDeck(
                        state = state,
                        onTapTempo = viewModel::tapTempo,
                        onToggleInput = viewModel::toggleInputEnabled,
                        onOpenSource = viewModel::openSourceSheet,
                        onSelectOutput = viewModel::selectOutputDevice,
                        onRefreshOutputs = viewModel::refreshOutputDevices,
                        modifier = Modifier.widthIn(max = 440.dp),
                    )
                }
            }
        }

        // Transient status toast banner floating cleanly inside top safe area
        AnimatedVisibility(
            visible = !state.toastMessage.isNullOrBlank(),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xD916181D),
                modifier = Modifier.testTag("toast_banner"),
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ToastAmber,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                )
            }
        }

        // Start / Input Source selection modal overlay
        AnimatedVisibility(
            visible = state.showStartOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            StartOverlay(
                isLoadingFile = state.isLoadingFile,
                errorMessage = state.startError,
                canDismiss = state.audioRunning,
                onStartMic = handleStartMic,
                onPickAudioFile = {
                    audioFileLauncher.launch(arrayOf("audio/*"))
                },
                onPreviewMode = viewModel::enterPreviewMode,
                onDismiss = viewModel::dismissStartOverlay,
            )
        }
    }
}
