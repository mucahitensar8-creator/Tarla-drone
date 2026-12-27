package com.example.craft

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

class PocketCraftRenderer(
  private val world: VoxelWorld,
) : GLSurfaceView.Renderer {

  private class PrimitiveFloatBuilder(initialCap: Int = 16384) {
    var data = FloatArray(initialCap)
    var size = 0

    fun clear() {
      size = 0
    }

    fun ensure(extra: Int) {
      val needed = size + extra
      if (needed > data.size) {
        var newCap = data.size * 2
        while (newCap < needed) newCap *= 2
        data = data.copyOf(newCap)
      }
    }

    // 8 floats per vertex: x, y, z, u, v, shadeAo, blockLight, emissive
    fun addVertex(
      x: Float, y: Float, z: Float,
      u: Float, v: Float,
      shadeAo: Float, blockLight: Float, emissive: Float,
    ) {
      ensure(8)
      val s = size
      data[s] = x
      data[s + 1] = y
      data[s + 2] = z
      data[s + 3] = u
      data[s + 4] = v
      data[s + 5] = shadeAo
      data[s + 6] = blockLight
      data[s + 7] = emissive
      size = s + 8
    }

    fun toBuffer(existing: ByteBuffer?): ByteBuffer {
      val byteCount = size * 4
      val bb = if (existing == null || existing.capacity() < byteCount) {
        ByteBuffer.allocateDirect(maxOf(byteCount, 8192)).order(ByteOrder.nativeOrder())
      } else {
        existing
      }
      bb.position(0)
      bb.asFloatBuffer().put(data, 0, size)
      bb.position(0)
      return bb
    }
  }

  private class ChunkGpuMesh(
    var opaqueVbo: Int = 0,
    var opaqueCount: Int = 0,
    var transVbo: Int = 0,
    var transCount: Int = 0,
  )

  private data class FaceDef(
    val dx: Int,
    val dy: Int,
    val dz: Int,
    val shade: Float,
    val slotPicker: (BlockType) -> Int,
    val verts: Array<FloatArray>,
  )

  // All 6 faces strictly outward CCW winding for hardware GL_CULL_FACE
  private val faces = arrayOf(
    FaceDef(0, 1, 0, 1.00f, { it.topSlot }, arrayOf(
      floatArrayOf(0f, 1f, 1f), floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 0f), floatArrayOf(0f, 1f, 0f),
    )),
    FaceDef(0, -1, 0, 0.54f, { it.bottomSlot }, arrayOf(
      floatArrayOf(0f, 0f, 0f), floatArrayOf(1f, 0f, 0f), floatArrayOf(1f, 0f, 1f), floatArrayOf(0f, 0f, 1f),
    )),
    FaceDef(1, 0, 0, 0.85f, { it.sideSlot }, arrayOf(
      floatArrayOf(1f, 0f, 1f), floatArrayOf(1f, 0f, 0f), floatArrayOf(1f, 1f, 0f), floatArrayOf(1f, 1f, 1f),
    )),
    FaceDef(-1, 0, 0, 0.78f, { it.sideSlot }, arrayOf(
      floatArrayOf(0f, 0f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 1f, 1f), floatArrayOf(0f, 1f, 0f),
    )),
    FaceDef(0, 0, 1, 0.91f, { it.sideSlot }, arrayOf(
      floatArrayOf(0f, 0f, 1f), floatArrayOf(1f, 0f, 1f), floatArrayOf(1f, 1f, 1f), floatArrayOf(0f, 1f, 1f),
    )),
    FaceDef(0, 0, -1, 0.72f, { it.sideSlot }, arrayOf(
      floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 0f, 0f), floatArrayOf(0f, 1f, 0f), floatArrayOf(1f, 1f, 0f),
    )),
  )

  private val uvs = arrayOf(
    floatArrayOf(0f, 1f), floatArrayOf(1f, 1f), floatArrayOf(1f, 0f), floatArrayOf(0f, 0f),
  )
  private val triOrder = intArrayOf(0, 1, 2, 0, 2, 3)
  private val atlasCols = 25f

  // Programs
  private var worldProgram = 0
  private var lineProgram = 0
  private var solidProgram = 0
  private var starProgram = 0
  private var atlasTexId = 0

  // World shader locs
  private var aPosLoc = 0
  private var aUvLoc = 0
  private var aShadeLoc = 0
  private var aBlockLightLoc = 0
  private var aEmissiveLoc = 0
  private var uVpLoc = 0
  private var uTexLoc = 0
  private var uSkyLoc = 0
  private var uSunFactorLoc = 0
  private var uTorchPulseLoc = 0
  private var uFogStartLoc = 0
  private var uFogRangeLoc = 0

  // Highlight line shader locs
  private var linePosLoc = 0
  private var lineVpLoc = 0

  // Solid color cube/cloud/mob/particle shader locs (x, y, z, r, g, b, a)
  private var solidPosLoc = 0
  private var solidColLoc = 0
  private var solidVpLoc = 0
  private var solidFogLoc = 0
  private var solidOffsetLoc = 0

  // Stars shader locs
  private var starPosLoc = 0
  private var starVpLoc = 0
  private var starAlphaLoc = 0
  private var starVbo = 0
  private var starCount = 0

  private var cloudVbo = 0
  private var cloudVertexCount = 0

  private val gpuMeshes = HashMap<ChunkCoord, ChunkGpuMesh>()
  private val opqBuilder = PrimitiveFloatBuilder(24576)
  private val trnBuilder = PrimitiveFloatBuilder(8192)
  private var scratchByteBuffer: ByteBuffer? = null
  private val vboTmp = IntArray(1)

  // Dynamic batch buffer for animals, particles, sun & moon (7 floats per vertex: x,y,z,r,g,b,a)
  private var dynVerts = FloatArray(16384)
  private var dynSize = 0
  private var dynByteBuf: ByteBuffer = ByteBuffer.allocateDirect(dynVerts.size * 4).order(ByteOrder.nativeOrder())

  private val lineArray = FloatArray(24 * 3)
  private val lineBuffer: FloatBuffer = ByteBuffer
    .allocateDirect(lineArray.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()

  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private var lastTimeNs = System.nanoTime()
  private var titleAngle = 0.45f
  private var cloudDrift = 0f
  private var elapsedSec = 0f

  @Volatile var targetFps: Int = 30
  @Volatile var maxChunksPerFrame: Int = 1

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    gpuMeshes.clear()
    cloudVbo = 0
    starVbo = 0
    for (chunk in world.loadedChunksSnapshot().values) chunk.dirty = true

    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_CULL_FACE)
    GLES20.glCullFace(GLES20.GL_BACK)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    worldProgram = buildProgram(
      vs = """
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute float aShade;
        attribute float aBlockLight;
        attribute float aEmissive;
        uniform mat4 uVP;
        varying vec2 vUV;
        varying float vShade;
        varying float vBlockLight;
        varying float vEmissive;
        varying float vDist;
        void main() {
          vec4 p = uVP * vec4(aPos, 1.0);
          gl_Position = p;
          vUV = aUV;
          vShade = aShade;
          vBlockLight = aBlockLight;
          vEmissive = aEmissive;
          vDist = p.w;
        }
      """.trimIndent(),
      fs = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uSkyColor;
        uniform float uSunFactor;
        uniform float uTorchPulse;
        uniform float uFogStart;
        uniform float uFogRange;
        varying vec2 vUV;
        varying float vShade;
        varying float vBlockLight;
        varying float vEmissive;
        varying float vDist;
        void main() {
          vec4 t = texture2D(uTex, vUV);
          if (t.a < 0.08) discard;
          vec3 moonTint = vec3(0.45, 0.56, 0.85);
          vec3 sunTint = vec3(1.0, 0.99, 0.95);
          vec3 ambColor = mix(moonTint * 0.30, sunTint, uSunFactor);
          vec3 warmGlow = vec3(1.0, 0.72, 0.34) * (vBlockLight * (0.85 + uTorchPulse * 0.12));
          vec3 light = max(ambColor * vShade, warmGlow * 0.95 + ambColor * vShade * 0.45);
          vec3 finalCol = mix(t.rgb * light, t.rgb * (1.05 + uTorchPulse * 0.12), vEmissive);
          float fog = clamp((vDist - uFogStart) / uFogRange, 0.0, 1.0);
          gl_FragColor = vec4(mix(finalCol, uSkyColor, fog), t.a);
        }
      """.trimIndent(),
    )
    aPosLoc = GLES20.glGetAttribLocation(worldProgram, "aPos")
    aUvLoc = GLES20.glGetAttribLocation(worldProgram, "aUV")
    aShadeLoc = GLES20.glGetAttribLocation(worldProgram, "aShade")
    aBlockLightLoc = GLES20.glGetAttribLocation(worldProgram, "aBlockLight")
    aEmissiveLoc = GLES20.glGetAttribLocation(worldProgram, "aEmissive")
    uVpLoc = GLES20.glGetUniformLocation(worldProgram, "uVP")
    uTexLoc = GLES20.glGetUniformLocation(worldProgram, "uTex")
    uSkyLoc = GLES20.glGetUniformLocation(worldProgram, "uSkyColor")
    uSunFactorLoc = GLES20.glGetUniformLocation(worldProgram, "uSunFactor")
    uTorchPulseLoc = GLES20.glGetUniformLocation(worldProgram, "uTorchPulse")
    uFogStartLoc = GLES20.glGetUniformLocation(worldProgram, "uFogStart")
    uFogRangeLoc = GLES20.glGetUniformLocation(worldProgram, "uFogRange")

    lineProgram = buildProgram(
      vs = "attribute vec3 aPos; uniform mat4 uVP; void main() { gl_Position = uVP * vec4(aPos, 1.0); }",
      fs = "precision mediump float; void main() { gl_FragColor = vec4(1.0, 0.94, 0.42, 0.95); }",
    )
    linePosLoc = GLES20.glGetAttribLocation(lineProgram, "aPos")
    lineVpLoc = GLES20.glGetUniformLocation(lineProgram, "uVP")

    solidProgram = buildProgram(
      vs = """
        attribute vec3 aPos;
        attribute vec4 aCol;
        uniform mat4 uVP;
        uniform vec3 uOffset;
        varying vec4 vCol;
        varying float vDist;
        void main() {
          vec4 p = uVP * vec4(aPos + uOffset, 1.0);
          gl_Position = p;
          vCol = aCol;
          vDist = p.w;
        }
      """.trimIndent(),
      fs = """
        precision mediump float;
        uniform vec3 uSkyColor;
        varying vec4 vCol;
        varying float vDist;
        void main() {
          float fog = clamp((vDist - 36.0) / 48.0, 0.0, 1.0);
          gl_FragColor = vec4(mix(vCol.rgb, uSkyColor, fog * 0.55), vCol.a);
        }
      """.trimIndent(),
    )
    solidPosLoc = GLES20.glGetAttribLocation(solidProgram, "aPos")
    solidColLoc = GLES20.glGetAttribLocation(solidProgram, "aCol")
    solidVpLoc = GLES20.glGetUniformLocation(solidProgram, "uVP")
    solidFogLoc = GLES20.glGetUniformLocation(solidProgram, "uSkyColor")
    solidOffsetLoc = GLES20.glGetUniformLocation(solidProgram, "uOffset")

    starProgram = buildProgram(
      vs = """
        attribute vec3 aPos;
        uniform mat4 uVP;
        void main() {
          gl_Position = uVP * vec4(aPos, 1.0);
          gl_PointSize = 3.0;
        }
      """.trimIndent(),
      fs = """
        precision mediump float;
        uniform float uAlpha;
        void main() {
          gl_FragColor = vec4(0.95, 0.97, 1.0, uAlpha);
        }
      """.trimIndent(),
    )
    starPosLoc = GLES20.glGetAttribLocation(starProgram, "aPos")
    starVpLoc = GLES20.glGetUniformLocation(starProgram, "uVP")
    starAlphaLoc = GLES20.glGetUniformLocation(starProgram, "uAlpha")

    buildCloudVbo()
    buildStarVbo()
    atlasTexId = uploadAtlasTexture()
    lastTimeNs = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height.coerceAtLeast(1))
    val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    Matrix.perspectiveM(projMatrix, 0, 68f, aspect, 0.12f, 110f)
  }

  private fun computeSkyPalette(t: Float): FloatArray {
    // Returns [r, g, b, sunFactor, starAlpha]
    val angle = t * Math.PI * 2.0
    val elevation = sin(angle).toFloat() // +1 noon, 0 horizon, -1 midnight
    val sunFactor = ((elevation + 0.18f) / 0.85f).coerceIn(0f, 1f)
    val sunsetBand = (1f - abs(elevation) / 0.30f).coerceIn(0f, 1f)

    // Base day azure -> night indigo
    var r = 0.05f * (1f - sunFactor) + 0.49f * sunFactor
    var g = 0.08f * (1f - sunFactor) + 0.74f * sunFactor
    var b = 0.18f * (1f - sunFactor) + 0.96f * sunFactor

    // Warm golden sunset / sunrise blend
    r = r * (1f - sunsetBand * 0.62f) + 0.92f * (sunsetBand * 0.62f)
    g = g * (1f - sunsetBand * 0.62f) + 0.52f * (sunsetBand * 0.62f)
    b = b * (1f - sunsetBand * 0.62f) + 0.34f * (sunsetBand * 0.62f)

    val starAlpha = ((0.35f - sunFactor) / 0.35f).coerceIn(0f, 1f)
    return floatArrayOf(r, g, b, sunFactor, starAlpha)
  }

  override fun onDrawFrame(gl: GL10?) {
    val frameStartNs = System.nanoTime()
    val dt = ((frameStartNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastTimeNs = frameStartNs
    elapsedSec += dt

    cloudDrift = (cloudDrift + dt * 0.60f) % 96f
    val isTitle = world.isTitleCamera
    if (isTitle) {
      titleAngle += dt * 0.16f
    }
    world.stepPhysics(dt)

    val chunkBudget = maxChunksPerFrame
    val removed = world.streamChunksAroundPlayer(maxPerTick = chunkBudget)
    for (cc in removed) {
      gpuMeshes.remove(cc)?.let { mesh ->
        deleteVbo(mesh.opaqueVbo)
        deleteVbo(mesh.transVbo)
      }
    }
    rebuildDirtyChunks(maxPerFrame = chunkBudget)

    val t = world.effectiveTimeOfDay()
    val sky = computeSkyPalette(t)
    val skyR = if (world.isUnderwater) sky[0] * 0.25f + 0.06f else sky[0]
    val skyG = if (world.isUnderwater) sky[1] * 0.45f + 0.18f else sky[1]
    val skyB = if (world.isUnderwater) sky[2] * 0.72f + 0.30f else sky[2]
    val sunFactor = sky[3]
    val starAlpha = if (world.isUnderwater) 0f else sky[4]
    val torchPulse = sin(elapsedSec * 5.2f) * 0.5f + sin(elapsedSec * 11.7f) * 0.25f

    GLES20.glClearColor(skyR, skyG, skyB, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    val eyeX: Float
    val eyeY: Float
    val eyeZ: Float
    val lookX: Float
    val lookY: Float
    val lookZ: Float
    val hit: RaycastHit?

    if (isTitle) {
      val centerX = world.playerX
      val centerZ = world.playerZ - 6.0f
      val radius = 15.5f
      eyeX = centerX + cos(titleAngle.toDouble()).toFloat() * radius
      eyeY = 12.8f
      eyeZ = centerZ + sin(titleAngle.toDouble()).toFloat() * radius
      lookX = centerX
      lookY = 7.2f
      lookZ = centerZ
      hit = null
    } else {
      val bobY = sin(world.headBobPhase) * 0.055f * world.headBobAmount
      val shakeMag = world.cameraShake * 0.18f
      val sx = sin(elapsedSec * 48f) * shakeMag
      val sy = cos(elapsedSec * 61f) * shakeMag
      eyeX = world.playerX + sx
      eyeY = world.playerY + VoxelWorld.EYE_HEIGHT + bobY + sy
      eyeZ = world.playerZ
      val fwd = world.forwardVec()
      lookX = eyeX + fwd[0]
      lookY = eyeY + fwd[1]
      lookZ = eyeZ + fwd[2]
      hit = world.raycast()
    }

    Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    // Pass 0: Stars (at dusk / night)
    if (starAlpha > 0.02f && starVbo != 0) {
      drawStars(starAlpha)
    }

    // Pass 1: Sun & Moon + Dynamic Voxel Animals + Particles
    dynSize = 0
    appendCelestials(eyeX, eyeY, eyeZ, t)

    // Pass 2: Opaque voxel chunks (with Ambient Occlusion & Warm Block Lighting!)
    GLES20.glUseProgram(worldProgram)
    GLES20.glUniformMatrix4fv(uVpLoc, 1, false, vpMatrix, 0)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
    GLES20.glUniform1i(uTexLoc, 0)
    GLES20.glUniform3f(uSkyLoc, skyR, skyG, skyB)
    GLES20.glUniform1f(uSunFactorLoc, sunFactor)
    GLES20.glUniform1f(uTorchPulseLoc, torchPulse)
    GLES20.glUniform1f(uFogStartLoc, if (world.isUnderwater) 4.0f else 22.0f)
    GLES20.glUniform1f(uFogRangeLoc, if (world.isUnderwater) 14.0f else 30.0f)

    GLES20.glEnableVertexAttribArray(aPosLoc)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glEnableVertexAttribArray(aShadeLoc)
    GLES20.glEnableVertexAttribArray(aBlockLightLoc)
    GLES20.glEnableVertexAttribArray(aEmissiveLoc)

    GLES20.glDisable(GLES20.GL_CULL_FACE)
    GLES20.glDepthMask(true)
    for (mesh in gpuMeshes.values) {
      if (mesh.opaqueCount > 0) drawWorldVbo(mesh.opaqueVbo, mesh.opaqueCount)
    }
    GLES20.glEnable(GLES20.GL_CULL_FACE)

    // Pass 3: Animals & Particles + Sun/Moon drawn with solidProgram
    appendAnimalsAndParticles(sunFactor)
    if (dynSize > 0) {
      drawDynamicBatch(skyR, skyG, skyB)
    }

    // Pass 4: Clouds tinted by sun/sunset/night
    drawClouds(eyeX, eyeZ, skyR, skyG, skyB, sunFactor)

    // Pass 5: Translucent water, glass, torches & wildflowers
    GLES20.glUseProgram(worldProgram)
    GLES20.glUniformMatrix4fv(uVpLoc, 1, false, vpMatrix, 0)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
    GLES20.glUniform1i(uTexLoc, 0)
    GLES20.glUniform3f(uSkyLoc, skyR, skyG, skyB)
    GLES20.glUniform1f(uSunFactorLoc, sunFactor)
    GLES20.glUniform1f(uTorchPulseLoc, torchPulse)
    GLES20.glEnableVertexAttribArray(aPosLoc)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glEnableVertexAttribArray(aShadeLoc)
    GLES20.glEnableVertexAttribArray(aBlockLightLoc)
    GLES20.glEnableVertexAttribArray(aEmissiveLoc)
    GLES20.glDisable(GLES20.GL_CULL_FACE)
    GLES20.glDepthMask(false)
    for (mesh in gpuMeshes.values) {
      if (mesh.transCount > 0) drawWorldVbo(mesh.transVbo, mesh.transCount)
    }
    GLES20.glDepthMask(true)
    GLES20.glEnable(GLES20.GL_CULL_FACE)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glDisableVertexAttribArray(aUvLoc)
    GLES20.glDisableVertexAttribArray(aShadeLoc)
    GLES20.glDisableVertexAttribArray(aBlockLightLoc)
    GLES20.glDisableVertexAttribArray(aEmissiveLoc)

    if (hit != null) drawHighlightBox(hit)

    val fps = targetFps.coerceIn(20, 60)
    val frameBudgetMs = 1000L / fps
    val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
    val sleepMs = frameBudgetMs - elapsedMs
    if (sleepMs > 1L) {
      try {
        Thread.sleep(sleepMs)
      } catch (_: InterruptedException) {
      }
    }
  }

  private fun drawWorldVbo(vboId: Int, vertexCount: Int) {
    val stride = 8 * 4
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
    GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, stride, 12)
    GLES20.glVertexAttribPointer(aShadeLoc, 1, GLES20.GL_FLOAT, false, stride, 20)
    GLES20.glVertexAttribPointer(aBlockLightLoc, 1, GLES20.GL_FLOAT, false, stride, 24)
    GLES20.glVertexAttribPointer(aEmissiveLoc, 1, GLES20.GL_FLOAT, false, stride, 28)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
  }

  private fun rebuildDirtyChunks(maxPerFrame: Int) {
    val pcx = world.playerChunkX()
    val pcz = world.playerChunkZ()
    val snapshot = world.loadedChunksSnapshot()
    val dirtyList = ArrayList<VoxelChunk>()
    for (ch in snapshot.values) {
      if (ch.dirty) dirtyList.add(ch)
    }
    if (dirtyList.isEmpty()) return
    dirtyList.sortBy { (it.cx - pcx) * (it.cx - pcx) + (it.cz - pcz) * (it.cz - pcz) }
    val count = minOf(maxPerFrame, dirtyList.size)
    for (i in 0 until count) {
      buildChunkVbo(dirtyList[i])
    }
  }

  private fun cornerAo(wx: Int, wy: Int, wz: Int, f: FaceDef, vx: Float, vy: Float, vz: Float): Float {
    val nx = wx + f.dx
    val ny = wy + f.dy
    val nz = wz + f.dz
    val sx = if (vx > 0.5f) 1 else -1
    val sy = if (vy > 0.5f) 1 else -1
    val sz = if (vz > 0.5f) 1 else -1

    val (s1, s2, corner) = when {
      f.dy != 0 -> Triple(
        world.getBlock(nx + sx, ny, nz).isOpaque,
        world.getBlock(nx, ny, nz + sz).isOpaque,
        world.getBlock(nx + sx, ny, nz + sz).isOpaque,
      )
      f.dx != 0 -> Triple(
        world.getBlock(nx, ny + sy, nz).isOpaque,
        world.getBlock(nx, ny, nz + sz).isOpaque,
        world.getBlock(nx, ny + sy, nz + sz).isOpaque,
      )
      else -> Triple(
        world.getBlock(nx + sx, ny, nz).isOpaque,
        world.getBlock(nx, ny + sy, nz).isOpaque,
        world.getBlock(nx + sx, ny + sy, nz).isOpaque,
      )
    }
    val occ = if (s1 && s2) 3 else ((if (s1) 1 else 0) + (if (s2) 1 else 0) + (if (corner) 1 else 0))
    return when (occ) {
      0 -> 1.0f
      1 -> 0.85f
      2 -> 0.72f
      else -> 0.58f
    }
  }

  private fun addCrossQuad(dst: PrimitiveFloatBuilder, wx: Int, wy: Int, wz: Int, slot: Int, emissive: Float, blockLight: Float) {
    val u0 = (slot + 0.02f) / atlasCols
    val u1 = (slot + 0.98f) / atlasCols
    val x0 = wx + 0.14f
    val x1 = wx + 0.86f
    val z0 = wz + 0.14f
    val z1 = wz + 0.86f
    val y0 = wy.toFloat()
    val y1 = wy + 0.86f

    // Diagonal 1
    dst.addVertex(x0, y0, z0, u0, 1f, 0.95f, blockLight, emissive)
    dst.addVertex(x1, y0, z1, u1, 1f, 0.95f, blockLight, emissive)
    dst.addVertex(x1, y1, z1, u1, 0f, 1.00f, blockLight, emissive)
    dst.addVertex(x0, y0, z0, u0, 1f, 0.95f, blockLight, emissive)
    dst.addVertex(x1, y1, z1, u1, 0f, 1.00f, blockLight, emissive)
    dst.addVertex(x0, y1, z0, u0, 0f, 1.00f, blockLight, emissive)

    // Diagonal 2
    dst.addVertex(x0, y0, z1, u0, 1f, 0.92f, blockLight, emissive)
    dst.addVertex(x1, y0, z0, u1, 1f, 0.92f, blockLight, emissive)
    dst.addVertex(x1, y1, z0, u1, 0f, 1.00f, blockLight, emissive)
    dst.addVertex(x0, y0, z1, u0, 1f, 0.92f, blockLight, emissive)
    dst.addVertex(x1, y1, z0, u1, 0f, 1.00f, blockLight, emissive)
    dst.addVertex(x0, y1, z1, u0, 0f, 1.00f, blockLight, emissive)
  }

  private fun buildChunkVbo(chunk: VoxelChunk) {
    opqBuilder.clear()
    trnBuilder.clear()
    val startX = chunk.cx * VoxelWorld.CHUNK_SIZE
    val startZ = chunk.cz * VoxelWorld.CHUNK_SIZE

    for (y in 0 until VoxelWorld.CHUNK_HEIGHT) {
      for (lz in 0 until VoxelWorld.CHUNK_SIZE) {
        val wz = startZ + lz
        for (lx in 0 until VoxelWorld.CHUNK_SIZE) {
          val b = chunk.getLocal(lx, y, lz)
          if (b == BlockType.AIR) continue
          val wx = startX + lx
          val dst = if (b.isTranslucent) trnBuilder else opqBuilder
          val emissive = if (b.isEmissive) 1.0f else 0.0f

          if (b == BlockType.TORCH || b.isPlant) {
            addCrossQuad(dst, wx, y, wz, b.sideSlot, emissive, if (b.isEmissive) 1.0f else 0.25f)
            continue
          }

          val yTop = if (b == BlockType.WATER) 0.85f else 1.0f

          for (f in faces) {
            val nb = world.getBlock(wx + f.dx, y + f.dy, wz + f.dz)
            if (!b.isTranslucent && nb.isOpaque) continue
            if (b.isTranslucent && (nb == b || nb.isOpaque)) continue

            val slot = f.slotPicker(b)
            val u0 = (slot + 0.01f) / atlasCols
            val u1 = (slot + 0.99f) / atlasCols
            val faceLight = if (b.isEmissive) 1.0f else world.localEmissiveLight(wx + f.dx, y + f.dy, wz + f.dz)
            val computeAo = b.isOpaque && nb == BlockType.AIR
            for (i in triOrder) {
              val v = f.verts[i]
              val ao = if (computeAo) cornerAo(wx, y, wz, f, v[0], v[1], v[2]) else 1.0f
              dst.addVertex(
                wx + v[0],
                y + v[1] * yTop,
                wz + v[2],
                if (uvs[i][0] == 0f) u0 else u1,
                uvs[i][1],
                f.shade * ao,
                faceLight,
                emissive,
              )
            }
          }
        }
      }
    }
    chunk.dirty = false

    val cc = ChunkCoord(chunk.cx, chunk.cz)
    val gpu = gpuMeshes.getOrPut(cc) { ChunkGpuMesh() }
    gpu.opaqueVbo = uploadBuilder(gpu.opaqueVbo, opqBuilder)
    gpu.opaqueCount = opqBuilder.size / 8
    gpu.transVbo = uploadBuilder(gpu.transVbo, trnBuilder)
    gpu.transCount = trnBuilder.size / 8
  }

  private fun uploadBuilder(existingVbo: Int, builder: PrimitiveFloatBuilder): Int {
    if (builder.size == 0) return existingVbo
    var vbo = existingVbo
    if (vbo == 0) {
      GLES20.glGenBuffers(1, vboTmp, 0)
      vbo = vboTmp[0]
    }
    val bb = builder.toBuffer(scratchByteBuffer)
    scratchByteBuffer = bb
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, builder.size * 4, bb, GLES20.GL_STATIC_DRAW)
    return vbo
  }

  private fun deleteVbo(vboId: Int) {
    if (vboId != 0) {
      vboTmp[0] = vboId
      GLES20.glDeleteBuffers(1, vboTmp, 0)
    }
  }

  // Dynamic cube batching helpers (7 floats: x, y, z, r, g, b, a)
  private fun ensureDyn(extraFloats: Int) {
    val needed = dynSize + extraFloats
    if (needed > dynVerts.size) {
      var cap = dynVerts.size * 2
      while (cap < needed) cap *= 2
      dynVerts = dynVerts.copyOf(cap)
    }
  }

  private fun pushDynVert(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, a: Float) {
    ensureDyn(7)
    var s = dynSize
    dynVerts[s++] = x
    dynVerts[s++] = y
    dynVerts[s++] = z
    dynVerts[s++] = r
    dynVerts[s++] = g
    dynVerts[s++] = b
    dynVerts[s++] = a
    dynSize = s
  }

  private fun pushDynBox(
    cx: Float, cy: Float, cz: Float,
    sx: Float, sy: Float, sz: Float,
    r: Float, g: Float, b: Float, a: Float = 1f,
    yaw: Float = 0f,
  ) {
    val hx = sx * 0.5f
    val hy = sy * 0.5f
    val hz = sz * 0.5f
    val cs = cos(yaw)
    val sn = sin(yaw)

    fun tx(lx: Float, lz: Float) = cx + lx * cs + lz * sn
    fun tz(lx: Float, lz: Float) = cz - lx * sn + lz * cs

    fun quad(
      ax: Float, ay: Float, az: Float,
      bx: Float, by: Float, bz: Float,
      dx: Float, dy: Float, dz: Float,
      ex: Float, ey: Float, ez: Float,
      shade: Float,
    ) {
      val cr = (r * shade).coerceIn(0f, 1f)
      val cg = (g * shade).coerceIn(0f, 1f)
      val cb = (b * shade).coerceIn(0f, 1f)
      pushDynVert(tx(ax, az), cy + ay, tz(ax, az), cr, cg, cb, a)
      pushDynVert(tx(bx, bz), cy + by, tz(bx, bz), cr, cg, cb, a)
      pushDynVert(tx(dx, dz), cy + dy, tz(dx, dz), cr, cg, cb, a)
      pushDynVert(tx(ax, az), cy + ay, tz(ax, az), cr, cg, cb, a)
      pushDynVert(tx(dx, dz), cy + dy, tz(dx, dz), cr, cg, cb, a)
      pushDynVert(tx(ex, ez), cy + ey, tz(ex, ez), cr, cg, cb, a)
    }

    quad(-hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz, 1.00f) // +Y
    quad(-hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz, 0.58f) // -Y
    quad(hx, -hy, hz, hx, -hy, -hz, hx, hy, -hz, hx, hy, hz, 0.86f) // +X
    quad(-hx, -hy, -hz, -hx, -hy, hz, -hx, hy, hz, -hx, hy, -hz, 0.78f) // -X
    quad(-hx, -hy, hz, hx, -hy, hz, hx, hy, hz, -hx, hy, hz, 0.92f) // +Z
    quad(hx, -hy, -hz, -hx, -hy, -hz, -hx, hy, -hz, hx, hy, -hz, 0.72f) // -Z
  }

  private fun appendCelestials(eyeX: Float, eyeY: Float, eyeZ: Float, t: Float) {
    val angle = t * Math.PI * 2.0
    val dist = 56f
    val sunX = eyeX + cos(angle).toFloat() * dist
    val sunY = eyeY + sin(angle).toFloat() * dist
    val sunZ = eyeZ - 14f
    pushDynBox(sunX, sunY, sunZ, 6.2f, 6.2f, 6.2f, 1.0f, 0.95f, 0.62f, 1f)

    val moonX = eyeX - cos(angle).toFloat() * dist
    val moonY = eyeY - sin(angle).toFloat() * dist
    val moonZ = eyeZ - 14f
    pushDynBox(moonX, moonY, moonZ, 4.6f, 4.6f, 4.6f, 0.86f, 0.92f, 1.0f, 1f)
  }

  private fun appendAnimalsAndParticles(sunFactor: Float) {
    val light = (0.34f + sunFactor * 0.66f)
    synchronized(world.entities) {
      // Animated voxel animals
      for (a in world.entities.animals) {
        val k = a.kind
        val bodyCenterY = a.y + k.legH + k.bodyH * 0.5f
        val swing = sin(a.walkPhase) * 0.14f
        val yw = a.yaw

        // Body
        pushDynBox(
          a.x, bodyCenterY, a.z,
          k.bodyW, k.bodyH, k.bodyL,
          k.bodyColor[0] * light, k.bodyColor[1] * light, k.bodyColor[2] * light, 1f, yw,
        )
        // Head in front
        val headFwd = k.bodyL * 0.52f + k.headSize * 0.25f
        val hx = a.x + sin(yw) * headFwd
        val hz = a.z - cos(yw) * headFwd
        val hy = a.y + k.legH + k.bodyH * 0.78f
        pushDynBox(
          hx, hy, hz,
          k.headSize, k.headSize, k.headSize,
          k.headColor[0] * light, k.headColor[1] * light, k.headColor[2] * light, 1f, yw,
        )
        // Cute crest/spot accent
        val ax = hx + sin(yw) * (k.headSize * 0.45f)
        val az = hz - cos(yw) * (k.headSize * 0.45f)
        pushDynBox(
          ax, hy + k.headSize * 0.12f, az,
          k.headSize * 0.45f, k.headSize * 0.22f, 0.12f,
          k.accentColor[0] * light, k.accentColor[1] * light, k.accentColor[2] * light, 1f, yw,
        )
        // 4 or 2 animated legs
        val legY = a.y + k.legH * 0.5f
        val offX = k.bodyW * 0.30f
        val offZ = k.bodyL * 0.32f
        val cs = cos(yw)
        val sn = sin(yw)
        if (k == AnimalKind.CHICKEN) {
          for (side in -1..1 step 2) {
            val lx = a.x + side * offX * cs
            val lz = a.z - side * offX * sn
            pushDynBox(lx, legY + side * swing * 0.3f, lz, k.legW, k.legH, k.legW, k.legColor[0] * light, k.legColor[1] * light, k.legColor[2] * light, 1f, yw)
          }
        } else {
          val corners = arrayOf(
            floatArrayOf(-offX, -offZ, swing),
            floatArrayOf(offX, -offZ, -swing),
            floatArrayOf(-offX, offZ, -swing),
            floatArrayOf(offX, offZ, swing),
          )
          for (c in corners) {
            val lx = a.x + c[0] * cs + (c[1] + c[2]) * sn
            val lz = a.z - c[0] * sn + (c[1] + c[2]) * cs
            pushDynBox(lx, legY, lz, k.legW, k.legH, k.legW, k.legColor[0] * light, k.legColor[1] * light, k.legColor[2] * light, 1f, yw)
          }
        }
      }

      // 3D block break & TNT explosion particles
      for (p in world.entities.particles) {
        val alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
        pushDynBox(p.x, p.y, p.z, p.size, p.size, p.size, p.r, p.g, p.b, alpha)
      }
    }
  }

  private fun drawDynamicBatch(skyR: Float, skyG: Float, skyB: Float) {
    val byteCount = dynSize * 4
    if (dynByteBuf.capacity() < byteCount) {
      dynByteBuf = ByteBuffer.allocateDirect(maxOf(byteCount, 32768)).order(ByteOrder.nativeOrder())
    }
    dynByteBuf.position(0)
    dynByteBuf.asFloatBuffer().put(dynVerts, 0, dynSize)
    dynByteBuf.position(0)

    GLES20.glUseProgram(solidProgram)
    GLES20.glUniformMatrix4fv(solidVpLoc, 1, false, vpMatrix, 0)
    GLES20.glUniform3f(solidFogLoc, skyR, skyG, skyB)
    GLES20.glUniform3f(solidOffsetLoc, 0f, 0f, 0f)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glEnableVertexAttribArray(solidPosLoc)
    GLES20.glEnableVertexAttribArray(solidColLoc)
    dynByteBuf.position(0)
    GLES20.glVertexAttribPointer(solidPosLoc, 3, GLES20.GL_FLOAT, false, 28, dynByteBuf)
    dynByteBuf.position(12)
    GLES20.glVertexAttribPointer(solidColLoc, 4, GLES20.GL_FLOAT, false, 28, dynByteBuf)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, dynSize / 7)
    GLES20.glDisableVertexAttribArray(solidColLoc)
  }

  private fun buildStarVbo() {
    val rng = Random(777)
    val count = 110
    val verts = FloatArray(count * 3)
    var p = 0
    repeat(count) {
      val theta = rng.nextFloat() * 6.28318f
      val phi = 0.2f + rng.nextFloat() * 1.25f
      val r = 68f
      verts[p++] = cos(theta) * cos(phi) * r
      verts[p++] = sin(phi) * r + 8f
      verts[p++] = sin(theta) * cos(phi) * r
    }
    starCount = count
    val bb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder())
    bb.asFloatBuffer().put(verts)
    bb.position(0)
    GLES20.glGenBuffers(1, vboTmp, 0)
    starVbo = vboTmp[0]
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, starVbo)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, bb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawStars(alpha: Float) {
    val starMat = FloatArray(16)
    val noTransView = viewMatrix.copyOf()
    noTransView[12] = 0f
    noTransView[13] = 0f
    noTransView[14] = 0f
    Matrix.multiplyMM(starMat, 0, projMatrix, 0, noTransView, 0)
    GLES20.glUseProgram(starProgram)
    GLES20.glUniformMatrix4fv(starVpLoc, 1, false, starMat, 0)
    GLES20.glUniform1f(starAlphaLoc, alpha * (0.78f + 0.22f * sin(elapsedSec * 2.5f)))
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, starVbo)
    GLES20.glEnableVertexAttribArray(starPosLoc)
    GLES20.glVertexAttribPointer(starPosLoc, 3, GLES20.GL_FLOAT, false, 12, 0)
    GLES20.glDepthMask(false)
    GLES20.glDrawArrays(GLES20.GL_POINTS, 0, starCount)
    GLES20.glDepthMask(true)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawHighlightBox(hit: RaycastHit) {
    val e = 0.016f
    val x0 = hit.hitX - e
    val y0 = hit.hitY - e
    val z0 = hit.hitZ - e
    val x1 = hit.hitX + 1f + e
    val y1 = hit.hitY + 1f + e
    val z1 = hit.hitZ + 1f + e
    val segs = floatArrayOf(
      x0, y0, z0, x1, y0, z0, x1, y0, z0, x1, y0, z1, x1, y0, z1, x0, y0, z1, x0, y0, z1, x0, y0, z0,
      x0, y1, z0, x1, y1, z0, x1, y1, z0, x1, y1, z1, x1, y1, z1, x0, y1, z1, x0, y1, z1, x0, y1, z0,
      x0, y0, z0, x0, y1, z0, x1, y0, z0, x1, y1, z0, x1, y0, z1, x1, y1, z1, x0, y0, z1, x0, y1, z1,
    )
    System.arraycopy(segs, 0, lineArray, 0, segs.size)
    lineBuffer.position(0)
    lineBuffer.put(lineArray)
    lineBuffer.position(0)

    GLES20.glUseProgram(lineProgram)
    GLES20.glUniformMatrix4fv(lineVpLoc, 1, false, vpMatrix, 0)
    GLES20.glEnableVertexAttribArray(linePosLoc)
    GLES20.glVertexAttribPointer(linePosLoc, 3, GLES20.GL_FLOAT, false, 0, lineBuffer)
    GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
  }

  private fun buildCloudVbo() {
    val boxes = arrayOf(
      floatArrayOf(-38f, 25.5f, -34f, 10f, 1.0f, 6f),
      floatArrayOf(-32f, 25.5f, -30f, 8f, 1.0f, 5f),
      floatArrayOf(-14f, 26.0f, -22f, 12f, 1.0f, 6f),
      floatArrayOf(-10f, 26.0f, -18f, 7f, 1.0f, 5f),
      floatArrayOf(12f, 25.5f, -32f, 11f, 1.0f, 7f),
      floatArrayOf(28f, 25.8f, -14f, 10f, 1.0f, 5f),
      floatArrayOf(-26f, 25.6f, -4f, 9f, 1.0f, 6f),
      floatArrayOf(-2f, 26.2f, 0f, 12f, 1.0f, 7f),
      floatArrayOf(4f, 26.2f, 5f, 8f, 1.0f, 5f),
      floatArrayOf(22f, 25.5f, 12f, 11f, 1.0f, 6f),
      floatArrayOf(-34f, 25.8f, 18f, 12f, 1.0f, 6f),
      floatArrayOf(-10f, 25.6f, 24f, 9f, 1.0f, 5f),
      floatArrayOf(10f, 25.9f, 28f, 11f, 1.0f, 7f),
      floatArrayOf(30f, 25.7f, 26f, 8f, 1.0f, 5f),
    )
    // 14 boxes * 6 faces * 6 verts * 7 floats (x,y,z,r,g,b,a)
    val verts = FloatArray(boxes.size * 36 * 7)
    var p = 0
    fun pushTri(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, shade: Float) {
      verts[p++] = x0; verts[p++] = y0; verts[p++] = z0; verts[p++] = shade; verts[p++] = shade; verts[p++] = minOf(1f, shade + 0.02f); verts[p++] = 0.85f
      verts[p++] = x1; verts[p++] = y1; verts[p++] = z1; verts[p++] = shade; verts[p++] = shade; verts[p++] = minOf(1f, shade + 0.02f); verts[p++] = 0.85f
      verts[p++] = x2; verts[p++] = y2; verts[p++] = z2; verts[p++] = shade; verts[p++] = shade; verts[p++] = minOf(1f, shade + 0.02f); verts[p++] = 0.85f
    }
    fun pushQuad(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float, shade: Float) {
      pushTri(ax, ay, az, bx, by, bz, cx, cy, cz, shade)
      pushTri(ax, ay, az, cx, cy, cz, dx, dy, dz, shade)
    }
    for (b in boxes) {
      val x0 = b[0]; val y0 = b[1]; val z0 = b[2]
      val x1 = x0 + b[3]; val y1 = y0 + b[4]; val z1 = z0 + b[5]
      pushQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0.98f)
      pushQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.85f)
      pushQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0.92f)
      pushQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0.90f)
      pushQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0.93f)
      pushQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0.88f)
    }
    cloudVertexCount = p / 7
    val bb = ByteBuffer.allocateDirect(p * 4).order(ByteOrder.nativeOrder())
    bb.asFloatBuffer().put(verts, 0, p)
    bb.position(0)
    GLES20.glGenBuffers(1, vboTmp, 0)
    cloudVbo = vboTmp[0]
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, cloudVbo)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p * 4, bb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawClouds(centerX: Float, centerZ: Float, skyR: Float, skyG: Float, skyB: Float, sunFactor: Float) {
    if (cloudVbo == 0 || cloudVertexCount == 0) return
    val baseX = (floor(centerX / 96.0) * 96.0).toFloat() + 8f + (cloudDrift - 48f) * 0.65f
    val baseZ = (floor(centerZ / 96.0) * 96.0).toFloat() + 8f
    val tintR = skyR * 0.45f + 0.55f * (0.28f + 0.72f * sunFactor)
    val tintG = skyG * 0.45f + 0.55f * (0.28f + 0.72f * sunFactor)
    val tintB = skyB * 0.45f + 0.55f * (0.34f + 0.66f * sunFactor)
    GLES20.glUseProgram(solidProgram)
    GLES20.glUniformMatrix4fv(solidVpLoc, 1, false, vpMatrix, 0)
    GLES20.glUniform3f(solidFogLoc, tintR, tintG, tintB)
    GLES20.glUniform3f(solidOffsetLoc, baseX, 0f, baseZ)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, cloudVbo)
    GLES20.glEnableVertexAttribArray(solidPosLoc)
    GLES20.glEnableVertexAttribArray(solidColLoc)
    GLES20.glVertexAttribPointer(solidPosLoc, 3, GLES20.GL_FLOAT, false, 28, 0)
    GLES20.glVertexAttribPointer(solidColLoc, 4, GLES20.GL_FLOAT, false, 28, 12)
    GLES20.glDepthMask(false)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, cloudVertexCount)
    GLES20.glDepthMask(true)
    GLES20.glDisableVertexAttribArray(solidColLoc)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun buildProgram(vs: String, fs: String): Int {
    val p = GLES20.glCreateProgram()
    GLES20.glAttachShader(p, compileShader(GLES20.GL_VERTEX_SHADER, vs))
    GLES20.glAttachShader(p, compileShader(GLES20.GL_FRAGMENT_SHADER, fs))
    GLES20.glLinkProgram(p)
    return p
  }

  private fun compileShader(type: Int, src: String): Int {
    val sh = GLES20.glCreateShader(type)
    GLES20.glShaderSource(sh, src)
    GLES20.glCompileShader(sh)
    return sh
  }

  private fun rng(n: Int): Double {
    val s = sin(n * 127.1 + 311.7) * 43758.5453123
    return s - floor(s)
  }

  private fun uploadAtlasTexture(): Int {
    val tile = 16
    val cols = 25
    val bmp = Bitmap.createBitmap(tile * cols, tile, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint().apply { isAntiAlias = false }

    fun fillNoise(slot: Int, baseHex: Int, lightHex: Int, darkHex: Int, seedOff: Int) {
      val ox = slot * tile
      paint.color = baseHex
      paint.style = Paint.Style.FILL
      canvas.drawRect(ox.toFloat(), 0f, (ox + tile).toFloat(), tile.toFloat(), paint)
      for (y in 0 until tile) {
        for (x in 0 until tile) {
          val r = rng(x * 13 + y * 31 + seedOff * 97)
          if (r > 0.72) {
            paint.color = lightHex
            canvas.drawPoint((ox + x).toFloat(), y.toFloat(), paint)
          } else if (r < 0.22) {
            paint.color = darkHex
            canvas.drawPoint((ox + x).toFloat(), y.toFloat(), paint)
          }
        }
      }
    }

    // 0: Grass top
    fillNoise(0, Color.parseColor("#58AD45"), Color.parseColor("#6CC756"), Color.parseColor("#448C34"), 1)
    // 1: Grass side
    fillNoise(1, Color.parseColor("#7E5532"), Color.parseColor("#94663F"), Color.parseColor("#664226"), 2)
    for (x in 0 until tile) {
      val drop = 3 + ((x * 5 + 2) % 3)
      paint.color = if (x % 2 == 0) Color.parseColor("#5CB848") else Color.parseColor("#4FA13D")
      canvas.drawRect((tile + x).toFloat(), 0f, (tile + x + 1).toFloat(), drop.toFloat(), paint)
    }
    // 2: Dirt
    fillNoise(2, Color.parseColor("#805633"), Color.parseColor("#966740"), Color.parseColor("#694427"), 3)
    // 3: Stone
    fillNoise(3, Color.parseColor("#888F94"), Color.parseColor("#9FA6AB"), Color.parseColor("#6E747A"), 4)
    // 4: Oak bark side
    fillNoise(4, Color.parseColor("#6B4728"), Color.parseColor("#7F5633"), Color.parseColor("#52351C"), 5)
    paint.color = Color.parseColor("#472C16")
    for (x in 0 until tile step 4) canvas.drawRect((4 * tile + x).toFloat(), 0f, (4 * tile + x + 1).toFloat(), tile.toFloat(), paint)
    // 5: Oak top
    fillNoise(5, Color.parseColor("#9D7448"), Color.parseColor("#B58A59"), Color.parseColor("#75532F"), 6)
    paint.color = Color.parseColor("#6B4728"); paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f
    canvas.drawRect(5 * tile + 2.5f, 2.5f, 5 * tile + 13.5f, 13.5f, paint)
    canvas.drawRect(5 * tile + 5.5f, 5.5f, 5 * tile + 10.5f, 10.5f, paint)
    // 6: Leaf
    fillNoise(6, Color.parseColor("#398A37"), Color.parseColor("#4FB04B"), Color.parseColor("#266325"), 7)
    // 7: Sand
    fillNoise(7, Color.parseColor("#DFD08C"), Color.parseColor("#EEE2A6"), Color.parseColor("#C9B66F"), 8)
    // 8: Brick
    fillNoise(8, Color.parseColor("#B54F3A"), Color.parseColor("#CC6048"), Color.parseColor("#8E3B2A"), 9)
    paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#D8D0C5")
    for (y in 0 until tile step 4) canvas.drawRect((8 * tile).toFloat(), y.toFloat(), (9 * tile).toFloat(), (y + 1).toFloat(), paint)
    for (row in 0 until 4) {
      val off = (row % 2) * 4
      canvas.drawRect((8 * tile + off).toFloat(), (row * 4).toFloat(), (8 * tile + off + 1).toFloat(), (row * 4 + 4).toFloat(), paint)
      canvas.drawRect((8 * tile + off + 8).toFloat(), (row * 4).toFloat(), (8 * tile + off + 9).toFloat(), (row * 4 + 4).toFloat(), paint)
    }
    // 9: Plank
    fillNoise(9, Color.parseColor("#C39758"), Color.parseColor("#D6AC6D"), Color.parseColor("#A67D44"), 10)
    paint.color = Color.parseColor("#8B6633")
    for (y in 0 until tile step 4) canvas.drawRect((9 * tile).toFloat(), y.toFloat(), (10 * tile).toFloat(), (y + 1).toFloat(), paint)
    // 10: Glass
    paint.color = Color.argb(110, 135, 212, 250)
    canvas.drawRect((10 * tile).toFloat(), 0f, (11 * tile).toFloat(), tile.toFloat(), paint)
    paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f; paint.color = Color.argb(235, 235, 248, 255)
    canvas.drawRect(10 * tile + 0.75f, 0.75f, 11 * tile - 0.75f, tile - 0.75f, paint)
    paint.style = Paint.Style.FILL; paint.color = Color.argb(175, 255, 255, 255)
    canvas.drawRect((10 * tile + 3).toFloat(), 3f, (10 * tile + 7).toFloat(), 5f, paint)
    canvas.drawRect((10 * tile + 3).toFloat(), 5f, (10 * tile + 5).toFloat(), 7f, paint)
    // 11: Gold
    fillNoise(11, Color.parseColor("#F4C038"), Color.parseColor("#FFE066"), Color.parseColor("#D6971C"), 11)
    paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f; paint.color = Color.parseColor("#FFEC9E")
    canvas.drawRect(11 * tile + 1.5f, 1.5f, 11 * tile + 14.5f, 14.5f, paint)
    // 12: Water
    fillNoise(12, Color.argb(175, 42, 138, 220), Color.argb(190, 110, 194, 250), Color.argb(190, 28, 108, 186), 12)
    // 13: Birch side
    fillNoise(13, Color.parseColor("#E8E6DF"), Color.parseColor("#F5F3EE"), Color.parseColor("#D4D1C7"), 13)
    paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#2E2D29")
    canvas.drawRect((13 * tile + 2).toFloat(), 3f, (13 * tile + 7).toFloat(), 5f, paint)
    canvas.drawRect((13 * tile + 10).toFloat(), 6f, (13 * tile + 15).toFloat(), 7f, paint)
    canvas.drawRect((13 * tile + 1).toFloat(), 10f, (13 * tile + 5).toFloat(), 12f, paint)
    canvas.drawRect((13 * tile + 8).toFloat(), 12f, (13 * tile + 13).toFloat(), 14f, paint)
    // 14: Birch top
    fillNoise(14, Color.parseColor("#D7C7A3"), Color.parseColor("#E5D8BA"), Color.parseColor("#C1AE85"), 14)
    paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f; paint.color = Color.parseColor("#E8E6DF")
    canvas.drawRect(14 * tile + 0.5f, 0.5f, 14 * tile + 15.5f, 15.5f, paint)
    // 15: Snow top
    fillNoise(15, Color.parseColor("#F3F8FC"), Color.parseColor("#FFFFFF"), Color.parseColor("#DCE9F2"), 15)
    // 16: Snow side
    fillNoise(16, Color.parseColor("#7E5532"), Color.parseColor("#94663F"), Color.parseColor("#664226"), 16)
    paint.style = Paint.Style.FILL
    for (x in 0 until tile) {
      val drop = 4 + ((x * 3 + 1) % 3)
      paint.color = if (x % 2 == 0) Color.parseColor("#FFFFFF") else Color.parseColor("#E5F0F8")
      canvas.drawRect((16 * tile + x).toFloat(), 0f, (16 * tile + x + 1).toFloat(), drop.toFloat(), paint)
    }
    // 17: Cobblestone
    fillNoise(17, Color.parseColor("#74797D"), Color.parseColor("#9AA0A6"), Color.parseColor("#54585C"), 17)
    paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f; paint.color = Color.parseColor("#42464A")
    canvas.drawRect(17 * tile + 1f, 1f, 17 * tile + 8f, 7f, paint)
    canvas.drawRect(17 * tile + 8f, 1f, 17 * tile + 15f, 9f, paint)
    canvas.drawRect(17 * tile + 2f, 8f, 17 * tile + 10f, 15f, paint)
    // 18: Glowstone
    fillNoise(18, Color.parseColor("#F7C443"), Color.parseColor("#FFF4B8"), Color.parseColor("#CF8B1D"), 18)
    paint.style = Paint.Style.FILL; paint.color = Color.parseColor("#FFF9D6")
    canvas.drawRect((18 * tile + 4).toFloat(), 3f, (18 * tile + 8).toFloat(), 7f, paint)
    canvas.drawRect((18 * tile + 9).toFloat(), 9f, (18 * tile + 13).toFloat(), 13f, paint)
    // 19: TNT side
    paint.style = Paint.Style.FILL
    fillNoise(19, Color.parseColor("#CE3F33"), Color.parseColor("#E45245"), Color.parseColor("#9E2920"), 19)
    paint.color = Color.parseColor("#F4F0E8")
    canvas.drawRect((19 * tile).toFloat(), 5f, (20 * tile).toFloat(), 11f, paint)
    paint.color = Color.parseColor("#1D1B1A")
    canvas.drawRect((19 * tile + 2).toFloat(), 6f, (19 * tile + 5).toFloat(), 7f, paint)
    canvas.drawRect((19 * tile + 3).toFloat(), 7f, (19 * tile + 4).toFloat(), 10f, paint)
    canvas.drawRect((19 * tile + 6).toFloat(), 6f, (19 * tile + 7).toFloat(), 10f, paint)
    canvas.drawRect((19 * tile + 9).toFloat(), 6f, (19 * tile + 10).toFloat(), 10f, paint)
    canvas.drawRect((19 * tile + 7).toFloat(), 7f, (19 * tile + 9).toFloat(), 9f, paint)
    canvas.drawRect((19 * tile + 11).toFloat(), 6f, (19 * tile + 14).toFloat(), 7f, paint)
    canvas.drawRect((19 * tile + 12).toFloat(), 7f, (19 * tile + 13).toFloat(), 10f, paint)
    // 20: TNT top/bottom
    fillNoise(20, Color.parseColor("#B53328"), Color.parseColor("#CE3F33"), Color.parseColor("#7D1F18"), 20)
    paint.color = Color.parseColor("#332D2B")
    canvas.drawRect((20 * tile + 6).toFloat(), 6f, (20 * tile + 10).toFloat(), 10f, paint)
    // 21: Diamond Ore
    fillNoise(21, Color.parseColor("#7E858A"), Color.parseColor("#939BA1"), Color.parseColor("#656C72"), 21)
    paint.color = Color.parseColor("#3CE6F2")
    canvas.drawRect((21 * tile + 3).toFloat(), 4f, (21 * tile + 6).toFloat(), 7f, paint)
    canvas.drawRect((21 * tile + 10).toFloat(), 9f, (21 * tile + 13).toFloat(), 12f, paint)
    canvas.drawRect((21 * tile + 9).toFloat(), 3f, (21 * tile + 11).toFloat(), 5f, paint)
    paint.color = Color.parseColor("#BFFBFF")
    canvas.drawRect((21 * tile + 4).toFloat(), 4f, (21 * tile + 5).toFloat(), 5f, paint)
    canvas.drawRect((21 * tile + 11).toFloat(), 9f, (21 * tile + 12).toFloat(), 10f, paint)
    // 22: Torch (transparent background)
    paint.color = Color.parseColor("#6E4826")
    canvas.drawRect((22 * tile + 7).toFloat(), 5f, (22 * tile + 9).toFloat(), 16f, paint)
    paint.color = Color.parseColor("#FF9922")
    canvas.drawRect((22 * tile + 6).toFloat(), 2f, (22 * tile + 10).toFloat(), 6f, paint)
    paint.color = Color.parseColor("#FFF07A")
    canvas.drawRect((22 * tile + 7).toFloat(), 1f, (22 * tile + 9).toFloat(), 5f, paint)
    // 23: Cactus
    fillNoise(23, Color.parseColor("#478A3E"), Color.parseColor("#5CA852"), Color.parseColor("#31692A"), 23)
    paint.color = Color.parseColor("#2A5923")
    for (x in 0 until tile step 4) canvas.drawRect((23 * tile + x).toFloat(), 0f, (23 * tile + x + 1).toFloat(), tile.toFloat(), paint)
    // 24: Wildflower (transparent background)
    paint.color = Color.parseColor("#3D9639")
    canvas.drawRect((24 * tile + 7).toFloat(), 7f, (24 * tile + 9).toFloat(), 16f, paint)
    canvas.drawRect((24 * tile + 5).toFloat(), 11f, (24 * tile + 7).toFloat(), 13f, paint)
    paint.color = Color.parseColor("#FF4D66")
    canvas.drawRect((24 * tile + 5).toFloat(), 3f, (24 * tile + 11).toFloat(), 8f, paint)
    paint.color = Color.parseColor("#FFE14D")
    canvas.drawRect((24 * tile + 7).toFloat(), 4f, (24 * tile + 9).toFloat(), 6f, paint)

    val ids = IntArray(1)
    GLES20.glGenTextures(1, ids, 0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    bmp.recycle()
    return ids[0]
  }
}
