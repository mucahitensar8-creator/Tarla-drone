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
  val isEmissive: Boolean = false,
  val isPlant: Boolean = false,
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
  BIRCH(12, "Huş", 14, 13, 14, Color(0xFFE8E6DF)),
  SNOW(13, "Kar", 15, 16, 2, Color(0xFFE5EFF5), swatchTopColor = Color(0xFFFFFFFF)),
  COBBLESTONE(14, "Kırıktaş", 17, 17, 17, Color(0xFF777C80)),
  GLOWSTONE(15, "Işık Taşı", 18, 18, 18, Color(0xFFFFD86B), isEmissive = true),
  TNT(16, "TNT", 20, 19, 20, Color(0xFFD6453A), swatchTopColor = Color(0xFFF2ECE1)),
  DIAMOND_ORE(17, "Elmas", 21, 21, 21, Color(0xFF47E2F0)),
  TORCH(18, "Meşale", 22, 22, 22, Color(0xFFFFB533), isTranslucent = true, isSolid = false, isEmissive = true),
  CACTUS(19, "Kaktüs", 23, 23, 23, Color(0xFF468A3E)),
  FLOWER(20, "Çiçek", 24, 24, 24, Color(0xFFFF5266), swatchTopColor = Color(0xFFFFDF4D), isTranslucent = true, isSolid = false, isPlant = true);

  val isOpaque: Boolean
    get() = this != AIR && !isTranslucent

  companion object {
    val HOTBAR: List<BlockType> = listOf(
      GRASS, DIRT, STONE, COBBLESTONE, WOOD, BIRCH, PLANK, BRICK,
      LEAF, SAND, SNOW, GLASS, GOLD, DIAMOND_ORE, GLOWSTONE, TORCH, TNT, CACTUS,
    )

    private val byId = entries.associateBy { it.id }
    fun fromId(id: Int): BlockType = byId[id] ?: AIR
  }
}

enum class BiomeType {
  MEADOW,
  DESERT,
  SNOW_PEAKS,
}

enum class TimeMode(val label: String) {
  AUTO("Oto"),
  DAY("Gündüz"),
  SUNSET("Akşam"),
  NIGHT("Gece"),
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
  val block: BlockType,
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
  val sprintMode: Boolean = false,
  val brokenCount: Int = 0,
  val placedCount: Int = 0,
  val animalCount: Int = 0,
  val targetBlockName: String? = null,
  val biomeName: String = "Çayır",
  val timeLabel: String = "Gündüz",
)

data class CraftWorldSaveData(
  val seed: Int,
  val playerX: Float,
  val playerY: Float,
  val playerZ: Float,
  val yaw: Float,
  val pitch: Float,
  val timeOfDay: Float,
  val brokenCount: Int,
  val placedCount: Int,
  val edits: Map<Long, Byte>,
)

class VoxelWorld {
  companion object {
    const val CHUNK_SIZE = 16
    const val CHUNK_HEIGHT = 24
    const val WATER_LEVEL = 4
    const val EYE_HEIGHT = 1.55f

    fun floorDiv16(v: Int): Int = if (v >= 0) v shr 4 else -((-v + 15) shr 4)
    fun floorMod16(v: Int): Int = v and 15
  }

  private val chunks = ConcurrentHashMap<ChunkCoord, VoxelChunk>()
  private val playerEdits = ConcurrentHashMap<Long, Byte>()
  private val emissiveBlocks = ConcurrentHashMap<Long, IntArray>() // pos -> [wx, wy, wz, strengthX100]
  val entities = CraftEntityManager()

  val lock = Any()

  @Volatile var viewRadius: Int = 2 // 1 = 3x3 (fast), 2 = 5x5 (classic)
  @Volatile var lookSensitivity: Float = 1.0f
  @Volatile var isTitleCamera: Boolean = true
  @Volatile var seed: Int = 1
  @Volatile var playerX = 8.5f
  @Volatile var playerY = 8.5f
  @Volatile var playerZ = 14.5f
  @Volatile var playerVy = 0f
  @Volatile var yaw = 0f
  @Volatile var pitch = -0.14f
  @Volatile var onGround = false
  @Volatile var flyMode = false
  @Volatile var sprintMode = false
  @Volatile var selectedBlock = BlockType.GRASS
  @Volatile var brokenCount = 0
  @Volatile var placedCount = 0

