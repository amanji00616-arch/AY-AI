package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.core.AppAccentColor
import com.example.core.AppFontScale
import com.example.core.AppThemeMode
import com.example.core.ChatBubbleStyle

val LocalChatBubbleStyle = staticCompositionLocalOf { ChatBubbleStyle.GLASS }
val LocalAccentSecondary = staticCompositionLocalOf { RoyalPurple }
val LocalGalaxyTokens = staticCompositionLocalOf { galaxyTokensFor(AppThemeMode.GALAXY_FUSION) }

/**
 * Reusable multicolor gradient system anchored to the Master Galaxy Palette.
 */
object GalaxyGradients {
    val blueSkyColors = listOf(ElectricBlue, SkyBlue)
    val bluePurpleColors = listOf(ElectricBlue, RoyalPurple)
    val purplePinkColors = listOf(RoyalPurple, NeonPink)
    val cyanBlueColors = listOf(GalaxyCyan, ElectricBlue)
    val violetMagentaColors = listOf(DeepViolet, GalaxyMagenta)
    val tealCyanColors = listOf(GalaxyTeal, GalaxyCyan)
    val bluePurplePinkColors = listOf(ElectricBlue, RoyalPurple, NeonPink)

    fun blueSky(): Brush = Brush.linearGradient(blueSkyColors)
    fun bluePurple(): Brush = Brush.linearGradient(bluePurpleColors)
    fun purplePink(): Brush = Brush.linearGradient(purplePinkColors)
    fun cyanBlue(): Brush = Brush.linearGradient(cyanBlueColors)
    fun violetMagenta(): Brush = Brush.linearGradient(violetMagentaColors)
    fun tealCyan(): Brush = Brush.linearGradient(tealCyanColors)
    fun tricolor(): Brush = Brush.linearGradient(bluePurplePinkColors)
}

@Immutable
data class GalaxyThemeTokens(
    val mode: AppThemeMode,
    val isLight: Boolean,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val goldAccent: Color,
    val heroGradient: List<Color>,
    val secondaryGradient: List<Color>,
    val borderGradient: List<Color>,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val outline: Color,
    val outlineSoft: Color,
    val previewSwatches: List<Color>
) {
    fun heroBrush(): Brush = Brush.linearGradient(heroGradient)
    fun secondaryBrush(): Brush = Brush.linearGradient(secondaryGradient)
    fun borderBrush(): Brush = Brush.linearGradient(borderGradient)
}

