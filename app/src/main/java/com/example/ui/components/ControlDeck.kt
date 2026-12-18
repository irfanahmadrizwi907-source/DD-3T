package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioOutputOption
import com.example.model.AudioSourceMode
import com.example.model.DelayMode
import com.example.model.PedalUiState
import com.example.ui.theme.BossCyanCore
import com.example.ui.theme.BossCyanLight
import com.example.ui.theme.CreditSilver
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MeterAmber
import com.example.ui.theme.MeterGreen
import com.example.ui.theme.MeterRed
import com.example.ui.theme.PanelLabelWhite
import com.example.ui.theme.ReadoutCyan
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun ControlDeck(
    state: PedalUiState,
    onTapTempo: () -> Unit,
    onToggleInput: () -> Unit,
    onOpenSource: () -> Unit,
    onSelectOutput: (AudioOutputOption) -> Unit,
    onRefreshOutputs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var outputMenuOpen by remember { mutableStateOf(false) }

    val msRounded = (state.delayMs * 10f).roundToInt() / 10f
    val readoutText = buildString {
        append(if (state.mode.isShortLoop) "SHORT LOOP · loop " else "${state.mode.label} · delay ")
        append(if (msRounded % 1f == 0f) "${msRounded.toInt()}" else "$msRounded")
        append(" ms · FB ${(state.feedback * 100f).roundToInt()}% · LEVEL ${(state.level * 100f).roundToInt()}%")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Telemetry readout + mini LED level meter
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = readoutText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.3.sp,
                    ),
                    color = ReadoutCyan,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("readout_text"),
                )
                SignalMeterBar(
                    level = state.signalLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                )
            }
        }

        // Primary action controls row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onTapTempo,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("tap_tempo_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                border = BorderStroke(1.dp, if (state.tempoMode) BossCyanLight else StudioBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (state.tempoMode) BossCyanCore.copy(alpha = 0.2f) else StudioSurfaceElevated,
                    contentColor = if (state.tempoMode) BossCyanLight else PanelLabelWhite,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_tap_tempo),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    maxLines = 1,
                )
            }

            OutlinedButton(
                onClick = onToggleInput,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("toggle_input_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                border = BorderStroke(1.dp, if (state.inputEnabled) StudioBorder else MeterRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = StudioSurfaceElevated,
                    contentColor = if (state.inputEnabled) PanelLabelWhite else MeterRed,
                ),
            ) {
                val icon = when (state.sourceMode) {
                    AudioSourceMode.FILE -> if (state.inputEnabled) Icons.Default.Pause else Icons.Default.PlayArrow
                    else -> if (state.inputEnabled) Icons.Default.Mic else Icons.Default.MicOff
                }
                val label = when (state.sourceMode) {
                    AudioSourceMode.FILE -> stringResource(
                        if (state.inputEnabled) R.string.action_file_on else R.string.action_file_off,
                    )
                    else -> stringResource(
                        if (state.inputEnabled) R.string.action_mic_on else R.string.action_mic_off,
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }

        // Secondary row: Audio Source & Bluetooth/Headphone Output Routing selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cdSource = stringResource(R.string.cd_source_button)
            OutlinedButton(
                onClick = onOpenSource,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("source_button")
                    .semantics { contentDescription = cdSource },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                border = BorderStroke(1.dp, StudioBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = StudioSurfaceElevated,
                    contentColor = CreditSilver,
                ),
            ) {
                val srcIcon = when (state.sourceMode) {
                    AudioSourceMode.MIC -> Icons.Default.Mic
                    AudioSourceMode.FILE -> Icons.Default.AudioFile
                    AudioSourceMode.PREVIEW -> Icons.Default.Tune
                }
                Icon(
                    imageVector = srcIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = BossCyanLight,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (state.sourceMode) {
                        AudioSourceMode.MIC -> stringResource(R.string.source_mic_label)
                        AudioSourceMode.FILE -> state.loadedFileName ?: stringResource(R.string.source_file_label)
                        AudioSourceMode.PREVIEW -> stringResource(R.string.source_preview_label)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                val cdOutput = stringResource(R.string.cd_output_menu)
                OutlinedButton(
                    onClick = {
                        onRefreshOutputs()
                        outputMenuOpen = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("output_device_button")
                        .semantics { contentDescription = cdOutput },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioSurfaceElevated,
                        contentColor = PanelLabelWhite,
                    ),
                ) {
                    val selectedTag = state.outputOptions
                        .firstOrNull { it.id == state.selectedOutputId }?.typeTag ?: "AUTO"
                    Icon(
                        imageVector = when (selectedTag) {
                            "BT" -> Icons.Default.BluetoothAudio
                            "WIRED", "USB" -> Icons.Default.Headphones
                            else -> Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = BossCyanLight,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_output_prefix, state.selectedOutputLabel),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                DropdownMenu(
                    expanded = outputMenuOpen,
                    onDismissRequest = { outputMenuOpen = false },
                    modifier = Modifier.background(StudioSurfaceElevated),
                ) {
                    state.outputOptions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${option.label}  [${option.typeTag}]",
                                    color = if (option.id == state.selectedOutputId) BossCyanLight else PanelLabelWhite,
                                    fontWeight = if (option.id == state.selectedOutputId) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            },
                            onClick = {
                                outputMenuOpen = false
                                onSelectOutput(option)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalMeterBar(
    level: Float,
    modifier: Modifier = Modifier,
) {
    val segments = 20
    val activeSegments = (level.coerceIn(0f, 1f) * segments).roundToInt()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until segments) {
            val isOn = i < activeSegments
            val color = when {
                !isOn -> Color(0xFF282B33)
                i >= 16 -> MeterRed
                i >= 12 -> MeterAmber
                else -> MeterGreen
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun PedalGuideCard(
    activeMode: DelayMode,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.guide_title),
                style = MaterialTheme.typography.titleMedium,
                color = PanelLabelWhite,
            )
            HorizontalDivider(color = StudioBorder.copy(alpha = 0.5f))
            ModeGuideRow(
                mode = DelayMode.SHORT_50MS,
                description = stringResource(R.string.guide_mode_s),
                isActive = activeMode == DelayMode.SHORT_50MS,
            )
            ModeGuideRow(
                mode = DelayMode.MEDIUM_200MS,
                description = stringResource(R.string.guide_mode_m),
                isActive = activeMode == DelayMode.MEDIUM_200MS,
            )
            ModeGuideRow(
                mode = DelayMode.LONG_800MS,
                description = stringResource(R.string.guide_mode_l),
                isActive = activeMode == DelayMode.LONG_800MS,
            )
            ModeGuideRow(
                mode = DelayMode.SHORT_LOOP,
                description = stringResource(R.string.guide_mode_sl),
                isActive = activeMode == DelayMode.SHORT_LOOP,
            )
        }
    }
}

@Composable
private fun ModeGuideRow(
    mode: DelayMode,
    description: String,
    isActive: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) BossCyanCore.copy(alpha = 0.14f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
            ),
            color = if (isActive) BossCyanLight else CreditSilver,
            modifier = Modifier.width(86.dp),
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = if (isActive) PanelLabelWhite else CreditSilver.copy(alpha = 0.78f),
        )
    }
}
