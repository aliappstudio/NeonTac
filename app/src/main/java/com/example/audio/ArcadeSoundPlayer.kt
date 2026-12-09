package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ArcadeSoundPlayer {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private const val SAMPLE_RATE = 22050

  fun playTap(enabled: Boolean) {
    if (!enabled) return
    scope.launch { playSweep(480.0, 860.0, 75, 0.28) }
  }

  fun playWin(enabled: Boolean) {
    if (!enabled) return
    scope.launch {
      val notes = listOf(523.25, 659.25, 783.99, 1046.5)
      notes.forEachIndexed { idx, freq ->
        launch {
          delay(idx * 90L)
          playSweep(freq, freq * 1.01, 200, 0.25)
        }
      }
    }
  }

  fun playDraw(enabled: Boolean) {
    if (!enabled) return
    scope.launch {
      playSweep(440.0, 392.0, 150, 0.22)
      delay(140L)
      playSweep(392.0, 349.23, 210, 0.20)
    }
  }

  fun playChat(enabled: Boolean) {
    if (!enabled) return
    scope.launch { playSweep(880.0, 1174.66, 90, 0.18) }
  }

  fun playTick(enabled: Boolean) {
    if (!enabled) return
    scope.launch { playSweep(680.0, 620.0, 45, 0.12) }
  }

  private fun playSweep(startFreq: Double, endFreq: Double, durationMs: Int, gain: Double) {
    val numSamples = (SAMPLE_RATE * durationMs / 1000.0).toInt().coerceAtLeast(1)
    val pcm = ShortArray(numSamples)
    var phase = 0.0
    for (i in 0 until numSamples) {
      val t = i.toDouble() / numSamples
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / SAMPLE_RATE
      val envelope = (1.0 - t) * exp(-2.2 * t)
      val sample = sin(phase) * envelope * gain
      pcm[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }

    var track: AudioTrack? = null
    try {
      val minBuf = AudioTrack.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
      )
      val bufSize = maxOf(minBuf, pcm.size * 2)
      track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(bufSize)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
      track.write(pcm, 0, pcm.size)
      track.play()
      Thread.sleep(durationMs.toLong() + 30L)
    } catch (_: Throwable) {
    } finally {
      try {
        track?.stop()
        track?.release()
      } catch (_: Throwable) {
      }
    }
  }

  fun vibrateTap(context: Context, enabled: Boolean) {
    if (!enabled) return
    vibratePattern(context, longArrayOf(0, 18))
  }

  fun vibrateWin(context: Context, enabled: Boolean) {
    if (!enabled) return
    vibratePattern(context, longArrayOf(0, 40, 30, 60))
  }

  @Suppress("DEPRECATION")
  private fun vibratePattern(context: Context, timings: LongArray) {
    try {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      } ?: return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
      } else {
        vibrator.vibrate(timings, -1)
      }
    } catch (_: Throwable) {
    }
  }
}