fun galaxyTokensFor(mode: AppThemeMode): GalaxyThemeTokens = when (mode) {
    AppThemeMode.GALAXY_FUSION -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = ElectricBlue,
        secondary = RoyalPurple,
        tertiary = SkyBlue,
        goldAccent = SoftGold,
        heroGradient = listOf(ElectricBlue, RoyalPurple),
        secondaryGradient = listOf(ElectricBlue, SkyBlue),
        borderGradient = listOf(ElectricBlue.copy(alpha = 0.55f), RoyalPurple.copy(alpha = 0.45f)),
        glowPrimary = ElectricBlue,
        glowSecondary = RoyalPurple,
        canvasTop = Color(0xFF000000),
        canvasMid = Color(0xFF000000),
        canvasBottom = Color(0xFF000000),
        surface = Color(0xFF08090E),
        surfaceHigh = Color(0xFF0E1018),
        surfaceHighest = Color(0xFF161926),
        outline = Color(0xFF282F47),
        outlineSoft = Color(0xFF191D2C),
        previewSwatches = listOf(Color(0xFF000000), ElectricBlue, RoyalPurple, Color(0xFFFFFFFF))
    )

    AppThemeMode.OCEAN_NEON -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = SkyBlue,
        secondary = GalaxyCyan,
        tertiary = GalaxyTeal,
        goldAccent = SoftGold,
        heroGradient = listOf(ElectricBlue, SkyBlue, GalaxyTeal),
        secondaryGradient = listOf(GalaxyTeal, GalaxyCyan),
        borderGradient = listOf(SkyBlue.copy(alpha = 0.75f), GalaxyCyan.copy(alpha = 0.65f), GalaxyTeal.copy(alpha = 0.6f)),
        glowPrimary = SkyBlue,
        glowSecondary = GalaxyTeal,
        canvasTop = OceanCanvas,
        canvasMid = Color(0xFF091A34),
        canvasBottom = MidnightNavy,
        surface = OceanSurface,
        surfaceHigh = OceanSurfaceHigh,
        surfaceHighest = OceanSurfaceHighest,
        outline = OceanOutline,
        outlineSoft = OceanOutlineSoft,
        previewSwatches = listOf(SkyBlue, GalaxyCyan, GalaxyTeal, ElectricBlue)
    )

    AppThemeMode.PURPLE_DREAM -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = GalaxyLavender,
        secondary = RoyalPurple,
        tertiary = NeonPink,
        goldAccent = SoftGold,
        heroGradient = listOf(DeepViolet, RoyalPurple, NeonPink),
        secondaryGradient = listOf(RoyalPurple, GalaxyLavender),
        borderGradient = listOf(GalaxyLavender.copy(alpha = 0.7f), RoyalPurple.copy(alpha = 0.65f), NeonPink.copy(alpha = 0.55f)),
        glowPrimary = RoyalPurple,
        glowSecondary = NeonPink,
        canvasTop = PurpleCanvas,
        canvasMid = DarkPurpleBg,
        canvasBottom = Color(0xFF100B26),
        surface = PurpleSurface,
        surfaceHigh = PurpleSurfaceHigh,
        surfaceHighest = PurpleSurfaceHighest,
        outline = PurpleOutline,
        outlineSoft = PurpleOutlineSoft,
        previewSwatches = listOf(RoyalPurple, DeepViolet, GalaxyLavender, NeonPink)
    )

    AppThemeMode.CYBER_NIGHT -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = Color(0xFF4D88FF),
        secondary = GalaxyMagenta,
        tertiary = GalaxyCyan,
        goldAccent = SoftGold,
        heroGradient = listOf(ElectricBlue, DeepViolet, GalaxyMagenta),
        secondaryGradient = listOf(DeepViolet, GalaxyMagenta),
        borderGradient = listOf(ElectricBlue.copy(alpha = 0.8f), GalaxyMagenta.copy(alpha = 0.65f)),
        glowPrimary = ElectricBlue,
        glowSecondary = GalaxyMagenta,
        canvasTop = OledCanvas,
        canvasMid = DeepSpace,
        canvasBottom = Color(0xFF0B0A1F),
        surface = OledSurface,
        surfaceHigh = OledSurfaceHigh,
        surfaceHighest = OledSurfaceHighest,
        outline = Color(0xFF333E7A),
        outlineSoft = Color(0xFF1F2752),
        previewSwatches = listOf(ElectricBlue, GalaxyMagenta, DeepSpace, GalaxyCyan)
    )

    AppThemeMode.AURORA -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = GalaxyMint,
        secondary = GalaxyTeal,
        tertiary = RoyalPurple,
        goldAccent = SoftGold,
        heroGradient = listOf(GalaxyTeal, GalaxyCyan, RoyalPurple),
        secondaryGradient = listOf(GalaxyMint, GalaxyTeal),
        borderGradient = listOf(GalaxyMint.copy(alpha = 0.7f), GalaxyCyan.copy(alpha = 0.6f), RoyalPurple.copy(alpha = 0.55f)),
        glowPrimary = GalaxyTeal,
        glowSecondary = RoyalPurple,
        canvasTop = Color(0xFF06111F),
        canvasMid = Color(0xFF0A1D2E),
        canvasBottom = Color(0xFF110F29),
        surface = Color(0xFF0A1828),
        surfaceHigh = Color(0xFF102338),
        surfaceHighest = Color(0xFF18314D),
        outline = Color(0xFF23566E),
        outlineSoft = Color(0xFF17384A),
        previewSwatches = listOf(GalaxyTeal, GalaxyMint, GalaxyCyan, RoyalPurple)
    )

    AppThemeMode.ROYAL_COSMIC -> GalaxyThemeTokens(
        mode = mode,
        isLight = false,
        primary = SoftGold,
        secondary = RoyalPurple,
        tertiary = ElectricBlue,
        goldAccent = SoftGold,
        heroGradient = listOf(RoyalPurple, ElectricBlue, SoftGold),
        secondaryGradient = listOf(ElectricBlue, RoyalPurple),
        borderGradient = listOf(SoftGold.copy(alpha = 0.68f), RoyalPurple.copy(alpha = 0.65f), ElectricBlue.copy(alpha = 0.6f)),
        glowPrimary = RoyalPurple,
        glowSecondary = SoftGold,
        canvasTop = MidnightNavy,
        canvasMid = Color(0xFF12102C),
        canvasBottom = Color(0xFF090C1E),
        surface = Color(0xFF0E1029),
        surfaceHigh = Color(0xFF16183A),
        surfaceHighest = Color(0xFF212352),
        outline = Color(0xFF423D78),
        outlineSoft = Color(0xFF272652),
        previewSwatches = listOf(RoyalPurple, SoftGold, ElectricBlue, MidnightNavy)
    )

    AppThemeMode.CLEAN_LIGHT -> GalaxyThemeTokens(
        mode = mode,
        isLight = true,
        primary = ElectricBlue,
        secondary = RoyalPurple,
        tertiary = SkyBlue,
        goldAccent = Color(0xFFD99500),
        heroGradient = listOf(ElectricBlue, RoyalPurple, SkyBlue),
        secondaryGradient = listOf(SkyBlue, GalaxyLavender),
        borderGradient = listOf(ElectricBlue.copy(alpha = 0.42f), RoyalPurple.copy(alpha = 0.35f), SkyBlue.copy(alpha = 0.4f)),
        glowPrimary = SkyBlue,
        glowSecondary = GalaxyLavender,
        canvasTop = SoftWhite,
        canvasMid = Color(0xFFEEF2FF),
        canvasBottom = Color(0xFFF3EEFF),
        surface = LightSurface,
        surfaceHigh = LightSurfaceHigh,
        surfaceHighest = LightSurfaceHighest,
        outline = LightOutline,
        outlineSoft = LightOutlineSoft,
        previewSwatches = listOf(SoftWhite, SkyBlue, GalaxyLavender, RoyalPurple)
    )
}

