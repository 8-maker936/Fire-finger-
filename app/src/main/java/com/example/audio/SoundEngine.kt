package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SoundEngine {
  @Volatile var enabled: Boolean = true

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22050

  private val laserPcm by lazy { synthSweep(startFreq = 880f, endFreq = 260f, durationMs = 70, gain = 0.16f) }
  private val arcPcm by lazy { synthSweep(startFreq = 1320f, endFreq = 640f, durationMs = 90, gain = 0.14f) }
  private val hitPcm by lazy { synthExplosion(durationMs = 110, gain = 0.22f) }
  private val bossDownPcm by lazy { synthExplosion(durationMs = 340, gain = 0.34f) }
  private val shardPcm by lazy { synthSweep(startFreq = 740f, endFreq = 1380f, durationMs = 65, gain = 0.14f) }
  private val empPcm by lazy { synthSweep(startFreq = 420f, endFreq = 90f, durationMs = 320, gain = 0.32f) }
  private val levelUpPcm by lazy { synthChord(freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), durationMs = 260, gain = 0.22f) }

  private var lastShotMs = 0L
  private var lastShardMs = 0L

  fun playLaser() {
    val now = System.currentTimeMillis()
    if (!enabled || now - lastShotMs < 75L) return
    lastShotMs = now
    playAsync(laserPcm)
  }

  fun playArc() {
    val now = System.currentTimeMillis()
    if (!enabled || now - lastShotMs < 95L) return
    lastShotMs = now
    playAsync(arcPcm)
  }

  fun playHit() {
    if (!enabled) return
    playAsync(hitPcm)
  }

  fun playBossExplosion() {
    if (!enabled) return
    playAsync(bossDownPcm)
  }

  fun playShard() {
    val now = System.currentTimeMillis()
    if (!enabled || now - lastShardMs < 55L) return
    lastShardMs = now
    playAsync(shardPcm)
  }

  fun playEmp() {
    if (!enabled) return
    playAsync(empPcm)
  }

  fun playLevelUp() {
    if (!enabled) return
    playAsync(levelUpPcm)
  }

  private fun playAsync(pcm: ShortArray) {
    scope.launch {
      try {
        val byteLen = pcm.size * 2
        val track =
          AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setBufferSizeInBytes(byteLen)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        kotlinx.coroutines.delay((pcm.size * 1000L / sampleRate) + 40L)
        track.stop()
        track.release()
      } catch (_: Throwable) {
        // Ignore gracefully if audio device is unavailable
      }
    }
  }

  private fun synthSweep(startFreq: Float, endFreq: Float, durationMs: Int, gain: Float): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / sampleRate
      val env = (1f - t) * (1f - t)
      val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthExplosion(durationMs: Int, gain: Float): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var seed = 0x1234567
    for (i in 0 until count) {
      seed = seed * 1664525 + 1013904223
      val noise = ((seed ushr 16) and 0xFFFF) / 32768f - 1f
      val t = i.toFloat() / count
      val env = exp((-4.5f * t).toDouble()).toFloat()
      val sample = (noise * env * gain * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthChord(freqs: FloatArray, durationMs: Int, gain: Float): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val env = (1f - t)
      var mix = 0.0
      for (f in freqs) {
        mix += sin(2.0 * PI * f * i / sampleRate)
      }
      mix /= freqs.size
      val sample = (mix * env * gain * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }
}