  // Atmosphere & juice state
  @Volatile var timeMode: TimeMode = TimeMode.AUTO
  @Volatile var timeOfDay: Float = 0.22f // 0..1 (0.25 = noon, 0.52 = sunset, 0.75 = midnight)
  @Volatile var cameraShake: Float = 0f
  @Volatile var headBobPhase: Float = 0f
  @Volatile var headBobAmount: Float = 0f
  @Volatile var lastTargetBlock: BlockType? = null
  @Volatile var isUnderwater: Boolean = false
  @Volatile var pendingBoomCount: Int = 0

  // Direct zero-latency volatile input written from Compose pointer layer
  @Volatile var joyX = 0f
  @Volatile var joyY = 0f
  @Volatile var flyVerticalInput = 0f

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

  /**
   * Computes a blazing-fast warm block-light factor (0..1) from tracked Glowstone & Torch blocks.
   */
  fun localEmissiveLight(wx: Int, wy: Int, wz: Int): Float {
    if (emissiveBlocks.isEmpty()) return 0f
    var best = 0f
    for (entry in emissiveBlocks.values) {
      val dx = abs(wx - entry[0])
      if (dx > 4) continue
      val dy = abs(wy - entry[1])
      if (dy > 4) continue
      val dz = abs(wz - entry[2])
      val d = dx + dy + dz
      if (d > 4) continue
      val falloff = (entry[3] * 0.01f) * (1f - d * 0.2f)
      if (falloff > best) best = falloff
    }
    return if (best > 1f) 1f else best
  }

  private fun trackEmissive(wx: Int, wy: Int, wz: Int, type: BlockType) {
    val key = packPos(wx, wy, wz)
    if (type.isEmissive) {
      val s = if (type == BlockType.GLOWSTONE) 100 else 92
      emissiveBlocks[key] = intArrayOf(wx, wy, wz, s)
    } else {
      emissiveBlocks.remove(key)
    }
  }

  fun setBlock(wx: Int, wy: Int, wz: Int, type: BlockType, recordEdit: Boolean = true) {
    if (wy !in 0 until CHUNK_HEIGHT) return
    val cx = floorDiv16(wx)
    val cz = floorDiv16(wz)
    val lx = floorMod16(wx)
    val lz = floorMod16(wz)
    val chunk = chunks[ChunkCoord(cx, cz)] ?: return
    val prev = chunk.getLocal(lx, wy, lz)
    chunk.setLocal(lx, wy, lz, type)
    if (prev.isEmissive || type.isEmissive) trackEmissive(wx, wy, wz, type)
    if (recordEdit) playerEdits[packPos(wx, wy, wz)] = type.id.toByte()

    // Mark adjacent chunks dirty if editing near a chunk boundary (for AO & light propagation)
    if (lx <= 2) chunks[ChunkCoord(cx - 1, cz)]?.dirty = true
    if (lx >= CHUNK_SIZE - 3) chunks[ChunkCoord(cx + 1, cz)]?.dirty = true
    if (lz <= 2) chunks[ChunkCoord(cx, cz - 1)]?.dirty = true
    if (lz >= CHUNK_SIZE - 3) chunks[ChunkCoord(cx, cz + 1)]?.dirty = true
  }

