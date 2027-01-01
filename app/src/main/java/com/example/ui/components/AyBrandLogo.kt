package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalGalaxyTokens

/**
 * Minimal, original abstract AI symbol logo (no text or letters) with subtle blue-purple gradient.
 * Used consistently across the app icon, splash screen, navigation, and headers.
 */
@Composable
fun AyBrandLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = (size * 0.28f),
    showNeonBorder: Boolean = false,
    showGlow: Boolean = false
) {
    val tokens = LocalGalaxyTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ay_minimal_ai_symbol_1798807349865)
    } else {
        null
    }

    val subtleBorder = Brush.linearGradient(
        colors = listOf(
            tokens.primary.copy(alpha = if (showGlow) 0.55f else 0.35f),
            tokens.secondary.copy(alpha = if (showGlow) 0.45f else 0.30f)
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF0C1323))
            .then(
                if (showNeonBorder || showGlow) {
                    Modifier.border(
                        width = 1.dp,
                        brush = subtleBorder,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.ay_minimal_ai_symbol_1798807349865,
            contentDescription = "AY AI Assistant symbol",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Clean, calm surface card with restrained border and zero excessive neon glow.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    highlightAccent: Boolean = false,
    accentColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalGalaxyTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = when {
        accentColorOverride != null -> accentColorOverride.copy(alpha = if (tokens.isLight) 0.35f else 0.40f)
        highlightAccent -> tokens.primary.copy(alpha = if (tokens.isLight) 0.35f else 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (tokens.isLight) 0.85f else 0.72f)
    }
    val surfaceColor = if (tokens.isLight) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Clean pure black background on dark themes (or crisp white on light theme) —
 * no planets, stars, galaxies, or cosmic radial spotlights.
 */
@Composable
fun AyBrandGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalGalaxyTokens.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (tokens.isLight) tokens.canvasTop else tokens.canvasTop
            )
    ) {
        content()
    }
}

/**
 * Clean primary action button with a tasteful blue-to-purple gradient (no heavy neon shadow).
 */
@Composable
fun GalaxyGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(
        LocalGalaxyTokens.current.glowPrimary,
        LocalGalaxyTokens.current.secondary
    ),
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val safeColors = if (gradientColors.size >= 2) gradientColors.take(2) else listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    val brush = if (enabled) {
        Brush.linearGradient(safeColors)
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    }
    val contentColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Subtle animated blue-purple progress bar for streaming responses.
 */
@Composable
fun GalaxyLoadingBar(
    modifier: Modifier = Modifier,
    height: Dp = 2.5.dp
) {
    val tokens = LocalGalaxyTokens.current
    val transition = rememberInfiniteTransition(label = "minimal_loader")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "minimal_loader_shift"
    )
    val pair = listOf(tokens.glowPrimary, tokens.secondary)
    val colors = if (shift < 0.5f) pair else pair.reversed()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(x = -180f + shift * 360f, y = 0f),
                    end = Offset(x = 360f + shift * 360f, y = 0f)
                )
            )
    )
}
