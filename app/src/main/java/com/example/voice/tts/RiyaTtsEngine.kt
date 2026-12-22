package com.example.voice.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.core.config.RiyaPersona
import com.example.voice.audio.AudioFocusCoordinator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class RiyaVoiceOption(
    val id: String,
    val displayName: String,
    val localeTag: String,
    val isFemaleHint: Boolean,
    val isBangla: Boolean,
)

/**
 * Pure helper scoring Android TTS voices to prefer warm female Bangla (`bn-BD`
 * / `bn-IN`) voices first, then female English (`en-US` / `en-IN`) voices.
 */
object FemaleVoiceRanker {

    private val femaleTokens = listOf(
        "female", "woman", "girl", "sfg", "tpc", "iad", "lnh", "ahp",
        "bn-bd-x-ban", "bn-in-x-bnf", "bn-in-x-ahp", "en-us-x-sfg", "en-us-x-tpf", "en-us-x-iob",
    )
    private val maleTokens = listOf(
        "male", "man", "guy", "bnm", "tpd", "iom", "iol", "sfb", "en-us-x-tpd", "en-us-x-iol",
    )

    fun isLikelyFemale(voiceName: String, features: Set<String> = emptySet()): Boolean {
        val lower = voiceName.lowercase(Locale.ROOT)
        val featureText = features.joinToString(" ").lowercase(Locale.ROOT)
        if (featureText.contains("gender=female") || featureText.contains("female")) return true
        if (featureText.contains("gender=male")) return false
        if (femaleTokens.any { lower.contains(it) }) return true
        if (maleTokens.any { lower.contains(it) }) return false
        return false
    }

    fun isLikelyMale(voiceName: String, features: Set<String> = emptySet()): Boolean {
        val lower = voiceName.lowercase(Locale.ROOT)
        val featureText = features.joinToString(" ").lowercase(Locale.ROOT)
        if (featureText.contains("gender=male")) return true
        if (maleTokens.any { lower.contains(it) }) return true
        return false
    }

    fun scoreVoice(
        voiceName: String,
        languageCode: String,
        countryCode: String,
        features: Set<String> = emptySet(),
        preferredVoiceName: String? = null,
    ): Int {
        if (preferredVoiceName != null && voiceName == preferredVoiceName) return 10_000
        var score = 0
        val lang = languageCode.lowercase(Locale.ROOT)
        val country = countryCode.uppercase(Locale.ROOT)
        when {
            lang == "bn" && country == "BD" -> score += 120
            lang == "bn" && country == "IN" -> score += 105
            lang == "bn" -> score += 95
            lang == "en" && country == "IN" -> score += 35
            lang == "en" && country == "US" -> score += 30
            lang == "en" -> score += 20
        }
        if (isLikelyFemale(voiceName, features)) score += 60
        if (isLikelyMale(voiceName, features)) score -= 80
        return score
    }
}

/**
 * Bilingual FIFO Text-to-Speech queue for Riya (রিয়া).
 *
 * - Aggressively prefers female Bangla (`bn-BD` / `bn-IN`) voices when installed.
 * - Preserves the chosen female voice instance across utterances (prevents
 *   `engine.language = ...` from resetting back to a male default voice).
 * - Uses warm feminine default pitch (`1.18f`) and natural cadence (`0.94f`),
 *   both live-tunable and persisted via DataStore.
 * - Supports instant barge-in / stop via [stopImmediately].
 */
