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
 * Bounded procedural PCM sound effects synthesizer for Balap Oli.
 * Caps concurrent AudioTracks to keep frame rate silky smooth on mobile devices.
 */
class SoundEffects(
  private val isEnabledProvider: () -> Boolean,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22050
  private val concurrencyLimiter = Semaphore(2)

  fun play(event: GameSoundEvent) {
    if (!isEnabledProvider()) return
    if (!concurrencyLimiter.tryAcquire()) return

    scope.launch {
      try {
        val pcm = when (event) {
          GameSoundEvent.COIN -> synthTwoTone(freqA = 987.77, freqB = 1318.51, durationMs = 85, volume = 0.16f)
          GameSoundEvent.OIL_SPRAY -> synthSweep(freqStart = 360.0, freqEnd = 220.0, durationMs = 65, volume = 0.12f, noiseMix = 0.55f)
          GameSoundEvent.RIVAL_SLIP -> synthSweep(freqStart = 920.0, freqEnd = 240.0, durationMs = 175, volume = 0.22f, noiseMix = 0.12f)
          GameSoundEvent.BUMP -> synthSweep(freqStart = 180.0, freqEnd = 68.0, durationMs = 140, volume = 0.26f, noiseMix = 0.35f)
          GameSoundEvent.FINISH -> synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), stepMs = 80, volume = 0.20f)
          GameSoundEvent.UPGRADE -> synthArpeggio(listOf(659.25, 880.0, 1174.66), stepMs = 60, volume = 0.18f)
          GameSoundEvent.UI_TAP -> synthSweep(freqStart = 600.0, freqEnd = 780.0, durationMs = 42, volume = 0.10f, noiseMix = 0f)
        }
        playBuffer(pcm)
      } catch (_: Throwable) {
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
      val env = exp(-4.0 * t)
      val noise = if (noiseMix > 0f) (Random.nextDouble() * 2.0 - 1.0) else 0.0
      val mixed = sin(phase) * (1.0 - noiseMix) + noise * noiseMix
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
      val env = exp(-3.2 * t)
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
        val env = (1.0 - localT * 0.45) * exp(-1.7 * localT)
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
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
      } catch (_: Throwable) {
      }
      try {
        track.release()
      } catch (_: Throwable) {
      }
    }
  }
}
