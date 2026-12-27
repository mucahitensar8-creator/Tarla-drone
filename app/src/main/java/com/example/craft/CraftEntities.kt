package com.example.craft

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

enum class AnimalKind(
  val bodyColor: FloatArray,
  val headColor: FloatArray,
  val accentColor: FloatArray,
  val legColor: FloatArray,
  val bodyW: Float,
  val bodyH: Float,
  val bodyL: Float,
  val headSize: Float,
  val legH: Float,
  val legW: Float,
  val speed: Float,
) {
  SHEEP(
    bodyColor = floatArrayOf(0.95f, 0.94f, 0.90f),
    headColor = floatArrayOf(0.84f, 0.77f, 0.68f),
    accentColor = floatArrayOf(0.24f, 0.22f, 0.20f),
    legColor = floatArrayOf(0.75f, 0.68f, 0.59f),
    bodyW = 0.76f,
    bodyH = 0.62f,
    bodyL = 1.05f,
    headSize = 0.44f,
    legH = 0.42f,
    legW = 0.19f,
    speed = 0.95f,
  ),
  COW(
    bodyColor = floatArrayOf(0.42f, 0.27f, 0.18f),
    headColor = floatArrayOf(0.38f, 0.24f, 0.16f),
    accentColor = floatArrayOf(0.92f, 0.90f, 0.86f),
    legColor = floatArrayOf(0.30f, 0.20f, 0.14f),
    bodyW = 0.84f,
    bodyH = 0.74f,
    bodyL = 1.24f,
    headSize = 0.48f,
    legH = 0.48f,
    legW = 0.20f,
    speed = 0.75f,
  ),
  CHICKEN(
    bodyColor = floatArrayOf(0.98f, 0.97f, 0.94f),
    headColor = floatArrayOf(0.98f, 0.97f, 0.94f),
    accentColor = floatArrayOf(0.88f, 0.20f, 0.18f),
    legColor = floatArrayOf(0.94f, 0.74f, 0.22f),
    bodyW = 0.38f,
    bodyH = 0.34f,
    bodyL = 0.46f,
    headSize = 0.26f,
    legH = 0.24f,
    legW = 0.08f,
    speed = 1.15f,
  ),
}

class VoxelAnimal(
  val kind: AnimalKind,
  var x: Float,
  var y: Float,
  var z: Float,
  var yaw: Float,
  var walkPhase: Float = 0f,
  var stateTimer: Float = 1.5f,
  var walking: Boolean = true,
  var vy: Float = 0f,
)

class VoxelParticle(
  var x: Float,
  var y: Float,
  var z: Float,
  var vx: Float,
  var vy: Float,
  var vz: Float,
  var r: Float,
  var g: Float,
  var b: Float,
  var size: Float,
  var life: Float,
  val maxLife: Float,
  val hasGravity: Boolean = true,
)

class CraftEntityManager {
  val animals = ArrayList<VoxelAnimal>(24)
  val particles = ArrayList<VoxelParticle>(192)
  private val rng = Random(4242)
  private val spawnedChunks = HashSet<ChunkCoord>()

  fun clear() {
    synchronized(this) {
      animals.clear()
      particles.clear()
      spawnedChunks.clear()
    }
  }

