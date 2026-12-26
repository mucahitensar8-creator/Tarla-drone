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
import kotlin.math.cos
import kotlin.math.sin

class PocketCraftRenderer(
  private val world: VoxelWorld,
) : GLSurfaceView.Renderer {

  private class PrimitiveFloatBuilder(initialCap: Int = 8192) {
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

    fun addVertex(x: Float, y: Float, z: Float, u: Float, v: Float, shade: Float) {
      ensure(6)
      val s = size
      data[s] = x
      data[s + 1] = y
      data[s + 2] = z
      data[s + 3] = u
      data[s + 4] = v
      data[s + 5] = shade
      size = s + 6
    }

    fun toBuffer(existing: ByteBuffer?): ByteBuffer {
      val byteCount = size * 4
      val bb = if (existing == null || existing.capacity() < byteCount) {
        ByteBuffer.allocateDirect(maxOf(byteCount, 4096)).order(ByteOrder.nativeOrder())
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

  // All 6 faces verified strictly outward CCW winding for hardware GL_CULL_FACE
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

  private var program = 0
  private var lineProgram = 0
  private var cloudProgram = 0
  private var atlasTexId = 0

  private var aPosLoc = 0
  private var aUvLoc = 0
  private var aShadeLoc = 0
  private var uVpLoc = 0
  private var uTexLoc = 0

  private var linePosLoc = 0
  private var lineVpLoc = 0

  private var cloudPosLoc = 0
  private var cloudShadeLoc = 0
  private var cloudVpLoc = 0
  private var cloudOffsetLoc = 0
  private var cloudVbo = 0
  private var cloudVertexCount = 0

  private val gpuMeshes = HashMap<ChunkCoord, ChunkGpuMesh>()
  private val opqBuilder = PrimitiveFloatBuilder(16384)
  private val trnBuilder = PrimitiveFloatBuilder(4096)
  private var scratchByteBuffer: ByteBuffer? = null
  private val vboTmp = IntArray(1)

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

  @Volatile var targetFps: Int = 30
  @Volatile var maxChunksPerFrame: Int = 1

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    // Clear old GL handles whenever EGL context is recreated
    gpuMeshes.clear()
    cloudVbo = 0
    for (chunk in world.loadedChunksSnapshot().values) chunk.dirty = true

    GLES20.glClearColor(0.49f, 0.74f, 0.96f, 1f)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_CULL_FACE)
    GLES20.glCullFace(GLES20.GL_BACK)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    program = buildProgram(
      vs = """
        attribute vec3 aPos;
        attribute vec2 aUV;
        attribute float aShade;
        uniform mat4 uVP;
        varying vec2 vUV;
        varying float vShade;
        varying float vDist;
        void main() {
          vec4 p = uVP * vec4(aPos, 1.0);
          gl_Position = p;
          vUV = aUV;
          vShade = aShade;
          vDist = p.w;
        }
      """.trimIndent(),
      fs = """
        precision mediump float;
        uniform sampler2D uTex;
        varying vec2 vUV;
        varying float vShade;
        varying float vDist;
        void main() {
          vec4 t = texture2D(uTex, vUV);
          vec3 lit = t.rgb * vShade;
          float fog = clamp((vDist - 24.0) / 26.0, 0.0, 1.0);
          vec3 sky = vec3(0.49, 0.74, 0.96);
          gl_FragColor = vec4(mix(lit, sky, fog), t.a);
        }
      """.trimIndent(),
    )
    aPosLoc = GLES20.glGetAttribLocation(program, "aPos")
    aUvLoc = GLES20.glGetAttribLocation(program, "aUV")
    aShadeLoc = GLES20.glGetAttribLocation(program, "aShade")
    uVpLoc = GLES20.glGetUniformLocation(program, "uVP")
    uTexLoc = GLES20.glGetUniformLocation(program, "uTex")

    lineProgram = buildProgram(
      vs = "attribute vec3 aPos; uniform mat4 uVP; void main() { gl_Position = uVP * vec4(aPos, 1.0); }",
      fs = "precision mediump float; void main() { gl_FragColor = vec4(1.0, 0.94, 0.42, 0.95); }",
    )
    linePosLoc = GLES20.glGetAttribLocation(lineProgram, "aPos")
    lineVpLoc = GLES20.glGetUniformLocation(lineProgram, "uVP")

    cloudProgram = buildProgram(
      vs = """
        attribute vec3 aPos;
        attribute float aShade;
        uniform mat4 uVP;
        uniform vec3 uOffset;
        varying float vShade;
        varying float vDist;
        void main() {
          vec4 p = uVP * vec4(aPos + uOffset, 1.0);
          gl_Position = p;
          vShade = aShade;
          vDist = p.w;
        }
      """.trimIndent(),
      fs = """
        precision mediump float;
        varying float vShade;
        varying float vDist;
        void main() {
          float fog = clamp((vDist - 40.0) / 40.0, 0.0, 1.0);
          vec3 sky = vec3(0.49, 0.74, 0.96);
          vec3 col = mix(vec3(vShade, min(1.0, vShade + 0.01), 1.0), sky, fog);
          gl_FragColor = vec4(col, 0.88 * (1.0 - fog * 0.45));
        }
      """.trimIndent(),
    )
    cloudPosLoc = GLES20.glGetAttribLocation(cloudProgram, "aPos")
    cloudShadeLoc = GLES20.glGetAttribLocation(cloudProgram, "aShade")
    cloudVpLoc = GLES20.glGetUniformLocation(cloudProgram, "uVP")
    cloudOffsetLoc = GLES20.glGetUniformLocation(cloudProgram, "uOffset")
    buildCloudVbo()

    atlasTexId = uploadAtlasTexture()
    lastTimeNs = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    GLES20.glViewport(0, 0, width, height.coerceAtLeast(1))
    val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    Matrix.perspectiveM(projMatrix, 0, 68f, aspect, 0.12f, 90f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val frameStartNs = System.nanoTime()
    val dt = ((frameStartNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastTimeNs = frameStartNs

    cloudDrift = (cloudDrift + dt * 0.55f) % 96f
    val isTitle = world.isTitleCamera
    if (isTitle) {
      titleAngle += dt * 0.16f
    } else {
      world.stepPhysics(dt)
    }

    val chunkBudget = maxChunksPerFrame
    // Stream new chunks & clean up distant GPU VBOs
    val removed = world.streamChunksAroundPlayer(maxPerTick = chunkBudget)
    for (cc in removed) {
      gpuMeshes.remove(cc)?.let { mesh ->
        deleteVbo(mesh.opaqueVbo)
        deleteVbo(mesh.transVbo)
      }
    }

    // Rebuild dirty chunk meshes within budget (nearest player first!)
    rebuildDirtyChunks(maxPerFrame = chunkBudget)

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
      val centerZ = world.playerZ - 5.0f
      val radius = 14.0f
      eyeX = centerX + cos(titleAngle.toDouble()).toFloat() * radius
      eyeY = 12.2f
      eyeZ = centerZ + sin(titleAngle.toDouble()).toFloat() * radius
      lookX = centerX
      lookY = 6.8f
      lookZ = centerZ
      hit = null
    } else {
      eyeX = world.playerX
      eyeY = world.playerY + VoxelWorld.EYE_HEIGHT
      eyeZ = world.playerZ
      val fwd = world.forwardVec()
      lookX = eyeX + fwd[0]
      lookY = eyeY + fwd[1]
      lookZ = eyeZ + fwd[2]
      hit = world.raycast()
    }

    Matrix.setLookAtM(
      viewMatrix, 0,
      eyeX, eyeY, eyeZ,
      lookX, lookY, lookZ,
      0f, 1f, 0f,
    )
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    GLES20.glUseProgram(program)
    GLES20.glUniformMatrix4fv(uVpLoc, 1, false, vpMatrix, 0)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
    GLES20.glUniform1i(uTexLoc, 0)

    GLES20.glEnableVertexAttribArray(aPosLoc)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glEnableVertexAttribArray(aShadeLoc)

    // Pass 1: Opaque chunks
    GLES20.glDepthMask(true)
    for (mesh in gpuMeshes.values) {
      if (mesh.opaqueCount > 0) drawVbo(mesh.opaqueVbo, mesh.opaqueCount)
    }

    // Pass 2: Floating flat white voxel clouds
    drawClouds(eyeX, eyeZ)

    // Pass 3: Translucent water & glass
    GLES20.glUseProgram(program)
    GLES20.glUniformMatrix4fv(uVpLoc, 1, false, vpMatrix, 0)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTexId)
    GLES20.glUniform1i(uTexLoc, 0)
    GLES20.glEnableVertexAttribArray(aPosLoc)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glEnableVertexAttribArray(aShadeLoc)
    GLES20.glDepthMask(false)
    for (mesh in gpuMeshes.values) {
      if (mesh.transCount > 0) drawVbo(mesh.transVbo, mesh.transCount)
    }
    GLES20.glDepthMask(true)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

    if (hit != null) drawHighlightBox(hit)

    // Monotonic FPS cap to keep emulator/phone cool and stutter-free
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

  private fun drawVbo(vboId: Int, vertexCount: Int) {
    val stride = 6 * 4
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
    GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, stride, 12)
    GLES20.glVertexAttribPointer(aShadeLoc, 1, GLES20.GL_FLOAT, false, stride, 20)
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

  private fun buildChunkVbo(chunk: VoxelChunk) {
    opqBuilder.clear()
    trnBuilder.clear()
    val cols = 16f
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
          val yTop = if (b == BlockType.WATER) 0.85f else 1.0f

          for (f in faces) {
            val nb = world.getBlock(wx + f.dx, y + f.dy, wz + f.dz)
            if (!b.isTranslucent && nb.isOpaque) continue
            if (b.isTranslucent && (nb == b || nb.isOpaque)) continue

            val slot = f.slotPicker(b)
            val u0 = (slot + 0.01f) / cols
            val u1 = (slot + 0.99f) / cols
            for (i in triOrder) {
              val v = f.verts[i]
              dst.addVertex(
                wx + v[0],
                y + v[1] * yTop,
                wz + v[2],
                if (uvs[i][0] == 0f) u0 else u1,
                uvs[i][1],
                f.shade,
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
    gpu.opaqueCount = opqBuilder.size / 6
    gpu.transVbo = uploadBuilder(gpu.transVbo, trnBuilder)
    gpu.transCount = trnBuilder.size / 6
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
    // Classic flat white Bedrock-style voxel cloud slabs floating overhead
    val boxes = arrayOf(
      floatArrayOf(-38f, 22.0f, -34f, 10f, 1.0f, 6f),
      floatArrayOf(-32f, 22.0f, -30f, 8f, 1.0f, 5f),
      floatArrayOf(-14f, 22.5f, -22f, 12f, 1.0f, 6f),
      floatArrayOf(-10f, 22.5f, -18f, 7f, 1.0f, 5f),
      floatArrayOf(12f, 22.0f, -32f, 11f, 1.0f, 7f),
      floatArrayOf(28f, 22.4f, -14f, 10f, 1.0f, 5f),
      floatArrayOf(-26f, 22.2f, -4f, 9f, 1.0f, 6f),
      floatArrayOf(-2f, 22.6f, 0f, 12f, 1.0f, 7f),
      floatArrayOf(4f, 22.6f, 5f, 8f, 1.0f, 5f),
      floatArrayOf(22f, 22.0f, 12f, 11f, 1.0f, 6f),
      floatArrayOf(-34f, 22.3f, 18f, 12f, 1.0f, 6f),
      floatArrayOf(-10f, 22.1f, 24f, 9f, 1.0f, 5f),
      floatArrayOf(10f, 22.4f, 28f, 11f, 1.0f, 7f),
      floatArrayOf(30f, 22.2f, 26f, 8f, 1.0f, 5f),
    )
    // 14 boxes * 6 faces * 6 verts * 4 floats (x, y, z, shade)
    val verts = FloatArray(boxes.size * 36 * 4)
    var p = 0
    fun pushTri(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, shade: Float) {
      verts[p++] = x0; verts[p++] = y0; verts[p++] = z0; verts[p++] = shade
      verts[p++] = x1; verts[p++] = y1; verts[p++] = z1; verts[p++] = shade
      verts[p++] = x2; verts[p++] = y2; verts[p++] = z2; verts[p++] = shade
    }
    fun pushQuad(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float, shade: Float) {
      pushTri(ax, ay, az, bx, by, bz, cx, cy, cz, shade)
      pushTri(ax, ay, az, cx, cy, cz, dx, dy, dz, shade)
    }
    for (b in boxes) {
      val x0 = b[0]; val y0 = b[1]; val z0 = b[2]
      val x1 = x0 + b[3]; val y1 = y0 + b[4]; val z1 = z0 + b[5]
      // Top (+Y)
      pushQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 1.00f)
      // Bottom (-Y)
      pushQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.87f)
      // +X
      pushQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0.94f)
      // -X
      pushQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0.92f)
      // +Z
      pushQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0.95f)
      // -Z
      pushQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0.90f)
    }
    cloudVertexCount = p / 4
    val bb = ByteBuffer.allocateDirect(p * 4).order(ByteOrder.nativeOrder())
    bb.asFloatBuffer().put(verts, 0, p)
    bb.position(0)
    GLES20.glGenBuffers(1, vboTmp, 0)
    cloudVbo = vboTmp[0]
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, cloudVbo)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, p * 4, bb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  private fun drawClouds(centerX: Float, centerZ: Float) {
    if (cloudVbo == 0 || cloudVertexCount == 0) return
    val baseX = (kotlin.math.floor(centerX / 96.0) * 96.0).toFloat() + 8f + (cloudDrift - 48f) * 0.65f
    val baseZ = (kotlin.math.floor(centerZ / 96.0) * 96.0).toFloat() + 8f
    GLES20.glUseProgram(cloudProgram)
    GLES20.glUniformMatrix4fv(cloudVpLoc, 1, false, vpMatrix, 0)
    GLES20.glUniform3f(cloudOffsetLoc, baseX, 0f, baseZ)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, cloudVbo)
    GLES20.glEnableVertexAttribArray(cloudPosLoc)
    GLES20.glEnableVertexAttribArray(cloudShadeLoc)
    GLES20.glVertexAttribPointer(cloudPosLoc, 3, GLES20.GL_FLOAT, false, 16, 0)
    GLES20.glVertexAttribPointer(cloudShadeLoc, 1, GLES20.GL_FLOAT, false, 16, 12)
    GLES20.glDepthMask(false)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, cloudVertexCount)
    GLES20.glDepthMask(true)
    GLES20.glDisableVertexAttribArray(cloudShadeLoc)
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
    return s - kotlin.math.floor(s)
  }

  private fun uploadAtlasTexture(): Int {
    val tile = 16
    val cols = 16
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

    fillNoise(0, Color.parseColor("#58AD45"), Color.parseColor("#6CC756"), Color.parseColor("#448C34"), 1)
    fillNoise(1, Color.parseColor("#7E5532"), Color.parseColor("#94663F"), Color.parseColor("#664226"), 2)
    for (x in 0 until tile) {
      val drop = 3 + ((x * 5 + 2) % 3)
      paint.color = if (x % 2 == 0) Color.parseColor("#5CB848") else Color.parseColor("#4FA13D")
      canvas.drawRect((tile + x).toFloat(), 0f, (tile + x + 1).toFloat(), drop.toFloat(), paint)
    }
    fillNoise(2, Color.parseColor("#805633"), Color.parseColor("#966740"), Color.parseColor("#694427"), 3)
    fillNoise(3, Color.parseColor("#888F94"), Color.parseColor("#9FA6AB"), Color.parseColor("#6E747A"), 4)
    fillNoise(4, Color.parseColor("#6B4728"), Color.parseColor("#7F5633"), Color.parseColor("#52351C"), 5)
    paint.color = Color.parseColor("#472C16")
    for (x in 0 until tile step 4) {
      canvas.drawRect((4 * tile + x).toFloat(), 0f, (4 * tile + x + 1).toFloat(), tile.toFloat(), paint)
    }
    fillNoise(5, Color.parseColor("#9D7448"), Color.parseColor("#B58A59"), Color.parseColor("#75532F"), 6)
    paint.color = Color.parseColor("#6B4728")
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRect(5 * tile + 2.5f, 2.5f, 5 * tile + 13.5f, 13.5f, paint)
    canvas.drawRect(5 * tile + 5.5f, 5.5f, 5 * tile + 10.5f, 10.5f, paint)
    fillNoise(6, Color.parseColor("#398A37"), Color.parseColor("#4FB04B"), Color.parseColor("#266325"), 7)
    fillNoise(7, Color.parseColor("#DFD08C"), Color.parseColor("#EEE2A6"), Color.parseColor("#C9B66F"), 8)
    fillNoise(8, Color.parseColor("#B54F3A"), Color.parseColor("#CC6048"), Color.parseColor("#8E3B2A"), 9)
    paint.style = Paint.Style.FILL
    paint.color = Color.parseColor("#D8D0C5")
    for (y in 0 until tile step 4) {
      canvas.drawRect((8 * tile).toFloat(), y.toFloat(), (9 * tile).toFloat(), (y + 1).toFloat(), paint)
    }
    for (row in 0 until 4) {
      val off = (row % 2) * 4
      canvas.drawRect((8 * tile + off).toFloat(), (row * 4).toFloat(), (8 * tile + off + 1).toFloat(), (row * 4 + 4).toFloat(), paint)
      canvas.drawRect((8 * tile + off + 8).toFloat(), (row * 4).toFloat(), (8 * tile + off + 9).toFloat(), (row * 4 + 4).toFloat(), paint)
    }
    fillNoise(9, Color.parseColor("#C39758"), Color.parseColor("#D6AC6D"), Color.parseColor("#A67D44"), 10)
    paint.color = Color.parseColor("#8B6633")
    for (y in 0 until tile step 4) {
      canvas.drawRect((9 * tile).toFloat(), y.toFloat(), (10 * tile).toFloat(), (y + 1).toFloat(), paint)
    }
    paint.color = Color.argb(110, 135, 212, 250)
    canvas.drawRect((10 * tile).toFloat(), 0f, (11 * tile).toFloat(), tile.toFloat(), paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1.5f
    paint.color = Color.argb(235, 235, 248, 255)
    canvas.drawRect(10 * tile + 0.75f, 0.75f, 11 * tile - 0.75f, tile - 0.75f, paint)
    paint.style = Paint.Style.FILL
    paint.color = Color.argb(175, 255, 255, 255)
    canvas.drawRect((10 * tile + 3).toFloat(), 3f, (10 * tile + 7).toFloat(), 5f, paint)
    canvas.drawRect((10 * tile + 3).toFloat(), 5f, (10 * tile + 5).toFloat(), 7f, paint)
    fillNoise(11, Color.parseColor("#F4C038"), Color.parseColor("#FFE066"), Color.parseColor("#D6971C"), 11)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    paint.color = Color.parseColor("#FFEC9E")
    canvas.drawRect(11 * tile + 1.5f, 1.5f, 11 * tile + 14.5f, 14.5f, paint)
    fillNoise(12, Color.argb(175, 42, 138, 220), Color.argb(190, 110, 194, 250), Color.argb(190, 28, 108, 186), 12)

    // Slot 13: Birch bark side (crisp off-white bark with dark horizontal dashes)
    fillNoise(13, Color.parseColor("#E8E6DF"), Color.parseColor("#F5F3EE"), Color.parseColor("#D4D1C7"), 13)
    paint.style = Paint.Style.FILL
    paint.color = Color.parseColor("#2E2D29")
    canvas.drawRect((13 * tile + 2).toFloat(), 3f, (13 * tile + 7).toFloat(), 5f, paint)
    canvas.drawRect((13 * tile + 10).toFloat(), 6f, (13 * tile + 15).toFloat(), 7f, paint)
    canvas.drawRect((13 * tile + 1).toFloat(), 10f, (13 * tile + 5).toFloat(), 12f, paint)
    canvas.drawRect((13 * tile + 8).toFloat(), 12f, (13 * tile + 13).toFloat(), 14f, paint)
    paint.color = Color.parseColor("#635F56")
    canvas.drawRect((13 * tile + 9).toFloat(), 2f, (13 * tile + 12).toFloat(), 3f, paint)
    canvas.drawRect((13 * tile + 4).toFloat(), 8f, (13 * tile + 8).toFloat(), 9f, paint)

    // Slot 14: Birch log top/bottom (pale rings with thin white bark border)
    fillNoise(14, Color.parseColor("#D7C7A3"), Color.parseColor("#E5D8BA"), Color.parseColor("#C1AE85"), 14)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    paint.color = Color.parseColor("#E8E6DF")
    canvas.drawRect(14 * tile + 0.5f, 0.5f, 14 * tile + 15.5f, 15.5f, paint)
    paint.color = Color.parseColor("#A58F65")
    canvas.drawRect(14 * tile + 4.5f, 4.5f, 14 * tile + 11.5f, 11.5f, paint)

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