  private fun hash2(x: Int, z: Int): Float {
    var n = x * 374761393 + z * 668265263 + seed * 1442695041
    n = (n xor (n shr 13)) * 1274126177
    n = n xor (n shr 16)
    return ((n and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
  }

  private fun hash3(x: Int, y: Int, z: Int): Float {
    var n = x * 374761393 + y * 224682251 + z * 668265263 + seed * 1442695041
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

  fun biomeAt(wx: Int, wz: Int): BiomeType {
    val dSpawn = hypot((wx - 8).toDouble(), (wz - 8).toDouble()).toFloat()
    if (dSpawn < 18f) return BiomeType.MEADOW
    val temp = smoothNoise(wx * 0.028f + 100f, wz * 0.028f - 60f)
    return when {
      temp > 0.67f -> BiomeType.DESERT
      temp < 0.30f -> BiomeType.SNOW_PEAKS
      else -> BiomeType.MEADOW
    }
  }

  fun biomeLabel(biome: BiomeType): String = when (biome) {
    BiomeType.MEADOW -> "Çayır"
    BiomeType.DESERT -> "Çöl"
    BiomeType.SNOW_PEAKS -> "Karlı Dağ"
  }

  fun timeLabel(): String {
    val t = effectiveTimeOfDay()
    return when {
      t < 0.44f -> "Gündüz"
      t < 0.58f -> "Gün Batımı"
      t < 0.88f -> "Gece"
      else -> "Şafak"
    }
  }

  fun effectiveTimeOfDay(): Float = when (timeMode) {
    TimeMode.AUTO -> timeOfDay
    TimeMode.DAY -> 0.24f
    TimeMode.SUNSET -> 0.51f
    TimeMode.NIGHT -> 0.75f
  }

  fun terrainHeight(wx: Int, wz: Int): Int {
    val biome = biomeAt(wx, wz)
    val n1 = smoothNoise(wx * 0.062f, wz * 0.062f)
    val n2 = smoothNoise(wx * 0.14f + 41f, wz * 0.14f - 19f)
    val extra = when (biome) {
      BiomeType.SNOW_PEAKS -> 4.2f * n1 + 1.8f * n2
      BiomeType.DESERT -> -0.6f + 1.1f * n2
      BiomeType.MEADOW -> 0f
    }
    val base = 3.2f + n1 * 5.6f + n2 * 1.9f + extra
    val dSpawn = hypot((wx - 8).toDouble(), (wz - 8).toDouble()).toFloat()
    val h = if (dSpawn < 11f) {
      val t = (dSpawn / 11f).coerceIn(0f, 1f)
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
        val biome = biomeAt(wx, wz)
        val h = terrainHeight(wx, wz)
        val isShore = h <= WATER_LEVEL + 1

        for (y in 0..h) {
          // Small underground pockets of Diamond & Gold ore!
          val type = when {
            y == 0 -> BlockType.STONE
            y < h - 2 -> {
              val caveNoise = smoothNoise(wx * 0.22f + y * 1.3f, wz * 0.22f - y * 0.9f)
              val oreRoll = hash3(wx, y, wz)
              when {
                y in 2..4 && caveNoise > 0.77f && !(cx == 0 && cz == 0 && lx in 4..12 && lz in 4..12) -> BlockType.AIR
                y <= 3 && oreRoll > 0.945f -> BlockType.DIAMOND_ORE
                y <= 5 && oreRoll > 0.925f -> BlockType.GOLD
                else -> BlockType.STONE
              }
            }
            y < h -> when {
              isShore || biome == BiomeType.DESERT -> BlockType.SAND
              else -> BlockType.DIRT
            }
            else -> when {
              biome == BiomeType.SNOW_PEAKS && h >= WATER_LEVEL + 3 -> BlockType.SNOW
              isShore || biome == BiomeType.DESERT -> BlockType.SAND
              h >= 12 -> BlockType.SNOW
              else -> BlockType.GRASS
            }
          }
          chunk.setLocal(lx, y, lz, type)
        }

        if (h < WATER_LEVEL) {
          for (y in (h + 1)..WATER_LEVEL) {
            chunk.setLocal(lx, y, lz, BlockType.WATER)
          }
        }

        val inside = lx in 2 until (CHUNK_SIZE - 2) && lz in 2 until (CHUNK_SIZE - 2)
        val nearVillage = cx == 0 && cz == 0 && lx in 2..14 && lz in 3..13

        // Biome decorations: wildflowers, cacti, oak & birch trees
        if (inside && !nearVillage && h > WATER_LEVEL + 1) {
          val roll = hash2(wx * 3, wz * 3)
          if (biome == BiomeType.DESERT && roll > 0.968f && h + 4 < CHUNK_HEIGHT) {
            val ch = 2 + (abs(wx + wz) % 2)
            for (ty in 1..ch) chunk.setLocal(lx, h + ty, lz, BlockType.CACTUS)
          } else if (biome != BiomeType.DESERT && roll > 0.958f) {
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
          } else if (biome == BiomeType.MEADOW && roll > 0.86f && roll < 0.91f && h + 1 < CHUNK_HEIGHT) {
            chunk.setLocal(lx, h + 1, lz, BlockType.FLOWER)
          }
        }
      }
    }

    // Upgraded cozy starter village in chunk (0, 0): cottage + lantern posts + watchtower + stone path
    if (cx == 0 && cz == 0) {
      val baseY = 6
      // Flatten courtyard walkway
      for (lx in 4..13) {
        for (lz in 4..13) {
          val isPath = (lx == 8 && lz in 9..13) || (lx in 10..12 && lz == 9)
          if (isPath) {
            chunk.setLocal(lx, baseY - 1, lz, BlockType.COBBLESTONE)
            chunk.setLocal(lx, baseY, lz, BlockType.AIR)
          }
        }
      }

      // Main brick & wood cottage with glowing lanterns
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
      // Interior warm Glowstone chandelier + golden rooftop spire + doorway torches
      chunk.setLocal(8, baseY + 2, 7, BlockType.GLOWSTONE)
      chunk.setLocal(8, baseY + 4, 7, BlockType.GOLD)
      chunk.setLocal(7, baseY + 1, 10, BlockType.TORCH)
      chunk.setLocal(9, baseY + 1, 10, BlockType.TORCH)

      // Mini cobblestone watchtower next to cottage (12..14, 5..7)
      for (lx in 12..14) {
        for (lz in 5..7) {
          chunk.setLocal(lx, baseY - 1, lz, BlockType.COBBLESTONE)
          for (y in baseY..(baseY + 5)) {
            val isEdge = lx == 12 || lx == 14 || lz == 5 || lz == 7
            val isCorner = (lx == 12 || lx == 14) && (lz == 5 || lz == 7)
            val b = when {
              y == baseY + 5 && isCorner -> BlockType.GLOWSTONE
              y == baseY + 4 -> BlockType.PLANK
              isCorner -> BlockType.COBBLESTONE
              y == baseY && lx == 12 && lz == 6 -> BlockType.AIR
              isEdge && y == baseY + 2 -> BlockType.GLASS
              isEdge && y <= baseY + 3 -> BlockType.COBBLESTONE
              else -> BlockType.AIR
            }
            chunk.setLocal(lx, y, lz, b)
          }
        }
      }

      // Wildflower border + fun TNT crate outside for instant wow!
      chunk.setLocal(5, baseY, 8, BlockType.FLOWER)
      chunk.setLocal(5, baseY, 6, BlockType.FLOWER)
      chunk.setLocal(4, baseY, 10, BlockType.TNT)
      chunk.setLocal(3, baseY, 10, BlockType.TNT)
      // Glowing lantern post along path
      chunk.setLocal(9, baseY, 12, BlockType.WOOD)
      chunk.setLocal(9, baseY + 1, 12, BlockType.WOOD)
      chunk.setLocal(9, baseY + 2, 12, BlockType.GLOWSTONE)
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

    entities.spawnAnimalsForChunk(
      cx = cx,
      cz = cz,
      surfaceHeightProvider = ::terrainHeight,
      blockAt = { wx, wy, wz ->
        if (floorDiv16(wx) == cx && floorDiv16(wz) == cz) {
          chunk.getLocal(floorMod16(wx), wy, floorMod16(wz))
        } else {
          getBlock(wx, wy, wz)
        }
      },
    )

    // Index any emissive blocks (glowstone / torch) in this chunk for instant O(1) lighting
    for (y in 0 until CHUNK_HEIGHT) {
      for (lz in 0 until CHUNK_SIZE) {
        for (lx in 0 until CHUNK_SIZE) {
          val bt = chunk.getLocal(lx, y, lz)
          if (bt.isEmissive) {
            trackEmissive(startX + lx, y, startZ + lz, bt)
          }
        }
      }
    }

    chunk.dirty = true
    return chunk
  }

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
    if (removed.isNotEmpty()) entities.pruneFarAnimals(playerX, playerZ)
    return removed
  }

  fun resetWorld(newSeed: Int) {
    synchronized(lock) {
      seed = newSeed
      chunks.clear()
      playerEdits.clear()
      emissiveBlocks.clear()
      entities.clear()
      for (dz in -1..1) {
        for (dx in -1..1) {
          chunks[ChunkCoord(dx, dz)] = generateChunk(dx, dz)
        }
      }
      val groundY = terrainHeight(8, 14)
      playerX = 8.5f
      playerY = (groundY + 1.05f).coerceAtLeast(6.1f)
      playerZ = 14.5f
      playerVy = 0f
      yaw = 0f
      pitch = -0.10f
      onGround = false
      brokenCount = 0
      placedCount = 0
      cameraShake = 0f
    }
  }

  fun exportSaveData(): CraftWorldSaveData = synchronized(lock) {
    CraftWorldSaveData(
      seed = seed,
      playerX = playerX,
      playerY = playerY,
      playerZ = playerZ,
      yaw = yaw,
      pitch = pitch,
      timeOfDay = timeOfDay,
      brokenCount = brokenCount,
      placedCount = placedCount,
      edits = HashMap(playerEdits),
    )
  }

  fun applySaveData(data: CraftWorldSaveData) {
    synchronized(lock) {
      seed = data.seed
      chunks.clear()
      playerEdits.clear()
      playerEdits.putAll(data.edits)
      entities.clear()
      timeOfDay = data.timeOfDay.coerceIn(0f, 1f)
      brokenCount = data.brokenCount
      placedCount = data.placedCount
      playerX = data.playerX
      playerY = data.playerY.coerceIn(2f, CHUNK_HEIGHT - 1.5f)
      playerZ = data.playerZ
      yaw = data.yaw
      pitch = data.pitch.coerceIn(-1.42f, 1.42f)
      val pcx = playerChunkX()
      val pcz = playerChunkZ()
      for (dz in -1..1) {
        for (dx in -1..1) {
          chunks[ChunkCoord(pcx + dx, pcz + dz)] = generateChunk(pcx + dx, pcz + dz)
        }
      }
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
    // Advance day-night clock gently (1 full day ~ 4 minutes in AUTO mode)
    if (timeMode == TimeMode.AUTO) {
      timeOfDay = (timeOfDay + dt * 0.0042f) % 1f
    }
    if (cameraShake > 0f) {
      cameraShake = (cameraShake - dt * 2.8f).coerceAtLeast(0f)
    }

    entities.step(
      dt = dt,
      blockAt = ::getBlock,
      isLoaded = { cx, cz -> getChunk(cx, cz) != null },
    )

    synchronized(lock) {
      if (isTitleCamera) {
        isUnderwater = false
        return
      }
      if (getChunk(playerChunkX(), playerChunkZ()) == null) return

      var mx = joyX
      var my = joyY
      val len = hypot(mx.toDouble(), my.toDouble()).toFloat()
      if (len > 1f) {
        mx /= len
        my /= len
      }
      val baseSpeed = if (flyMode) 8.6f else 5.4f
      val speed = if (sprintMode) baseSpeed * 1.55f else baseSpeed
      val sinY = sin(yaw)
      val cosY = cos(yaw)
      val dx = (sinY * my + cosY * mx) * speed * dt
      val dz = (-cosY * my + sinY * mx) * speed * dt

      val moving = len > 0.1f
      if (!collidesAt(playerX + dx, playerY, playerZ)) {
        playerX += dx
      } else if (!flyMode && onGround && moving && !collidesAt(playerX + dx, playerY + 1.05f, playerZ)) {
        // Auto-step smooth 1-block assist so walking up hills feels silky!
        playerY += 1.05f
        playerX += dx
      }
      if (!collidesAt(playerX, playerY, playerZ + dz)) {
        playerZ += dz
      } else if (!flyMode && onGround && moving && !collidesAt(playerX, playerY + 1.05f, playerZ + dz)) {
        playerY += 1.05f
        playerZ += dz
      }

      // Smooth walking head-bob
      if (moving && onGround && !flyMode) {
        headBobPhase += dt * (if (sprintMode) 13f else 9.5f)
        headBobAmount += (1f - headBobAmount) * (dt * 10f).coerceAtMost(1f)
      } else {
        headBobAmount *= (1f - dt * 8f).coerceAtLeast(0f)
      }

      val eyeBlock = getBlock(floor(playerX).toInt(), floor(playerY + EYE_HEIGHT).toInt(), floor(playerZ).toInt())
      isUnderwater = eyeBlock == BlockType.WATER

      if (flyMode) {
        val targetVy = flyVerticalInput * 6.8f
        playerVy += (targetVy - playerVy) * (dt * 10f).coerceAtMost(1f)
        val ny = (playerY + playerVy * dt).coerceIn(1f, CHUNK_HEIGHT - 1.2f)
        if (!collidesAt(playerX, ny, playerZ)) playerY = ny
      } else {
        val gravity = if (isUnderwater) 7.5f else 22f
        playerVy -= gravity * dt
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
        val b = getBlock(px, py, pz)
        if (b.isSolid || b == BlockType.TORCH || b == BlockType.FLOWER) {
          lastTargetBlock = b
          return RaycastHit(px, py, pz, prevX, prevY, prevZ, b)
        }
      }
      d += 0.06f
    }
    lastTargetBlock = null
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
      } else if (isUnderwater) {
        playerVy = 4.6f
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

  fun toggleSprint(): Boolean {
    sprintMode = !sprintMode
    return sprintMode
  }

  /**
   * Breaks the targeted block.
   * Returns: 0 = nothing, -1 = bedrock, 1 = normal break, 2 = TNT explosion!
   */
  fun breakTargeted(): Int {
    synchronized(lock) {
      val hit = raycast() ?: return 0
      if (hit.hitY == 0) return -1
      val target = hit.block
      if (target == BlockType.TNT) {
        triggerExplosion(hit.hitX, hit.hitY, hit.hitZ)
        return 2
      }
      setBlock(hit.hitX, hit.hitY, hit.hitZ, BlockType.AIR)
      entities.emitBlockBurst(hit.hitX, hit.hitY, hit.hitZ, target, count = 12)
      brokenCount++
      return 1
    }
  }

  private fun triggerExplosion(originX: Int, originY: Int, originZ: Int) {
    val queue = ArrayDeque<Triple<Int, Int, Int>>()
    val visited = HashSet<Long>()
    queue.add(Triple(originX, originY, originZ))
    visited.add(packPos(originX, originY, originZ))
    var booms = 0
    while (queue.isNotEmpty() && booms < 6) {
      val (cx, cy, cz) = queue.removeFirst()
      booms++
      entities.emitExplosion(cx, cy, cz)
      val r = 2
      for (dx in -r..r) {
        for (dy in -r..r) {
          for (dz in -r..r) {
            if (dx * dx + dy * dy + dz * dz > 6) continue
            val bx = cx + dx
            val by = cy + dy
            val bz = cz + dz
            if (by <= 0 || by >= CHUNK_HEIGHT) continue
            val b = getBlock(bx, by, bz)
            if (b == BlockType.AIR || b == BlockType.WATER) continue
            if (b == BlockType.TNT && visited.add(packPos(bx, by, bz))) {
              queue.add(Triple(bx, by, bz))
            }
            setBlock(bx, by, bz, BlockType.AIR)
            brokenCount++
          }
        }
      }
    }
    cameraShake = 0.85f
    pendingBoomCount++
  }

  fun placeTargeted(): Boolean {
    synchronized(lock) {
      val hit = raycast() ?: return false
      val x = hit.prevX
      val y = hit.prevY
      val z = hit.prevZ
      if (y !in 0 until CHUNK_HEIGHT || getBlock(x, y, z).isSolid) return false
      val overlapsPlayer =
        selectedBlock.isSolid &&
          x + 1f > playerX - 0.3f && x < playerX + 0.3f &&
          z + 1f > playerZ - 0.3f && z < playerZ + 0.3f &&
          y + 1f > playerY && y < playerY + 1.72f
      if (overlapsPlayer) return false
      setBlock(x, y, z, selectedBlock)
      placedCount++
      return true
    }
  }

  fun telemetry(): CraftTelemetry {
    val px = floor(playerX).toInt()
    val pz = floor(playerZ).toInt()
    return CraftTelemetry(
      x = px,
      y = floor(playerY).toInt(),
      z = pz,
      chunkX = playerChunkX(),
      chunkZ = playerChunkZ(),
      loadedChunks = chunks.size,
      selectedBlock = selectedBlock,
      flyMode = flyMode,
      sprintMode = sprintMode,
      brokenCount = brokenCount,
      placedCount = placedCount,
      animalCount = entities.animals.size,
      targetBlockName = lastTargetBlock?.displayName,
      biomeName = biomeLabel(biomeAt(px, pz)),
      timeLabel = timeLabel(),
    )
  }
}
