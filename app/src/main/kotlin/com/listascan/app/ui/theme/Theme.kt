package com.listascan.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LiquidGlassColors(
  val isDark: Boolean,
  val glassFillTop: Color,
  val glassFillBottom: Color,
  val glassElevatedTop: Color,
  val glassElevatedBottom: Color,
  val glassBorderTop: Color,
  val glassBorderBottom: Color,
  val glassInnerHighlight: Color,
  val glassAccent: Color,
  val glassSuccess: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
  val backdropBaseTop: Color,
  val backdropBaseBottom: Color,
  val cameraGlassFillTop: Color,
  val cameraGlassFillBottom: Color,
  val cameraGlassBorderTop: Color,
  val cameraGlassBorderBottom: Color,
)

private val LightGlassTokens = LiquidGlassColors(
  isDark = false,
  glassFillTop = Color(0xCCFFFFFF),
  glassFillBottom = Color(0x94F1F6FC),
  glassElevatedTop = Color(0xE0FFFFFF),
  glassElevatedBottom = Color(0xB3F4F8FD),
  glassBorderTop = Color(0xF5FFFFFF),
  glassBorderBottom = Color(0x5294B8E0),
  glassInnerHighlight = Color(0x99FFFFFF),
  glassAccent = Color(0xFF007AFF),
  glassSuccess = Color(0xFF1F9D4C),
  orbPrimary = Color(0xFF60A5FA),
  orbSecondary = Color(0xFF34D399),
  orbTertiary = Color(0xFFA78BFA),
  backdropBaseTop = Color(0xFFEAF2FC),
  backdropBaseBottom = Color(0xFFF3F7FB),
  cameraGlassFillTop = Color(0x9E161D29),
  cameraGlassFillBottom = Color(0xC20D131D),
  cameraGlassBorderTop = Color(0x7AFFFFFF),
  cameraGlassBorderBottom = Color(0x24FFFFFF),
)

private val DarkGlassTokens = LiquidGlassColors(
  isDark = true,
  glassFillTop = Color(0x30FFFFFF),
  glassFillBottom = Color(0x16DCEBFF),
  glassElevatedTop = Color(0x3DFFFFFF),
  glassElevatedBottom = Color(0x1FDCEBFF),
  glassBorderTop = Color(0x66FFFFFF),
  glassBorderBottom = Color(0x1C93C5FD),
  glassInnerHighlight = Color(0x33FFFFFF),
  glassAccent = Color(0xFF0A84FF),
  glassSuccess = Color(0xFF30D158),
  orbPrimary = Color(0xFF1D4ED8),
  orbSecondary = Color(0xFF059669),
  orbTertiary = Color(0xFF6D28D9),
  backdropBaseTop = Color(0xFF060A13),
  backdropBaseBottom = Color(0xFF0B1221),
  cameraGlassFillTop = Color(0xA6141A24),
  cameraGlassFillBottom = Color(0xCC0A0E16),
  cameraGlassBorderTop = Color(0x73FFFFFF),
  cameraGlassBorderBottom = Color(0x21FFFFFF),
)

val LocalLiquidGlassColors = staticCompositionLocalOf { LightGlassTokens }

private val LightColors = lightColorScheme(
  primary = GlassPrimaryLight,
  onPrimary = GlassOnPrimaryLight,
  primaryContainer = GlassPrimaryContainerLight,
  onPrimaryContainer = GlassOnPrimaryContainerLight,
  secondary = GlassSecondaryLight,
  onSecondary = GlassOnSecondaryLight,
  secondaryContainer = GlassSecondaryContainerLight,
  onSecondaryContainer = GlassOnSecondaryContainerLight,
  tertiary = GlassTertiaryLight,
  onTertiary = GlassOnTertiaryLight,
  tertiaryContainer = GlassTertiaryContainerLight,
  onTertiaryContainer = GlassOnTertiaryContainerLight,
  error = GlassErrorLight,
  onError = GlassOnErrorLight,
  errorContainer = GlassErrorContainerLight,
  onErrorContainer = GlassOnErrorContainerLight,
  background = GlassBackgroundLight,
  onBackground = GlassOnBackgroundLight,
  surface = GlassSurfaceLight,
  onSurface = GlassOnSurfaceLight,
  surfaceVariant = GlassSurfaceVariantLight,
  onSurfaceVariant = GlassOnSurfaceVariantLight,
  outline = GlassOutlineLight,
  outlineVariant = GlassOutlineVariantLight,
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xF2F8FAFD),
  surfaceContainer = Color(0xE8EEF4FB),
  surfaceContainerHigh = Color(0xFFE4ECF6),
  surfaceContainerHighest = Color(0xFFDCE6F2),
)

private val DarkColors = darkColorScheme(
  primary = GlassPrimaryDark,
  onPrimary = GlassOnPrimaryDark,
  primaryContainer = GlassPrimaryContainerDark,
  onPrimaryContainer = GlassOnPrimaryContainerDark,
  secondary = GlassSecondaryDark,
  onSecondary = GlassOnSecondaryDark,
  secondaryContainer = GlassSecondaryContainerDark,
  onSecondaryContainer = GlassOnSecondaryContainerDark,
  tertiary = GlassTertiaryDark,
  onTertiary = GlassOnTertiaryDark,
  tertiaryContainer = GlassTertiaryContainerDark,
  onTertiaryContainer = GlassOnTertiaryContainerDark,
  error = GlassErrorDark,
  onError = GlassOnErrorDark,
  errorContainer = GlassErrorContainerDark,
  onErrorContainer = GlassOnErrorContainerDark,
  background = GlassBackgroundDark,
  onBackground = GlassOnBackgroundDark,
  surface = GlassSurfaceDark,
  onSurface = GlassOnSurfaceDark,
  surfaceVariant = GlassSurfaceVariantDark,
  onSurfaceVariant = GlassOnSurfaceVariantDark,
  outline = GlassOutlineDark,
  outlineVariant = GlassOutlineVariantDark,
  surfaceContainerLowest = Color(0xFF050810),
  surfaceContainerLow = Color(0xFF101827),
  surfaceContainer = Color(0xFF151F31),
  surfaceContainerHigh = Color(0xFF1B273C),
  surfaceContainerHighest = Color(0xFF24324B),
)

@Composable
fun ListaScanTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColors else LightColors
  val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

  CompositionLocalProvider(LocalLiquidGlassColors provides glassTokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = ListaScanTypography,
      content = content,
    )
  }
}
