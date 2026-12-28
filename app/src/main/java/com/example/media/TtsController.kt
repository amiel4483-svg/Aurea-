package com.example.media

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class TtsState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeParagraphIndex: Int = -1,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val selectedVoiceName: String = "",
    val availableVoices: List<Voice> = emptyList(),
    val error: String? = null
)

class TtsController(context: Context) {
    private var tts: TextToSpeech? = null
    private var paragraphsQueue: List<String> = emptyList()
    private var onChapterFinished: (() -> Unit)? = null
    private var onParagraphChanged: ((Int) -> Unit)? = null

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val esResult = engine.setLanguage(Locale("es", "ES"))
                if (esResult == TextToSpeech.LANG_MISSING_DATA || esResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale("es"))
                }
                val voices = try {
                    engine.voices
                        ?.filter { it.locale.language.equals("es", ignoreCase = true) }
                        ?.sortedBy { it.name }
                        .orEmpty()
                        .ifEmpty { engine.voices?.sortedBy { it.name }?.take(12).orEmpty() }
                } catch (_: Exception) { emptyList() }

                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("para_")?.toIntOrNull() ?: return
                        _state.update { it.copy(isSpeaking = true, activeParagraphIndex = idx) }
                        onParagraphChanged?.invoke(idx)
                    }

                    override fun onDone(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("para_")?.toIntOrNull() ?: return
                        if (!_state.value.isSpeaking) return
                        val next = idx + 1
                        if (next < paragraphsQueue.size) {
                            speakParagraph(next)
                        } else {
                            _state.update { it.copy(isSpeaking = false, activeParagraphIndex = -1) }
                            onChapterFinished?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update { it.copy(isSpeaking = false, error = "Error de síntesis de voz.") }
                    }
                })

                _state.update {
                    it.copy(
                        isReady = true,
                        availableVoices = voices,
                        selectedVoiceName = engine.voice?.name.orEmpty(),
                        error = null
                    )
                }
            } else {
                _state.update { it.copy(isReady = false, error = "Motor TTS no disponible en el dispositivo.") }
            }
        }
    }

    fun startReading(
        paragraphs: List<String>,
        startIndex: Int,
        speed: Float,
        pitch: Float,
        voiceName: String,
        onParagraphChange: (Int) -> Unit,
        onComplete: () -> Unit
    ) {
        if (!_state.value.isReady || paragraphs.isEmpty()) return
        paragraphsQueue = paragraphs
        onParagraphChanged = onParagraphChange
        onChapterFinished = onComplete
        configure(speed, pitch, voiceName)
        speakParagraph(startIndex.coerceIn(0, paragraphs.lastIndex))
    }

    fun configure(speed: Float, pitch: Float, voiceName: String) {
        val engine = tts ?: return
        val s = speed.coerceIn(0.6f, 2.0f)
        val p = pitch.coerceIn(0.7f, 1.5f)
        engine.setSpeechRate(s)
        engine.setPitch(p)
        if (voiceName.isNotBlank()) {
            _state.value.availableVoices.firstOrNull { it.name == voiceName }?.let { v ->
                try { engine.voice = v } catch (_: Exception) { }
            }
        }
        _state.update { it.copy(speed = s, pitch = p, selectedVoiceName = voiceName) }
    }

    fun nextParagraph() {
        val next = (_state.value.activeParagraphIndex + 1).coerceAtMost(paragraphsQueue.lastIndex)
        if (next >= 0 && paragraphsQueue.isNotEmpty()) speakParagraph(next)
    }

    fun previousParagraph() {
        val prev = (_state.value.activeParagraphIndex - 1).coerceAtLeast(0)
        if (paragraphsQueue.isNotEmpty()) speakParagraph(prev)
    }

    fun stop() {
        try { tts?.stop() } catch (_: Exception) { }
        _state.update { it.copy(isSpeaking = false) }
    }

    private fun speakParagraph(index: Int) {
        val engine = tts ?: return
        val text = paragraphsQueue.getOrNull(index) ?: return
        _state.update { it.copy(isSpeaking = true, activeParagraphIndex = index, error = null) }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "para_$index")
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) { }
        tts = null
    }
}
