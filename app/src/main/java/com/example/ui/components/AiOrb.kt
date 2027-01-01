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
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftGold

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
 * Home screen central AY Orb and Live Voice Orb stay strictly synchronized.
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

/**
 * Glossy 3D glass AY Interactive Orb.
 * - Dark glossy glass sphere with subtle reflections & depth
 * - Metallic white "AY" letters in the center
 * - Transparent electric blue & subtle royal purple orbital rings
 * - No planets, stars, space backgrounds, or sound-wave decorations
 * - Lightweight animation respecting system reduced-motion setting
 */
@Composable
fun AyAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    state: OrbState = OrbState.IDLE,
    showMonogram: Boolean = true,
    micLevel: Float = 0f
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

    val ringAngle: Float
    val breathe: Float

    if (reducedMotion) {
        ringAngle = 22f
        breathe = if (state == OrbState.OFFLINE) 0.96f else 1.0f
    } else {
        val transition = rememberInfiniteTransition(label = "ay_3d_orb")

        val animatedAngle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        OrbState.THINKING, OrbState.GENERATING -> 3200
                        OrbState.LISTENING -> 4800
                        OrbState.SPEAKING -> 3800
                        OrbState.ERROR -> 9000
                        OrbState.OFFLINE -> 18000
                        OrbState.IDLE -> 11000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_ring_rotation"
        )

        val animatedBreathe by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = when (state) {
                OrbState.LISTENING -> 1.05f
                OrbState.SPEAKING -> 1.04f
                OrbState.THINKING, OrbState.GENERATING -> 1.02f
                OrbState.OFFLINE -> 0.98f
                else -> 1.0f
            },
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        OrbState.LISTENING -> 950
                        OrbState.SPEAKING -> 760
                        OrbState.THINKING, OrbState.GENERATING -> 1200
                        else -> 2800
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_breathe"
        )

        ringAngle = animatedAngle
        breathe = animatedBreathe
    }

    val (primaryGlow, secondaryGlow, rimAccent) = when (state) {
        OrbState.LISTENING -> Triple(ElectricBlue, SkyBlue, Color(0xFF7AD7FF))
        OrbState.THINKING, OrbState.GENERATING -> Triple(ElectricBlue, RoyalPurple, Color(0xFFB39DFF))
        OrbState.SPEAKING -> Triple(SkyBlue, RoyalPurple, Color(0xFF9BE7FF))
        OrbState.ERROR -> Triple(ErrorCoral, RoyalPurple.copy(alpha = 0.7f), Color(0xFFFF9DB9))
        OrbState.OFFLINE -> Triple(SoftGold.copy(alpha = 0.5f), Color(0xFF475569), Color(0xFF94A3B8))
        OrbState.IDLE -> Triple(ElectricBlue, RoyalPurple, SkyBlue.copy(alpha = 0.85f))
    }

    val glowAlpha = when (state) {
        OrbState.LISTENING -> 0.42f
        OrbState.SPEAKING -> 0.36f
        OrbState.THINKING, OrbState.GENERATING -> 0.32f
        OrbState.OFFLINE -> 0.14f
        else -> 0.24f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val maxR = this.size.minDimension / 2f
            val safeMic = micLevel.coerceIn(0f, 1f)
            val micBoost = if (state == OrbState.LISTENING && !reducedMotion) safeMic * 0.085f else 0f
            val sphereR = maxR * 0.68f * (breathe + micBoost)

            // Subtle blue-purple outer aura glow (no stars, no particles, no waves)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = glowAlpha),
                        secondaryGlow.copy(alpha = glowAlpha * 0.48f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 0.98f
                ),
                center = center,
                radius = maxR * 0.98f
            )

            // Back half of transparent orbital ring 1 (tilted ellipse)
            val ring1W = sphereR * 2.48f
            val ring1H = sphereR * 0.92f
            rotate(degrees = -24f + ringAngle * 0.2f, pivot = center) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.12f),
                            secondaryGlow.copy(alpha = 0.48f),
                            rimAccent.copy(alpha = 0.62f)
                        ),
                        start = Offset(center.x - ring1W / 2f, center.y),
                        end = Offset(center.x + ring1W / 2f, center.y)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - ring1W / 2f, center.y - ring1H / 2f),
                    size = Size(ring1W, ring1H),
                    style = Stroke(width = (maxR * 0.028f).coerceAtLeast(1.4.dp.toPx()), cap = StrokeCap.Round)
                )
            }

            // Back half of transparent orbital ring 2
            val ring2W = sphereR * 2.28f
            val ring2H = sphereR * 0.78f
            rotate(degrees = 32f - ringAngle * 0.18f, pivot = center) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.55f),
                            primaryGlow.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.20f)
                        ),
                        start = Offset(center.x - ring2W / 2f, center.y),
                        end = Offset(center.x + ring2W / 2f, center.y)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - ring2W / 2f, center.y - ring2H / 2f),
                    size = Size(ring2W, ring2H),
                    style = Stroke(width = (maxR * 0.022f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round)
                )
            }

            // Glossy 3D glass sphere body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A2548),
                        Color(0xFF0A0F24),
                        Color(0xFF04060D)
                    ),
                    center = Offset(center.x - sphereR * 0.28f, center.y - sphereR * 0.30f),
                    radius = sphereR * 1.28f
                ),
                center = center,
                radius = sphereR
            )

            // Electric blue inner bottom-left bounce light
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = if (state == OrbState.OFFLINE) 0.20f else 0.52f),
                        Color.Transparent
                    ),
                    center = Offset(center.x - sphereR * 0.38f, center.y + sphereR * 0.38f),
                    radius = sphereR * 0.92f
                ),
                center = center,
                radius = sphereR
            )

            // Subtle royal purple inner bottom-right bounce light
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow.copy(alpha = if (state == OrbState.OFFLINE) 0.16f else 0.50f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + sphereR * 0.40f, center.y + sphereR * 0.24f),
                    radius = sphereR * 0.90f
                ),
                center = center,
                radius = sphereR
            )

            // Glossy glass sphere rim border
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.58f),
                        primaryGlow.copy(alpha = 0.72f),
                        secondaryGlow.copy(alpha = 0.72f),
                        rimAccent.copy(alpha = 0.50f),
                        Color.White.copy(alpha = 0.58f)
                    ),
                    center = center
                ),
                center = center,
                radius = sphereR,
                style = Stroke(width = (maxR * 0.032f).coerceAtLeast(1.5.dp.toPx()))
            )

            // Soft specular glass reflection highlight (top-left arc)
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    start = Offset(center.x - sphereR * 0.65f, center.y - sphereR * 0.72f),
                    end = Offset(center.x + sphereR * 0.15f, center.y - sphereR * 0.20f)
                ),
                startAngle = 200f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(center.x - sphereR * 0.80f, center.y - sphereR * 0.80f),
                size = Size(sphereR * 1.60f, sphereR * 1.60f),
                style = Stroke(width = (maxR * 0.048f).coerceAtLeast(2.dp.toPx()), cap = StrokeCap.Round)
            )

            // Glossy curved inner specular sheen oval
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    startY = center.y - sphereR * 0.86f,
                    endY = center.y - sphereR * 0.20f
                ),
                topLeft = Offset(center.x - sphereR * 0.52f, center.y - sphereR * 0.82f),
                size = Size(sphereR * 1.04f, sphereR * 0.52f)
            )

            // Front half of transparent orbital ring 1 (gives genuine 3D wrap-around depth!)
            rotate(degrees = -24f + ringAngle * 0.2f, pivot = center) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.55f),
                            secondaryGlow.copy(alpha = 0.80f)
                        ),
                        start = Offset(center.x - ring1W / 2f, center.y),
                        end = Offset(center.x + ring1W / 2f, center.y)
                    ),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - ring1W / 2f, center.y - ring1H / 2f),
                    size = Size(ring1W, ring1H),
                    style = Stroke(width = (maxR * 0.030f).coerceAtLeast(1.5.dp.toPx()), cap = StrokeCap.Round)
                )
            }

            // Front half of transparent orbital ring 2
            rotate(degrees = 32f - ringAngle * 0.18f, pivot = center) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.35f),
                            secondaryGlow.copy(alpha = 0.72f),
                            primaryGlow.copy(alpha = 0.75f)
                        ),
                        start = Offset(center.x - ring2W / 2f, center.y),
                        end = Offset(center.x + ring2W / 2f, center.y)
                    ),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(center.x - ring2W / 2f, center.y - ring2H / 2f),
                    size = Size(ring2W, ring2H),
                    style = Stroke(width = (maxR * 0.022f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round)
                )
            }
        }

        // Clean metallic white "AY" letters in center (ONLY on the Interactive Orb, never "AI")
        if (showMonogram) {
            val fontSizeSp = (size.value * 0.255f).coerceIn(10f, 54f)
            Text(
                text = "AY",
                style = TextStyle(
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (fontSizeSp * 0.06f).sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFE6EEFF),
                            Color(0xFFB5C7FF)
                        )
                    ),
                    shadow = Shadow(
                        color = primaryGlow.copy(alpha = 0.80f),
                        offset = Offset(0f, 0f),
                        blurRadius = (size.value * 0.12f).coerceIn(4f, 18f)
                    )
                )
            )
        }
    }
}
