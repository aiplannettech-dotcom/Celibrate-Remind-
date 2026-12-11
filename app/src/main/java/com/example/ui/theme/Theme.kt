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
import com.example.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
  primary = DeepPurple,
  onPrimary = Color.White,
  primaryContainer = SoftLavender,
  onPrimaryContainer = DeepPurpleDark,
  secondary = VibrantViolet,
  onSecondary = Color.White,
  secondaryContainer = SoftLavenderDeep,
  onSecondaryContainer = DeepPurpleDark,
  tertiary = CelebrationPink,
  onTertiary = Color.White,
  tertiaryContainer = CelebrationPinkSoft,
  onTertiaryContainer = Color(0xFF831843),
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  outlineVariant = Color(0xFFEBE4F7),
)

private val DarkColorScheme = darkColorScheme(
  primary = LavenderLight,
  onPrimary = Color(0xFF280D59),
  primaryContainer = Color(0xFF3E1C85),
  onPrimaryContainer = SoftLavender,
  secondary = Color(0xFFD0BFFF),
  onSecondary = Color(0xFF2A145E),
  secondaryContainer = Color(0xFF342556),
  onSecondaryContainer = SoftLavender,
  tertiary = Color(0xFFF9A8D4),
  onTertiary = Color(0xFF5D1135),
  tertiaryContainer = Color(0xFF6B1D45),
  onTertiaryContainer = CelebrationPinkSoft,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = Color(0xFF322B44),
)

val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CelebrateRemindTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  MaterialTheme(
    colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content,
  )
}
