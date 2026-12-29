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
data class SkillShareExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val tutoringAccent: Color,
    val onTutoringAccent: Color,
    val tutoringContainer: Color,
    val onTutoringContainer: Color,
    val skillShareAccent: Color,
    val onSkillShareAccent: Color,
    val skillShareContainer: Color,
    val onSkillShareContainer: Color,
    val indigoAccent: Color,
    val indigoContainer: Color,
    val onIndigoContainer: Color,
    val avatarPalette: List<Color>,
)

private val LightExtendedColors = SkillShareExtendedColors(
    success = FreshEmerald,
    onSuccess = OnFreshEmerald,
    successContainer = EmeraldWash,
    onSuccessContainer = DeepEmeraldInk,
    warning = SunburstAmber,
    warningContainer = AmberWash,
    onWarningContainer = DeepAmberInk,
    tutoringAccent = SkyBlue,
    onTutoringAccent = OnSkyBlue,
    tutoringContainer = SkyMist,
    onTutoringContainer = DeepSkyInk,
    skillShareAccent = CoralTangerine,
    onSkillShareAccent = OnCoralTangerine,
    skillShareContainer = CoralWash,
    onSkillShareContainer = DeepCoralInk,
    indigoAccent = RoyalIndigo,
    indigoContainer = IndigoWash,
    onIndigoContainer = DeepIndigoInk,
    avatarPalette = listOf(SkyBlue, CoralTangerine, FreshEmerald, RoyalIndigo, SunburstAmber),
)

private val DarkExtendedColors = SkillShareExtendedColors(
    success = DarkEmerald,
    onSuccess = Color(0xFF052915),
    successContainer = DarkEmeraldContainer,
    onSuccessContainer = DarkOnEmeraldContainer,
    warning = DarkAmber,
    warningContainer = DarkAmberContainer,
    onWarningContainer = DarkOnAmberContainer,
    tutoringAccent = DarkSky,
    onTutoringAccent = DarkOnSky,
    tutoringContainer = DarkSkyContainer,
    onTutoringContainer = DarkOnSkyContainer,
    skillShareAccent = DarkCoral,
    onSkillShareAccent = DarkOnCoral,
    skillShareContainer = DarkCoralContainer,
    onSkillShareContainer = DarkOnCoralContainer,
    indigoAccent = DarkIndigo,
    indigoContainer = DarkIndigoContainer,
    onIndigoContainer = DarkOnIndigoContainer,
    avatarPalette = listOf(DarkSky, DarkCoral, DarkEmerald, DarkIndigo, DarkAmber),
)

val LocalSkillShareColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = OnSkyBlue,
    primaryContainer = SkyMist,
    onPrimaryContainer = DeepSkyInk,
    secondary = CoralTangerine,
    onSecondary = OnCoralTangerine,
    secondaryContainer = CoralWash,
    onSecondaryContainer = DeepCoralInk,
    tertiary = RoyalIndigo,
    onTertiary = OnRoyalIndigo,
    tertiaryContainer = IndigoWash,
    onTertiaryContainer = DeepIndigoInk,
    background = PorcelainCanvas,
    onBackground = DeepSlateInk,
    surface = PorcelainCanvas,
    onSurface = DeepSlateInk,
    surfaceVariant = SoftCloud,
    onSurfaceVariant = SecondarySlateInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = SoftCloud,
    surfaceContainerHigh = CloudHigh,
    surfaceContainerHighest = Color(0xFFD9E0EC),
    outline = HairlineOutline,
    outlineVariant = HairlineVariant,
    error = AppleRed,
    onError = OnAppleRed,
    errorContainer = RedWash,
    onErrorContainer = DeepRedInk,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSky,
    onPrimary = DarkOnSky,
    primaryContainer = DarkSkyContainer,
    onPrimaryContainer = DarkOnSkyContainer,
    secondary = DarkCoral,
    onSecondary = DarkOnCoral,
    secondaryContainer = DarkCoralContainer,
    onSecondaryContainer = DarkOnCoralContainer,
    tertiary = DarkIndigo,
    onTertiary = DarkOnIndigo,
    tertiaryContainer = DarkIndigoContainer,
    onTertiaryContainer = DarkOnIndigoContainer,
    background = MidnightBg,
    onBackground = FrostInk,
    surface = MidnightBg,
    onSurface = FrostInk,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MutedFrost,
    surfaceContainerLowest = MidnightCard,
    surfaceContainerLow = Color(0xFF121720),
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightHigh,
    surfaceContainerHighest = Color(0xFF283142),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = DarkAppleRed,
    onError = Color(0xFF3E0A0A),
    errorContainer = DarkRedContainer,
    onErrorContainer = DarkOnRedContainer,
)

val SkillShareShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SkillShareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSkillShareColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SkillShareTypography,
            shapes = SkillShareShapes,
            content = content,
        )
    }
}

object SkillShareThemeTokens {
    val extended: SkillShareExtendedColors
        @Composable
        get() = LocalSkillShareColors.current
}
