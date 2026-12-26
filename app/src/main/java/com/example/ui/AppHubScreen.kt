package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.SamsungNavBar
import com.example.ui.components.shouldShowInAppNavBar
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenBright
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold

@Composable
fun AppHubScreen(
  onOpenTarlaDrone: () -> Unit,
  onOpenPocketCraft: () -> Unit,
  onOpenToolbox: () -> Unit = {},
  onOpenVideoPlayer: () -> Unit = {},
  onBack: () -> Unit = onOpenTarlaDrone,
) {
  val showNavBar = shouldShowInAppNavBar()
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(ForestSurface, ForestDeep),
        ),
      ),
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .then(if (showNavBar) Modifier else Modifier.navigationBarsPadding())
        .padding(horizontal = 18.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.hub_title),
            style = MaterialTheme.typography.displaySmall,
            color = ParchmentText,
          )
          Text(
            text = stringResource(R.string.hub_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = SageMuted,
          )
        }

        // Pocket Craft 3D Native App Card
        AppLaunchCard(
          title = stringResource(R.string.mode_pocket_craft),
          description = stringResource(R.string.hub_craft_desc),
          badgeText = stringResource(R.string.hub_badge_native),
          badgeColor = VisorSky,
          accentColor = WheatGold,
          accentTextColor = InkDark,
          icon = Icons.Rounded.ViewInAr,
          bannerResId = R.drawable.hub_banner_pocket_craft_1798302425813,
          testTag = "hub_open_pocket_craft",
          onClick = onOpenPocketCraft,
        )

        // Tarla Drone App Card
        AppLaunchCard(
          title = stringResource(R.string.app_name),
          description = stringResource(R.string.hub_tarla_desc),
          badgeText = stringResource(R.string.hub_badge_webgl),
          badgeColor = MeadowGreenBright,
          accentColor = MeadowGreen,
          accentTextColor = ParchmentText,
          icon = Icons.Rounded.Agriculture,
          bannerResId = R.drawable.hub_banner_tarla_drone_1798302426536,
          testTag = "hub_open_tarla_drone",
          onClick = onOpenTarlaDrone,
        )

        // Hava & Araçlar App Card
        AppLaunchCard(
          title = stringResource(R.string.mode_toolbox),
          description = stringResource(R.string.hub_toolbox_desc),
          badgeText = stringResource(R.string.hub_badge_live),
          badgeColor = VisorSky,
          accentColor = VisorSky,
          accentTextColor = InkDark,
          icon = Icons.Rounded.Cloud,
          bannerResId = R.drawable.hub_banner_toolbox_1798303123203,
          testTag = "hub_open_toolbox",
          onClick = onOpenToolbox,
        )

        // YT Oynatıcı App Card
        AppLaunchCard(
          title = stringResource(R.string.mode_video_player),
          description = stringResource(R.string.hub_video_desc),
          badgeText = stringResource(R.string.hub_badge_fast_player),
          badgeColor = CinemaRed,
          accentColor = CinemaRed,
          accentTextColor = Color.White,
          icon = Icons.Rounded.SmartDisplay,
          bannerResId = R.drawable.hub_banner_video_player_1798303901931,
          testTag = "hub_open_video_player",
          onClick = onOpenVideoPlayer,
        )
      }
    }

    if (showNavBar) {
      SamsungNavBar(
        containerColor = ForestDeep,
        onRecents = {},
        onHome = onOpenTarlaDrone,
        onBack = onBack,
      )
    }
  }
}

@Composable
private fun AppLaunchCard(
  title: String,
  description: String,
  badgeText: String,
  badgeColor: Color,
  accentColor: Color,
  accentTextColor: Color,
  icon: ImageVector,
  bannerResId: Int,
  testTag: String,
  onClick: () -> Unit,
) {
  val previewPainter = if (LocalInspectionMode.current) painterResource(bannerResId) else null

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(24.dp),
    color = ForestSurface,
    border = BorderStroke(1.dp, ForestPanelBorder),
    tonalElevation = 6.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
      ) {
        AsyncImage(
          model = bannerResId,
          contentDescription = title,
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, ForestDeep.copy(alpha = 0.72f)),
              ),
            ),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ForestDeep.copy(alpha = 0.82f),
          border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(12.dp),
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(24.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleLarge,
              color = ParchmentText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = description,
              style = MaterialTheme.typography.bodyMedium,
              color = SageMuted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Button(
          onClick = onClick,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = accentTextColor,
          ),
          contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text(
            text = stringResource(R.string.hub_open_app),
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
