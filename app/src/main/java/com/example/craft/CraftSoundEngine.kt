package com.example.craft

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-asset procedural sound engine for Pocket Craft 3D.
 * Synthesizes crisp crunch, thud, jump, and TNT boom PCM samples on a background thread.
 */
class CraftSoundEngine {
  @Volatile var enabled: Boolean = true
  private val executor = Executors.newSingleThreadExecutor()
  private val sampleRate = 16_000

  private val breakPcm = synthBreak()
  private val placePcm = synthPlace()
  private val jumpPcm = synthJump()
  private val boomPcm = synthBoom()
  private val popPcm = synthPop()

  fun playBreak() = play(breakPcm)
  fun playPlace() = play(placePcm)
  fun playJump() = play(jumpPcm)
  fun playBoom() = play(boomPcm)
  fun playPop() = play(popPcm)

  private fun play(samples: ShortArray) {
    if (!enabled) return
    executor.execute {
      try {
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L) / sampleRate + 60L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
      } catch (_: Exception) {
      }
    }
  }

  fun release() {
    try {
      executor.shutdownNow()
    } catch (_: Exception) {
    }
  }

  private fun synthBreak(): ShortArray {
    val len = (sampleRate * 0.11).toInt()
    val rng = Random(11)
    return ShortArray(len) { i ->
      val t = i.toFloat() / sampleRate
      val env = exp(-t * 28f)
      val noise = (rng.nextFloat() * 2f - 1f) * 0.72f
      val crunch = sin(2.0 * PI * 190.0 * t).toFloat() * 0.28f
      ((noise + crunch) * env * 14000f).toInt().coerceIn(-32767, 32767).toShort()
    }
  }

  private fun synthPlace(): ShortArray {
    val len = (sampleRate * 0.085).toInt()
    return ShortArray(len) { i ->
      val t = i.toFloat() / sampleRate
      val env = exp(-t * 36f)
      val freq = 260f - 95f * (i.toFloat() / len)
      val wave = sin(2.0 * PI * freq * t).toFloat()
      (wave * env * 13000f).toInt().coerceIn(-32767, 32767).toShort()
    }
  }

  private fun synthJump(): ShortArray {
    val len = (sampleRate * 0.095).toInt()
    return ShortArray(len) { i ->
      val t = i.toFloat() / sampleRate
      val env = exp(-t * 22f)
      val freq = 220f + 220f * (i.toFloat() / len)
      val wave = sin(2.0 * PI * freq * t).toFloat()
      (wave * env * 7500f).toInt().coerceIn(-32767, 32767).toShort()
    }
  }

  private fun synthBoom(): ShortArray {
    val len = (sampleRate * 0.58).toInt()
    val rng = Random(99)
    return ShortArray(len) { i ->
      val t = i.toFloat() / sampleRate
      val env = exp(-t * 4.8f)
      val rumble = sin(2.0 * PI * (72.0 - 30.0 * (i.toFloat() / len)) * t).toFloat() * 0.55f
      val blast = (rng.nextFloat() * 2f - 1f) * 0.65f * exp(-t * 6.5f)
      ((rumble + blast) * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
    }
  }

  private fun synthPop(): ShortArray {
    val len = (sampleRate * 0.05).toInt()
    return ShortArray(len) { i ->
      val t = i.toFloat() / sampleRate
      val env = exp(-t * 50f)
      val wave = sin(2.0 * PI * 540.0 * t).toFloat()
      (wave * env * 6500f).toInt().coerceIn(-32767, 32767).toShort()
    }
  }
}
