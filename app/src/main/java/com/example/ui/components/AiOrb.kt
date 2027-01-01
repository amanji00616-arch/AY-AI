package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ConnectionStatus
import com.example.data.voice.SpeechPlaybackStatus
import com.example.data.voice.VoiceUiState
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLavender
import com.example.ui.theme.GalaxyMagenta
import com.example.ui.theme.GalaxyMint
import com.example.ui.theme.GalaxyTeal
import com.example.ui.theme.NeonPink
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    GENERATING,
    ERROR,
    OFFLINE
}

/**
 * Single source of truth mapping real app/voice/network states to [OrbState] so the
 * central AY Interactive Orb and every small top Orb stay strictly synchronized.
 */
fun resolveOrbState(
    isOnline: Boolean,
    voiceState: VoiceUiState,
    isGenerating: Boolean,
    isSearchingWeb: Boolean,
    connectionStatus: ConnectionStatus,
    lastAssistantIsError: Boolean = false
): OrbState = when {
    !isOnline || connectionStatus == ConnectionStatus.OFFLINE -> OrbState.OFFLINE
    voiceState.isListening -> OrbState.LISTENING
    voiceState.isFinalizingSpeech || isGenerating || isSearchingWeb -> OrbState.THINKING
    voiceState.ttsStatus == SpeechPlaybackStatus.PLAYING -> OrbState.SPEAKING
    !voiceState.sttError.isNullOrBlank() || connectionStatus == ConnectionStatus.API_ERROR || lastAssistantIsError -> OrbState.ERROR
    else -> OrbState.IDLE
}

