package com.example.media

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import com.example.data.model.BookEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudiobookState(
    val activeBook: BookEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val sleepTimerMinutesSelected: Int? = null,
    val sleepRemainingSeconds: Long = 0L,
    val error: String? = null
)

class AudiobookController(
    private val onPersistProgress: (bookId: Long, positionMs: Long, durationMs: Long) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var lastPersistAt = 0L

    private val _state = MutableStateFlow(AudiobookState())
    val state: StateFlow<AudiobookState> = _state.asStateFlow()

    fun loadAndPlay(book: BookEntity, initialSpeed: Float = _state.value.speed, autoPlay: Boolean = true) {
        val current = _state.value.activeBook
        if (current?.id == book.id && mediaPlayer != null) {
            if (autoPlay && !_state.value.isPlaying) resume()
            return
        }

        persistCurrentPosition()
        releasePlayer()

        val file = File(book.filePath)
        if (!file.exists()) {
            _state.update { it.copy(activeBook = book, isPlaying = false, error = "No se encontró el archivo de audio local.") }
            return
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _state.update { s -> s.copy(isPlaying = false, positionMs = s.durationMs) }
                    persistCurrentPosition(force = true)
                    stopProgressTicker()
                }
                prepare()
            }
            val duration = mp.duration.toLong().coerceAtLeast(book.audioDurationMs)
            val resumeMs = book.audioPositionMs.coerceIn(0L, (duration - 500L).coerceAtLeast(0L))
            if (resumeMs > 0L) mp.seekTo(resumeMs.toInt())
            applySpeedToPlayer(mp, initialSpeed)

            mediaPlayer = mp
            _state.update {
                it.copy(
                    activeBook = book,
                    isPlaying = autoPlay,
                    positionMs = resumeMs,
                    durationMs = duration,
                    speed = initialSpeed,
                    error = null
                )
            }
            if (autoPlay) {
                mp.start()
                startProgressTicker()
            }
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    activeBook = book,
                    isPlaying = false,
                    error = "Error al reproducir el archivo: ${e.localizedMessage ?: "formato no compatible"}"
                )
            }
        }
    }

    fun togglePlayPause() {
        if (mediaPlayer == null) {
            _state.value.activeBook?.let { loadAndPlay(it, _state.value.speed, true) }
            return
        }
        if (_state.value.isPlaying) pause() else resume()
    }

    fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        } catch (_: Exception) { }
        _state.update { it.copy(isPlaying = false) }
        stopProgressTicker()
        persistCurrentPosition(force = true)
    }

    fun resume() {
        try {
            mediaPlayer?.start()
            _state.update { it.copy(isPlaying = true, error = null) }
            startProgressTicker()
        } catch (e: Exception) {
            _state.update { it.copy(error = e.localizedMessage) }
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        try {
            mp.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
            persistCurrentPosition(force = true)
        } catch (_: Exception) { }
    }

    fun skipBy(deltaMs: Long) = seekTo(_state.value.positionMs + deltaMs)

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        mediaPlayer?.let { applySpeedToPlayer(it, clamped) }
        _state.update { it.copy(speed = clamped) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesSelected = null, sleepRemainingSeconds = 0L) }
            return
        }
        val totalSec = minutes * 60L
        _state.update { it.copy(sleepTimerMinutesSelected = minutes, sleepRemainingSeconds = totalSec) }
        sleepJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            if (remaining <= 0L) {
                pause()
                _state.update { it.copy(sleepTimerMinutesSelected = null, sleepRemainingSeconds = 0L) }
            }
        }
    }

    private fun applySpeedToPlayer(mp: MediaPlayer, speed: Float) {
        try {
            val wasPlaying = mp.isPlaying
            val params = PlaybackParams().setSpeed(speed)
            mp.playbackParams = params
            if (!wasPlaying && mp.isPlaying) mp.pause()
        } catch (_: Exception) { }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    val pos = try { mp.currentPosition.toLong() } catch (_: Exception) { _state.value.positionMs }
                    _state.update { it.copy(positionMs = pos) }
                    val now = System.currentTimeMillis()
                    if (now - lastPersistAt > 5000L) {
                        persistCurrentPosition()
                        lastPersistAt = now
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistCurrentPosition(force: Boolean = false) {
        val s = _state.value
        val book = s.activeBook ?: return
        if (force || s.positionMs > 0L) {
            onPersistProgress(book.id, s.positionMs, s.durationMs)
        }
    }

    private fun releasePlayer() {
        stopProgressTicker()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) { }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) { }
        mediaPlayer = null
    }

    fun release() {
        persistCurrentPosition(force = true)
        sleepJob?.cancel()
        releasePlayer()
    }
}