  fun spawnAnimalsForChunk(cx: Int, cz: Int, surfaceHeightProvider: (Int, Int) -> Int, blockAt: (Int, Int, Int) -> BlockType) {
    val cc = ChunkCoord(cx, cz)
    synchronized(this) {
      if (spawnedChunks.contains(cc) || animals.size >= 22) return
      spawnedChunks.add(cc)
      val hash = (cx * 73856093) xor (cz * 19349663)
      val localRng = Random(hash)
      val isSpawn = cx == 0 && cz == 0
      val count = if (isSpawn) 4 else if (localRng.nextFloat() < 0.65f) 1 + localRng.nextInt(2) else 0
      for (i in 0 until count) {
        if (animals.size >= 22) break
        val wx = cx * VoxelWorld.CHUNK_SIZE + 2 + localRng.nextInt(VoxelWorld.CHUNK_SIZE - 4)
        val wz = cz * VoxelWorld.CHUNK_SIZE + 2 + localRng.nextInt(VoxelWorld.CHUNK_SIZE - 4)
        // Avoid spawning inside starter cottage
        if (isSpawn && wx in 5..11 && wz in 4..10) continue
        val h = surfaceHeightProvider(wx, wz)
        if (h <= VoxelWorld.WATER_LEVEL) continue
        val ground = blockAt(wx, h, wz)
        if (ground == BlockType.WATER || ground == BlockType.CACTUS || ground == BlockType.AIR) continue
        val kind = when {
          isSpawn && i == 0 -> AnimalKind.SHEEP
          isSpawn && i == 1 -> AnimalKind.COW
          isSpawn && i == 2 -> AnimalKind.CHICKEN
          isSpawn && i == 3 -> AnimalKind.SHEEP
          else -> AnimalKind.entries[localRng.nextInt(AnimalKind.entries.size)]
        }
        animals.add(
          VoxelAnimal(
            kind = kind,
            x = wx + 0.5f,
            y = h + 1.0f,
            z = wz + 0.5f,
            yaw = localRng.nextFloat() * 6.283f,
            stateTimer = 1.0f + localRng.nextFloat() * 3.0f,
            walking = localRng.nextBoolean(),
          ),
        )
      }
    }
  }

  fun pruneFarAnimals(playerX: Float, playerZ: Float) {
    synchronized(this) {
      animals.removeAll {
        val dx = it.x - playerX
        val dz = it.z - playerZ
        dx * dx + dz * dz > 58f * 58f
      }
      spawnedChunks.removeAll {
        val ccx = it.cx * VoxelWorld.CHUNK_SIZE + 8f
        val ccz = it.cz * VoxelWorld.CHUNK_SIZE + 8f
        val dx = ccx - playerX
        val dz = ccz - playerZ
        dx * dx + dz * dz > 62f * 62f
      }
    }
  }

  fun emitBlockBurst(wx: Int, wy: Int, wz: Int, block: BlockType, count: Int = 10) {
    val c = block.swatchTopColor ?: block.swatchColor
    val baseR = c.red.coerceIn(0.1f, 1f)
    val baseG = c.green.coerceIn(0.1f, 1f)
    val baseB = c.blue.coerceIn(0.1f, 1f)
    synchronized(this) {
      for (i in 0 until count) {
        if (particles.size >= 220) particles.removeAt(0)
        val jitter = 0.85f + rng.nextFloat() * 0.30f
        particles.add(
          VoxelParticle(
            x = wx + 0.2f + rng.nextFloat() * 0.6f,
            y = wy + 0.2f + rng.nextFloat() * 0.6f,
            z = wz + 0.2f + rng.nextFloat() * 0.6f,
            vx = (rng.nextFloat() - 0.5f) * 4.5f,
            vy = 2.0f + rng.nextFloat() * 3.6f,
            vz = (rng.nextFloat() - 0.5f) * 4.5f,
            r = (baseR * jitter).coerceIn(0f, 1f),
            g = (baseG * jitter).coerceIn(0f, 1f),
            b = (baseB * jitter).coerceIn(0f, 1f),
            size = 0.12f + rng.nextFloat() * 0.11f,
            life = 0f,
            maxLife = 0.45f + rng.nextFloat() * 0.35f,
          ),
        )
      }
    }
  }

