package com.awn.assistant.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

class VoiceManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val preferredLocales = listOf(
                Locale("ar", "JO"),
                Locale("ar", "SA"),
                Locale("ar", "EG"),
                Locale("ar")
            )
            for (loc in preferredLocales) {
                val res = tts?.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isTtsReady = true
                    break
                }
            }
            if (!isTtsReady) {
                tts?.setLanguage(Locale("ar"))
                isTtsReady = true
            }
            tts?.setSpeechRate(1.02f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _voiceState.value = VoiceState.SPEAKING
                }

                override fun onDone(utteranceId: String?) {
                    if (_voiceState.value == VoiceState.SPEAKING) {
                        _voiceState.value = VoiceState.IDLE
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_voiceState.value == VoiceState.SPEAKING) {
                        _voiceState.value = VoiceState.IDLE
                    }
                }
            })
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(localeTag: String = "ar-JO") {
        stopSpeaking()
        if (!isSpeechRecognitionAvailable()) {
            onError("خدمة التعرف على الصوت غير متوفرة على هذا الجهاز. ثبّت تطبيق Google أو فعّل الإدخال الصوتي.")
            return
        }

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(listener)
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        _partialText.value = ""
        _rmsLevel.value = 0f
        _voiceState.value = VoiceState.LISTENING

        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.startListening(intent)
        }.onFailure {
            _voiceState.value = VoiceState.IDLE
            onError("تعذّر تشغيل الميكروفون. جرّب مرة ثانية.")
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        if (_voiceState.value == VoiceState.LISTENING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun setProcessing() {
        _voiceState.value = VoiceState.PROCESSING
    }

    fun setIdle() {
        _voiceState.value = VoiceState.IDLE
        _partialText.value = ""
        _rmsLevel.value = 0f
    }

    fun speak(text: String) {
        if (!isTtsReady || text.isBlank()) return
        val cleanText = text
            .replace(Regex("[*_`#•→←]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        _voiceState.value = VoiceState.SPEAKING
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "awn_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
        if (_voiceState.value == VoiceState.SPEAKING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun destroy() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _voiceState.value = VoiceState.LISTENING
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
            _voiceState.value = VoiceState.PROCESSING
        }

        override fun onError(error: Int) {
            _rmsLevel.value = 0f
            _partialText.value = ""
            _voiceState.value = VoiceState.IDLE
            val msg = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "ما سمعت أمر واضح، جرّب تحكي بصوت أوضح."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الاستماع، اضغط الميكروفون وجرّب مرة ثانية."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "فيه مشكلة بالإنترنت للتعرف الصوتي. تأكد من الاتصال أو اكتب الأمر تحت."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "لازم تعطيني صلاحية الميكروفون عشان أسمعك."
                SpeechRecognizer.ERROR_AUDIO -> "مشكلة بالتقاط الصوت من الميكروفون."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "المساعد مشغول حالياً، استنى ثانية وجرّب."
                else -> "صار خطأ بالاستماع ($error)، جرّب مرة ثانية."
            }
            onError(msg)
        }

        override fun onResults(results: Bundle?) {
            _rmsLevel.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            _partialText.value = ""
            if (best.isNotEmpty()) {
                _voiceState.value = VoiceState.PROCESSING
                onResult(best)
            } else {
                _voiceState.value = VoiceState.IDLE
                onError("ما سمعت شي، جرّب مرة ثانية.")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _partialText.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
