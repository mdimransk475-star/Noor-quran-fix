package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import com.example.model.AppThemeMode

@Immutable
data class IslamicPalette(
  val goldAccent: Color,
  val goldSubtle: Color,
  val emeraldGradientStart: Color,
  val emeraldGradientEnd: Color,
  val cardBorder: Color,
  val parchmentSurface: Color,
  val subtlePatternTint: Color,
  val successEmerald: Color,
)

val LocalIslamicPalette =
  staticCompositionLocalOf {
    IslamicPalette(
      goldAccent = GoldLuminous,
      goldSubtle = GoldSoft,
      emeraldGradientStart = EmeraldDeep,
      emeraldGradientEnd = EmeraldRich,
      cardBorder = WarmBorder,
      parchmentSurface = CreamSurface,
      subtlePatternTint = GoldLuminous.copy(alpha = 0.08f),
      successEmerald = EmeraldRich,
    )
  }

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldRich,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = InkDark,
    tertiary = EmeraldRich,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkDark,
    surface = CreamSurface,
    onSurface = InkDark,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = MutedOlive,
    outline = WarmBorder,
    outlineVariant = WarmBorder.copy(alpha = 0.6f),
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = CreamText,
    secondary = GoldMoon,
    onSecondary = ObsidianBg,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = GoldMoon,
    tertiary = EmeraldGlow,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = CreamText,
    surface = ObsidianSurface,
    onSurface = CreamText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedSageText,
    outline = DarkBorder,
    outlineVariant = DarkBorder.copy(alpha = 0.6f),
    error = ErrorSoft,
  )

private val AmoledColorScheme =
  darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = AmoledBlack,
    primaryContainer = Color(0xFF10211B),
    onPrimaryContainer = Color.White,
    secondary = GoldMoon,
    onSecondary = AmoledBlack,
    secondaryContainer = Color(0xFF261E09),
    onSecondaryContainer = GoldMoon,
    tertiary = Color(0xFF4BE0AF),
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = Color.White,
    surface = AmoledSurface,
    onSurface = Color.White,
    surfaceVariant = AmoledCard,
    onSurfaceVariant = Color(0xFFB8C7C1),
    outline = Color(0xFF1F2724),
    outlineVariant = Color(0xFF141A18),
    error = ErrorSoft,
  )

private val DarkGreenColorScheme =
  darkColorScheme(
    primary = Color(0xFF5DE3AD),
    onPrimary = ForestDeepBg,
    primaryContainer = ForestCard,
    onPrimaryContainer = CreamText,
    secondary = GoldMoon,
    onSecondary = ForestDeepBg,
    secondaryContainer = Color(0xFF2F2811),
    onSecondaryContainer = GoldMoon,
    tertiary = Color(0xFF8FF0C8),
    onTertiary = ForestDeepBg,
    background = ForestDeepBg,
    onBackground = CreamText,
    surface = ForestSurface,
    onSurface = CreamText,
    surfaceVariant = ForestCard,
    onSurfaceVariant = MutedSageText,
    outline = Color(0xFF1E5240),
    outlineVariant = Color(0xFF163D2F),
    error = ErrorSoft,
  )

private val IslamicEmeraldColorScheme =
  lightColorScheme(
    primary = Color(0xFF0A664B),
    onPrimary = Color.White,
    primaryContainer = IslamicEmeraldCard,
    onPrimaryContainer = Color(0xFF073B2B),
    secondary = GoldRich,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = InkDark,
    tertiary = Color(0xFF168362),
    onTertiary = Color.White,
    background = IslamicEmeraldBg,
    onBackground = Color(0xFF0C241C),
    surface = IslamicEmeraldSurface,
    onSurface = Color(0xFF0C241C),
    surfaceVariant = IslamicEmeraldCard,
    onSurfaceVariant = Color(0xFF3A5C50),
    outline = Color(0xFFBFE0D3),
    outlineVariant = Color(0xFFD6ECE3),
  )

private val GoldBlackColorScheme =
  darkColorScheme(
    primary = GoldMoon,
    onPrimary = GoldBlackBg,
    primaryContainer = GoldBlackCard,
    onPrimaryContainer = Color(0xFFFFF4D6),
    secondary = Color(0xFFFFD873),
    onSecondary = GoldBlackBg,
    secondaryContainer = Color(0xFF33280E),
    onSecondaryContainer = Color(0xFFFFE59E),
    tertiary = Color(0xFFD6A845),
    onTertiary = GoldBlackBg,
    background = GoldBlackBg,
    onBackground = Color(0xFFFAF3E3),
    surface = GoldBlackSurface,
    onSurface = Color(0xFFFAF3E3),
    surfaceVariant = GoldBlackCard,
    onSurfaceVariant = Color(0xFFCBBFA3),
    outline = Color(0xFF42361B),
    outlineVariant = Color(0xFF2E2512),
    error = ErrorSoft,
  )

