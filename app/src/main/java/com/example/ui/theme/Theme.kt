package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RahbarExtendedColors(
    val securityContainer: Color,
    val securityBorder: Color,
    val onSecurityContainer: Color,
    val securityAccent: Color,
    val verifiedContainer: Color,
    val onVerified: Color,
    val whatsAppBadge: Color,
    val smsBadge: Color,
    val userBubble: Color,
    val onUserBubble: Color,
    val assistantBubble: Color,
    val onAssistantBubble: Color,
    val subtleBorder: Color,
    val brassHighlight: Color
)

private val LightExtendedColors = RahbarExtendedColors(
    securityContainer = BrassContainerLight,
    securityBorder = BrassBorderLight,
    onSecurityContainer = BrassOnContainerLight,
    securityAccent = BrassAccentLight,
    verifiedContainer = VerifiedContainerLight,
    onVerified = VerifiedGreenLight,
    whatsAppBadge = WhatsAppBadgeLight,
    smsBadge = SmsBadgeLight,
    userBubble = EmeraldDeep,
    onUserBubble = Color.White,
    assistantBubble = ParchmentSurface,
    onAssistantBubble = InkPrimary,
    subtleBorder = ParchmentOutline,
    brassHighlight = BrassHighlight
)

private val DarkExtendedColors = RahbarExtendedColors(
    securityContainer = BrassContainerDark,
    securityBorder = BrassBorderDark,
    onSecurityContainer = BrassOnContainerDark,
    securityAccent = BrassAccentDark,
    verifiedContainer = VerifiedContainerDark,
    onVerified = VerifiedGreenDark,
    whatsAppBadge = WhatsAppBadgeDark,
    smsBadge = SmsBadgeDark,
    userBubble = EmeraldContainerDark,
    onUserBubble = EmeraldOnContainerDark,
    assistantBubble = ObsidianSurface,
    onAssistantBubble = MoonIvory,
    subtleBorder = ObsidianOutline,
    brassHighlight = BrassHighlight
)

val LocalRahbarColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = BrassAccentLight,
    onSecondary = BrassOnAccentLight,
    secondaryContainer = BrassContainerLight,
    onSecondaryContainer = BrassOnContainerLight,
    tertiary = WhatsAppBadgeLight,
    onTertiary = Color.White,
    background = ParchmentBackground,
    onBackground = InkPrimary,
    surface = ParchmentSurface,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ParchmentOutline,
    outlineVariant = Color(0xFFE3DED3),
    error = AlertRedLight,
    onError = Color.White,
    errorContainer = AlertContainerLight,
    onErrorContainer = AlertRedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = BrassAccentDark,
    onSecondary = BrassOnAccentDark,
    secondaryContainer = BrassContainerDark,
    onSecondaryContainer = BrassOnContainerDark,
    tertiary = WhatsAppBadgeDark,
    onTertiary = EmeraldOnPrimaryDark,
    background = ObsidianBackground,
    onBackground = MoonIvory,
    surface = ObsidianSurface,
    onSurface = MoonIvory,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MoonMuted,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF23352F),
    error = AlertRedDark,
    onError = Color(0xFF601410),
    errorContainer = AlertContainerDark,
    onErrorContainer = AlertRedDark
)

private val RahbarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RahbarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalRahbarColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RahbarTypography,
            shapes = RahbarShapes,
            content = content
        )
    }
}

object RahbarTheme {
    val colors: RahbarExtendedColors
        @Composable get() = LocalRahbarColors.current
}
