package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.ViewInAr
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
import com.example.ui.components.PhoneAppsSection
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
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
) {
  Box(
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
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header with visible version badge
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = stringResource(R.string.hub_title),
              style = MaterialTheme.typography.headlineSmall,
              color = ParchmentText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.hub_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = SageMuted,
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MeadowGreen.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, MeadowGreenBright.copy(alpha = 0.5f)),
          ) {
            Text(
              text = stringResource(R.string.hub_version_badge),
              style = MaterialTheme.typography.labelSmall,
              color = MeadowGreenBright,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }

        // Compact 2x2 grid of the 4 flagship built-in apps so PhoneAppsSection stays visible on screen 1
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CompactAppCard(
            title = stringResource(R.string.mode_video_player),
            subtitle = stringResource(R.string.hub_sub_vido),
            accentColor = CinemaRed,
            icon = Icons.Rounded.SmartDisplay,
            bannerResId = R.drawable.hub_banner_video_player_1798303901931,
            testTag = "hub_open_video_player",
            onClick = onOpenVideoPlayer,
            modifier = Modifier.weight(1f),
          )
          CompactAppCard(
            title = stringResource(R.string.mode_pocket_craft),
            subtitle = stringResource(R.string.hub_sub_craft),
            accentColor = WheatGold,
            icon = Icons.Rounded.ViewInAr,
            bannerResId = R.drawable.hub_banner_pocket_craft_1798302425813,
            testTag = "hub_open_pocket_craft",
            onClick = onOpenPocketCraft,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CompactAppCard(
            title = stringResource(R.string.mode_toolbox),
            subtitle = stringResource(R.string.hub_sub_toolbox),
            accentColor = VisorSky,
            icon = Icons.Rounded.Cloud,
            bannerResId = R.drawable.hub_banner_toolbox_1798303123203,
            testTag = "hub_open_toolbox",
            onClick = onOpenToolbox,
            modifier = Modifier.weight(1f),
          )
          CompactAppCard(
            title = stringResource(R.string.app_name),
            subtitle = stringResource(R.string.hub_sub_tarla),
            accentColor = MeadowGreenBright,
            icon = Icons.Rounded.Agriculture,
            bannerResId = R.drawable.hub_banner_tarla_drone_1798302426536,
            testTag = "hub_open_tarla_drone",
            onClick = onOpenTarlaDrone,
            modifier = Modifier.weight(1f),
          )
        }

        // All 20 Phone Apps + Folders immediately visible right below the 2x2 grid
        PhoneAppsSection()
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun CompactAppCard(
  title: String,
  subtitle: String,
  accentColor: Color,
  icon: ImageVector,
  bannerResId: Int,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val previewPainter = if (LocalInspectionMode.current) painterResource(bannerResId) else null

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = ForestSurface,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    tonalElevation = 4.dp,
    modifier = modifier.testTag(testTag),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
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
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = accentColor.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
          modifier = Modifier.size(34.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = ParchmentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
