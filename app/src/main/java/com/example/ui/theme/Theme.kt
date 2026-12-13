package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

private val DarkColorScheme =
  darkColorScheme(
    primary = CyanBright,
    onPrimary = SlateInk,
    primaryContainer = CyanSoftContainerDark,
    onPrimaryContainer = CyanSoftContainerLight,
    secondary = CyanAccent,
    onSecondary = SlateInk,
    secondaryContainer = SlateSurfaceVariantDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = EmeraldSuccess,
    background = Color(0xFF0A0F1D),
    onBackground = TextPrimaryDark,
    surface = SlateSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateOutlineDark,
    error = CoralError,
    onError = Color.White,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = CyanSoftContainerLight,
    onPrimaryContainer = CyanDeep,
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = MistSurfaceVariantLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = EmeraldSuccess,
    background = MistBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = CloudSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = MistSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SlateOutlineLight,
    error = CoralError,
    onError = Color.White,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun FloatingVolumeTheme(
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDarkTheme =
    when (themePreference) {
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
