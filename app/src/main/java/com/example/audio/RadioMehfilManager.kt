package com.example.audio

import android.content.Context
import com.example.data.model.Emotion
import com.example.data.model.Shayari
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val emotionFilter: String?,
    val languageFilter: String?
) {
    MEHFIL_MIX("mehfil_mix", "Kavya Mix FM", "All languages & daily trending", "📻", null, null),
    ISHQ_NOCTURNE("ishq_fm", "Ishq-e-Shab 98.4", "Romantic ghazals & velvet couplets", "💖", Emotion.ISHQ.code, null),
    SUFI_SANCTUARY("sufi_fm", "Sufi Sanctuary", "Mystic tranquility & midnight calm", "🕌", Emotion.SUFI.code, null),
    ODIA_SAHITYA("odia_fm", "Utkala Kavya Dhara", "Classical & modern Odia poetry", "🪷", null, "odia"),
    DAWN_MOTIVATION("dawn_fm", "Sahar Motivation", "Morning strength, hope & courage", "🌅", Emotion.HAUSLA.code, null)
}

data class RadioPlaybackState(
    val activeStation: RadioStation = RadioStation.MEHFIL_MIX,
    val queue: List<Shayari> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val ambientEnabled: Boolean = true,
    val autoShuffleDaily: Boolean = true,
    val lockScreenActive: Boolean = false,
    val lastSyncedMillis: Long = 0L
) {
    val currentTrack: Shayari? get() = queue.getOrNull(currentIndex)
}

object RadioMehfilManager {
    private const val PREFS_NAME = "kavya_radio_mehfil_prefs"
    private const val KEY_STATION = "active_station"
    private const val KEY_AMBIENT = "ambient_enabled"

    private val _state = MutableStateFlow(RadioPlaybackState())
    val state: StateFlow<RadioPlaybackState> = _state.asStateFlow()

    private var cachedCorpus: List<Shayari> = emptyList()

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stationId = prefs.getString(KEY_STATION, RadioStation.MEHFIL_MIX.id)
        val station = RadioStation.entries.firstOrNull { it.id == stationId } ?: RadioStation.MEHFIL_MIX
        val ambient = prefs.getBoolean(KEY_AMBIENT, true)
        _state.value = _state.value.copy(
            activeStation = station,
            ambientEnabled = ambient
        )
    }

    fun refreshStations(context: Context, corpus: List<Shayari>) {
        if (corpus.isNotEmpty()) {
            cachedCorpus = corpus
        }
        val activeStation = _state.value.activeStation
        val filtered = buildStationQueue(activeStation, cachedCorpus)
        val safeIdx = _state.value.currentIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
        _state.value = _state.value.copy(
            queue = filtered,
            currentIndex = safeIdx,
            lastSyncedMillis = System.currentTimeMillis()
        )
    }

    fun selectStation(context: Context, station: RadioStation) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATION, station.id)
            .apply()
        val queue = buildStationQueue(station, cachedCorpus)
        _state.value = _state.value.copy(
            activeStation = station,
            queue = queue,
            currentIndex = 0
        )
    }

    fun setAmbientEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AMBIENT, enabled)
            .apply()
        _state.value = _state.value.copy(ambientEnabled = enabled)
    }

    fun setPlaying(isPlaying: Boolean, lockScreenActive: Boolean = _state.value.lockScreenActive) {
        _state.value = _state.value.copy(isPlaying = isPlaying, lockScreenActive = lockScreenActive)
    }

    fun stepNext(): Shayari? {
        val q = _state.value.queue
        if (q.isEmpty()) return null
        val nextIdx = (_state.value.currentIndex + 1) % q.size
        _state.value = _state.value.copy(currentIndex = nextIdx)
        return q[nextIdx]
    }

    fun stepPrevious(): Shayari? {
        val q = _state.value.queue
        if (q.isEmpty()) return null
        val prevIdx = if (_state.value.currentIndex - 1 < 0) q.size - 1 else _state.value.currentIndex - 1
        _state.value = _state.value.copy(currentIndex = prevIdx)
        return q[prevIdx]
    }

    private fun buildStationQueue(station: RadioStation, corpus: List<Shayari>): List<Shayari> {
        val source = corpus.ifEmpty { fallbackRadioSeed() }
        val matched = source.filter { item ->
            val emoOk = station.emotionFilter == null || item.emotion.equals(station.emotionFilter, ignoreCase = true)
            val langOk = station.languageFilter == null || item.language.equals(station.languageFilter, ignoreCase = true)
            emoOk && langOk
        }
        return matched.ifEmpty { source }.take(25)
    }

    private fun fallbackRadioSeed(): List<Shayari> = listOf(
        Shayari(
            id = "radio_seed_1",
            lines = "हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले,\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले।",
            author = "Mirza Ghalib",
            language = "hindi",
            emotion = Emotion.ISHQ.code,
            category = "love"
        ),
        Shayari(
            id = "radio_seed_2",
            lines = "କିଶୋର ଚନ୍ଦ୍ରାନନ ଚମ୍ପୂର ସ୍ୱର,\nହୃଦୟ ଆକାଶେ ଭରେ ପ୍ରେମର ଝର।",
            author = "Kabisurya Baladeva Ratha",
            language = "odia",
            emotion = Emotion.ISHQ.code,
            category = "love"
        ),
        Shayari(
            id = "radio_seed_3",
            lines = "Where the mind is without fear and the head is held high,\nInto that heaven of freedom, let my country awake.",
            author = "Rabindranath Tagore",
            language = "english",
            emotion = Emotion.HAUSLA.code,
            category = "inspiration"
        )
    )
}
