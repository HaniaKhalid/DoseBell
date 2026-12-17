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
import com.example.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
  primary = SoftBluePrimary,
  onPrimary = SoftBlueOnPrimary,
  primaryContainer = SoftBlueContainer,
  onPrimaryContainer = SoftBlueOnContainer,
  secondary = LavenderSecondary,
  onSecondary = LavenderOnSecondary,
  secondaryContainer = LavenderContainer,
  onSecondaryContainer = LavenderOnContainer,
  tertiary = GentleGreenTertiary,
  onTertiary = GentleGreenOnTertiary,
  tertiaryContainer = GentleGreenContainer,
  onTertiaryContainer = GentleGreenOnContainer,
  background = WarmWhiteBackground,
  onBackground = CalmSlateOnSurface,
  surface = SoftCardSurface,
  onSurface = CalmSlateOnSurface,
  surfaceVariant = SoftSurfaceVariant,
  onSurfaceVariant = CalmSlateMuted,
  outline = SoftOutline,
  error = MissedCoral,
  errorContainer = MissedCoralContainer,
  onErrorContainer = MissedCoralOnContainer,
)

private val DarkColors = darkColorScheme(
  primary = DarkBluePrimary,
  onPrimary = DarkBlueOnPrimary,
  primaryContainer = DarkBlueContainer,
  onPrimaryContainer = DarkBlueOnContainer,
  secondary = DarkLavenderSecondary,
  onSecondary = DarkLavenderOnSecondary,
  secondaryContainer = DarkLavenderContainer,
  onSecondaryContainer = DarkLavenderOnContainer,
  tertiary = DarkGreenTertiary,
  onTertiary = DarkGreenOnTertiary,
  tertiaryContainer = DarkGreenContainer,
  onTertiaryContainer = DarkGreenOnContainer,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceMuted,
  outline = DarkOutline,
  error = Color(0xFFFCA5A5),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color(0xFFFEE2E2),
)

private val HighContrastLightColors = lightColorScheme(
  primary = HcLightPrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFCCE5FF),
  onPrimaryContainer = Color.Black,
  secondary = HcLightSecondary,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE5DBFF),
  onSecondaryContainer = Color.Black,
  tertiary = HcLightTertiary,
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFC6F6D5),
  onTertiaryContainer = Color.Black,
  background = HcLightBackground,
  onBackground = HcLightOnSurface,
  surface = HcLightSurface,
  onSurface = HcLightOnSurface,
  surfaceVariant = HcLightSurfaceVariant,
  onSurfaceVariant = HcLightOnSurface,
  outline = HcLightOutline,
  error = Color(0xFF9B1C1C),
  errorContainer = Color(0xFFFEE2E2),
  onErrorContainer = Color.Black,
)

private val HighContrastDarkColors = darkColorScheme(
  primary = HcDarkPrimary,
  onPrimary = Color.Black,
  primaryContainer = Color(0xFF0C4A6E),
  onPrimaryContainer = Color.White,
  secondary = HcDarkSecondary,
  onSecondary = Color.Black,
  secondaryContainer = Color(0xFF3B0764),
  onSecondaryContainer = Color.White,
  tertiary = HcDarkTertiary,
  onTertiary = Color.Black,
  tertiaryContainer = Color(0xFF064E3B),
  onTertiaryContainer = Color.White,
  background = HcDarkBackground,
  onBackground = HcDarkOnSurface,
  surface = HcDarkSurface,
  onSurface = HcDarkOnSurface,
  surfaceVariant = HcDarkSurfaceVariant,
  onSurfaceVariant = HcDarkOnSurface,
  outline = HcDarkOutline,
  error = Color(0xFFFECACA),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color.White,
)

val DoseBellShapes = Shapes(
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DoseBellTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  highContrast: Boolean = false,
  accessibilityMode: Boolean = false,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val colorScheme = when {
    highContrast && isDark -> HighContrastDarkColors
    highContrast && !isDark -> HighContrastLightColors
    isDark -> DarkColors
    else -> LightColors
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = buildDoseBellTypography(accessibilityMode),
    shapes = DoseBellShapes,
    content = content,
  )
}
