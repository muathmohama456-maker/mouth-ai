package com.awn.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.awn.assistant.engine.VoiceState
import com.awn.assistant.ui.theme.AmberInfo
import com.awn.assistant.ui.theme.TealAccent
import com.awn.assistant.ui.theme.TealGlow

@Composable
fun VoiceOrb(
    state: VoiceState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    val infinite = rememberInfiniteTransition(label = "orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == VoiceState.LISTENING) 550 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val smoothRms by animateFloatAsState(
        targetValue = if (state == VoiceState.LISTENING) rmsLevel else 0f,
        animationSpec = tween(100),
        label = "rms"
    )

    val coreColor = when (state) {
        VoiceState.LISTENING -> TealGlow
        VoiceState.PROCESSING -> AmberInfo
        VoiceState.SPEAKING -> Color(0xFF4BE0FF)
        VoiceState.IDLE -> TealAccent
    }

    val dynamicScale = when (state) {
        VoiceState.LISTENING -> pulse + smoothRms * 0.14f
        VoiceState.SPEAKING -> pulse
        else -> 1f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Acoustic glowing rings canvas
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f

            // Soft radial ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = if (state == VoiceState.IDLE) 0.16f else 0.34f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * dynamicScale
                ),
                radius = maxRadius,
                center = center
            )

            // Outer animated dashed/arc ring
            if (state == VoiceState.PROCESSING || state == VoiceState.LISTENING || state == VoiceState.SPEAKING) {
                drawArc(
                    color = coreColor.copy(alpha = 0.72f),
                    startAngle = rotation,
                    sweepAngle = if (state == VoiceState.PROCESSING) 110f else 220f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(center.x - maxRadius * 0.76f, center.y - maxRadius * 0.76f),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 1.52f, maxRadius * 1.52f)
                )
            } else {
                drawCircle(
                    color = coreColor.copy(alpha = 0.25f),
                    radius = maxRadius * 0.74f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Interactive core button
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(size * 0.58f)
                .scale(if (state == VoiceState.LISTENING) 1f + smoothRms * 0.12f else 1f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            coreColor,
                            coreColor.copy(alpha = 0.65f)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = 0.35f),
                    shape = CircleShape
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            val icon = when (state) {
                VoiceState.LISTENING -> Icons.Rounded.Stop
                VoiceState.SPEAKING -> Icons.Rounded.GraphicEq
                VoiceState.PROCESSING -> Icons.Rounded.GraphicEq
                VoiceState.IDLE -> Icons.Rounded.Mic
            }
            Icon(
                imageVector = icon,
                contentDescription = "تحدث مع mouth AI",
                tint = Color(0xFF04211B),
                modifier = Modifier.size(size * 0.26f)
            )
        }
    }
}
