package com.donyayekoochoolooha.tts

import android.media.AudioFormat
import android.speech.tts.SynthesisCallback
import android.speech.tts.SynthesisRequest
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeechService
import android.speech.tts.Voice
import com.donyayekoochoolooha.tts.TinyAvaApp
import com.donyayekoochoolooha.tts.data.AvaPersianVoice
import com.donyayekoochoolooha.tts.engine.LanguageSpanSplitter
import com.donyayekoochoolooha.tts.engine.PersianTextNormalizer
import com.donyayekoochoolooha.tts.engine.TinyAvaEngine
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ln

/**
 * Native Android System TTS Service for TalkBack and all apps — dual-language (fa-IR + en-US),
 * 100% offline, with glitch-free high-speed Sonic WSOLA up to 3.5x.
 */
class TinyAvaTtsService : TextToSpeechService() {

    private val stopped = AtomicBoolean(false)
    private lateinit var engine: TinyAvaEngine
    private val persianLocale = Locale.Builder().setLanguage("fa").setRegion("IR").build()
    private val englishLocale = Locale.US

    private val parisaVoice by lazy {
        Voice("fa-IR-parisa-local", persianLocale, Voice.QUALITY_VERY_HIGH, Voice.LATENCY_VERY_LOW, false, emptySet())
    }
    private val manaVoice by lazy {
        Voice("fa-IR-mana-local", persianLocale, Voice.QUALITY_VERY_HIGH, Voice.LATENCY_VERY_LOW, false, emptySet())
    }
    private val mayaVoice by lazy {
        Voice("en-US-maya-local", englishLocale, Voice.QUALITY_VERY_HIGH, Voice.LATENCY_VERY_LOW, false, emptySet())
    }

    override fun onCreate() {
        super.onCreate()
        engine = (application as TinyAvaApp).engine
        // Do not load the three ONNX sessions just because Android binds the TTS service.
        // The first synthesis request loads them on the TTS worker thread; failures are
        // reported through SynthesisCallback and do not block app cold start.
    }

