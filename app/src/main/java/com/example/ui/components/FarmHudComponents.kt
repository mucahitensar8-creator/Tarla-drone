package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.SimulatorUiState
import com.example.ui.theme.ForestPanel
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.HarvestAmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.MeadowGreenBright
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold

@Composable
fun ModeSwitcherPill(
  isPocketCraftSelected: Boolean,
  onSelectTarla: () -> Unit,
  onSelectPocketCraft: () -> Unit,
  onOpenHub: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = ForestPanel,
    border = BorderStroke(1.dp, ForestPanelBorder),
    tonalElevation = 4.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (onOpenHub != null) {
        IconButton(
          onClick = onOpenHub,
          modifier = Modifier.testTag("mode_hub_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = stringResource(R.string.btn_hub_back),
            tint = ParchmentText,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Surface(
        onClick = onSelectTarla,
        shape = RoundedCornerShape(20.dp),
        color = if (!isPocketCraftSelected) MeadowGreen else Color.Transparent,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("mode_tarla_button"),
      ) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Agriculture,
            contentDescription = stringResource(R.string.cd_switch_tarla),
            tint = if (!isPocketCraftSelected) ParchmentText else SageMuted,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.mode_tarla),
            style = MaterialTheme.typography.labelLarge,
            color = if (!isPocketCraftSelected) ParchmentText else SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        onClick = onSelectPocketCraft,
        shape = RoundedCornerShape(20.dp),
        color = if (isPocketCraftSelected) WheatGold else Color.Transparent,
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("mode_pocket_craft_button"),
      ) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ViewInAr,
            contentDescription = stringResource(R.string.cd_switch_pocket_craft),
            tint = if (isPocketCraftSelected) InkDark else SageMuted,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.mode_pocket_craft),
            style = MaterialTheme.typography.labelLarge,
            color = if (isPocketCraftSelected) InkDark else SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun TopTelemetryHud(
  state: SimulatorUiState,
  onResetCamera: () -> Unit,
  onOpenExport: () -> Unit,
  onToggleHint: () -> Unit,
  onSwitchToPocketCraft: () -> Unit,
  onOpenHub: () -> Unit,
  onCyclePerf: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 600.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Clean precision-agritech single-row brand bar
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = ForestPanel,
      border = BorderStroke(1.dp, ForestPanelBorder),
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onOpenHub,
          modifier = Modifier.testTag("mode_hub_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = stringResource(R.string.btn_hub_back),
            tint = ParchmentText,
            modifier = Modifier.size(22.dp),
          )
        }
        Box(
          modifier = Modifier
            .size(10.dp)
            .background(
              color = if (state.isRunning) MeadowGreenBright else WheatGold,
              shape = CircleShape,
            ),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = stringResource(R.string.tarla_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = VisorSky,
            maxLines = 1,
          )
        }

        Surface(
          onClick = onCyclePerf,
          shape = RoundedCornerShape(12.dp),
          color = VisorSky.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, VisorSky.copy(alpha = 0.45f)),
          modifier = Modifier
            .height(48.dp)
            .padding(vertical = 4.dp)
            .testTag("tarla_perf_button"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Text(
              text = "${state.perfProfile.label} ${state.perfProfile.targetFps}",
              style = MaterialTheme.typography.labelSmall,
              color = VisorSky,
              maxLines = 1,
            )
          }
        }

        IconButton(
          onClick = onToggleHint,
          modifier = Modifier.testTag("hint_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.cd_help_icon),
            tint = SageMuted,
            modifier = Modifier.size(22.dp),
          )
        }

        IconButton(
          onClick = onResetCamera,
          modifier = Modifier.testTag("camera_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.CenterFocusStrong,
            contentDescription = stringResource(R.string.cd_camera_icon),
            tint = ParchmentText,
            modifier = Modifier.size(22.dp),
          )
        }

        IconButton(
          onClick = onOpenExport,
          modifier = Modifier.testTag("export_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = stringResource(R.string.btn_export),
            tint = WheatGold,
            modifier = Modifier.size(23.dp),
          )
        }
      }
    }

    // Telemetry chips: Hasat, Tur, Konum
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StatChip(
        label = stringResource(R.string.hud_harvest),
        value = state.harvest.toString(),
        accentColor = WheatGold,
        icon = Icons.Rounded.Agriculture,
        iconContentDescription = stringResource(R.string.cd_harvest_icon),
        modifier = Modifier
          .weight(1f)
          .testTag("stat_harvest"),
      )
      StatChip(
        label = stringResource(R.string.hud_cycle),
        value = state.cycle.toString(),
        accentColor = MeadowGreenBright,
        icon = Icons.Outlined.Loop,
        iconContentDescription = stringResource(R.string.cd_cycle_icon),
        modifier = Modifier
          .weight(1f)
          .testTag("stat_cycle"),
      )
      StatChip(
        label = stringResource(R.string.hud_position),
        value = "(${state.droneX},${state.droneY})",
        accentColor = VisorSky,
        icon = Icons.Outlined.LocationOn,
        iconContentDescription = stringResource(R.string.cd_location_icon),
        modifier = Modifier
          .weight(1f)
          .testTag("stat_position"),
      )
    }

    // Optional dismissible gesture hint pill
    AnimatedVisibility(
      visible = state.showHintBanner,
      enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
      exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
    ) {
      Surface(
        onClick = onToggleHint,
        shape = RoundedCornerShape(16.dp),
        color = ForestPanel,
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier
          .testTag("hint_banner"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
          Text(
            text = stringResource(R.string.hint_controls),
            style = MaterialTheme.typography.labelMedium,
            color = SageMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun StatChip(
  label: String,
  value: String,
  accentColor: Color,
  icon: ImageVector,
  iconContentDescription: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = ForestPanel,
    border = BorderStroke(1.dp, ForestPanelBorder),
    tonalElevation = 4.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = iconContentDescription,
          tint = accentColor,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = label.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = SageMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun BottomControlDock(
  state: SimulatorUiState,
  onToggleRun: () -> Unit,
  onStep: () -> Unit,
  onReset: () -> Unit,
  onCycleSpeed: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val primaryBg by animateColorAsState(
    targetValue = if (state.isRunning) HarvestAmber else MeadowGreen,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "primaryButtonColor",
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 600.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Live status/log line
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = ForestPanel,
      border = BorderStroke(1.dp, ForestPanelBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Terminal,
          contentDescription = stringResource(R.string.cd_log_icon),
          tint = VisorSky,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = state.statusLog,
          style = MaterialTheme.typography.bodyMedium,
          color = ParchmentText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .weight(1f)
            .testTag("status_log_text"),
        )
      }
    }

    // Control buttons row (all >= 48.dp touch target)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onToggleRun,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = primaryBg,
          contentColor = ParchmentText,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
          .weight(1.3f)
          .height(52.dp)
          .testTag("toggle_run_button"),
      ) {
        Icon(
          imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.cd_play_pause_icon),
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (state.isRunning) {
            stringResource(R.string.btn_pause)
          } else {
            stringResource(R.string.btn_start)
          },
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        onClick = onStep,
        shape = RoundedCornerShape(18.dp),
        color = ForestPanel,
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier
          .weight(1f)
          .height(52.dp)
          .testTag("step_button"),
      ) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.cd_step_icon),
            tint = ParchmentText,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.btn_step),
            style = MaterialTheme.typography.labelLarge,
            color = ParchmentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        onClick = onCycleSpeed,
        shape = RoundedCornerShape(18.dp),
        color = ForestPanel,
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier
          .height(52.dp)
          .testTag("speed_button"),
      ) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Speed,
            contentDescription = stringResource(R.string.cd_speed_toggle),
            tint = WheatGold,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${state.speed}x",
            style = MaterialTheme.typography.labelLarge,
            color = WheatGold,
            maxLines = 1,
          )
        }
      }

      Surface(
        onClick = onReset,
        shape = RoundedCornerShape(18.dp),
        color = ForestPanel,
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier
          .size(52.dp)
          .testTag("reset_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = stringResource(R.string.cd_reset_icon),
            tint = ParchmentText,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}
