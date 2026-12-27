package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.craft.TimeMode
import com.example.ui.PerfProfile
import com.example.ui.theme.BedrockDanger
import com.example.ui.theme.BedrockHudBorder
import com.example.ui.theme.BedrockPlayGreen
import com.example.ui.theme.BedrockPlayGreenDark
import com.example.ui.theme.BedrockStone
import com.example.ui.theme.BedrockStoneDark
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold

/**
 * Full-bleed live-world Bedrock title screen matching the user's preferred layout:
 * bold "BLOK DÜNYA 3D", golden "Bedrock Sürümü", classic beveled green "Oyna",
 * and dark stone "Ayarlar".
 */
@Composable
fun PocketCraftTitleOverlay(
  onPlay: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenHub: () -> Unit = {},
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0f to Color.Transparent,
          0.35f to Color.Black.copy(alpha = 0.08f),
          0.62f to Color.Black.copy(alpha = 0.44f),
          1f to Color.Black.copy(alpha = 0.62f),
        ),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 320.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.weight(1.1f))

      Text(
        text = stringResource(R.string.craft_title),
        style = MaterialTheme.typography.displaySmall.copy(
          fontWeight = FontWeight.Black,
          letterSpacing = 1.4.sp,
          shadow = Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(0f, 6f),
            blurRadius = 8f,
          ),
        ),
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = stringResource(R.string.craft_subtitle_v2),
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          shadow = Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(0f, 3f),
            blurRadius = 6f,
          ),
        ),
        color = WheatGold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(26.dp))

      BedrockBevelButton(
        label = stringResource(R.string.craft_btn_play),
        icon = Icons.Rounded.PlayArrow,
        fillColor = BedrockPlayGreen,
        bottomLipColor = BedrockPlayGreenDark,
        testTag = "craft_title_play_button",
        onClick = onPlay,
      )

      Spacer(modifier = Modifier.height(12.dp))

      BedrockBevelButton(
        label = stringResource(R.string.craft_btn_settings),
        icon = Icons.Rounded.Settings,
        fillColor = BedrockStone,
        bottomLipColor = BedrockStoneDark,
        testTag = "craft_title_settings_button",
        onClick = onOpenSettings,
      )

      Spacer(modifier = Modifier.height(10.dp))

      BedrockBevelButton(
        label = stringResource(R.string.craft_settings_hub),
        icon = Icons.Outlined.Apps,
        fillColor = Color(0xFF285576),
        bottomLipColor = Color(0xFF1A374D),
        testTag = "craft_title_hub_button",
        onClick = onOpenHub,
      )

      Spacer(modifier = Modifier.weight(0.55f))
    }
  }
}

@Composable
fun PocketCraftPauseOverlay(
  onResume: () -> Unit,
  onSaveWorld: () -> Unit,
  onOpenSettings: () -> Unit,
  onMainMenu: () -> Unit,
  onExitApp: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.56f))
      .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = BedrockStoneDark.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BedrockHudBorder),
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 310.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.craft_paused_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = ParchmentText,
        )

        Spacer(modifier = Modifier.height(4.dp))

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_resume),
          icon = Icons.Rounded.PlayArrow,
          fillColor = BedrockPlayGreen,
          bottomLipColor = BedrockPlayGreenDark,
          testTag = "craft_pause_resume_button",
          onClick = onResume,
        )

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_save),
          icon = Icons.Outlined.Download,
          fillColor = Color(0xFF2F6F9F),
          bottomLipColor = Color(0xFF1D4666),
          testTag = "craft_pause_save_button",
          onClick = onSaveWorld,
        )

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_settings),
          icon = Icons.Rounded.Settings,
          fillColor = BedrockStone,
          bottomLipColor = Color(0xFF1A1D21),
          testTag = "craft_pause_settings_button",
          onClick = onOpenSettings,
        )

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_main_menu),
          icon = Icons.Rounded.Home,
          fillColor = BedrockStone,
          bottomLipColor = Color(0xFF1A1D21),
          testTag = "craft_pause_menu_button",
          onClick = onMainMenu,
        )

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_exit),
          icon = Icons.AutoMirrored.Rounded.ExitToApp,
          fillColor = BedrockDanger.copy(alpha = 0.88f),
          bottomLipColor = Color(0xFF7D2A20),
          testTag = "craft_pause_exit_button",
          onClick = onExitApp,
        )
      }
    }
  }
}

