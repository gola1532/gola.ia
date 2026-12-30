package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val id: String,
    val label: String,
    val localeTag: String
)

class VoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var ttsReady = false
    private var selectedVoiceName: String = ""

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val ptBr = Locale.forLanguageTag("pt-BR")
                    tts?.language = ptBr
                    tts?.setSpeechRate(1.02f)
                    tts?.setPitch(1.0f)
                    ttsReady = true
                    loadVoices()
                    if (selectedVoiceName.isNotBlank()) {
                        applyVoice(selectedVoiceName)
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onStop(utteranceId: String?, interrupted: Boolean) {
                            _isSpeaking.value = false
                        }
                    })
                } else {
                    Log.w("VoiceManager", "TTS initialization failed: $status")
                }
            }
        } catch (e: Exception) {
            Log.e("VoiceManager", "Error initializing TTS", e)
        }
    }

    private fun loadVoices() {
        val voices: Set<Voice> = tts?.voices.orEmpty()
        val ptVoices = voices.filter {
            it.locale.language.equals("pt", ignoreCase = true)
        }.sortedByDescending { it.locale.country.equals("BR", ignoreCase = true) }

        val mapped = ptVoices.mapIndexed { idx, voice ->
            val country = if (voice.locale.country.equals("BR", ignoreCase = true)) "Brasil" else voice.locale.country
            val quality = if (voice.quality >= Voice.QUALITY_HIGH) "Alta" else "Padrão"
            VoiceOption(
                id = voice.name,
                label = "Voz ${idx + 1} ($country · $quality)",
                localeTag = voice.locale.toLanguageTag()
            )
        }
        _availableVoices.value = mapped
    }

    fun applyVoice(voiceName: String) {
        selectedVoiceName = voiceName
        if (!ttsReady || voiceName.isBlank()) return
        val match = tts?.voices?.firstOrNull { it.name == voiceName }
        if (match != null) {
            tts?.voice = match
        }
    }

    fun speak(rawText: String) {
        if (!ttsReady) {
            _voiceError.value = "Motor de voz do aparelho ainda está inicializando."
            return
        }
        val clean = sanitizeForSpeech(rawText)
        if (clean.isBlank()) return
        _voiceError.value = null
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        _voiceError.value = null
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _voiceError.value = "Reconhecimento de voz não disponível neste aparelho."
            return
        }
        stopSpeaking()
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialTranscript.value = "Ouvindo em português..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _partialTranscript.value = ""
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Erro ao capturar áudio."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Não entendi o áudio. Tente falar novamente."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Nenhum som detectado."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de microfone necessária."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Reconhecimento de voz exige conexão de rede."
                    else -> "Não foi possível reconhecer a fala."
                }
                _voiceError.value = msg
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull().orEmpty().trim()
                _partialTranscript.value = ""
                if (transcript.isNotBlank()) {
                    onFinalResult(transcript)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _voiceError.value = "Falha ao iniciar o microfone: ${e.localizedMessage}"
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
        _partialTranscript.value = ""
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            Log.w("VoiceManager", "Release error: ${e.message}")
        }
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " bloco de código omitido na leitura ")
            .replace(Regex("[#*_`>~]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3200)
    }
}
