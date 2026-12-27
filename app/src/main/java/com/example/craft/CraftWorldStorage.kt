package com.example.craft

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

object CraftWorldStorage {
  private const val FILE_NAME = "craft_world_save_v2.dat"
  private const val MAGIC = 0x50433344 // "PC3D"
  private const val VERSION = 2

  private fun saveFile(context: Context): File = File(context.filesDir, FILE_NAME)

  fun hasSave(context: Context): Boolean = saveFile(context).exists() && saveFile(context).length() > 16

  fun save(context: Context, world: VoxelWorld): Boolean {
    return try {
      val data = world.exportSaveData()
      val tmp = File(context.filesDir, "$FILE_NAME.tmp")
      DataOutputStream(BufferedOutputStream(tmp.outputStream())).use { out ->
        out.writeInt(MAGIC)
        out.writeInt(VERSION)
        out.writeInt(data.seed)
        out.writeFloat(data.playerX)
        out.writeFloat(data.playerY)
        out.writeFloat(data.playerZ)
        out.writeFloat(data.yaw)
        out.writeFloat(data.pitch)
        out.writeFloat(data.timeOfDay)
        out.writeInt(data.brokenCount)
        out.writeInt(data.placedCount)
        out.writeInt(data.edits.size)
        for ((packedPos, blockId) in data.edits) {
          out.writeLong(packedPos)
          out.writeByte(blockId.toInt())
        }
      }
      val target = saveFile(context)
      if (target.exists()) target.delete()
      tmp.renameTo(target)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun load(context: Context): CraftWorldSaveData? {
    val file = saveFile(context)
    if (!file.exists()) return null
    return try {
      DataInputStream(BufferedInputStream(file.inputStream())).use { inp ->
        val magic = inp.readInt()
        val version = inp.readInt()
        if (magic != MAGIC || version != VERSION) return null
        val seed = inp.readInt()
        val px = inp.readFloat()
        val py = inp.readFloat()
        val pz = inp.readFloat()
        val yaw = inp.readFloat()
        val pitch = inp.readFloat()
        val timeOfDay = inp.readFloat()
        val broken = inp.readInt()
        val placed = inp.readInt()
        val count = inp.readInt().coerceIn(0, 200_000)
        val edits = HashMap<Long, Byte>(count)
        repeat(count) {
          val pos = inp.readLong()
          val id = inp.readByte()
          edits[pos] = id
        }
        CraftWorldSaveData(
          seed = seed,
          playerX = px,
          playerY = py,
          playerZ = pz,
          yaw = yaw,
          pitch = pitch,
          timeOfDay = timeOfDay,
          brokenCount = broken,
          placedCount = placed,
          edits = edits,
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  fun delete(context: Context) {
    try {
      saveFile(context).delete()
    } catch (_: Exception) {
    }
  }
}