  fun emitExplosion(wx: Int, wy: Int, wz: Int) {
    synchronized(this) {
      for (i in 0 until 42) {
        if (particles.size >= 220) particles.removeAt(0)
        val isSmoke = i % 3 == 0
        val isFire = i % 3 == 1
        val r = if (isSmoke) 0.25f else if (isFire) 1.0f else 1.0f
        val g = if (isSmoke) 0.24f else if (isFire) 0.52f + rng.nextFloat() * 0.3f else 0.88f
        val b = if (isSmoke) 0.24f else if (isFire) 0.12f else 0.22f
        val speed = if (isSmoke) 2.5f else 5.5f
        particles.add(
          VoxelParticle(
            x = wx + 0.5f + (rng.nextFloat() - 0.5f) * 0.8f,
            y = wy + 0.5f + (rng.nextFloat() - 0.5f) * 0.8f,
            z = wz + 0.5f + (rng.nextFloat() - 0.5f) * 0.8f,
            vx = (rng.nextFloat() - 0.5f) * speed * 2f,
            vy = (if (isSmoke) 2.8f else 3.8f) + rng.nextFloat() * 4.5f,
            vz = (rng.nextFloat() - 0.5f) * speed * 2f,
            r = r,
            g = g,
            b = b,
            size = if (isSmoke) 0.26f + rng.nextFloat() * 0.2f else 0.18f + rng.nextFloat() * 0.16f,
            life = 0f,
            maxLife = if (isSmoke) 0.9f + rng.nextFloat() * 0.4f else 0.55f + rng.nextFloat() * 0.35f,
            hasGravity = !isSmoke,
          ),
        )
      }
    }
  }

  fun step(
    dt: Float,
    blockAt: (Int, Int, Int) -> BlockType,
    isLoaded: (Int, Int) -> Boolean,
  ) {
    synchronized(this) {
      // Step particles
      val pit = particles.iterator()
      while (pit.hasNext()) {
        val p = pit.next()
        p.life += dt
        if (p.life >= p.maxLife) {
          pit.remove()
          continue
        }
        if (p.hasGravity) {
          p.vy -= 14.5f * dt
        } else {
          p.vy += 1.2f * dt
        }
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.z += p.vz * dt
        if (p.hasGravity && blockAt(floor(p.x).toInt(), floor(p.y).toInt(), floor(p.z).toInt()).isSolid) {
          p.y -= p.vy * dt
          p.vy = -p.vy * 0.25f
          p.vx *= 0.65f
          p.vz *= 0.65f
        }
      }

      // Step wandering voxel animals
      for (a in animals) {
        if (!isLoaded(VoxelWorld.floorDiv16(floor(a.x).toInt()), VoxelWorld.floorDiv16(floor(a.z).toInt()))) {
          continue
        }
        a.stateTimer -= dt
        if (a.stateTimer <= 0f) {
          a.walking = rng.nextFloat() < 0.68f
          a.yaw += (rng.nextFloat() - 0.5f) * 2.2f
          a.stateTimer = 1.4f + rng.nextFloat() * 3.0f
        }

        if (a.walking) {
          val nx = a.x + sin(a.yaw) * a.kind.speed * dt
          val nz = a.z - cos(a.yaw) * a.kind.speed * dt
          val tx = floor(nx).toInt()
          val tz = floor(nz).toInt()
          val fy = floor(a.y).toInt()
          val blockAhead = blockAt(tx, fy, tz)
          val blockAbove = blockAt(tx, fy + 1, tz)
          val blockBelow = blockAt(tx, fy - 1, tz)
          when {
            blockBelow == BlockType.WATER || blockAhead == BlockType.WATER -> {
              a.yaw += 2.3f
            }
            blockAhead.isSolid && !blockAbove.isSolid && a.vy == 0f -> {
              a.vy = 5.8f
              a.x = nx
              a.z = nz
            }
            !blockAhead.isSolid -> {
              a.x = nx
              a.z = nz
            }
            else -> {
              a.yaw += 1.8f
            }
          }
          a.walkPhase += dt * 7.5f * a.kind.speed
        } else {
          a.walkPhase *= 0.85f
        }

        // Gravity & ground snap
        a.vy -= 18f * dt
        val ny = a.y + a.vy * dt
        val below = blockAt(floor(a.x).toInt(), floor(ny - 0.04f).toInt(), floor(a.z).toInt())
        if (below.isSolid && a.vy <= 0f) {
          a.y = floor(ny - 0.04f) + 1.0f
          a.vy = 0f
        } else {
          a.y = ny.coerceAtLeast(1.0f)
        }
      }
    }
  }
}
