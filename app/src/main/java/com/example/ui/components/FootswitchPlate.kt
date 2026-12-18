package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BossCyanLight
import com.example.ui.theme.CreditSilver
import com.example.ui.theme.FootBorderOlive
import com.example.ui.theme.FootLipShadow
import com.example.ui.theme.FootLogoBlack
import com.example.ui.theme.FootRubberBottom
import com.example.ui.theme.FootRubberMid
import com.example.ui.theme.FootRubberTop
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FootswitchPlate(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    var isPressed by remember { mutableStateOf(false) }

    val travelY by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "footswitch_travel",
    )

    val cdFootswitch = stringResource(R.string.cd_footswitch)
    val cdQr = stringResource(R.string.cd_instagram_qr)

    BoxWithConstraints(modifier = modifier) {
        val pedalWidth = maxWidth
        val bossFontSize = (pedalWidth.value * 0.145f).sp
        val creditFontSize = (pedalWidth.value * 0.036f).sp
        val qrSize = (pedalWidth * 0.21f).coerceAtLeast(48.dp)
        val cornerRadius = pedalWidth * 0.055f

        // Bottom 3D lip shadow under the rubber pad
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 5.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(FootLipShadow),
        )

        // Interactive ribbed rubber stomp pad
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = travelY)
                .shadow(elevation = if (isPressed) 2.dp else 7.dp, shape = RoundedCornerShape(cornerRadius))
                .clip(RoundedCornerShape(cornerRadius))
                .border(1.5.dp, FootBorderOlive, RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = listOf(FootRubberTop, FootRubberMid, FootRubberBottom),
                        start = Offset.Zero,
                        end = Offset(0f, Float.POSITIVE_INFINITY),
                    ),
                )
                .testTag("footswitch_button")
                .semantics {
                    contentDescription = cdFootswitch
                    role = Role.Button
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isPressed = true
                        var longPressed = false
                        val holdJob = scope.launch {
                            delay(800L)
                            longPressed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnLongPress()
                        }
                        val up = waitForUpOrCancellation()
                        holdJob.cancel()
                        isPressed = false
                        if (up != null && !longPressed) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnTap()
                        }
                    }
                },
        ) {
            // Subtle horizontal rubber tread ridges
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 4.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0x0DFFFFFF),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                    y += step
                }
                // Inner top rim gleam
                drawLine(
                    color = Color(0x38FFFFFF),
                    start = Offset(size.width * 0.06f, 2f),
                    end = Offset(size.width * 0.94f, 2f),
                    strokeWidth = 2f,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Embossed BOSS box logo
                Box(
                    modifier = Modifier
                        .border(
                            width = 1.6.dp,
                            color = FootLogoBlack,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 7.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_boss),
                        style = TextStyle(
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = bossFontSize,
                            letterSpacing = 2.sp,
                            color = FootLogoBlack,
                            shadow = Shadow(
                                color = Color(0x55FFFFFF),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 0f,
                            ),
                        ),
                    )
                }

                // Creator credit row (tappable -> Instagram)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(
                            onClickLabel = cdQr,
                            onClick = onOpenInstagram,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_credit_prefix),
                        style = TextStyle(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = creditFontSize,
                            letterSpacing = 0.4.sp,
                            color = CreditSilver,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.label_credit_handle),
                        style = TextStyle(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = creditFontSize,
                            letterSpacing = 0.4.sp,
                            color = BossCyanLight,
                        ),
                    )
                }

                // Instagram QR code badge
                Box(
                    modifier = Modifier
                        .size(qrSize)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.5.dp, BossCyanLight.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .testTag("instagram_qr_button")
                        .clickable(
                            onClickLabel = cdQr,
                            onClick = onOpenInstagram,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.instagram_qr),
                        contentDescription = cdQr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp),
                    )
                }
            }
        }
    }
}
