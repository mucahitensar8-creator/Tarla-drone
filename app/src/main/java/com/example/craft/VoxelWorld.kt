package com.example.craft

import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BlockType(
  val id: Int,
  val displayName: String,
  val topSlot: Int,
  val sideSlot: Int,
  val bottomSlot: Int,
  val swatchColor: Color,
  val swatchTopColor: Color? = null,
  val isTranslucent: Boolean = false,
  val isSolid: Boolean = true,
) {
  AIR(0, "Boş", 0, 0, 0, Color.Transparent, isTranslucent = true, isSolid = false),
  GRASS(1, "Çim", 0, 1, 2, Color(0xFF855A37), swatchTopColor = Color(0xFF5BB549)),
  DIRT(2, "Toprak", 2, 2, 2, Color(0xFF855A37)),
  STONE(3, "Taş", 3, 3, 3, Color(0xFF8B9196)),
  WOOD(4, "Odun", 5, 4, 5, Color(0xFF6B4728)),
  LEAF(5, "Yaprak", 6, 6, 6, Color(0xFF3D8F3B)),
  SAND(6, "Kum", 7, 7, 7, Color(0xFFE0CB86)),
  BRICK(7, "Tuğla", 8, 8, 8, Color(0xFFB8503C)),
  PLANK(8, "Tahta", 9, 9, 9, Color(0xFFC4985A)),
  GLASS(9, "Cam", 10, 10, 10, Color(0xB387D4FA), isTranslucent = true),
  GOLD(10, "Altın", 11, 11, 11, Color(0xFFF5C342)),
  WATER(11, "Su", 12, 12, 12, Color(0xBB3694E1), isTranslucent = true, isSolid = false),
  BIRCH(12, "Huş", 14, 13, 14, Color(0xFFE8E6DF));

  val isOpaque: Boolean
    get() = this != AIR && !isTranslucent

  companion object {
    val HOTBAR: List<BlockType> = listOf(
      GRASS, DIRT, STONE, WOOD, BIRCH, LEAF, SAND, BRICK, PLANK, GLASS, GOLD,
    )

    private val byId = entries.associateBy { it.id }
    fun fromId(id: Int): BlockType = byId[id] ?: AIR
  }
}

data class ChunkCoord(val cx: Int, val cz: Int)

class VoxelChunk(val cx: Int, val cz: Int) {
  val blocks = ByteArray(VoxelWorld.CHUNK_SIZE * VoxelWorld.CHUNK_HEIGHT * VoxelWorld.CHUNK_SIZE)
  @Volatile var dirty: Boolean = true

  private fun idx(lx: Int, y: Int, lz: Int): Int =
    (y * VoxelWorld.CHUNK_SIZE + lz) * VoxelWorld.CHUNK_SIZE + lx

  fun getLocal(lx: Int, y: Int, lz: Int): BlockType {
    if (y !in 0 until VoxelWorld.CHUNK_HEIGHT) return BlockType.AIR
    return BlockType.fromId(blocks[idx(lx, y, lz)].toInt() and 0xFF)
  }

  fun setLocal(lx: Int, y: Int, lz: Int, type: BlockType) {
    if (y !in 0 until VoxelWorld.CHUNK_HEIGHT) return
    blocks[idx(lx, y, lz)] = type.id.toByte()
    dirty = true
  }
}

data class RaycastHit(
  val hitX: Int,
  val hitY: Int,
  val hitZ: Int,
  val prevX: Int,
  val prevY: Int,
  val prevZ: Int,
)

data class CraftTelemetry(
  val x: Int = 8,
  val y: Int = 7,
  val z: Int = 12,
  val chunkX: Int = 0,
  val chunkZ: Int = 0,
  val loadedChunks: Int = 0,
  val selectedBlock: BlockType = BlockType.GRASS,
  val flyMode: Boolean = false,
  val brokenCount: Int = 0,
  val placedCount: Int = 0,
)

class VoxelWorld {
  companion object {
    const val CHUNK_SIZE = 16
    const val CHUNK_HEIGHT = 20
    const val WATER_LEVEL = 4
    const val EYE_HEIGHT = 1.55f

    fun floorDiv16(v: Int): Int = if (v >= 0) v shr 4 else -((-v + 15) shr 4)
    fun floorMod16(v: Int): Int = v and 15
  }

  private val chunks = ConcurrentHashMap<ChunkCoord, VoxelChunk>()
  private val playerEdits = ConcurrentHashMap<Long, Byte>()