@Composable
fun AyAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    state: OrbState = OrbState.IDLE,
    showMonogram: Boolean = true
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val rotation: Float
    val pulse: Float
    val wavePhase: Float

    if (reducedMotion) {
        rotation = 28f
        pulse = if (state == OrbState.OFFLINE) 0.98f else 1.0f
        wavePhase = 0.7f
    } else {
        val transition = rememberInfiniteTransition(label = "ay_orb")

        val cycleDuration = when (state) {
            OrbState.LISTENING -> 2100
            OrbState.SPEAKING -> 2400
            OrbState.THINKING, OrbState.GENERATING -> 2900
            OrbState.ERROR -> 5200
            OrbState.OFFLINE -> 11500
            OrbState.IDLE -> 7600
        }

        val animRotation by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleDuration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_rotation"
        )

        val pulseDuration = when (state) {
            OrbState.LISTENING -> 600
            OrbState.SPEAKING -> 700
            OrbState.THINKING, OrbState.GENERATING -> 920
            OrbState.ERROR -> 1450
            OrbState.OFFLINE -> 3800
            OrbState.IDLE -> 2800
        }

        val animPulse by transition.animateFloat(
            initialValue = if (state == OrbState.OFFLINE) 0.96f else 0.93f,
            targetValue = when (state) {
                OrbState.LISTENING, OrbState.SPEAKING -> 1.08f
                OrbState.THINKING, OrbState.GENERATING -> 1.05f
                OrbState.OFFLINE -> 1.01f
                else -> 1.035f
            },
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_pulse"
        )

        val animWave by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (state == OrbState.OFFLINE) 6400 else 3400,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_wave"
        )

        rotation = animRotation
        pulse = animPulse
        wavePhase = animWave
    }

    val palette = when (state) {
        OrbState.ERROR -> OrbPalette(
            core = Color(0xFFFFB2C2),
            mid = ErrorCoral,
            outer = NeonPink,
            ringA = NeonPink,
            ringB = SoftGold,
            ringC = GalaxyMagenta,
            deep = Color(0xFF280B18),
            particle = Color(0xFFFFC1CE)
        )
        OrbState.OFFLINE -> OrbPalette(
            core = Color(0xFFB8CADB),
            mid = Color(0xFF47607E),
            outer = Color(0xFF223047),
            ringA = Color(0xFF6483A8),
            ringB = SoftGold.copy(alpha = 0.65f),
            ringC = GalaxyCyan.copy(alpha = 0.48f),
            deep = Color(0xFF0A1020),
            particle = Color(0xFF9DB5D1)
        )
        OrbState.LISTENING -> OrbPalette(
            core = Color(0xFFE0FFF9),
            mid = GalaxyTeal,
            outer = ElectricBlue,
            ringA = GalaxyMint,
            ringB = GalaxyCyan,
            ringC = SkyBlue,
            deep = Color(0xFF071B2E),
            particle = GalaxyMint
        )
        OrbState.SPEAKING -> OrbPalette(
            core = Color(0xFFF7FAFF),
            mid = GalaxyCyan,
            outer = RoyalPurple,
            ringA = SkyBlue,
            ringB = NeonPink,
            ringC = GalaxyMagenta,
            deep = Color(0xFF101336),
            particle = Color(0xFFE6FAFF)
        )
        OrbState.THINKING, OrbState.GENERATING -> OrbPalette(
            core = Color(0xFFEDE8FF),
            mid = RoyalPurple,
            outer = DeepViolet,
            ringA = GalaxyMagenta,
            ringB = GalaxyCyan,
            ringC = NeonPink,
            deep = Color(0xFF120C2B),
            particle = GalaxyLavender
        )
        OrbState.IDLE -> OrbPalette(
            core = Color(0xFFD9F3FF),
            mid = ElectricBlue,
            outer = RoyalPurple,
            ringA = GalaxyCyan,
            ringB = NeonPink,
            ringC = GalaxyMagenta,
            deep = Color(0xFF080D24),
            particle = SkyBlue
        )
    }

    val isTiny = size < 44.dp
    val particleCount = if (isTiny) 4 else if (size >= 140.dp) 12 else 8

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val sphereRadius = radius * 0.63f * pulse

            // Outer holographic cosmic bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.mid.copy(alpha = if (state == OrbState.OFFLINE) 0.22f else 0.44f),
                        palette.outer.copy(alpha = if (state == OrbState.OFFLINE) 0.12f else 0.26f),
                        palette.ringB.copy(alpha = if (state == OrbState.OFFLINE) 0.05f else 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.03f * pulse
                ),
                radius = radius * 1.03f * pulse,
                center = center
            )

            // Ring 1 — Blue / Sky Blue / Cyan tilted holographic ring
            rotate(degrees = rotation * 0.52f, pivot = center) {
                drawOval(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            SkyBlue.copy(alpha = if (state == OrbState.OFFLINE) 0.4f else 0.9f),
                            palette.ringA.copy(alpha = 0.92f),
                            ElectricBlue.copy(alpha = 0.55f),
                            palette.ringB.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.47f),
                    size = Size(radius * 1.88f, radius * 0.94f),
                    style = Stroke(
                        width = (radius * 0.033f).coerceAtLeast(1.4f),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Ring 2 — Purple / Magenta / Neon Pink tilted energy ring
            rotate(degrees = -rotation * 0.36f + 56f, pivot = center) {
                drawOval(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.ringB.copy(alpha = 0.88f),
                            palette.ringC.copy(alpha = 0.68f),
                            RoyalPurple.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    topLeft = Offset(center.x - radius * 0.89f, center.y - radius * 0.43f),
                    size = Size(radius * 1.78f, radius * 0.86f),
                    style = Stroke(
                        width = (radius * 0.026f).coerceAtLeast(1.1f),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Ring 3 — Counter-rotating outer holographic ring on medium/large orbs
            if (!isTiny) {
                rotate(degrees = rotation * 0.24f + 122f, pivot = center) {
                    drawOval(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.ringC.copy(alpha = 0.68f),
                                palette.ringA.copy(alpha = 0.48f),
                                palette.ringB.copy(alpha = 0.42f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.61f),
                        size = Size(radius * 1.92f, radius * 1.22f),
                        style = Stroke(
                            width = (radius * 0.017f).coerceAtLeast(1.0f),
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            // Lightweight orbiting glowing particles
            for (i in 0 until particleCount) {
                val baseAngle = (i.toFloat() / particleCount) * (2f * PI.toFloat())
                val direction = if (i % 2 == 0) 1f else -0.78f
                val angle = baseAngle + wavePhase * direction
                val orbitRx = radius * (0.76f + (i % 3) * 0.085f)
                val orbitRy = radius * (0.58f + (i % 2) * 0.19f)
                val px = center.x + orbitRx * cos(angle)
                val py = center.y + orbitRy * sin(angle)
                val twinkle = 0.45f + 0.55f * ((sin(wavePhase * 2f + i * 1.3f) + 1f) / 2f)
                val dotColor = when (i % 3) {
                    0 -> palette.ringA
                    1 -> palette.ringB
                    else -> palette.particle
                }
                val dotRadius = (radius * (0.018f + (i % 2) * 0.012f)).coerceAtLeast(1.5f)
                drawCircle(
                    color = dotColor.copy(alpha = (if (state == OrbState.OFFLINE) 0.35f else 0.85f) * twinkle),
                    radius = dotRadius * 2.1f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White.copy(alpha = (if (state == OrbState.OFFLINE) 0.45f else 0.95f) * twinkle),
                    radius = dotRadius * 0.72f,
                    center = Offset(px, py)
                )
            }

            // Core 3D glassmorphic sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.core.copy(alpha = if (state == OrbState.OFFLINE) 0.65f else 0.92f),
                        palette.mid.copy(alpha = 0.90f),
                        palette.outer.copy(alpha = 0.93f),
                        palette.deep
                    ),
                    center = Offset(
                        center.x - sphereRadius * 0.24f * cos(wavePhase),
                        center.y - sphereRadius * 0.24f * sin(wavePhase)
                    ),
                    radius = sphereRadius * 1.44f
                ),
                radius = sphereRadius,
                center = center
            )

            // Inner cosmic vignette behind chrome "AY" letters for high contrast
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x99080D20),
                        Color(0x4A080D20),
                        Color.Transparent
                    ),
                    center = center,
                    radius = sphereRadius * 0.80f
                ),
                radius = sphereRadius * 0.80f,
                center = center
            )

            // Plasma arc sweep inside sphere
            rotate(degrees = rotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.ringA.copy(alpha = if (state == OrbState.OFFLINE) 0.28f else 0.70f),
                            Color.White.copy(alpha = if (state == OrbState.OFFLINE) 0.22f else 0.50f),
                            palette.ringB.copy(alpha = if (state == OrbState.OFFLINE) 0.22f else 0.60f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - sphereRadius * 0.82f, center.y - sphereRadius * 0.82f),
                    size = Size(sphereRadius * 1.64f, sphereRadius * 1.64f),
                    style = Stroke(width = (sphereRadius * 0.11f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                )
            }

            // Metallic rim highlight
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.86f),
                        palette.ringA.copy(alpha = 0.66f),
                        palette.ringB.copy(alpha = 0.62f),
                        palette.outer.copy(alpha = 0.68f)
                    ),
                    start = Offset(center.x - sphereRadius, center.y - sphereRadius),
                    end = Offset(center.x + sphereRadius, center.y + sphereRadius)
                ),
                radius = sphereRadius,
                center = center,
                style = Stroke(width = (radius * 0.03f).coerceAtLeast(1.1f))
            )

            // Top-left glass specular glint
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(center.x - sphereRadius * 0.34f, center.y - sphereRadius * 0.34f),
                    radius = sphereRadius * 0.42f
                ),
                radius = sphereRadius * 0.42f,
                center = Offset(center.x - sphereRadius * 0.34f, center.y - sphereRadius * 0.34f)
            )
        }

        // Exact metallic glowing chrome "AY" letters in center (NEVER "AI")
        if (showMonogram && size >= 28.dp) {
            val fontSizeSp = (size.value * 0.27f).coerceIn(9f, 68f).sp
            val chromeBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFDCEBFF),
                    Color(0xFFA0B8E8),
                    Color(0xFFFFFFFF),
                    Color(0xFFC5D8FF)
                )
            )
            Text(
                text = "AY",
                style = TextStyle(
                    brush = chromeBrush,
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (size.value * 0.012f).coerceIn(0.4f, 3.2f).sp,
                    shadow = Shadow(
                        color = palette.ringA.copy(alpha = 0.72f),
                        offset = Offset(0f, 0f),
                        blurRadius = (size.value * 0.08f).coerceIn(3f, 18f)
                    )
                ),
                maxLines = 1
            )
        }
    }
}

private data class OrbPalette(
    val core: Color,
    val mid: Color,
    val outer: Color,
    val ringA: Color,
    val ringB: Color,
    val ringC: Color,
    val deep: Color,
    val particle: Color
)
