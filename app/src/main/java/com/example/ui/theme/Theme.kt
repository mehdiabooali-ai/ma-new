package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = DarkEmeraldPrimary,
  onPrimary = DarkEmeraldOnPrimary,
  primaryContainer = DarkEmeraldPrimaryContainer,
  onPrimaryContainer = DarkEmeraldOnPrimaryContainer,
  secondary = DarkSlateSecondary,
  onSecondary = DarkSlateOnSecondary,
  secondaryContainer = DarkSlateSecondaryContainer,
  onSecondaryContainer = DarkSlateOnSecondaryContainer,
  tertiary = DarkSaffronTertiary,
  onTertiary = DarkSaffronOnTertiary,
  tertiaryContainer = DarkSaffronTertiaryContainer,
  onTertiaryContainer = DarkSaffronOnTertiaryContainer,
  background = DarkBackground,
  onBackground = LightInk,
  surface = DarkBackground,
  onSurface = LightInk,
  surfaceContainerLow = SurfaceContainerLowDark,
  surfaceContainer = SurfaceContainerDark,
  outline = OutlineDark,
  outlineVariant = OutlineVariantDark,
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = SlateSecondary,
  onSecondary = SlateOnSecondary,
  secondaryContainer = SlateSecondaryContainer,
  onSecondaryContainer = SlateOnSecondaryContainer,
  tertiary = SaffronTertiary,
  onTertiary = SaffronOnTertiary,
  tertiaryContainer = SaffronTertiaryContainer,
  onTertiaryContainer = SaffronOnTertiaryContainer,
  background = IvoryBackground,
  onBackground = DarkInk,
  surface = IvoryBackground,
  onSurface = DarkInk,
  surfaceContainerLow = SurfaceContainerLowLight,
  surfaceContainer = SurfaceContainerLight,
  outline = OutlineLight,
  outlineVariant = OutlineVariantLight,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun InstallmentReminderTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
