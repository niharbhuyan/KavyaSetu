package com.example.ui.components

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class AudioReciter(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var isReady = false

    private val prefs = appContext.getSharedPreferences("kavya_audio_mixer_prefs", Context.MODE_PRIVATE)
    private val _speechRate = MutableStateFlow(prefs.getFloat("voice_rate", 0.85f).coerceIn(0.6f, 1.4f))
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _pitch = MutableStateFlow(prefs.getFloat("voice_pitch", 0.95f).coerceIn(0.7f, 1.3f))
    val pitch: StateFlow<Float> = _pitch.asStateFlow()

    private val _sleepTimerMinutesRemaining = MutableStateFlow<Int?>(null)
    val sleepTimerMinutesRemaining: StateFlow<Int?> = _sleepTimerMinutesRemaining.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeWordIndex = MutableStateFlow(-1)
    val activeWordIndex: StateFlow<Int> = _activeWordIndex.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var karaokeFallbackJob: Job? = null
    private var activeWordsList: List<String> = emptyList()
    private var wordRanges: List<IntRange> = emptyList()
    private val timerScope = CoroutineScope(Dispatchers.Main)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setPitch(_pitch.value)
            tts?.setSpeechRate(_speechRate.value)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    _activeWordIndex.value = -1
                    karaokeFallbackJob?.cancel()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _activeWordIndex.value = -1
                    karaokeFallbackJob?.cancel()
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    if (wordRanges.isEmpty()) return
                    val matchedIdx = wordRanges.indexOfFirst { range ->
                        start in range || end in range
                    }
                    if (matchedIdx >= 0) {
                        karaokeFallbackJob?.cancel()
                        _activeWordIndex.value = matchedIdx
                    }
                }
            })
        } else {
            Log.w("AudioReciter", "TTS init failed with status: $status")
        }
    }

    fun setVoiceParameters(rate: Float, pitchVal: Float) {
        val safeRate = rate.coerceIn(0.6f, 1.4f)
        val safePitch = pitchVal.coerceIn(0.7f, 1.3f)
        _speechRate.value = safeRate
        _pitch.value = safePitch
        prefs.edit()
            .putFloat("voice_rate", safeRate)
            .putFloat("voice_pitch", safePitch)
            .apply()
        tts?.setSpeechRate(safeRate)
        tts?.setPitch(safePitch)
    }

    fun startSleepTimer(minutes: Int?, ambientPlayer: AmbientSoundscapePlayer? = null) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _sleepTimerMinutesRemaining.value = null
            return
        }
        _sleepTimerMinutesRemaining.value = minutes
        sleepTimerJob = timerScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _sleepTimerMinutesRemaining.value = remaining
                // Smooth fade-out during the last minute
                if (remaining == 1 && ambientPlayer != null) {
                    val currentVol = ambientPlayer.volume.value
                    for (step in 4 downTo 1) {
                        delay(10_000L)
                        ambientPlayer.setVolume(currentVol * (step / 5f))
                    }
                }
            }
            stop()
            ambientPlayer?.stop()
            _sleepTimerMinutesRemaining.value = null
        }
    }

    fun speak(text: String, languageCode: String) {
        speakWithKaraoke(text, languageCode)
    }

    fun speakWithKaraoke(text: String, languageCode: String) {
        karaokeFallbackJob?.cancel()
        val computedRanges = mutableListOf<IntRange>()
        val computedWords = mutableListOf<String>()
        Regex("\\S+").findAll(text).forEach { m ->
            computedWords.add(m.value)
            computedRanges.add(m.range)
        }
        activeWordsList = computedWords
        wordRanges = computedRanges
        _activeWordIndex.value = if (computedWords.isNotEmpty()) 0 else -1
        _isSpeaking.value = computedWords.isNotEmpty()

        // Smooth cadence fallback so karaoke works seamlessly across all TTS engines
        if (computedWords.isNotEmpty()) {
            val msPerWord = (460f / _speechRate.value.coerceAtLeast(0.5f)).toLong().coerceIn(220L, 760L)
            karaokeFallbackJob = timerScope.launch {
                for (idx in computedWords.indices) {
                    _activeWordIndex.value = idx
                    delay(msPerWord)
                }
                _isSpeaking.value = false
                _activeWordIndex.value = -1
            }
        }

        if (!isReady || tts == null) return
        val locale = when (languageCode.lowercase()) {
            "hindi" -> Locale.forLanguageTag("hi-IN")
            "odia" -> Locale.forLanguageTag("or-IN")
            else -> Locale.ENGLISH
        }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.ENGLISH)
        }
        tts?.setSpeechRate(_speechRate.value)
        tts?.setPitch(_pitch.value)
        val params = Bundle()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "ShayariRecitation")
    }

    fun stop() {
        karaokeFallbackJob?.cancel()
        _isSpeaking.value = false
        _activeWordIndex.value = -1
        tts?.stop()
    }

    fun shutdown() {
        sleepTimerJob?.cancel()
        karaokeFallbackJob?.cancel()
        _isSpeaking.value = false
        _activeWordIndex.value = -1
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
