package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates and plays a soft, subtle paper page-turn rustle sound completely offline
 * using a short static PCM AudioTrack buffer. Zero external assets or background threads.
 */
object PaperSoundPlayer {

    private const val SAMPLE_RATE = 22050
    private val pcmBytes: ByteArray by lazy { synthesizePaperRustle() }

    private fun synthesizePaperRustle(): ByteArray {
        val durationSec = 0.16
        val count = (SAMPLE_RATE * durationSec).toInt()
        val shorts = ShortArray(count)
        val rng = Random(42)
        var prev = 0.0
        var prev2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val norm = i.toDouble() / count
            // Gentle attack, soft brushed paper decay
            val env = sin(PI * norm.coerceIn(0.0, 1.0)) * exp(-3.5 * (norm - 0.32).coerceAtLeast(0.0))
            // Soft band-passed noise resembling cotton paper turning
            val white = rng.nextDouble(-1.0, 1.0)
            val low = 0.72 * prev + 0.28 * white
            val band = low - prev2 * 0.65
            prev2 = prev
            prev = low
            val sample = (band * env * 0.22 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            shorts[i] = sample.toShort()
        }
        val bytes = ByteArray(shorts.size * 2)
        for (i in shorts.indices) {
            bytes[i * 2] = (shorts[i].toInt() and 0xFF).toByte()
            bytes[i * 2 + 1] = ((shorts[i].toInt() shr 8) and 0xFF).toByte()
        }
        return bytes
    }

    fun play() {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcmBytes.size)
                .build()
            track.write(pcmBytes, 0, pcmBytes.size)
            track.setNotificationMarkerPosition(pcmBytes.size / 2)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try { t?.release() } catch (_: Exception) { }
                }
                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        } catch (_: Exception) { }
    }
}