@Singleton
class RiyaTtsEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val audioFocusCoordinator: AudioFocusCoordinator,
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val speechQueue = ArrayDeque<String>()

    private var selectedBanglaVoice: Voice? = null
    private var selectedEnglishVoice: Voice? = null
    private var preferredVoiceId: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("Initializing…")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    private val _currentUtterance = MutableStateFlow<String?>(null)
    val currentUtterance: StateFlow<String?> = _currentUtterance.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<RiyaVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<RiyaVoiceOption>> = _availableVoices.asStateFlow()

    private val _voicePitch = MutableStateFlow(RiyaPersona.DEFAULT_FEMALE_PITCH)
    val voicePitch: StateFlow<Float> = _voicePitch.asStateFlow()

    private val _speechRate = MutableStateFlow(RiyaPersona.DEFAULT_FEMALE_RATE)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private var isMuted = false

    fun warmUp() {
        if (tts == null) {
            tts = TextToSpeech(context, this)
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            isInitialized = false
            _isReady.value = false
            _activeVoiceLabel.value = "TTS Unavailable"
            return
        }
        isInitialized = true
        _isReady.value = true

        applyVoiceTuning()
        configurePreferredVoice()

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                drainNextOrRelease()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                drainNextOrRelease()
            }
        })

        if (speechQueue.isNotEmpty()) {
            drainNextOrRelease()
        }
    }

    fun applyPreferences(pitch: Float, rate: Float, preferredVoiceName: String?) {
        _voicePitch.value = pitch.coerceIn(0.85f, 1.45f)
        _speechRate.value = rate.coerceIn(0.70f, 1.25f)
        preferredVoiceId = preferredVoiceName
        if (isInitialized) {
            applyVoiceTuning()
            configurePreferredVoice()
        }
    }

    fun setPitch(pitch: Float) {
        _voicePitch.value = pitch.coerceIn(0.85f, 1.45f)
        tts?.setPitch(_voicePitch.value)
    }

    fun setSpeechRate(rate: Float) {
        _speechRate.value = rate.coerceIn(0.70f, 1.25f)
        tts?.setSpeechRate(_speechRate.value)
    }

    fun selectVoiceById(voiceId: String?) {
        preferredVoiceId = voiceId
        if (isInitialized) {
            configurePreferredVoice()
        }
    }

    fun previewCurrentVoice() {
        setMuted(false)
        stopImmediately()
        enqueue(RiyaPersona.VOICE_PREVIEW_BN)
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) stopImmediately()
    }

    fun enqueue(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || isMuted) return
        warmUp()
        synchronized(speechQueue) {
            speechQueue.addLast(cleaned)
        }
        if (isInitialized && !_isSpeaking.value) {
            speakNextLocked()
        }
    }

    fun stopImmediately() {
        synchronized(speechQueue) {
            speechQueue.clear()
        }
        tts?.stop()
        _isSpeaking.value = false
        _currentUtterance.value = null
        audioFocusCoordinator.abandonFocus()
    }

    fun shutdown() {
        stopImmediately()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _isReady.value = false
    }

    private fun applyVoiceTuning() {
        tts?.setPitch(_voicePitch.value)
        tts?.setSpeechRate(_speechRate.value)
    }

    private fun drainNextOrRelease() {
        val hasMore = synchronized(speechQueue) { speechQueue.isNotEmpty() }
        if (hasMore && !isMuted) {
            speakNextLocked()
        } else {
            _isSpeaking.value = false
            _currentUtterance.value = null
            audioFocusCoordinator.abandonFocus()
        }
    }

    private fun speakNextLocked() {
        val next = synchronized(speechQueue) { speechQueue.removeFirstOrNull() } ?: return
        val engine = tts ?: return
        audioFocusCoordinator.requestCommandAudioFocus()
        applyVoiceTuning()
        applyVoiceForUtterance(engine, next)
        _currentUtterance.value = next
        _isSpeaking.value = true
        val utteranceId = "riya_${UUID.randomUUID().toString().take(8)}"
        engine.speak(next, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun configurePreferredVoice() {
        val engine = tts ?: return
        val voices = runCatching { engine.voices.orEmpty().toList() }.getOrDefault(emptyList())

        val candidates = voices.filter { v ->
            val lang = v.locale.language.lowercase(Locale.ROOT)
            lang == "bn" || lang == "en"
        }

        val options = candidates
            .sortedByDescending { v ->
                FemaleVoiceRanker.scoreVoice(
                    voiceName = v.name,
                    languageCode = v.locale.language,
                    countryCode = v.locale.country,
                    features = v.features.orEmpty(),
                    preferredVoiceName = null,
                )
            }
            .take(12)
            .map { v ->
                val isBn = v.locale.language.equals("bn", ignoreCase = true)
                val isFemale = FemaleVoiceRanker.isLikelyFemale(v.name, v.features.orEmpty())
                val langLabel = if (isBn) "বাংলা (${v.locale.country})" else "EN (${v.locale.country})"
                val tag = if (isFemale) "♀" else "•"
                val shortId = v.name.substringAfterLast("-x-").take(10)
                RiyaVoiceOption(
                    id = v.name,
                    displayName = "$tag $langLabel · $shortId",
                    localeTag = v.locale.toLanguageTag(),
                    isFemaleHint = isFemale,
                    isBangla = isBn,
                )
            }
        _availableVoices.value = options

        val bestBn = candidates
            .filter { it.locale.language.equals("bn", ignoreCase = true) }
            .maxByOrNull { v ->
                FemaleVoiceRanker.scoreVoice(
                    voiceName = v.name,
                    languageCode = v.locale.language,
                    countryCode = v.locale.country,
                    features = v.features.orEmpty(),
                    preferredVoiceName = preferredVoiceId,
                )
            }
        val bestEn = candidates
            .filter { it.locale.language.equals("en", ignoreCase = true) }
            .maxByOrNull { v ->
                FemaleVoiceRanker.scoreVoice(
                    voiceName = v.name,
                    languageCode = v.locale.language,
                    countryCode = v.locale.country,
                    features = v.features.orEmpty(),
                    preferredVoiceName = preferredVoiceId,
                )
            }

        selectedBanglaVoice = bestBn
        selectedEnglishVoice = bestEn

        val explicitVoice = preferredVoiceId?.let { id -> voices.firstOrNull { it.name == id } }
        val chosen = explicitVoice ?: bestBn ?: bestEn

        val bnBd = Locale.Builder().setLanguage("bn").setRegion("BD").build()
        val bnIn = Locale.Builder().setLanguage("bn").setRegion("IN").build()

        when {
            chosen != null -> {
                engine.voice = chosen
                val tag = if (FemaleVoiceRanker.isLikelyFemale(chosen.name, chosen.features.orEmpty())) {
                    "♀ Female"
                } else {
                    "Tuned Female"
                }
                val region = if (chosen.locale.language.equals("bn", ignoreCase = true)) {
                    "Bangla (${chosen.locale.country})"
                } else {
                    "English (${chosen.locale.country})"
                }
                _activeVoiceLabel.value = "$tag · $region"
            }
            engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE -> {
                engine.language = bnBd
                _activeVoiceLabel.value = "Tuned Female · Bangla (BD)"
            }
            engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE -> {
                engine.language = bnIn
                _activeVoiceLabel.value = "Tuned Female · Bangla (IN)"
            }
            else -> {
                engine.language = Locale.US
                _activeVoiceLabel.value = "Tuned Female · EN Fallback"
            }
        }
    }

    private fun applyVoiceForUtterance(engine: TextToSpeech, text: String) {
        val hasBengaliScript = text.any { ch -> ch in '\u0980'..'\u09FF' }
        val preferredForScript = if (hasBengaliScript) selectedBanglaVoice else selectedEnglishVoice
        if (preferredForScript != null) {
            engine.voice = preferredForScript
            return
        }
        val targetLocale = if (hasBengaliScript) {
            Locale.Builder().setLanguage("bn").setRegion("BD").build()
        } else {
            Locale.US
        }
        if (engine.isLanguageAvailable(targetLocale) >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = targetLocale
        }
    }
}
