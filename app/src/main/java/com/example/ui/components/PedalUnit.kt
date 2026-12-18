package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DelayMode
import com.example.model.PedalUiState
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BevelStep1
import com.example.ui.theme.BevelStep2
import com.example.ui.theme.BevelStep3
import com.example.ui.theme.BevelStep4
import com.example.ui.theme.BevelStep5
import com.example.ui.theme.BevelStep6
import com.example.ui.theme.BossCyanGlow
import com.example.ui.theme.BossSilkscreenBlue
import com.example.ui.theme.DotBright
import com.example.ui.theme.DotSlate
import com.example.ui.theme.LedBezel
import com.example.ui.theme.LedOffCore
import com.example.ui.theme.LedOffEdge
import com.example.ui.theme.LedOffHighlight
import com.example.ui.theme.LedOnCore
import com.example.ui.theme.LedOnEdge
import com.example.ui.theme.LedOnHighlight
import com.example.ui.theme.MetalBright
import com.example.ui.theme.MetalDark
import com.example.ui.theme.MetalDeep
import com.example.ui.theme.MetalMid
import com.example.ui.theme.PanelDeep
import com.example.ui.theme.PanelLabelWhite
import com.example.ui.theme.PanelMid
import com.example.ui.theme.PanelTop
import com.example.ui.theme.PedalCreamBottom
import com.example.ui.theme.PedalCreamLow
import com.example.ui.theme.PedalCreamMid
import com.example.ui.theme.PedalCreamTop
import com.example.ui.theme.PedalHighlightWhite
import com.example.ui.theme.PedalShadowOlive
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun PedalUnit(
    state: PedalUiState,
    onLevelChange: (Float) -> Unit,
    onFeedbackChange: (Float) -> Unit,
    onTimeChange: (Float) -> Unit,
    onSelectMode: (DelayMode) -> Unit,
    onCycleMode: () -> Unit,
    onFootswitchTap: () -> Unit,
    onFootswitchLongPress: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Precompute vertical brushed grain streaks deterministically
    val grainOffsets = remember {
        val rng = Random(42)
        List(70) {
            Triple(
                rng.nextFloat(), // x fraction
                rng.nextFloat() * 0.06f, // alpha
                rng.nextBoolean(), // dark vs light
            )
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(0.56f)
            .graphicsLayer {
                rotationX = 5.5f
                rotationY = -1.8f
                cameraDistance = 18f * density
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val bodyRadius = w * 0.036f
            val jackW = w * 0.040f
            val jackH = h * 0.175f
            val jackTop = h * 0.355f

            // Ambient floor shadow directly under pedal
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = h * 0.025f)
                    .width(w * 0.94f)
                    .height(h * 0.05f)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xDD000000), Color.Transparent),
                        ),
                    ),
            )

            // Left metallic side jack (OUTPUT)
            SideJack(
                isLeft = true,
                modifier = Modifier
                    .offset(x = -jackW * 0.65f, y = jackTop)
                    .width(jackW)
                    .height(jackH),
            )

            // Right metallic side jack (INPUT)
            SideJack(
                isLeft = false,
                modifier = Modifier
                    .offset(x = w - jackW * 0.35f, y = jackTop)
                    .width(jackW)
                    .height(jackH),
            )

            // 3D stacked chassis extrusion bevel steps
            val bevelSteps = listOf(
                BevelStep6 to 11.dp,
                BevelStep5 to 9.dp,
                BevelStep4 to 7.dp,
                BevelStep3 to 5.dp,
                BevelStep2 to 3.dp,
                BevelStep1 to 1.5.dp,
            )
            for ((color, offsetY) in bevelSteps) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(y = offsetY)
                        .clip(RoundedCornerShape(bodyRadius))
                        .background(color),
                )
            }

            // Main cream enamel pedal chassis
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = 18.dp, shape = RoundedCornerShape(bodyRadius))
                    .clip(RoundedCornerShape(bodyRadius))
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to PedalCreamTop,
                                0.38f to PedalCreamMid,
                                0.62f to PedalCreamLow,
                                1.0f to PedalCreamBottom,
                            ),
                        ),
                    )
                    .border(1.2.dp, PedalHighlightWhite, RoundedCornerShape(bodyRadius)),
            ) {
                // Brushed enamel metallic sheen & subtle noise grain
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Horizontal lighting sheen
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x28000000),
                                0.07f to Color(0x45FFFFFF),
                                0.16f to Color.Transparent,
                                0.50f to Color(0x30FFFFFF),
                                0.84f to Color.Transparent,
                                0.93f to Color(0x20FFFFFF),
                                1.0f to Color(0x28000000),
                            ),
                        ),
                    )
                    // Bottom subtle olive bevel tint
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x35FFFFFF),
                                0.12f to Color.Transparent,
                                0.88f to Color.Transparent,
                                1.0f to PedalShadowOlive.copy(alpha = 0.25f),
                            ),
                        ),
                    )
                    // Subtle vertical metallic brush grain
                    for ((fx, alpha, isDark) in grainOffsets) {
                        val x = size.width * fx
                        drawLine(
                            color = if (isDark) Color(0xFF4A4636).copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.4f,
                        )
                    }
                }

                // === TOP RECESSED CHARCOAL CONTROL PANEL ===
                val panelLeft = w * 0.05f
                val panelTop = h * 0.035f
                val panelW = w * 0.90f
                val panelH = h * 0.305f
                val panelRadius = w * 0.055f

                Box(
                    modifier = Modifier
                        .offset(x = panelLeft, y = panelTop)
                        .width(panelW)
                        .height(panelH)
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(panelRadius))
                        .clip(RoundedCornerShape(panelRadius))
                        .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(panelRadius))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(PanelTop, PanelMid, PanelDeep),
                                center = Offset.Zero,
                                radius = Float.POSITIVE_INFINITY,
                            ),
                        ),
                ) {
                    // Inner recessed vignette inside control panel
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xBB000000), Color.Transparent, Color(0x88000000)),
                            ),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(panelRadius.toPx(), panelRadius.toPx()),
                        )
                    }
                }

                // CHECK label
                PedalPanelLabel(
                    text = stringResource(R.string.label_check),
                    fontSizeSp = w.value * 0.042f,
                    color = PanelLabelWhite,
                    modifier = Modifier
                        .offset(y = h * 0.042f)
                        .align(Alignment.TopCenter),
                )

                // Red glowing CHECK LED indicator
                CheckLed(
                    lit = state.ledLit,
                    isRecordingLoop = state.loopRecording,
                    diameter = w * 0.048f,
                    modifier = Modifier
                        .offset(y = h * 0.072f)
                        .align(Alignment.TopCenter),
                )

                // Top knob labels (E.LEVEL, FEEDBACK, TIME)
                val mainLabelSp = w.value * 0.040f
                val smLabelSp = w.value * 0.030f
                val knobSize = w * 0.165f
                val knobTop = h * 0.200f

                CenterAlignedLabel(
                    text = stringResource(R.string.label_e_level),
                    fontSizeSp = mainLabelSp,
                    centerX = w * 0.205f,
                    topY = h * 0.162f,
                    color = PanelLabelWhite,
                )
                CenterAlignedLabel(
                    text = stringResource(R.string.label_feedback),
                    fontSizeSp = mainLabelSp,
                    centerX = w * 0.405f,
                    topY = h * 0.162f,
                    color = PanelLabelWhite,
                )
                CenterAlignedLabel(
                    text = stringResource(R.string.label_time),
                    fontSizeSp = mainLabelSp,
                    centerX = w * 0.605f,
                    topY = h * 0.162f,
                    color = PanelLabelWhite,
                )

                // Mode labels stacked cleanly above MODE knob (tappable directly too!)
                ModeLabelRow(
                    text = stringResource(R.string.label_mode_sl),
                    isActive = state.mode == DelayMode.SHORT_LOOP,
                    fontSizeSp = smLabelSp,
                    onClick = { onSelectMode(DelayMode.SHORT_LOOP) },
                    modifier = Modifier.offset(x = w * 0.705f, y = h * 0.095f),
                )
                ModeLabelRow(
                    text = stringResource(R.string.label_mode_l),
                    isActive = state.mode == DelayMode.LONG_800MS,
                    fontSizeSp = smLabelSp,
                    onClick = { onSelectMode(DelayMode.LONG_800MS) },
                    modifier = Modifier.offset(x = w * 0.728f, y = h * 0.120f),
                )
                ModeLabelRow(
                    text = stringResource(R.string.label_mode_m),
                    isActive = state.mode == DelayMode.MEDIUM_200MS,
                    fontSizeSp = smLabelSp,
                    onClick = { onSelectMode(DelayMode.MEDIUM_200MS) },
                    modifier = Modifier.offset(x = w * 0.720f, y = h * 0.145f),
                )
                ModeLabelRow(
                    text = stringResource(R.string.label_mode_s),
                    isActive = state.mode == DelayMode.SHORT_50MS,
                    fontSizeSp = smLabelSp,
                    onClick = { onSelectMode(DelayMode.SHORT_50MS) },
                    modifier = Modifier.offset(x = w * 0.700f, y = h * 0.170f),
                )

                // MODE bottom label
                CenterAlignedLabel(
                    text = stringResource(R.string.label_mode),
                    fontSizeSp = mainLabelSp,
                    centerX = w * 0.805f,
                    topY = h * 0.298f,
                    color = PanelLabelWhite,
                )

                // SET TEMPO: HOLD legend
                Text(
                    text = stringResource(R.string.label_set_tempo_hold),
                    style = TextStyle(
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (w.value * 0.030f).sp,
                        letterSpacing = 0.4.sp,
                        color = PanelLabelWhite.copy(alpha = 0.9f),
                    ),
                    modifier = Modifier.offset(x = w * 0.115f, y = h * 0.308f),
                )

                // 4 cyan rotary knobs
                ContinuousRotaryKnob(
                    value = state.level,
                    onValueChange = onLevelChange,
                    description = stringResource(
                        R.string.cd_knob_description,
                        stringResource(R.string.label_e_level),
                        (state.level * 100f).roundToInt(),
                    ),
                    tag = "knob_level",
                    modifier = Modifier
                        .offset(x = w * 0.205f - knobSize * 0.5f, y = knobTop)
                        .size(knobSize),
                )
                ContinuousRotaryKnob(
                    value = state.feedback,
                    onValueChange = onFeedbackChange,
                    description = stringResource(
                        R.string.cd_knob_description,
                        stringResource(R.string.label_feedback),
                        (state.feedback * 100f).roundToInt(),
                    ),
                    tag = "knob_feedback",
                    modifier = Modifier
                        .offset(x = w * 0.405f - knobSize * 0.5f, y = knobTop)
                        .size(knobSize),
                )
                ContinuousRotaryKnob(
                    value = state.time,
                    onValueChange = onTimeChange,
                    description = stringResource(
                        R.string.cd_knob_description,
                        stringResource(R.string.label_time),
                        (state.time * 100f).roundToInt(),
                    ),
                    tag = "knob_time",
                    modifier = Modifier
                        .offset(x = w * 0.605f - knobSize * 0.5f, y = knobTop)
                        .size(knobSize),
                )
                ModeRotaryKnob(
                    mode = state.mode,
                    onSelectMode = onSelectMode,
                    onCycleMode = onCycleMode,
                    description = stringResource(R.string.cd_mode_knob, state.mode.label),
                    tag = "knob_mode",
                    modifier = Modifier
                        .offset(x = w * 0.805f - knobSize * 0.5f, y = knobTop)
                        .size(knobSize),
                )

                // Silver min/max marker dots beneath knobs
                val dotSize = w * 0.021f
                val dotY = h * 0.296f
                listOf(0.13f, 0.28f, 0.33f, 0.48f, 0.53f, 0.68f).forEach { fx ->
                    Box(
                        modifier = Modifier
                            .offset(x = w * fx - dotSize * 0.5f, y = dotY - dotSize * 0.5f)
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(DotBright, DotSlate),
                                ),
                            ),
                    )
                }

                // === MIDDLE SILKSCREEN JACK LABELS & MODEL WORDMARK ===
                val arrowSp = w.value * 0.052f
                SilkscreenText(
                    text = "◄ ${stringResource(R.string.label_output)}",
                    fontSizeSp = arrowSp,
                    modifier = Modifier.offset(x = w * 0.08f, y = h * 0.405f),
                )
                SilkscreenText(
                    text = "◄ ${stringResource(R.string.label_direct_out)}",
                    fontSizeSp = arrowSp,
                    modifier = Modifier.offset(x = w * 0.08f, y = h * 0.462f),
                )
                SilkscreenText(
                    text = "${stringResource(R.string.label_input)} ◄",
                    fontSizeSp = arrowSp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = -w * 0.08f, y = h * 0.405f),
                )
                SilkscreenText(
                    text = "${stringResource(R.string.label_tempo)} ◄",
                    fontSizeSp = arrowSp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = -w * 0.08f, y = h * 0.462f),
                )

                // Classic "Digital Delay" & "DD-3T" title
                Text(
                    text = stringResource(R.string.label_digital_delay),
                    style = TextStyle(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (w.value * 0.118f).sp,
                        letterSpacing = (-0.8).sp,
                        color = BossSilkscreenBlue,
                        shadow = Shadow(
                            color = Color(0xCCFFFFFF),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 0f,
                        ),
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = h * 0.530f),
                )

                Text(
                    text = stringResource(R.string.label_model),
                    style = TextStyle(
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (w.value * 0.095f).sp,
                        letterSpacing = 0.6.sp,
                        color = BossSilkscreenBlue,
                        shadow = Shadow(
                            color = Color(0xCCFFFFFF),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 0f,
                        ),
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = -w * 0.105f, y = h * 0.602f),
                )

                // === RUBBER FOOTSWITCH PLATE ===
                FootswitchPlate(
                    onTap = onFootswitchTap,
                    onLongPress = onFootswitchLongPress,
                    onOpenInstagram = onOpenInstagram,
                    modifier = Modifier
                        .offset(x = w * 0.075f, y = h * 0.678f)
                        .width(w * 0.85f)
                        .height(h * 0.275f),
                )
            }
        }
    }
}