@Composable
fun PocketCraftSettingsOverlay(
  perfProfile: PerfProfile,
  onSelectPerf: (PerfProfile) -> Unit,
  viewRadius: Int,
  onSelectViewRadius: (Int) -> Unit,
  timeMode: TimeMode,
  onSelectTimeMode: (TimeMode) -> Unit,
  showMiniMap: Boolean,
  onMiniMapToggle: (Boolean) -> Unit,
  lookSensitivity: Float,
  onSensitivityChange: (Float) -> Unit,
  soundEnabled: Boolean,
  onSoundToggle: (Boolean) -> Unit,
  onExportHtml: () -> Unit,
  onSwitchToTarla: () -> Unit,
  onOpenHub: () -> Unit,
  onDismiss: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.62f))
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = BedrockStoneDark.copy(alpha = 0.97f),
      border = BorderStroke(1.5.dp, BedrockHudBorder),
      tonalElevation = 10.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 380.dp),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.craft_btn_settings),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = ParchmentText,
        )

        // Performance & FPS selector
        Text(
          text = stringResource(R.string.craft_settings_perf),
          style = MaterialTheme.typography.labelLarge,
          color = WheatGold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PerfProfile.entries.forEach { profile ->
            val selected = profile == perfProfile
            SettingsChip(
              label = "${profile.label} ${profile.targetFps}",
              selected = selected,
              testTag = "settings_perf_${profile.name.lowercase()}",
              modifier = Modifier.weight(1f),
              onClick = { onSelectPerf(profile) },
            )
          }
        }

        // View distance selector
        Text(
          text = stringResource(R.string.craft_settings_distance),
          style = MaterialTheme.typography.labelLarge,
          color = WheatGold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SettingsChip(
            label = stringResource(R.string.craft_distance_near),
            selected = viewRadius == 1,
            testTag = "settings_distance_1",
            modifier = Modifier.weight(1f),
            onClick = { onSelectViewRadius(1) },
          )
          SettingsChip(
            label = stringResource(R.string.craft_distance_mid),
            selected = viewRadius == 2,
            testTag = "settings_distance_2",
            modifier = Modifier.weight(1f),
            onClick = { onSelectViewRadius(2) },
          )
        }

        // Day/Night Time selector
        Text(
          text = stringResource(R.string.craft_settings_time),
          style = MaterialTheme.typography.labelLarge,
          color = WheatGold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TimeMode.entries.forEach { mode ->
            SettingsChip(
              label = mode.label,
              selected = mode == timeMode,
              testTag = "settings_time_${mode.name.lowercase()}",
              modifier = Modifier.weight(1f),
              onClick = { onSelectTimeMode(mode) },
            )
          }
        }

        // Mini-map toggle
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = BedrockStone.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, BedrockHudBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.craft_settings_minimap),
              style = MaterialTheme.typography.labelLarge,
              color = ParchmentText,
            )
            Switch(
              checked = showMiniMap,
              onCheckedChange = onMiniMapToggle,
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BedrockPlayGreen,
                uncheckedThumbColor = SageMuted,
                uncheckedTrackColor = BedrockStoneDark,
              ),
              modifier = Modifier.testTag("settings_minimap_switch"),
            )
          }
        }

        // Touch look sensitivity slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.craft_settings_sens),
            style = MaterialTheme.typography.labelLarge,
            color = WheatGold,
          )
          Text(
            text = String.format("%.1fx", lookSensitivity),
            style = MaterialTheme.typography.labelLarge,
            color = VisorSky,
          )
        }
        Slider(
          value = lookSensitivity,
          onValueChange = onSensitivityChange,
          valueRange = 0.5f..1.8f,
          colors = SliderDefaults.colors(
            thumbColor = WheatGold,
            activeTrackColor = BedrockPlayGreen,
            inactiveTrackColor = BedrockStone,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_sensitivity_slider"),
        )

        // Sound effects toggle
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = BedrockStone.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, BedrockHudBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.craft_settings_sound),
                tint = if (soundEnabled) VisorSky else SageMuted,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.craft_settings_sound),
                style = MaterialTheme.typography.labelLarge,
                color = ParchmentText,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = if (soundEnabled) stringResource(R.string.craft_sound_on) else stringResource(R.string.craft_sound_off),
                style = MaterialTheme.typography.labelSmall,
                color = SageMuted,
              )
              Switch(
                checked = soundEnabled,
                onCheckedChange = onSoundToggle,
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = BedrockPlayGreen,
                  uncheckedThumbColor = SageMuted,
                  uncheckedTrackColor = BedrockStoneDark,
                ),
                modifier = Modifier.testTag("settings_sound_switch"),
              )
            }
          }
        }

        // Secondary shortcuts inside Settings instead of cluttering the gameplay sky!
        SettingsActionRow(
          label = stringResource(R.string.craft_settings_export),
          icon = Icons.Outlined.Download,
          tint = WheatGold,
          testTag = "settings_export_button",
          onClick = onExportHtml,
        )
        SettingsActionRow(
          label = stringResource(R.string.craft_settings_tarla),
          icon = Icons.Outlined.Agriculture,
          tint = ParchmentText,
          testTag = "settings_tarla_button",
          onClick = onSwitchToTarla,
        )
        SettingsActionRow(
          label = stringResource(R.string.craft_settings_hub),
          icon = Icons.Outlined.Apps,
          tint = VisorSky,
          testTag = "settings_hub_button",
          onClick = onOpenHub,
        )

        Spacer(modifier = Modifier.height(2.dp))

        BedrockBevelButton(
          label = stringResource(R.string.craft_btn_done),
          icon = null,
          fillColor = BedrockPlayGreen,
          bottomLipColor = BedrockPlayGreenDark,
          testTag = "settings_done_button",
          onClick = onDismiss,
        )
      }
    }
  }
}

@Composable
private fun BedrockBevelButton(
  label: String,
  icon: ImageVector?,
  fillColor: Color,
  bottomLipColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = bottomLipColor,
    border = BorderStroke(1.5.dp, Color.Black.copy(alpha = 0.72f)),
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 4.dp)
        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
        .background(fillColor)
        .border(
          width = 1.dp,
          color = Color.White.copy(alpha = 0.24f),
          shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
        ),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
        Text(
          text = label,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            shadow = Shadow(
              color = Color.Black.copy(alpha = 0.65f),
              offset = Offset(0f, 2f),
              blurRadius = 3f,
            ),
          ),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SettingsChip(
  label: String,
  selected: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) BedrockPlayGreen else BedrockStone,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) Color.White.copy(alpha = 0.72f) else BedrockHudBorder,
    ),
    modifier = modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SettingsActionRow(
  label: String,
  icon: ImageVector,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = BedrockStone.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, BedrockHudBorder),
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = ParchmentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