private val ColorfulGradientColorScheme =
  lightColorScheme(
    primary = SunriseTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2F0EE),
    onPrimaryContainer = Color(0xFF064444),
    secondary = SunriseCoral,
    onSecondary = Color.White,
    secondaryContainer = SunriseGradientCard,
    onSecondaryContainer = Color(0xFF4D240B),
    tertiary = Color(0xFFC48B28),
    onTertiary = Color.White,
    background = SunriseGradientBg,
    onBackground = Color(0xFF1E2428),
    surface = SunriseGradientSurface,
    onSurface = Color(0xFF1E2428),
    surfaceVariant = Color(0xFFF6EBE2),
    onSurfaceVariant = Color(0xFF5D5752),
    outline = Color(0xFFE7D3C5),
    outlineVariant = Color(0xFFF1E3D8),
  )

private val BlueSapphireColorScheme =
  lightColorScheme(
    primary = SapphirePrimary,
    onPrimary = Color.White,
    primaryContainer = SapphireCard,
    onPrimaryContainer = Color(0xFF0D2D57),
    secondary = GoldRich,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9EEF7),
    onSecondaryContainer = Color(0xFF162B47),
    tertiary = SapphireAccent,
    onTertiary = Color.White,
    background = SapphireBg,
    onBackground = Color(0xFF102033),
    surface = SapphireSurface,
    onSurface = Color(0xFF102033),
    surfaceVariant = SapphireCard,
    onSurfaceVariant = Color(0xFF4B617C),
    outline = Color(0xFFC4D7EF),
    outlineVariant = Color(0xFFDDE8F7),
  )

