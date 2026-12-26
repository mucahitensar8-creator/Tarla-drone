package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FarmDarkColorScheme = darkColorScheme(
  primary = MeadowGreen,
  onPrimary = ParchmentText,
  primaryContainer = ForestSurface,
  onPrimaryContainer = MeadowGreenBright,
  secondary = WheatGold,
  onSecondary = InkDark,
  secondaryContainer = SoilLoam,
  onSecondaryContainer = WheatGoldSoft,
  tertiary = VisorSky,
  onTertiary = InkDark,
  background = ForestDeep,
  onBackground = ParchmentText,
  surface = ForestSurface,
  onSurface = ParchmentText,
  surfaceVariant = ForestPanel,
  onSurfaceVariant = SageMuted,
  outline = ForestPanelBorder,
)

private val FarmShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = FarmDarkColorScheme,
    typography = AppTypography,
    shapes = FarmShapes,
    content = content,
  )
}