  val lock = Any()

  @Volatile var viewRadius: Int = 2 // 1 = 3x3 (fast), 2 = 5x5 (classic)
  @Volatile var lookSensitivity: Float = 1.0f
  @Volatile var isTitleCamera: Boolean = true
  @Volatile var seed: Int = 1
  @Volatile var playerX = 8.5f
  @Volatile var playerY = 8.5f
  @Volatile var playerZ = 13.5f
  @Volatile var playerVy = 0f
  @Volatile var yaw = 0f
  @Volatile var pitch = -0.14f
  @Volatile var onGround = false
  @Volatile var flyMode = false
  @Volatile var selectedBlock = BlockType.GRASS
  @Volatile var brokenCount = 0
  @Volatile var placedCount = 0

  // Direct zero-latency volatile input written from Compose pointer layer
  @Volatile var joyX = 0f
  @Volatile var joyY = 0f
  @Volatile var flyVerticalInput = 0f // -1 down, 0 neutral, +1 up

  init {
    resetWorld(seed)
  }

  private fun packPos(x: Int, y: Int, z: Int): Long =
    ((x.toLong() and 0xFFFFFFL) shl 40) or
      ((z.toLong() and 0xFFFFFFL) shl 16) or
      (y.toLong() and 0xFFFFL)

  fun loadedChunksSnapshot(): Map<ChunkCoord, VoxelChunk> = chunks

  fun playerChunkX(): Int = floorDiv16(floor(playerX).toInt())
  fun playerChunkZ(): Int = floorDiv16(floor(playerZ).toInt())

  fun getChunk(cx: Int, cz: Int): VoxelChunk? = chunks[ChunkCoord(cx, cz)]

  fun getBlock(wx: Int, wy: Int, wz: Int): BlockType {
    if (wy < 0) return BlockType.STONE
    if (wy >= CHUNK_HEIGHT) return BlockType.AIR
    val chunk = chunks[ChunkCoord(floorDiv16(wx), floorDiv16(wz))] ?: return BlockType.AIR
    return chunk.getLocal(floorMod16(wx), wy, floorMod16(wz))
  }

  fun setBlock(wx: Int, wy: Int, wz: Int, type: BlockType, recordEdit: Boolean = true) {
    if (wy !in 0 until CHUNK_HEIGHT) return
    val cx = floorDiv16(wx)
    val cz = floorDiv16(wz)
    val lx = floorMod16(wx)
    val lz = floorMod16(wz)
    val chunk = chunks[ChunkCoord(cx, cz)] ?: return
    chunk.setLocal(lx, wy, lz, type)
    if (recordEdit) playerEdits[packPos(wx, wy, wz)] = type.id.toByte()

    // Mark adjacent chunks dirty if editing on a chunk boundary
    if (lx == 0) chunks[ChunkCoord(cx - 1, cz)]?.dirty = true
    if (lx == CHUNK_SIZE - 1) chunks[ChunkCoord(cx + 1, cz)]?.dirty = true
    if (lz == 0) chunks[ChunkCoord(cx, cz - 1)]?.dirty = true
    if (lz == CHUNK_SIZE - 1) chunks[ChunkCoord(cx, cz + 1)]?.dirty = true
  }

