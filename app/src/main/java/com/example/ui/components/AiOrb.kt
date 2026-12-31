package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.SkyGlow
import com.example.ui.theme.SuccessMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    GENERATING,
    ERROR
}

@Composable
fun AyAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    state: OrbState = OrbState.IDLE,
    showMonogram: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "ay_orb")

    val cycleDuration = when (state) {
        OrbState.THINKING, OrbState.GENERATING -> 2600
        OrbState.LISTENING -> 1400
        OrbState.SPEAKING -> 1800
        else -> 6800
    }

    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val pulseDuration = when (state) {
        OrbState.LISTENING -> 650
        OrbState.SPEAKING -> 750
        OrbState.THINKING, OrbState.GENERATING -> 950
        else -> 2800
    }

    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = if (state == OrbState.LISTENING || state == OrbState.SPEAKING) 1.09f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_wave"
    )

    val (coreColor, midColor, outerGlow) = when (state) {
        OrbState.ERROR -> Triple(Color(0xFFFF9AAD), ErrorCoral, Color(0xFF7F1D32))
        OrbState.LISTENING -> Triple(Color(0xFFD6F7FF), SuccessMint, ElectricBlue)
        OrbState.SPEAKING -> Triple(Color.White, LuminousCyan, ElectricBlue)
        OrbState.GENERATING -> Triple(Color(0xFFE0F2FE), ElectricBlue, Color(0xFF6366F1))
        else -> Triple(Color(0xFFD8F3FF), ElectricBlue, CobaltPrimary)
    }

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val sphereRadius = radius * 0.66f * pulse

        // Outer soft bloom halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    midColor.copy(alpha = 0.36f),
                    outerGlow.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * pulse
            ),
            radius = radius * pulse,
            center = center
        )

        // Subtle tilted orbital light rings
        rotate(degrees = rotation * 0.55f, pivot = center) {
            drawOval(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        LuminousCyan.copy(alpha = 0.85f),
                        ElectricBlue.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center
                ),
                topLeft = Offset(center.x - radius * 0.90f, center.y - radius * 0.54f),
                size = Size(radius * 1.80f, radius * 1.08f),
                style = Stroke(width = radius * 0.032f, cap = StrokeCap.Round)
            )
        }

        rotate(degrees = -rotation * 0.38f + 52f, pivot = center) {
            drawOval(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        SkyGlow.copy(alpha = 0.68f),
                        CobaltPrimary.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = center
                ),
                topLeft = Offset(center.x - radius * 0.86f, center.y - radius * 0.50f),
                size = Size(radius * 1.72f, radius * 1.00f),
                style = Stroke(width = radius * 0.022f, cap = StrokeCap.Round)
            )
        }

        // Main glassmorphic energy sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = 0.96f),
                    midColor.copy(alpha = 0.88f),
                    outerGlow.copy(alpha = 0.92f),
                    Color(0xFF041436)
                ),
                center = Offset(
                    center.x - sphereRadius * 0.22f * cos(wavePhase),
                    center.y - sphereRadius * 0.22f * sin(wavePhase)
                ),
                radius = sphereRadius * 1.35f
            ),
            radius = sphereRadius,
            center = center
        )

        // Plasma arc sweep inside orb
        rotate(degrees = rotation, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.58f),
                        LuminousCyan.copy(alpha = 0.72f),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(center.x - sphereRadius * 0.78f, center.y - sphereRadius * 0.78f),
                size = Size(sphereRadius * 1.56f, sphereRadius * 1.56f),
                style = Stroke(width = sphereRadius * 0.14f, cap = StrokeCap.Round)
            )
        }

        // Crisp rim highlight
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.78f),
                    LuminousCyan.copy(alpha = 0.35f),
                    CobaltPrimary.copy(alpha = 0.6f)
                ),
                start = Offset(center.x - sphereRadius, center.y - sphereRadius),
                end = Offset(center.x + sphereRadius, center.y + sphereRadius)
            ),
            radius = sphereRadius,
            center = center,
            style = Stroke(width = (radius * 0.032f).coerceAtLeast(1.2f))
        )

        // Specular top-left glass reflection
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(center.x - sphereRadius * 0.32f, center.y - sphereRadius * 0.32f),
                radius = sphereRadius * 0.45f
            ),
            radius = sphereRadius * 0.45f,
            center = Offset(center.x - sphereRadius * 0.32f, center.y - sphereRadius * 0.32f)
        )

        // Geometric "AY" monogram core
        if (showMonogram && size >= 28.dp) {
            val s = sphereRadius * 0.52f
            val strokeW = (sphereRadius * 0.115f).coerceAtLeast(1.6f)
            val aPath = Path().apply {
                moveTo(center.x - s * 0.62f, center.y + s * 0.55f)
                lineTo(center.x, center.y - s * 0.72f)
                lineTo(center.x + s * 0.62f, center.y + s * 0.55f)
            }
            val yPath = Path().apply {
                moveTo(center.x - s * 0.36f, center.y - s * 0.02f)
                lineTo(center.x, center.y + s * 0.36f)
                lineTo(center.x + s * 0.36f, center.y - s * 0.02f)
                moveTo(center.x, center.y + s * 0.36f)
                lineTo(center.x, center.y + s * 0.80f)
            }
            drawPath(
                path = aPath,
                color = Color.White.copy(alpha = 0.94f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawPath(
                path = yPath,
                color = Color(0xFFD6F7FF),
                style = Stroke(width = strokeW * 0.88f, cap = StrokeCap.Round)
            )
        }
    }
}