@Composable
private fun SideJack(
    isLeft: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = if (isLeft) {
        RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)
    } else {
        RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)
    }
    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to MetalBright,
                        0.38f to MetalDark,
                        0.62f to MetalMid,
                        1.0f to MetalDeep,
                    ),
                ),
            )
            .border(0.8.dp, Color(0x88FFFFFF), shape),
    )
}

@Composable
private fun CheckLed(
    lit: Boolean,
    isRecordingLoop: Boolean,
    diameter: Dp,
    modifier: Modifier = Modifier,
) {
    val cdLed = stringResource(if (lit) R.string.cd_led_on else R.string.cd_led_off)
    val haloAlpha = if (lit) 0.85f else 0f
    val coreColor by animateColorAsState(
        targetValue = when {
            isRecordingLoop -> BossCyanGlow
            lit -> LedOnCore
            else -> LedOffCore
        },
        animationSpec = tween(durationMillis = 60),
        label = "led_core",
    )

    Box(
        modifier = modifier
            .size(diameter * 2.2f)
            .semantics { contentDescription = cdLed },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = diameter.toPx() * 0.5f
            // Outer glow halo bloom when active
            if (lit || isRecordingLoop) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isRecordingLoop) BossCyanGlow else LedOnCore).copy(alpha = haloAlpha),
                            Color.Transparent,
                        ),
                    ),
                    radius = r * 2.3f,
                )
            }
            // Dark recessed bezel
            drawCircle(
                color = LedBezel,
                radius = r * 1.32f,
            )
            // Glass LED dome
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (lit || isRecordingLoop) {
                        listOf(
                            if (isRecordingLoop) Color.White else LedOnHighlight,
                            coreColor,
                            if (isRecordingLoop) BossSilkscreenBlue else LedOnEdge,
                        )
                    } else {
                        listOf(LedOffHighlight, LedOffCore, LedOffEdge)
                    },
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.28f),
                    radius = r * 1.35f,
                ),
                radius = r,
            )
        }
    }
}