fun accentSwatchColor(accent: AppAccentColor): Color = when (accent) {
    AppAccentColor.ELECTRIC_BLUE -> ElectricBlue
    AppAccentColor.CYBER_PURPLE -> RoyalPurple
    AppAccentColor.QUANTUM_CYAN -> GalaxyCyan
    AppAccentColor.NEON_PINK -> NeonPink
    AppAccentColor.EMERALD_PULSE -> GalaxyTeal
    AppAccentColor.SOFT_GOLD -> SoftGold
}

private fun contrastOn(bg: Color): Color =
    if (bg.luminance() > 0.48f) Color(0xFF080D20) else Color(0xFFFFFFFF)

private fun buildColorScheme(tokens: GalaxyThemeTokens, accentOverride: AppAccentColor): ColorScheme {
    val activePrimary = if (accentOverride == AppAccentColor.ELECTRIC_BLUE) {
        tokens.primary
    } else {
        accentSwatchColor(accentOverride)
    }

    return if (tokens.isLight) {
        val lightPrimary = if (activePrimary.luminance() > 0.6f) DeepViolet else activePrimary
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = contrastOn(lightPrimary),
            primaryContainer = lightPrimary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF101538),
            secondary = tokens.secondary,
            onSecondary = contrastOn(tokens.secondary),
            secondaryContainer = GalaxyLavender.copy(alpha = 0.38f),
            onSecondaryContainer = Color(0xFF281259),
            tertiary = GalaxyTeal,
            onTertiary = contrastOn(GalaxyTeal),
            background = tokens.canvasTop,
            onBackground = LightTextPrimary,
            surface = tokens.surface,
            onSurface = LightTextPrimary,
            surfaceVariant = tokens.surfaceHigh,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLowest = tokens.surface,
            surfaceContainerLow = Color(0xFFF2F5FF),
            surfaceContainer = tokens.surfaceHigh,
            surfaceContainerHigh = tokens.surfaceHighest,
            surfaceContainerHighest = Color(0xFFD6E0FF),
            outline = tokens.outline,
            outlineVariant = tokens.outlineSoft,
            error = Color(0xFFD92662),
            onError = Color.White,
            errorContainer = Color(0xFFFFE1EA),
            onErrorContainer = Color(0xFF6B0A2B)
        )
    } else {
        darkColorScheme(
            primary = activePrimary,
            onPrimary = contrastOn(activePrimary),
            primaryContainer = activePrimary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF2F6FF),
            secondary = tokens.secondary,
            onSecondary = contrastOn(tokens.secondary),
            secondaryContainer = tokens.secondary.copy(alpha = 0.24f),
            onSecondaryContainer = GalaxyLavender,
            tertiary = tokens.tertiary,
            onTertiary = contrastOn(tokens.tertiary),
            background = tokens.canvasTop,
            onBackground = Color(0xFFFFFFFF),
            surface = tokens.surface,
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = tokens.surfaceHigh,
            onSurfaceVariant = Color(0xFFB4BDD4),
            surfaceContainerLowest = tokens.canvasTop,
            surfaceContainerLow = tokens.surface,
            surfaceContainer = tokens.surfaceHigh,
            surfaceContainerHigh = tokens.surfaceHighest,
            surfaceContainerHighest = tokens.surfaceHighest.copy(alpha = 0.96f),
            outline = tokens.outline,
            outlineVariant = tokens.outlineSoft,
            error = ErrorCoral,
            onError = Color(0xFF2A0010),
            errorContainer = Color(0xFF4F132A),
            onErrorContainer = Color(0xFFFFDCE6)
        )
    }
}

