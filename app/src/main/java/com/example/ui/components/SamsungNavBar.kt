package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Shows the custom Samsung-style 3-button bar (|||  ▢  < / v) only when the device
 * uses gesture navigation (< 36dp system nav bar) so real 3-button phones never see duplicates.
 */
@Composable
fun shouldShowInAppNavBar(): Boolean {
  val density = LocalDensity.current
  val navBottomDp = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
  return navBottomDp < 36.dp
}

/**
 * Sleek Samsung One UI-style navigation bar:
 * - Left:   ||| (3 vertical lines) -> App switcher / Recents hub
 * - Center: rounded square         -> Home
 * - Right:  chevron (< or v)       -> Back (or hides keyboard when IME is open)
 */
@Composable
fun SamsungNavBar(
  onRecents: () -> Unit,
  onHome: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = Color(0xFF0A0A0A),
  iconColor: Color = Color.White.copy(alpha = 0.88f),
) {
  val density = LocalDensity.current
  val keyboard = LocalSoftwareKeyboardController.current
  val isImeOpen = WindowInsets.ime.getBottom(density) > 0

  val recentsDesc = stringResource(R.string.cd_nav_recents)
  val homeDesc = stringResource(R.string.cd_nav_home)
  val backDesc = stringResource(if (isImeOpen) R.string.cd_nav_hide_keyboard else R.string.cd_nav_back)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .background(containerColor)
      .navigationBarsPadding()
      .height(48.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // ||| (3 vertical rounded bars — Recents / App Switcher)
    NavBarSlot(
      description = recentsDesc,
      testTag = "samsung_nav_recents",
      onClick = onRecents,
      modifier = Modifier.weight(1f),
    ) {
      Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 2.dp.toPx()
        val top = size.height * 0.14f
        val bottom = size.height * 0.86f
        val xs = floatArrayOf(size.width * 0.22f, size.width * 0.50f, size.width * 0.78f)
        for (x in xs) {
          drawLine(
            color = iconColor,
            start = Offset(x, top),
            end = Offset(x, bottom),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
          )
        }
      }
    }

    // Soft rounded square (Home)
    NavBarSlot(
      description = homeDesc,
      testTag = "samsung_nav_home",
      onClick = onHome,
      modifier = Modifier.weight(1f),
    ) {
      Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 2.dp.toPx()
        val inset = stroke * 1.1f
        val side = size.minDimension - inset * 2f
        drawRoundRect(
          color = iconColor,
          topLeft = Offset(inset, inset),
          size = Size(side, side),
          cornerRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx()),
          style = Stroke(width = stroke),
        )
      }
    }

    // Chevron (< Back, or v hide keyboard when IME is visible)
    NavBarSlot(
      description = backDesc,
      testTag = "samsung_nav_back",
      onClick = {
        if (isImeOpen) {
          keyboard?.hide()
        } else {
          onBack()
        }
      },
      modifier = Modifier.weight(1f),
    ) {
      Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 2.dp.toPx()
        val path = Path().apply {
          if (isImeOpen) {
            // Down chevron (v)
            moveTo(size.width * 0.22f, size.height * 0.36f)
            lineTo(size.width * 0.50f, size.height * 0.68f)
            lineTo(size.width * 0.78f, size.height * 0.36f)
          } else {
            // Left chevron (<)
            moveTo(size.width * 0.64f, size.height * 0.18f)
            lineTo(size.width * 0.32f, size.height * 0.50f)
            lineTo(size.width * 0.64f, size.height * 0.82f)
          }
        }
        drawPath(
          path = path,
          color = iconColor,
          style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
    }
  }
}

@Composable
private fun NavBarSlot(
  description: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .fillMaxHeight()
      .semantics { contentDescription = description }
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = 26.dp),
        role = Role.Button,
        onClick = onClick,
      )
      .testTag(testTag),
  ) {
    content()
  }
}
