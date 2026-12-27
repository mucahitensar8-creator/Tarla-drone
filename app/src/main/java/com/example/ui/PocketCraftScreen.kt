package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.opengl.GLSurfaceView
import android.os.Build
import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.craft.BlockType
import com.example.craft.CraftSoundEngine
import com.example.craft.CraftWorldStorage
import com.example.craft.PocketCraftRenderer
import com.example.craft.TimeMode
import com.example.craft.VoxelWorld
import com.example.data.SimulatorExporter
import com.example.ui.components.CraftMiniMap
import com.example.ui.components.ExportBottomSheet
import com.example.ui.components.PocketCraftPauseOverlay
import com.example.ui.components.PocketCraftSettingsOverlay
import com.example.ui.components.PocketCraftTitleOverlay
import com.example.ui.theme.BedrockHudBg
import com.example.ui.theme.BedrockHudBorder
import com.example.ui.theme.ForestPanel
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.HarvestAmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.SkyBackdrop
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CraftScreenMode {
  TITLE,
  PLAYING,
}

@Composable
fun PocketCraftScreen(
  onSwitchToTarla: () -> Unit,
  onOpenHub: () -> Unit,
  onExitApp: () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val world = remember { VoxelWorld() }
  val renderer = remember { PocketCraftRenderer(world) }
  val soundEngine = remember { CraftSoundEngine() }

  var screenMode by remember { mutableStateOf(CraftScreenMode.TITLE) }
  var showPause by remember { mutableStateOf(false) }
  var showSettings by remember { mutableStateOf(false) }
  var showExport by remember { mutableStateOf(false) }

  var perfProfile by remember { mutableStateOf(PerfProfile.FAST) }
  var viewRadius by remember { mutableIntStateOf(2) }
  var timeMode by remember { mutableStateOf(TimeMode.AUTO) }
  var showMiniMap by remember { mutableStateOf(true) }
  var lookSensitivity by remember { mutableFloatStateOf(1.0f) }
  var soundEnabled by remember { mutableStateOf(true) }
  var viewSize by remember { mutableStateOf(IntSize.Zero) }

  var telemetry by remember { mutableStateOf(world.telemetry()) }
  var facingLabel by remember { mutableStateOf(world.yawCardinalLabel()) }
  var displayX by remember { mutableFloatStateOf(world.playerX) }
  var displayY by remember { mutableFloatStateOf(world.playerY) }
  var displayZ by remember { mutableFloatStateOf(world.playerZ) }
  var radarTick by remember { mutableIntStateOf(0) }

  fun playFeedbackSound() {
    if (!soundEnabled) return
    soundEngine.playPop()
    try {
      view.playSoundEffect(SoundEffectConstants.CLICK)
    } catch (_: Exception) {
    }
  }

  // Auto-load saved world once on startup
  LaunchedEffect(Unit) {
    val saved = withContext(Dispatchers.IO) { CraftWorldStorage.load(context) }
    if (saved != null) {
      world.applySaveData(saved)
      telemetry = world.telemetry()
      snackbarHostState.showSnackbar(context.getString(R.string.craft_world_loaded))
    }
  }

  DisposableEffect(soundEngine) {
    onDispose {
      CraftWorldStorage.save(context, world)
      soundEngine.release()
    }
  }

  // Native phone Back (<) flow:
  // Settings -> close Settings | Pause -> resume | Playing -> open Pause | Title -> App Hub
  BackHandler {
    when {
      showExport -> showExport = false
      showSettings -> showSettings = false
      showPause -> showPause = false
      screenMode == CraftScreenMode.PLAYING -> {
        world.joyX = 0f
        world.joyY = 0f
        world.flyVerticalInput = 0f
        showPause = true
      }
      else -> onOpenHub()
    }
  }

  val glView = remember {
    GLSurfaceView(context).apply {
      setEGLContextClientVersion(2)
      setRenderer(renderer)
      renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
      isFocusable = false
      isFocusableInTouchMode = false
      isClickable = false
    }
  }

  LaunchedEffect(screenMode, showPause, showSettings, viewRadius, lookSensitivity, timeMode, soundEnabled) {
    world.isTitleCamera = (screenMode == CraftScreenMode.TITLE || showPause || showSettings)
    world.viewRadius = viewRadius
    world.lookSensitivity = lookSensitivity
    world.timeMode = timeMode
    soundEngine.enabled = soundEnabled
  }

  LaunchedEffect(perfProfile, viewSize) {
    renderer.targetFps = perfProfile.targetFps
    renderer.maxChunksPerFrame = perfProfile.maxChunksPerFrame
    if (viewSize.width > 0 && viewSize.height > 0) {
      val sw = (viewSize.width * perfProfile.glScale).toInt().coerceAtLeast(240)
      val sh = (viewSize.height * perfProfile.glScale).toInt().coerceAtLeast(240)
      glView.holder.setFixedSize(sw, sh)
    }
  }

  DisposableEffect(glView) {
    glView.onResume()
    onDispose { glView.onPause() }
  }

  // Only emit Compose state updates when values actually change (zero idle recomposition!)
  LaunchedEffect(world) {
    while (true) {
      val next = world.telemetry()
      if (next != telemetry) telemetry = next
      val rx = (world.playerX * 10f).roundToInt() / 10f
      val ry = (world.playerY * 10f).roundToInt() / 10f
      val rz = (world.playerZ * 10f).roundToInt() / 10f
      if (rx != displayX) displayX = rx
      if (ry != displayY) displayY = ry
      if (rz != displayZ) displayZ = rz
      val nf = world.yawCardinalLabel()
      if (nf != facingLabel) facingLabel = nf
      if (showMiniMap && screenMode == CraftScreenMode.PLAYING && !showPause && !showSettings) {
        radarTick++
      }
      delay(240)
    }
  }

  val saveDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/html"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = withContext(Dispatchers.IO) {
          SimulatorExporter.writeHtmlToUri(context, uri, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
        }
        val msg = if (result.isSuccess) {
          context.getString(R.string.msg_saved_file, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
        } else {
          context.getString(R.string.msg_save_error)
        }
        snackbarHostState.showSnackbar(msg)
      }
    }
  }

  val isActivelyPlaying = screenMode == CraftScreenMode.PLAYING && !showPause && !showSettings

  Scaffold(
    containerColor = SkyBackdrop,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .navigationBarsPadding()
          .padding(bottom = 86.dp),
      )
    },
  ) { _ ->
    Box(modifier = Modifier.fillMaxSize()) {
      // Full-bleed hardware-accelerated OpenGL ES 2.0 voxel world with birch trees & drifting clouds
      AndroidView(
        factory = { glView },
        modifier = Modifier
          .fillMaxSize()
          .onSizeChanged { viewSize = it },
      )

      if (isActivelyPlaying) {
        // Zero-slop raw multi-touch camera look layer (never conflicts with joystick or buttons!)
        Box(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(world) {
              awaitPointerEventScope {
                var lookPointerId: Long? = null
                var lastPos = Offset.Zero
                while (true) {
                  val event = awaitPointerEvent()
                  val activeId = lookPointerId
                  if (activeId == null) {
                    val down = event.changes.firstOrNull { it.pressed && !it.previousPressed && !it.isConsumed }
                    if (down != null) {
                      lookPointerId = down.id.value
                      lastPos = down.position
                      down.consume()
                    }
                  } else {
                    val change = event.changes.firstOrNull { it.id.value == activeId }
                    if (change == null || !change.pressed) {
                      lookPointerId = null
                    } else {
                      val delta = change.position - lastPos
                      lastPos = change.position
                      if (delta != Offset.Zero) {
                        world.rotateCamera(delta.x, delta.y)
                        change.consume()
                      }
                    }
                  }
                }
              }
            }
            .testTag("craft_look_pad"),
        )

        // Crisp centered crosshair (+) + subtle target block label
        Column(
          modifier = Modifier.align(Alignment.Center),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(modifier = Modifier.size(18.dp)) {
            Box(
              modifier = Modifier
                .align(Alignment.Center)
                .size(width = 2.dp, height = 16.dp)
                .background(Color.White.copy(alpha = 0.90f)),
            )
            Box(
              modifier = Modifier
                .align(Alignment.Center)
                .size(width = 16.dp, height = 2.dp)
                .background(Color.White.copy(alpha = 0.90f)),
            )
          }
          val tgtName = telemetry.targetBlockName
          if (tgtName != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BedrockHudBg.copy(alpha = 0.72f),
              border = BorderStroke(1.dp, BedrockHudBorder),
            ) {
              Text(
                text = tgtName,
                style = MaterialTheme.typography.labelSmall,
                color = WheatGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Minimal Bedrock-style top HUD: tiny coordinate pill left, 3 compact icon buttons right
        Row(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BedrockHudBg,
              border = BorderStroke(1.dp, BedrockHudBorder),
              modifier = Modifier.testTag("craft_coords_hud"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = stringResource(R.string.craft_hud_coords, displayX, displayY, displayZ),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                )
                Text(
                  text = stringResource(
                    R.string.craft_hud_v2,
                    telemetry.biomeName,
                    telemetry.timeLabel,
                    facingLabel,
                  ),
                  style = MaterialTheme.typography.labelSmall,
                  color = WheatGold,
                  maxLines = 1,
                )
                Text(
                  text = stringResource(R.string.craft_animals_badge, telemetry.animalCount),
                  style = MaterialTheme.typography.labelSmall,
                  color = SageMuted,
                  maxLines = 1,
                )
              }
            }

            if (showMiniMap) {
              CraftMiniMap(
                world = world,
                playerX = displayX,
                playerZ = displayZ,
                yawRad = world.yaw,
                tick = radarTick,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MinimalHudIconButton(
              icon = Icons.Outlined.Refresh,
              contentDescription = stringResource(R.string.cd_new_world),
              testTag = "craft_reset_world_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                playFeedbackSound()
                CraftWorldStorage.delete(context)
                world.resetWorld(world.seed + 1)
                telemetry = world.telemetry()
                scope.launch {
                  snackbarHostState.showSnackbar(context.getString(R.string.craft_world_created))
                }
              },
            )
            MinimalHudIconButton(
              icon = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
              contentDescription = stringResource(R.string.cd_craft_sound),
              tint = if (soundEnabled) Color.White else SageMuted,
              testTag = "craft_sound_toggle_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                soundEnabled = !soundEnabled
                if (soundEnabled) playFeedbackSound()
              },
            )
            MinimalHudIconButton(
              icon = Icons.Rounded.Pause,
              contentDescription = stringResource(R.string.cd_craft_menu),
              testTag = "craft_pause_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                playFeedbackSound()
                world.joyX = 0f
                world.joyY = 0f
                world.flyVerticalInput = 0f
                showPause = true
              },
            )
          }
        }

        // Zero-slop raw multi-touch analog joystick (bottom-left, cleanly above 3-button nav bar)
        RawVirtualJoystick(
          onMove = { jx, jy ->
            world.joyX = jx
            world.joyY = jy
          },
          modifier = Modifier
            .align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = 16.dp, bottom = 92.dp),
        )

        // Right action cluster (Kır / Koy / Uç / Zıpla + holdable İn in fly mode)
        Column(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalAlignment = Alignment.End,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CraftActionButton(
              label = stringResource(R.string.craft_btn_sprint),
              icon = Icons.Rounded.DirectionsRun,
              containerColor = if (telemetry.sprintMode) MeadowGreen else BedrockHudBg,
              contentColor = if (telemetry.sprintMode) InkDark else ParchmentText,
              testTag = "craft_sprint_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                playFeedbackSound()
                val sprinting = world.toggleSprint()
                telemetry = world.telemetry()
                scope.launch {
                  snackbarHostState.showSnackbar(
                    context.getString(if (sprinting) R.string.craft_sprint_on else R.string.craft_sprint_off),
                  )
                }
              },
            )
            if (telemetry.flyMode) {
              HoldableVerticalButton(
                label = stringResource(R.string.craft_btn_down),
                icon = Icons.Rounded.ArrowDownward,
                containerColor = BedrockHudBg,
                contentColor = VisorSky,
                testTag = "craft_fly_down_button",
                onPressedChange = { pressed ->
                  world.flyVerticalInput = if (pressed) -1f else 0f
                },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CraftActionButton(
              label = stringResource(R.string.craft_btn_break),
              icon = Icons.Rounded.Gavel,
              containerColor = HarvestAmber.copy(alpha = 0.90f),
              contentColor = ParchmentText,
              testTag = "craft_break_button",
              onClick = {
                val res = world.breakTargeted()
                if (res == -1) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.craft_bedrock_msg))
                  }
                } else if (res == 2) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  soundEngine.playBoom()
                  telemetry = world.telemetry()
                  scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.craft_tnt_boom))
                  }
                } else if (res == 1) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  soundEngine.playBreak()
                  telemetry = world.telemetry()
                }
              },
            )
            CraftActionButton(
              label = stringResource(R.string.craft_btn_place),
              icon = Icons.Rounded.Add,
              containerColor = MeadowGreen.copy(alpha = 0.92f),
              contentColor = ParchmentText,
              testTag = "craft_place_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (world.placeTargeted()) {
                  soundEngine.playPlace()
                  telemetry = world.telemetry()
                }
              },
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CraftActionButton(
              label = stringResource(R.string.craft_btn_fly),
              icon = Icons.Rounded.Flight,
              containerColor = if (telemetry.flyMode) WheatGold else BedrockHudBg,
              contentColor = if (telemetry.flyMode) InkDark else ParchmentText,
              testTag = "craft_fly_button",
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                playFeedbackSound()
                val isFlying = world.toggleFly()
                telemetry = world.telemetry()
                scope.launch {
                  val msg = if (isFlying) {
                    context.getString(R.string.craft_fly_on)
                  } else {
                    context.getString(R.string.craft_fly_off)
                  }
                  snackbarHostState.showSnackbar(msg)
                }
              },
            )
            if (telemetry.flyMode) {
              HoldableVerticalButton(
                label = stringResource(R.string.craft_btn_jump),
                icon = Icons.Rounded.ArrowUpward,
                containerColor = VisorSky.copy(alpha = 0.92f),
                contentColor = InkDark,
                testTag = "craft_jump_button",
                onPressedChange = { pressed ->
                  world.flyVerticalInput = if (pressed) 1f else 0f
                },
              )
            } else {
              CraftActionButton(
                label = stringResource(R.string.craft_btn_jump),
                icon = Icons.Rounded.ArrowUpward,
                containerColor = VisorSky.copy(alpha = 0.92f),
                contentColor = InkDark,
                testTag = "craft_jump_button",
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  soundEngine.playJump()
                  world.jump()
                },
              )
            }
          }
        }

        // Bottom native block hotbar (11 blocks including birch/Huş)
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = BedrockHudBg,
            border = BorderStroke(1.dp, BedrockHudBorder),
            tonalElevation = 6.dp,
          ) {
            Row(
              modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              BlockType.HOTBAR.forEach { block ->
                val isSelected = telemetry.selectedBlock == block
                Surface(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    playFeedbackSound()
                    world.selectedBlock = block
                    telemetry = world.telemetry()
                  },
                  shape = RoundedCornerShape(10.dp),
                  color = if (isSelected) WheatGold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                  border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) WheatGold else BedrockHudBorder,
                  ),
                  modifier = Modifier
                    .size(width = 52.dp, height = 52.dp)
                    .testTag("hotbar_${block.name.lowercase()}"),
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(4.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(block.swatchColor)
                        .border(1.dp, Color.Black.copy(alpha = 0.35f), RoundedCornerShape(4.dp)),
                    ) {
                      val topColor = block.swatchTopColor
                      if (topColor != null) {
                        Box(
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(topColor),
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = block.displayName,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSelected) WheatGold else ParchmentText,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Live Title Screen overlay (orbiting sunlit voxel world behind!)
      if (screenMode == CraftScreenMode.TITLE && !showSettings) {
        PocketCraftTitleOverlay(
          onPlay = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            playFeedbackSound()
            screenMode = CraftScreenMode.PLAYING
          },
          onOpenSettings = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            playFeedbackSound()
            showSettings = true
          },
          onOpenHub = {
            playFeedbackSound()
            onOpenHub()
          },
        )
      }

      // Pause Menu overlay ("Duraklatıldı")
      if (showPause && !showSettings) {
        PocketCraftPauseOverlay(
          onResume = {
            playFeedbackSound()
            showPause = false
          },
          onSaveWorld = {
            playFeedbackSound()
            scope.launch {
              val ok = withContext(Dispatchers.IO) { CraftWorldStorage.save(context, world) }
              if (ok) {
                snackbarHostState.showSnackbar(context.getString(R.string.craft_world_saved))
              }
            }
          },
          onOpenSettings = {
            playFeedbackSound()
            showSettings = true
          },
          onMainMenu = {
            playFeedbackSound()
            scope.launch(Dispatchers.IO) { CraftWorldStorage.save(context, world) }
            showPause = false
            world.joyX = 0f
            world.joyY = 0f
            world.flyVerticalInput = 0f
            screenMode = CraftScreenMode.TITLE
          },
          onExitApp = {
            scope.launch(Dispatchers.IO) { CraftWorldStorage.save(context, world) }
            onExitApp()
          },
        )
      }

      // Settings modal ("Ayarlar")
      if (showSettings) {
        PocketCraftSettingsOverlay(
          perfProfile = perfProfile,
          onSelectPerf = {
            playFeedbackSound()
            perfProfile = it
          },
          viewRadius = viewRadius,
          onSelectViewRadius = {
            playFeedbackSound()
            viewRadius = it
          },
          timeMode = timeMode,
          onSelectTimeMode = {
            playFeedbackSound()
            timeMode = it
          },
          showMiniMap = showMiniMap,
          onMiniMapToggle = {
            playFeedbackSound()
            showMiniMap = it
          },
          lookSensitivity = lookSensitivity,
          onSensitivityChange = { lookSensitivity = it },
          soundEnabled = soundEnabled,
          onSoundToggle = {
            soundEnabled = it
            soundEngine.enabled = it
            if (it) playFeedbackSound()
          },
          onExportHtml = {
            showSettings = false
            showExport = true
          },
          onSwitchToTarla = {
            showSettings = false
            onSwitchToTarla()
          },
          onOpenHub = {
            showSettings = false
            showPause = false
            onOpenHub()
          },
          onDismiss = {
            playFeedbackSound()
            showSettings = false
          },
        )
      }
    }
  }

  if (showExport) {
    ExportBottomSheet(
      fileName = SimulatorExporter.POCKET_CRAFT_FILE_NAME,
      onDismiss = { showExport = false },
      onSaveToDownloads = {
        showExport = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          scope.launch {
            val result = withContext(Dispatchers.IO) {
              SimulatorExporter.saveToDownloadsApi29Plus(context, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
            }
            val msg = if (result.isSuccess) {
              context.getString(R.string.msg_saved_file, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
            } else {
              context.getString(R.string.msg_save_error)
            }
            snackbarHostState.showSnackbar(msg)
          }
        } else {
          saveDocumentLauncher.launch(SimulatorExporter.POCKET_CRAFT_FILE_NAME)
        }
      },
      onCopyPythonScript = {
        showExport = false
        scope.launch {
          val script = withContext(Dispatchers.IO) {
            SimulatorExporter.buildPydroidScript(context, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
          }
          val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
          clipboard.setPrimaryClip(ClipData.newPlainText("pocket_craft_pydroid_script", script))
          snackbarHostState.showSnackbar(context.getString(R.string.msg_copied_python))
        }
      },
      onShareHtml = {
        showExport = false
        val shareIntent = SimulatorExporter.buildShareIntent(context, SimulatorExporter.POCKET_CRAFT_FILE_NAME)
        context.startActivity(Intent.createChooser(shareIntent, SimulatorExporter.POCKET_CRAFT_FILE_NAME))
      },
    )
  }
}

@Composable
private fun MinimalHudIconButton(
  icon: ImageVector,
  contentDescription: String,
  testTag: String,
  tint: Color = Color.White,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = BedrockHudBg,
    border = BorderStroke(1.dp, BedrockHudBorder),
    modifier = Modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

/**
 * Zero-slop raw pointer virtual joystick that responds on the very first touch pixel
 * and never cancels when another finger interacts with look or action buttons.
 */
@Composable
private fun RawVirtualJoystick(
  onMove: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val maxRadiusPx = with(density) { 42.dp.toPx() }
  val centerPx = with(density) { 64.dp.toPx() }
  var knobOffset by remember { mutableStateOf(Offset.Zero) }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(128.dp)
      .clip(CircleShape)
      .background(BedrockHudBg.copy(alpha = 0.56f))
      .border(2.dp, Color.White.copy(alpha = 0.30f), CircleShape)
      .pointerInput(maxRadiusPx, centerPx) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val id = down.id
          fun applyPos(pos: Offset) {
            val raw = Offset(pos.x - centerPx, pos.y - centerPx)
            val dist = hypot(raw.x.toDouble(), raw.y.toDouble()).toFloat()
            val clamped = if (dist > maxRadiusPx) raw * (maxRadiusPx / dist) else raw
            knobOffset = clamped
            onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
          }
          applyPos(down.position)
          down.consume()

          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == id }
            if (change == null || !change.pressed) {
              knobOffset = Offset.Zero
              onMove(0f, 0f)
              break
            }
            applyPos(change.position)
            change.consume()
          }
        }
      }
      .testTag("craft_joystick"),
  ) {
    Box(
      modifier = Modifier
        .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
        .size(54.dp)
        .clip(CircleShape)
        .background(ParchmentText.copy(alpha = 0.80f))
        .border(2.dp, Color.White, CircleShape),
    )
  }
}

@Composable
private fun HoldableVerticalButton(
  label: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  testTag: String,
  onPressedChange: (Boolean) -> Unit,
) {
  var isPressed by remember { mutableStateOf(false) }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isPressed) containerColor.copy(alpha = 1f) else containerColor,
    border = BorderStroke(if (isPressed) 2.dp else 1.dp, if (isPressed) Color.White else BedrockHudBorder),
    tonalElevation = 4.dp,
    modifier = Modifier
      .size(62.dp)
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          isPressed = true
          onPressedChange(true)
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) {
              isPressed = false
              onPressedChange(false)
              break
            }
            change.consume()
          }
        }
      }
      .testTag(testTag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CraftActionButton(
  label: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    border = BorderStroke(1.dp, BedrockHudBorder),
    tonalElevation = 4.dp,
    modifier = Modifier
      .size(62.dp)
      .testTag(testTag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}