@Composable
private fun PedalPanelLabel(
    text: String,
    fontSizeSp: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 0.6.sp,
            color = color,
        ),
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun CenterAlignedLabel(
    text: String,
    fontSizeSp: Float,
    centerX: Dp,
    topY: Dp,
    color: Color,
) {
    val labelWidth = 84.dp
    Text(
        text = text,
        style = TextStyle(
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 0.4.sp,
            color = color,
        ),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier
            .offset(x = centerX - labelWidth * 0.5f, y = topY)
            .width(labelWidth),
    )
}

@Composable
private fun ModeLabelRow(
    text: String,
    isActive: Boolean,
    fontSizeSp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(
        targetValue = if (isActive) BossCyanGlow else PanelLabelWhite,
        animationSpec = tween(durationMillis = 140),
        label = "mode_label_color",
    )
    Text(
        text = text,
        style = TextStyle(
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 0.3.sp,
            color = color,
            shadow = if (isActive) {
                Shadow(color = BossCyanGlow.copy(alpha = 0.8f), blurRadius = 10f)
            } else {
                Shadow.None
            },
        ),
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 1.dp),
    )
}

@Composable
private fun SilkscreenText(
    text: String,
    fontSizeSp: Float,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 0.5.sp,
            color = BossSilkscreenBlue,
            shadow = Shadow(
                color = Color(0xBBFFFFFF),
                offset = Offset(0f, 1.2f),
                blurRadius = 0f,
            ),
        ),
        maxLines = 1,
        modifier = modifier,
    )
}
