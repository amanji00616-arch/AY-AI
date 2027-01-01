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
import androidx.compose.ui.draw.shadow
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
 * Official futuristic 3D chrome "AY" emblem rendered asynchronously via Coil.
 * Always keeps ONLY "AY" branding and adapts its neon bevel/glow to the active Galaxy preset.
 */
@Composable
fun AyBrandLogo(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = (size * 0.24f),
    showNeonBorder: Boolean = true,
    showGlow: Boolean = false
) {
    val tokens = LocalGalaxyTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ay_brand_logo_1798781713549)
    } else {
        null
    }

    val neonBrush = Brush.linearGradient(
        colors = listOf(
            tokens.primary.copy(alpha = 0.9f),
            tokens.secondary.copy(alpha = 0.85f),
            tokens.tertiary.copy(alpha = 0.8f)
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showGlow) {
                    Modifier.shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = tokens.glowPrimary.copy(alpha = 0.55f),
                        spotColor = tokens.glowSecondary.copy(alpha = 0.55f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(Color(0xFF000719))
            .then(
                if (showNeonBorder) {
                    Modifier.border(
                        width = if (size >= 80.dp) 1.5.dp else 1.dp,
                        brush = neonBrush,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_ay_brand_logo_1798781713549,
            contentDescription = "AY official logo",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Layered glassmorphic card with subtle 3D elevation, colorful shadow glow, and illuminated borders.
 * Lightweight for smooth Android performance across dark and light presets.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    highlightAccent: Boolean = false,
    accentColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalGalaxyTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = when {
        accentColorOverride != null -> Brush.linearGradient(
            colors = listOf(
                accentColorOverride.copy(alpha = if (tokens.isLight) 0.52f else 0.65f),
                tokens.secondary.copy(alpha = if (tokens.isLight) 0.28f else 0.35f),
                accentColorOverride.copy(alpha = if (tokens.isLight) 0.18f else 0.25f)
            )
        )
        highlightAccent -> tokens.borderBrush()
        else -> Brush.linearGradient(
            colors = listOf(
                tokens.outline.copy(alpha = if (tokens.isLight) 0.7f else 0.6f),
                tokens.outlineSoft.copy(alpha = 0.42f)
            )
        )
    }
    val surfaceColor = if (tokens.isLight) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
    }
    val glowModifier = if (highlightAccent || accentColorOverride != null) {
        val spot = (accentColorOverride ?: tokens.glowSecondary).copy(alpha = if (tokens.isLight) 0.16f else 0.28f)
        val ambient = tokens.glowPrimary.copy(alpha = if (tokens.isLight) 0.12f else 0.22f)
        Modifier.shadow(
            elevation = if (tokens.isLight) 6.dp else 10.dp,
            shape = shape,
            ambientColor = ambient,
            spotColor = spot
        )
    } else {
        Modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderBrush),
            modifier = modifier.then(glowModifier)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderBrush),
            modifier = modifier.then(glowModifier)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Ambient Galaxy background with multi-point radial light effects matching the selected theme preset.
 */
@Composable
fun AyBrandGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalGalaxyTokens.current
    val primaryGlowAlpha = if (tokens.isLight) 0.14f else 0.16f
    val secondaryGlowAlpha = if (tokens.isLight) 0.12f else 0.14f
    val tertiaryGlowAlpha = if (tokens.isLight) 0.08f else 0.08f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.canvasTop,
                        tokens.canvasMid,
                        tokens.canvasBottom
                    )
                )
            )
            .drawBehind {
                // Top-left primary ambient light
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.glowPrimary.copy(alpha = primaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.06f),
                    radius = size.maxDimension * 0.55f
                )
                // Mid-right secondary ambient light
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.glowSecondary.copy(alpha = secondaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.34f),
                        radius = size.maxDimension * 0.5f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.34f),
                    radius = size.maxDimension * 0.5f
                )
                // Lower-left subtle tertiary accent glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.tertiary.copy(alpha = tertiaryGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.2f, size.height * 0.88f),
                        radius = size.maxDimension * 0.48f
                    ),
                    center = Offset(size.width * 0.2f, size.height * 0.88f),
                    radius = size.maxDimension * 0.48f
                )
            }
    ) {
        content()
    }
}

/**
 * Lightweight Galaxy gradient primary action button with colorful shadow and ripple feedback.
 */
@Composable
fun GalaxyGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradientColors: List<Color> = LocalGalaxyTokens.current.heroGradient,
    cornerRadius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val brush = if (enabled) {
        Brush.linearGradient(gradientColors)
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
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = gradientColors.first().copy(alpha = 0.45f),
                        spotColor = gradientColors.last().copy(alpha = 0.45f)
                    )
                } else {
                    Modifier
                }
            )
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
 * Lightweight animated multicolor Galaxy loading bar for streaming & async states.
 */
@Composable
fun GalaxyLoadingBar(
    modifier: Modifier = Modifier,
    height: Dp = 3.dp
) {
    val tokens = LocalGalaxyTokens.current
    val transition = rememberInfiniteTransition(label = "galaxy_loader")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "galaxy_loader_shift"
    )
    val colors = if (shift < 0.5f) {
        tokens.heroGradient
    } else {
        tokens.heroGradient.reversed()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(x = -200f + shift * 400f, y = 0f),
                    end = Offset(x = 400f + shift * 400f, y = 0f)
                )
            )
    )
}