private fun scaleTypography(base: Typography, factor: Float): Typography {
    if (factor == 1.0f) return base
    fun androidScaled(style: androidx.compose.ui.text.TextStyle) = style.copy(
        fontSize = style.fontSize * factor,
        lineHeight = style.lineHeight * factor
    )
    return base.copy(
        displaySmall = androidScaled(base.displaySmall),
        headlineMedium = androidScaled(base.headlineMedium),
        headlineSmall = androidScaled(base.headlineSmall),
        titleLarge = androidScaled(base.titleLarge),
        titleMedium = androidScaled(base.titleMedium),
        titleSmall = androidScaled(base.titleSmall),
        bodyLarge = androidScaled(base.bodyLarge),
        bodyMedium = androidScaled(base.bodyMedium),
        bodySmall = androidScaled(base.bodySmall),
        labelLarge = androidScaled(base.labelLarge),
        labelMedium = androidScaled(base.labelMedium),
        labelSmall = androidScaled(base.labelSmall)
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AYAssistantTheme(
    themeMode: AppThemeMode = AppThemeMode.GALAXY_FUSION,
    accentColor: AppAccentColor = AppAccentColor.ELECTRIC_BLUE,
    fontScale: AppFontScale = AppFontScale.NORMAL,
    chatBubbleStyle: ChatBubbleStyle = ChatBubbleStyle.GLASS,
    content: @Composable () -> Unit
) {
    val tokens = galaxyTokensFor(themeMode)
    val colorScheme = buildColorScheme(tokens, accentColor)
    val scaledTypography = scaleTypography(Typography, fontScale.multiplier)

    CompositionLocalProvider(
        LocalChatBubbleStyle provides chatBubbleStyle,
        LocalAccentSecondary provides tokens.secondary,
        LocalGalaxyTokens provides tokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
