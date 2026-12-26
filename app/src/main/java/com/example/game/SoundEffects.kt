package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.Semaphore
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural PCM sound effects generator with bounded concurrency
 * so rapid combos never exhaust Android AudioTrack slots or cause frame stutter.
 */
class SoundEffects(
  private val isEnabledProvider: () -> Boolean,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22050
  private val concurrencyLimiter = Semaphore(2)

  fun play(event: GameSoundEvent) {
    if (!isEnabledProvider()) return
    // Drop excess overlapping sounds immediately rather than exhausting native audio tracks
    if (!concurrencyLimiter.tryAcquire()) return

    scope.launch {
      try {
        val pcm = when (event) {
          GameSoundEvent.THROW -> synthSweep(freqStart = 1240.0, freqEnd = 340.0, durationMs = 95, volume = 0.24f, noiseMix = 0.22f)
          GameSoundEvent.SLASH -> synthSweep(freqStart = 520.0, freqEnd = 1280.0, durationMs = 75, volume = 0.20f, noiseMix = 0.28f)
          GameSoundEvent.BLINK_DASH -> synthSweep(freqStart = 420.0, freqEnd = 1650.0, durationMs = 85, volume = 0.22f, noiseMix = 0.30f)
          GameSoundEvent.HORN_PICKUP -> synthTwoTone(freqA = 784.0, freqB = 1046.5, durationMs = 120, volume = 0.18f)
          GameSoundEvent.ENEMY_DEFEAT -> synthSweep(freqStart = 320.0, freqEnd = 92.0, durationMs = 135, volume = 0.24f, noiseMix = 0.25f)
          GameSoundEvent.HERO_HURT -> synthSweep(freqStart = 190.0, freqEnd = 70.0, durationMs = 200, volume = 0.30f, noiseMix = 0.35f)
          GameSoundEvent.BOSS_SPAWN -> synthTwoTone(freqA = 130.8, freqB = 98.0, durationMs = 340, volume = 0.28f)
          GameSoundEvent.STAGE_CLEAR -> synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), stepMs = 75, volume = 0.20f)
          GameSoundEvent.GAME_OVER -> synthArpeggio(listOf(392.0, 329.63, 261.63, 196.0), stepMs = 110, volume = 0.20f)
          GameSoundEvent.UI_TAP -> synthSweep(freqStart = 640.0, freqEnd = 820.0, durationMs = 45, volume = 0.12f, noiseMix = 0f)
        }
        playBuffer(pcm)
      } catch (_: Throwable) {
        // Ignore audio errors on headless or constrained devices.
      } finally {
        concurrencyLimiter.release()
      }
    }
  }

  private fun synthSweep(
    freqStart: Double,
    freqEnd: Double,
    durationMs: Int,
    volume: Float,
    noiseMix: Float,
  ): ShortArray {
    val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
    val samples = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = freqStart + (freqEnd - freqStart) * t
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-4.2 * t)
      val tone = sin(phase)
      val noise = if (noiseMix > 0f) (Random.nextDouble() * 2.0 - 1.0) else 0.0
      val mixed = tone * (1.0 - noiseMix) + noise * noiseMix
      samples[i] = (mixed * env * volume * Short.MAX_VALUE)
        .toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
    return samples
  }

  private fun synthTwoTone(freqA: Double, freqB: Double, durationMs: Int, volume: Float): ShortArray {
    val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
    val samples = ShortArray(count)
    val half = count / 2
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = if (i < half) freqA else freqB
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-3.0 * t)
      samples[i] = (sin(phase) * env * volume * Short.MAX_VALUE)
        .toInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
    return samples
  }

  private fun synthArpeggio(freqs: List<Double>, stepMs: Int, volume: Float): ShortArray {
    val stepSamples = ((sampleRate * stepMs) / 1000).coerceAtLeast(1)
    val total = stepSamples * freqs.size
    val samples = ShortArray(total)
    var phase = 0.0
    for (n in freqs.indices) {
      val freq = freqs[n]
      for (i in 0 until stepSamples) {
        val localT = i.toDouble() / stepSamples
        phase += 2.0 * PI * freq / sampleRate
        val env = (1.0 - localT * 0.45) * exp(-1.8 * localT)
        samples[n * stepSamples + i] = (sin(phase) * env * volume * Short.MAX_VALUE)
          .toInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          .toShort()
      }
    }
    return samples
  }

  private fun playBuffer(samples: ShortArray) {
    val byteSize = samples.size * 2
    val attrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_GAME)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
    val format = AudioFormat.Builder()
      .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
      .setSampleRate(sampleRate)
      .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
      .build()
    val minBuffer = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    ).coerceAtLeast(1024)
    val track = AudioTrack.Builder()
      .setAudioAttributes(attrs)
      .setAudioFormat(format)
      .setBufferSizeInBytes(maxOf(byteSize, minBuffer))
      .setTransferMode(AudioTrack.MODE_STATIC)
      .build()
    try {
      if (track.state != AudioTrack.STATE_INITIALIZED) return
      track.write(samples, 0, samples.size)
      track.play()
      Thread.sleep((samples.size * 1000L) / sampleRate + 16L)
    } finally {
      try {
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
          track.stop()
        }
      } catch (_: Throwable) {
      }
      try {
        track.release()
      } catch (_: Throwable) {
      }
    }
  }
}