  private fun hash2(x: Int, z: Int): Float {
    var n = x * 374761393 + z * 668265263 + seed * 1442695041
    n = (n xor (n shr 13)) * 1274126177
    n = n xor (n shr 16)
    return ((n and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
  }

  private fun smoothNoise(x: Float, z: Float): Float {
    val xi = floor(x).toInt()
    val zi = floor(z).toInt()
    val xf = x - xi
    val zf = z - zi
    val u = xf * xf * (3f - 2f * xf)
    val v = zf * zf * (3f - 2f * zf)
    val a = hash2(xi, zi)
    val b = hash2(xi + 1, zi)
    val c = hash2(xi, zi + 1)
    val d = hash2(xi + 1, zi + 1)
    val x1 = a + (b - a) * u
    val x2 = c + (d - c) * u
    return x1 + (x2 - x1) * v
  }

  private fun terrainHeight(wx: Int, wz: Int): Int {
    val n1 = smoothNoise(wx * 0.065f, wz * 0.065f)
    val n2 = smoothNoise(wx * 0.14f + 41f, wz * 0.14f - 19f)
    val base = 3.2f + n1 * 5.8f + n2 * 1.9f
    // Keep spawn plaza gently flat around (8, 8)
    val dSpawn = hypot((wx - 8).toDouble(), (wz - 8).toDouble()).toFloat()
    val h = if (dSpawn < 10f) {
      val t = (dSpawn / 10f).coerceIn(0f, 1f)
      5f * (1f - t) + base * t
    } else {
      base
    }
    return h.roundToInt().coerceIn(2, CHUNK_HEIGHT - 8)
  }

  fun generateChunk(cx: Int, cz: Int): VoxelChunk {
    val chunk = VoxelChunk(cx, cz)
    val startX = cx * CHUNK_SIZE
    val startZ = cz * CHUNK_SIZE

    for (lx in 0 until CHUNK_SIZE) {
      for (lz in 0 until CHUNK_SIZE) {
        val wx = startX + lx
        val wz = startZ + lz
        val h = terrainHeight(wx, wz)
        val isShore = h <= WATER_LEVEL + 1

        for (y in 0..h) {
          val type = when {
            y == 0 || y < h - 2 -> BlockType.STONE
            y < h -> if (isShore) BlockType.SAND else BlockType.DIRT
            isShore -> BlockType.SAND
            else -> BlockType.GRASS
          }
          chunk.setLocal(lx, y, lz, type)
        }
        if (h < WATER_LEVEL) {
          for (y in (h + 1)..WATER_LEVEL) {
            chunk.setLocal(lx, y, lz, BlockType.WATER)
          }
        }

        // Occasional deterministic oak or birch tree inside chunk interior
        val inside = lx in 2 until (CHUNK_SIZE - 2) && lz in 2 until (CHUNK_SIZE - 2)
        val nearCottage = cx == 0 && cz == 0 && lx in 4..12 && lz in 4..12
        if (inside && !nearCottage && h > WATER_LEVEL + 1 && hash2(wx * 3, wz * 3) > 0.962f) {
          val isBirch = hash2(wx * 7 + 11, wz * 5 - 3) > 0.56f
          val trunkType = if (isBirch) BlockType.BIRCH else BlockType.WOOD
          val treeH = if (isBirch) 5 else (4 + (abs(wx + wz) % 2))
          if (h + treeH + 2 < CHUNK_HEIGHT) {
            for (ty in 1..treeH) chunk.setLocal(lx, h + ty, lz, trunkType)
            for (dy in -1..1) {
              val r = if (dy == 1) 1 else 2
              for (dx in -r..r) {
                for (dz in -r..r) {
                  if (abs(dx) == 2 && abs(dz) == 2) continue
                  val tx = lx + dx
                  val ty = h + treeH + dy
                  val tz = lz + dz
                  if (chunk.getLocal(tx, ty, tz) == BlockType.AIR) {
                    chunk.setLocal(tx, ty, tz, BlockType.LEAF)
                  }
                }
              }
            }
            chunk.setLocal(lx, h + treeH + 2, lz, BlockType.LEAF)
          }
        }
      }
    }

    // Cozy brick & wood starter cottage in spawn chunk (0, 0)
    if (cx == 0 && cz == 0) {
      val baseY = 6
      for (lx in 6..10) {
        for (lz in 5..9) {
          chunk.setLocal(lx, baseY - 2, lz, BlockType.STONE)
          chunk.setLocal(lx, baseY - 1, lz, BlockType.PLANK)
          for (y in baseY..(baseY + 2)) {
            val edgeX = lx == 6 || lx == 10
            val edgeZ = lz == 5 || lz == 9
            if (!edgeX && !edgeZ) {
              chunk.setLocal(lx, y, lz, BlockType.AIR)
              continue
            }
            val block = when {
              edgeX && edgeZ -> BlockType.WOOD
              lz == 9 && lx == 8 && y <= baseY + 1 -> BlockType.AIR
              y == baseY + 1 && ((edgeX && lz == 7) || (edgeZ && lx == 8)) -> BlockType.GLASS
              else -> BlockType.BRICK
            }
            chunk.setLocal(lx, y, lz, block)
          }
          chunk.setLocal(lx, baseY + 3, lz, BlockType.WOOD)
        }
      }
      chunk.setLocal(8, baseY + 4, 7, BlockType.GOLD)
    }

    // Apply any saved player edits in this chunk
    for (entry in playerEdits.entries) {
      val packed = entry.key
      val rawX = ((packed ushr 40) and 0xFFFFFFL).toInt()
      val wx = if (rawX >= 0x800000) rawX - 0x1000000 else rawX
      val rawZ = ((packed ushr 16) and 0xFFFFFFL).toInt()
      val wz = if (rawZ >= 0x800000) rawZ - 0x1000000 else rawZ
      val wy = (packed and 0xFFFFL).toInt()
      if (floorDiv16(wx) == cx && floorDiv16(wz) == cz) {
        chunk.setLocal(floorMod16(wx), wy, floorMod16(wz), BlockType.fromId(entry.value.toInt() and 0xFF))
      }
    }

    chunk.dirty = true
    return chunk
  }

  /**
   * Streams in nearby missing chunks (up to [maxPerTick] per call) and unloads far ones.
   * Returns list of removed ChunkCoords so the GL renderer can free their GPU VBOs.
   */
  fun streamChunksAroundPlayer(maxPerTick: Int = 1): List<ChunkCoord> {
    val pcx = playerChunkX()
    val pcz = playerChunkZ()
    val r = viewRadius.coerceIn(1, 2)

    val missing = ArrayList<ChunkCoord>()
    for (dz in -r..r) {
      for (dx in -r..r) {
        val cc = ChunkCoord(pcx + dx, pcz + dz)
        if (!chunks.containsKey(cc)) missing.add(cc)
      }
    }
    if (missing.isNotEmpty()) {
      missing.sortBy { (it.cx - pcx) * (it.cx - pcx) + (it.cz - pcz) * (it.cz - pcz) }
      val toBuild = minOf(maxPerTick, missing.size)
      for (i in 0 until toBuild) {
        val cc = missing[i]
        val ch = generateChunk(cc.cx, cc.cz)
        chunks[cc] = ch
        chunks[ChunkCoord(cc.cx - 1, cc.cz)]?.dirty = true
        chunks[ChunkCoord(cc.cx + 1, cc.cz)]?.dirty = true
        chunks[ChunkCoord(cc.cx, cc.cz - 1)]?.dirty = true
        chunks[ChunkCoord(cc.cx, cc.cz + 1)]?.dirty = true
      }
    }

    val unloadR = r + 1
    val removed = ArrayList<ChunkCoord>()
    val iter = chunks.keys.iterator()
    while (iter.hasNext()) {
      val cc = iter.next()
      if (abs(cc.cx - pcx) > unloadR || abs(cc.cz - pcz) > unloadR) {
        iter.remove()
        removed.add(cc)
      }
    }
    return removed
  }

  fun resetWorld(newSeed: Int) {
    synchronized(lock) {
      seed = newSeed
      chunks.clear()
      playerEdits.clear()
      // Build immediate 3x3 spawn chunks so the first frame is full and lush instantly
      for (dz in -1..1) {
        for (dx in -1..1) {
          chunks[ChunkCoord(dx, dz)] = generateChunk(dx, dz)
        }
      }
      val groundY = terrainHeight(8, 13)
      playerX = 8.5f
      playerY = (groundY + 1.05f).coerceAtLeast(6.1f)
      playerZ = 13.5f
      playerVy = 0f
      yaw = 0f
      pitch = -0.14f
      onGround = false
      brokenCount = 0
      placedCount = 0
    }
  }

  fun forwardVec(): FloatArray {
    val cp = cos(pitch)
    return floatArrayOf(sin(yaw) * cp, sin(pitch), -cos(yaw) * cp)
  }

  private fun collidesAt(px: Float, py: Float, pz: Float): Boolean {
    val r = 0.28f
    val h = 1.72f
    val x0 = floor(px - r).toInt()
    val x1 = floor(px + r).toInt()
    val y0 = floor(py).toInt()
    val y1 = floor(py + h).toInt()
    val z0 = floor(pz - r).toInt()
    val z1 = floor(pz + r).toInt()
    for (x in x0..x1) {
      for (y in y0..y1) {
        for (z in z0..z1) {
          if (getBlock(x, y, z).isSolid) return true
        }
      }
    }
    return false
  }

  fun stepPhysics(dt: Float) {
    synchronized(lock) {
      // Wait smoothly if standing over an unloaded chunk
      if (getChunk(playerChunkX(), playerChunkZ()) == null) return

      var mx = joyX
      var my = joyY
      val len = hypot(mx.toDouble(), my.toDouble()).toFloat()
      if (len > 1f) {
        mx /= len
        my /= len
      }
      val speed = if (flyMode) 8.2f else 5.4f
      val sinY = sin(yaw)
      val cosY = cos(yaw)
      val dx = (sinY * my + cosY * mx) * speed * dt
      val dz = (-cosY * my + sinY * mx) * speed * dt

      if (!collidesAt(playerX + dx, playerY, playerZ)) playerX += dx
      if (!collidesAt(playerX, playerY, playerZ + dz)) playerZ += dz

      if (flyMode) {
        val targetVy = flyVerticalInput * 6.5f
        playerVy += (targetVy - playerVy) * (dt * 10f).coerceAtMost(1f)
        val ny = (playerY + playerVy * dt).coerceIn(1f, CHUNK_HEIGHT - 1.2f)
        if (!collidesAt(playerX, ny, playerZ)) playerY = ny
      } else {
        playerVy -= 22f * dt
        val ny = playerY + playerVy * dt
        if (collidesAt(playerX, ny, playerZ)) {
          if (playerVy < 0f) onGround = true
          playerVy = 0f
        } else {
          playerY = ny
          onGround = false
        }
        if (playerY < 0.2f) {
          playerY = (terrainHeight(floor(playerX).toInt(), floor(playerZ).toInt()) + 2f)
          playerVy = 0f
        }
      }
    }
  }

  fun raycast(maxDist: Float = 6.5f): RaycastHit? {
    val eyeX = playerX
    val eyeY = playerY + EYE_HEIGHT
    val eyeZ = playerZ
    val fwd = forwardVec()
    var px = floor(eyeX).toInt()
    var py = floor(eyeY).toInt()
    var pz = floor(eyeZ).toInt()
    var prevX = px
    var prevY = py
    var prevZ = pz
    var d = 0.08f
    while (d <= maxDist) {
      val rx = floor(eyeX + fwd[0] * d).toInt()
      val ry = floor(eyeY + fwd[1] * d).toInt()
      val rz = floor(eyeZ + fwd[2] * d).toInt()
      if (rx != px || ry != py || rz != pz) {
        prevX = px
        prevY = py
        prevZ = pz
        px = rx
        py = ry
        pz = rz
        if (getBlock(px, py, pz).isSolid) {
          return RaycastHit(px, py, pz, prevX, prevY, prevZ)
        }
      }
      d += 0.06f
    }
    return null
  }

  fun rotateCamera(dx: Float, dy: Float) {
    val s = lookSensitivity.coerceIn(0.4f, 2.0f)
    yaw += dx * 0.0058f * s
    pitch = (pitch - dy * 0.0052f * s).coerceIn(-1.42f, 1.42f)
  }

  fun yawCardinalLabel(): String {
    val deg = (((Math.toDegrees(yaw.toDouble()) % 360.0) + 360.0) % 360.0)
    return when {
      deg < 45 || deg >= 315 -> "K"
      deg < 135 -> "D"
      deg < 225 -> "G"
      else -> "B"
    }
  }

  fun jump() {
    synchronized(lock) {
      if (flyMode) {
        playerVy = 6.2f
      } else if (onGround) {
        playerVy = 7.9f
        onGround = false
      }
    }
  }

  fun toggleFly(): Boolean {
    flyMode = !flyMode
    playerVy = 0f
    flyVerticalInput = 0f
    return flyMode
  }

  fun breakTargeted(): Int {
    synchronized(lock) {
      val hit = raycast() ?: return 0
      if (hit.hitY == 0) return -1 // bedrock
      setBlock(hit.hitX, hit.hitY, hit.hitZ, BlockType.AIR)
      brokenCount++
      return 1
    }
  }

  fun placeTargeted(): Boolean {
    synchronized(lock) {
      val hit = raycast() ?: return false
      val x = hit.prevX
      val y = hit.prevY
      val z = hit.prevZ
      if (y !in 0 until CHUNK_HEIGHT || getBlock(x, y, z).isSolid) return false
      val overlapsPlayer =
        x + 1f > playerX - 0.3f && x < playerX + 0.3f &&
          z + 1f > playerZ - 0.3f && z < playerZ + 0.3f &&
          y + 1f > playerY && y < playerY + 1.72f
      if (overlapsPlayer) return false
      setBlock(x, y, z, selectedBlock)
      placedCount++
      return true
    }
  }

  fun telemetry(): CraftTelemetry = CraftTelemetry(
    x = floor(playerX).toInt(),
    y = floor(playerY).toInt(),
    z = floor(playerZ).toInt(),
    chunkX = playerChunkX(),
    chunkZ = playerChunkZ(),
    loadedChunks = chunks.size,
    selectedBlock = selectedBlock,
    flyMode = flyMode,
    brokenCount = brokenCount,
    placedCount = placedCount,
  )
}
