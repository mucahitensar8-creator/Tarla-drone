package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.craft.BlockType
import com.example.craft.VoxelWorld
import com.example.ui.theme.BedrockHudBg
import com.example.ui.theme.BedrockHudBorder
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Lightweight cached-bitmap Bedrock-style voxel radar.
 * Re-samples terrain only when player crosses a 2-block cell or on periodic tick (~1s).
 */
@Composable
fun CraftMiniMap(
  world: VoxelWorld,
  playerX: Float,
  playerZ: Float,
  yawRad: Float,
  tick: Int,
  modifier: Modifier = Modifier,
) {
  val cx = floor(playerX).toInt()
  val cz = floor(playerZ).toInt()
  val cellKeyX = cx / 2
  val cellKeyZ = cz / 2
  val slowTick = tick / 4

  val radius = 9 // 19x19 pixels at step=2 -> covers 38x38 world blocks with minimal CPU!
  val gridSize = radius * 2 + 1
  val mapBitmap = remember(cellKeyX, cellKeyZ, slowTick) {
    val bmp = Bitmap.createBitmap(gridSize, gridSize, Bitmap.Config.ARGB_8888)
    for (dz in -radius..radius) {
      val wz = cz + dz * 2
      for (dx in -radius..radius) {
        val wx = cx + dx * 2
        bmp.setPixel(dx + radius, dz + radius, topBlockArgb(world, wx, wz))
      }
    }
    bmp.asImageBitmap()
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = BedrockHudBg,
    border = BorderStroke(1.2.dp, BedrockHudBorder),
    modifier = modifier
      .size(80.dp)
      .testTag("craft_minimap"),
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .padding(3.dp),
    ) {
      drawImage(
        image = mapBitmap,
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.None,
      )

      val scale = size.width / (gridSize * 2f)
      val halfW = size.width * 0.5f
      val halfH = size.height * 0.5f

      synchronized(world.entities) {
        for (a in world.entities.animals) {
          val ax = halfW + (a.x - playerX) * scale
          val az = halfH + (a.z - playerZ) * scale
          if (ax in 0f..size.width && az in 0f..size.height) {
            drawCircle(
              color = Color(0xFFFFF3A0),
              radius = 2.6f,
              center = Offset(ax, az),
            )
          }
        }
      }

      val center = Offset(halfW, halfH)
      val deg = Math.toDegrees(yawRad.toDouble()).toFloat()
      rotate(degrees = deg, pivot = center) {
        val path = Path().apply {
          moveTo(center.x, center.y - 6.5f)
          lineTo(center.x - 4.5f, center.y + 4.5f)
          lineTo(center.x, center.y + 2.2f)
          lineTo(center.x + 4.5f, center.y + 4.5f)
          close()
        }
        drawPath(path, color = Color.White)
      }
    }
  }
}

private fun topBlockArgb(world: VoxelWorld, wx: Int, wz: Int): Int {
  val topY = world.terrainHeight(wx, wz).coerceIn(0, VoxelWorld.CHUNK_HEIGHT - 1)
  val maxScan = (topY + 6).coerceAtMost(VoxelWorld.CHUNK_HEIGHT - 1)
  for (y in maxScan downTo maxOf(0, topY - 2)) {
    val b = world.getBlock(wx, y, wz)
    if (b == BlockType.AIR || b == BlockType.FLOWER) continue
    return when (b) {
      BlockType.GRASS -> 0xFF4CA642.toInt()
      BlockType.LEAF -> 0xFF2E7330.toInt()
      BlockType.WATER -> 0xFF2C7FD1.toInt()
      BlockType.SAND -> 0xFFDCC77C.toInt()
      BlockType.SNOW -> 0xFFF2F7FC.toInt()
      BlockType.BRICK -> 0xFFB54E3A.toInt()
      BlockType.COBBLESTONE, BlockType.STONE -> 0xFF7D8388.toInt()
      BlockType.PLANK, BlockType.WOOD -> 0xFF9C7242.toInt()
      BlockType.BIRCH -> 0xFFDCD8CD.toInt()
      BlockType.GLOWSTONE, BlockType.TORCH -> 0xFFFFD859.toInt()
      BlockType.TNT -> 0xFFE04538.toInt()
      BlockType.DIAMOND_ORE -> 0xFF3CE6F2.toInt()
      BlockType.GOLD -> 0xFFF5C342.toInt()
      BlockType.CACTUS -> 0xFF3D7F36.toInt()
      else -> (b.swatchTopColor ?: b.swatchColor).toArgb()
    }
  }
  return 0xFF1A222A.toInt()
}