    override fun onIsLanguageAvailable(lang: String?, country: String?, variant: String?): Int {
        val l = lang?.lowercase(Locale.ROOT) ?: return TextToSpeech.LANG_NOT_SUPPORTED
        val c = country?.uppercase(Locale.ROOT) ?: ""
        return when (l) {
            "fas", "fa", "per" -> if (c == "IRN" || c == "IR") TextToSpeech.LANG_COUNTRY_AVAILABLE else TextToSpeech.LANG_AVAILABLE
            "eng", "en" -> if (c == "USA" || c == "US") TextToSpeech.LANG_COUNTRY_AVAILABLE else TextToSpeech.LANG_AVAILABLE
            else -> TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onGetLanguage(): Array<String> = arrayOf("fas", "IRN", "")

    override fun onLoadLanguage(lang: String?, country: String?, variant: String?): Int {
        // Language selection is metadata only. Defer ONNX initialization until
        // onSynthesizeText receives the first real utterance.
        return onIsLanguageAvailable(lang, country, variant)
    }

    override fun onGetVoices(): MutableList<Voice> = mutableListOf(parisaVoice, manaVoice, mayaVoice)

    override fun onGetDefaultVoiceNameFor(lang: String?, country: String?, variant: String?): String? {
        val l = lang?.lowercase(Locale.ROOT) ?: return null
        return when (l) {
            "fas", "fa", "per" -> {
                val selected = (application as? TinyAvaApp)?.settingsStore?.state?.value?.persianVoice
                if (selected == AvaPersianVoice.MANA) manaVoice.name else parisaVoice.name
            }
            "eng", "en" -> mayaVoice.name
            else -> null
        }
    }

    override fun onIsValidVoiceName(voiceName: String?): Int {
        return if (voiceName == parisaVoice.name || voiceName == manaVoice.name || voiceName == mayaVoice.name) {
            TextToSpeech.SUCCESS
        } else {
            TextToSpeech.ERROR
        }
    }

    override fun onLoadVoice(voiceName: String?): Int {
        // Voice selection must not allocate the neural sessions. The first
        // synthesis request initializes them on Android's synthesis worker.
        return onIsValidVoiceName(voiceName)
    }

    private fun streamAgeAdjustedPause(
        callback: SynthesisCallback,
        pauseMs: Int,
        maxChunk: Int,
    ): Boolean {
        var remaining = ((TinyAvaEngine.SAMPLE_RATE * pauseMs / 1000) * 2) and -2
        val chunkLimit = (maxChunk.coerceAtLeast(2) and -2)
        val silence = ByteArray(minOf(chunkLimit, remaining.coerceAtLeast(2)))
        while (remaining > 0 && !stopped.get()) {
            val length = minOf(silence.size, remaining)
            if (callback.audioAvailable(silence, 0, length) != TextToSpeech.SUCCESS) return false
            remaining -= length
        }
        return !stopped.get()
    }

    override fun onStop() {
        stopped.set(true)
    }

    override fun onSynthesizeText(request: SynthesisRequest?, callback: SynthesisCallback?) {
        if (request == null || callback == null) return
        stopped.set(false)

        // SynthesisRequest.getCharSequenceText() is API 24+; the app supports API 23.
        // Use the API-23-safe text getter so older Android devices do not crash before synthesis.
        val rawChars = request.text.orEmpty()
        val text = if (rawChars == "\u200c") rawChars else rawChars.trim()
        if (text.isEmpty()) {
            callback.start(TinyAvaEngine.SAMPLE_RATE, AudioFormat.ENCODING_PCM_16BIT, 1)
            callback.done()
            return
        }

        val app = application as TinyAvaApp
        val settings = app.settingsStore.state.value
        val ageBand = app.speechAgeBand.coerceIn(0, 4)
        val ageBandPauseMs = intArrayOf(420, 340, 270, 210, 160)[ageBand]
        val agePitchRange = floatArrayOf(1.08f, 1.06f, 1.04f, 1.02f, 1.00f)[ageBand]
        val ageAdjustedSettings = settings.copy(
            pitchRange = (settings.pitchRange * agePitchRange).coerceIn(0.7f, 1.4f),
        )
        val sysRate = (request.speechRate.coerceIn(50, 350) / 100f)
        val effectiveSpeed = (settings.speed * sysRate).coerceIn(0.65f, 3.5f)
        val sysPitchRatio = (request.pitch.coerceIn(50, 200) / 100f)
        val sysPitchSt = (12.0 * ln(sysPitchRatio.toDouble()) / ln(2.0)).toFloat()
        val effectivePitchSt = (settings.pitchSemitones + sysPitchSt).coerceIn(-6f, 6f)

        // Honor explicit Android voiceName (e.g. Multilingual TTS / Android voice picker)
        val reqVoice = request.voiceName.orEmpty()
        val persianVoiceOverride: AvaPersianVoice? = when (reqVoice) {
            parisaVoice.name -> AvaPersianVoice.PARISA
            manaVoice.name -> AvaPersianVoice.MANA
            else -> null
        }
        val reqLang = request.language?.lowercase(Locale.ROOT).orEmpty()
        val defaultLang = when {
            reqVoice == mayaVoice.name -> LanguageSpanSplitter.Lang.EN
            reqVoice == parisaVoice.name || reqVoice == manaVoice.name -> LanguageSpanSplitter.Lang.FA
            reqLang == "eng" || reqLang == "en" -> LanguageSpanSplitter.Lang.EN
            else -> LanguageSpanSplitter.Lang.FA
        }

        if (callback.start(TinyAvaEngine.SAMPLE_RATE, AudioFormat.ENCODING_PCM_16BIT, 1) != TextToSpeech.SUCCESS) {
            android.util.Log.e("TinyAvaTtsService", "SynthesisCallback.start rejected the audio stream")
            callback.error()
            return
        }
        val maxChunk = callback.maxBufferSize.coerceAtLeast(4096)

        var emittedAudio = false
        try {
            val sentences = PersianTextNormalizer.splitSentences(text)
            for ((sentenceIndex, sent) in sentences.withIndex()) {
                if (stopped.get()) {
                    callback.done()
                    return
                }
                val wave = engine.synthesizeSentence(
                    rawSentence = sent,
                    settings = ageAdjustedSettings,
                    speedOverride = effectiveSpeed,
                    pitchSemitonesOverride = effectivePitchSt,
                    defaultLang = defaultLang,
                    persianVoiceOverride = persianVoiceOverride,
                    isCancelled = { stopped.get() },
                )
                if (stopped.get()) {
                    callback.done()
                    return
                }
                if (wave.isEmpty()) continue

                emittedAudio = true
                val pcm = engine.floatToPcm16Bytes(wave)
                var offset = 0
                while (offset < pcm.size && !stopped.get()) {
                    val chunkLimit = (maxChunk.coerceAtLeast(2) and -2)
                    val len = minOf(chunkLimit, pcm.size - offset) and -2
                    if (len <= 0) break
                    val res = callback.audioAvailable(pcm, offset, len)
                    if (res != TextToSpeech.SUCCESS) {
                        if (stopped.get()) callback.done() else {
                            android.util.Log.e("TinyAvaTtsService", "SynthesisCallback.audioAvailable rejected PCM chunk at offset=$offset")
                            callback.error()
                        }
                        return
                    }
                    offset += len
                }
                if (sentenceIndex < sentences.lastIndex && !stopped.get()) {
                    if (!streamAgeAdjustedPause(callback, ageBandPauseMs, maxChunk)) {
                        if (stopped.get()) callback.done() else {
                            android.util.Log.e("TinyAvaTtsService", "SynthesisCallback rejected the age-adjusted pause")
                            callback.error()
                        }
                        return
                    }
                }
            }
            if (!stopped.get() && !emittedAudio) {
                android.util.Log.e("TinyAvaTtsService", "No audio samples were produced (sentences=${sentences.size}, language=$reqLang, voice=$reqVoice)")
                callback.error()
                return
            }
            callback.done()
        } catch (error: Throwable) {
            android.util.Log.e("TinyAvaTtsService", "Offline synthesis failed (lang=$reqLang, voice=$reqVoice, chars=${text.length})", error)
            callback.error()
        }
    }
}
