package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.model.DelayMode
import com.example.ui.theme.BossCyanBright
import com.example.ui.theme.BossCyanCore
import com.example.ui.theme.BossCyanDark
import com.example.ui.theme.BossCyanDeep
import com.example.ui.theme.BossCyanLight
import com.example.ui.theme.KnobOuterRing
import com.example.ui.theme.KnobRimBlack
import com.example.ui.theme.KnobRimSlate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ContinuousRotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    description: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val currentValue by rememberUpdatedState(value)
    val currentCallback by rememberUpdatedState(onValueChange)
    val angleDeg = -135f + value.coerceIn(0f, 1f) * 270f

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                var dragStartValue = 0f
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        dragStartValue = currentValue
                        accumulatedDrag = 0f
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDrag -= dragAmount
                        val sensitivity = (size.height * 2.4f).coerceAtLeast(140f)
                        val updated = (dragStartValue + accumulatedDrag / sensitivity).coerceIn(0f, 1f)
                        currentCallback(updated)
                    },
                )
            },
    ) {
        KnobVisual(
            angleDeg = angleDeg,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ModeRotaryKnob(
    mode: DelayMode,
    onSelectMode: (DelayMode) -> Unit,
    onCycleMode: () -> Unit,
    description: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val currentMode by rememberUpdatedState(mode)
    val currentSelect by rememberUpdatedState(onSelectMode)
    val currentCycle by rememberUpdatedState(onCycleMode)

    val animatedAngle by animateFloatAsState(
        targetValue = mode.knobAngleDeg,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "mode_knob_angle",
    )

    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentCycle()
                    },
                )
            }
            .pointerInput(Unit) {
                var startOrdinal = 0
                detectHorizontalDragGestures(
                    onDragStart = {
                        startOrdinal = currentMode.ordinal
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        val stepPx = (size.width * 0.55f).coerceAtLeast(36f)
                        val targetIdx = (startOrdinal + (dragAccumulator / stepPx).roundToInt())
                            .coerceIn(0, DelayMode.entries.lastIndex)
                        val nextMode = DelayMode.fromIndex(targetIdx)
                        if (nextMode != currentMode) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentSelect(nextMode)
                        }
                    },
                )
            },
    ) {
        KnobVisual(
            angleDeg = animatedAngle,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun KnobVisual(
    angleDeg: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.5f
        val center = Offset(w * 0.5f, h * 0.5f)

        // Deep drop shadow under knob
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xEE000000), Color(0x88000000), Color.Transparent),
                center = center.copy(y = center.y + radius * 0.14f),
                radius = radius * 1.18f,
            ),
            radius = radius * 1.18f,
            center = center.copy(y = center.y + radius * 0.14f),
        )

        // Outer metallic skirt ring
        drawCircle(
            color = KnobOuterRing,
            radius = radius * 1.03f,
            center = center,
        )
        drawCircle(
            color = KnobRimBlack,
            radius = radius * 0.99f,
            center = center,
        )

        // Knurled scalloped gear ticks around perimeter
        val teethCount = 36
        for (i in 0 until teethCount) {
            val theta = (i * (360f / teethCount)) * (PI / 180.0)
            val tickColor = if (i % 2 == 0) KnobRimSlate else KnobRimBlack
            val rInner = radius * 0.80f
            val rOuter = radius * 0.99f
            drawLine(
                color = tickColor,
                start = Offset(
                    center.x + (cos(theta) * rInner).toFloat(),
                    center.y + (sin(theta) * rInner).toFloat(),
                ),
                end = Offset(
                    center.x + (cos(theta) * rOuter).toFloat(),
                    center.y + (sin(theta) * rOuter).toFloat(),
                ),
                strokeWidth = radius * 0.10f,
            )
        }

        // Main cyan fluted dome body
        val domeRadius = radius * 0.89f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    BossCyanBright,
                    BossCyanLight,
                    BossCyanCore,
                    BossCyanDark,
                    BossCyanDeep,
                ),
                center = Offset(center.x - domeRadius * 0.34f, center.y - domeRadius * 0.42f),
                radius = domeRadius * 1.65f,
            ),
            radius = domeRadius,
            center = center,
        )

        // Subtle recessed ring groove
        drawCircle(
            color = Color(0x33000000),
            radius = domeRadius * 0.84f,
            center = center,
            style = Stroke(width = radius * 0.03f),
        )

        // Specular upper sheen arc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FFFFFF), Color.Transparent),
                center = Offset(center.x - domeRadius * 0.28f, center.y - domeRadius * 0.35f),
                radius = domeRadius * 0.65f,
            ),
            radius = domeRadius * 0.82f,
            center = center,
        )

        // Crisp black pointer indicator slot
        rotate(degrees = angleDeg, pivot = center) {
            val pointerWidth = radius * 0.14f
            val pointerHeight = domeRadius * 0.74f
            val topLeft = Offset(
                center.x - pointerWidth * 0.5f,
                center.y - domeRadius * 0.90f,
            )
            // Subtle white rim glow behind pointer
            drawRoundRect(
                color = Color(0x44FFFFFF),
                topLeft = Offset(topLeft.x - 0.8f, topLeft.y - 0.8f),
                size = Size(pointerWidth + 1.6f, pointerHeight + 1.6f),
                cornerRadius = CornerRadius(pointerWidth * 0.5f, pointerWidth * 0.5f),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF000000), Color(0xFF282A2F), Color(0xFF000000)),
                    startX = topLeft.x,
                    endX = topLeft.x + pointerWidth,
                ),
                topLeft = topLeft,
                size = Size(pointerWidth, pointerHeight),
                cornerRadius = CornerRadius(pointerWidth * 0.5f, pointerWidth * 0.5f),
            )
        }
    }
}