private val PurpleRoyalColorScheme =
  darkColorScheme(
    primary = RoyalLavender,
    onPrimary = RoyalPurpleBg,
    primaryContainer = RoyalPurpleCard,
    onPrimaryContainer = Color(0xFFF3ECFF),
    secondary = RoyalGold,
    onSecondary = RoyalPurpleBg,
    secondaryContainer = Color(0xFF392B4E),
    onSecondaryContainer = RoyalGold,
    tertiary = Color(0xFF9F7AEA),
    onTertiary = RoyalPurpleBg,
    background = RoyalPurpleBg,
    onBackground = Color(0xFFF5F0FF),
    surface = RoyalPurpleSurface,
    onSurface = Color(0xFFF5F0FF),
    surfaceVariant = RoyalPurpleCard,
    onSurfaceVariant = Color(0xFFBFAFD9),
    outline = Color(0xFF3B2B57),
    outlineVariant = Color(0xFF2B1E42),
    error = ErrorSoft,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

fun themePreviewTuple(mode: AppThemeMode, systemDark: Boolean): Pair<ColorScheme, IslamicPalette> {
  return when (mode) {
    AppThemeMode.SYSTEM ->
      if (systemDark) {
        DarkColorScheme to darkIslamicPalette()
      } else {
        LightColorScheme to lightIslamicPalette()
      }
    AppThemeMode.LIGHT -> LightColorScheme to lightIslamicPalette()
    AppThemeMode.DARK -> DarkColorScheme to darkIslamicPalette()
    AppThemeMode.AMOLED_BLACK ->
      AmoledColorScheme to
        IslamicPalette(
          goldAccent = GoldMoon,
          goldSubtle = Color(0xFF241D09),
          emeraldGradientStart = Color(0xFF0A1F18),
          emeraldGradientEnd = Color(0xFF14382D),
          cardBorder = Color(0xFF222A27),
          parchmentSurface = AmoledSurface,
          subtlePatternTint = GoldMoon.copy(alpha = 0.05f),
          successEmerald = EmeraldGlow,
        )
    AppThemeMode.DARK_GREEN ->
      DarkGreenColorScheme to
        IslamicPalette(
          goldAccent = GoldMoon,
          goldSubtle = Color(0xFF2F2811),
          emeraldGradientStart = Color(0xFF0A3A2A),
          emeraldGradientEnd = Color(0xFF145942),
          cardBorder = Color(0xFF1E5240),
          parchmentSurface = ForestSurface,
          subtlePatternTint = GoldMoon.copy(alpha = 0.07f),
          successEmerald = Color(0xFF5DE3AD),
        )
    AppThemeMode.ISLAMIC_EMERALD ->
      IslamicEmeraldColorScheme to
        IslamicPalette(
          goldAccent = GoldLuminous,
          goldSubtle = GoldSoft,
          emeraldGradientStart = Color(0xFF0A5C44),
          emeraldGradientEnd = Color(0xFF137A5B),
          cardBorder = Color(0xFFBFE0D3),
          parchmentSurface = IslamicEmeraldSurface,
          subtlePatternTint = Color(0xFF0A664B).copy(alpha = 0.08f),
          successEmerald = Color(0xFF0A664B),
        )
    AppThemeMode.GOLD_BLACK ->
      GoldBlackColorScheme to
        IslamicPalette(
          goldAccent = Color(0xFFFFD56B),
          goldSubtle = Color(0xFF33280E),
          emeraldGradientStart = Color(0xFF241C0C),
          emeraldGradientEnd = Color(0xFF423212),
          cardBorder = Color(0xFF4A3C1E),
          parchmentSurface = GoldBlackSurface,
          subtlePatternTint = Color(0xFFFFD56B).copy(alpha = 0.08f),
          successEmerald = Color(0xFFFFD56B),
        )
    AppThemeMode.COLORFUL_GRADIENT ->
      ColorfulGradientColorScheme to
        IslamicPalette(
          goldAccent = SunriseCoral,
          goldSubtle = SunriseGradientCard,
          emeraldGradientStart = SunriseTeal,
          emeraldGradientEnd = Color(0xFF1A9E8F),
          cardBorder = Color(0xFFE7D3C5),
          parchmentSurface = SunriseGradientSurface,
          subtlePatternTint = SunriseCoral.copy(alpha = 0.08f),
          successEmerald = SunriseTeal,
        )
    AppThemeMode.BLUE_SAPPHIRE ->
      BlueSapphireColorScheme to
        IslamicPalette(
          goldAccent = GoldLuminous,
          goldSubtle = Color(0xFFE2ECF9),
          emeraldGradientStart = SapphirePrimary,
          emeraldGradientEnd = SapphireAccent,
          cardBorder = Color(0xFFC4D7EF),
          parchmentSurface = SapphireSurface,
          subtlePatternTint = SapphirePrimary.copy(alpha = 0.08f),
          successEmerald = SapphirePrimary,
        )
    AppThemeMode.PURPLE_ROYAL ->
      PurpleRoyalColorScheme to
        IslamicPalette(
          goldAccent = RoyalGold,
          goldSubtle = Color(0xFF392B4E),
          emeraldGradientStart = Color(0xFF2D1B4E),
          emeraldGradientEnd = Color(0xFF4C2E85),
          cardBorder = Color(0xFF3B2B57),
          parchmentSurface = RoyalPurpleSurface,
          subtlePatternTint = RoyalLavender.copy(alpha = 0.08f),
          successEmerald = RoyalLavender,
        )
  }
}

private fun lightIslamicPalette() =
  IslamicPalette(
    goldAccent = GoldLuminous,
    goldSubtle = GoldSoft,
    emeraldGradientStart = EmeraldDeep,
    emeraldGradientEnd = EmeraldRich,
    cardBorder = WarmBorder,
    parchmentSurface = CreamSurface,
    subtlePatternTint = GoldLuminous.copy(alpha = 0.09f),
    successEmerald = EmeraldRich,
  )

private fun darkIslamicPalette() =
  IslamicPalette(
    goldAccent = GoldMoon,
    goldSubtle = GoldDarkContainer,
    emeraldGradientStart = Color(0xFF0A2E24),
    emeraldGradientEnd = Color(0xFF144839),
    cardBorder = DarkBorder,
    parchmentSurface = ObsidianSurface,
    subtlePatternTint = GoldMoon.copy(alpha = 0.06f),
    successEmerald = EmeraldGlow,
  )

@Composable
fun NoorQuranTheme(
  themeMode: AppThemeMode = AppThemeMode.AMOLED_BLACK,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val (colorScheme, islamicPalette) = themePreviewTuple(themeMode, systemDark)

  CompositionLocalProvider(LocalIslamicPalette provides islamicPalette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}
