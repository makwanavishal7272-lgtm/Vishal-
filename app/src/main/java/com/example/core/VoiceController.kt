package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class VoiceRecognitionPhase {
    IDLE,
    PREPARING,
    LISTENING,
    PROCESSING
}

data class VoiceSessionState(
    val isListening: Boolean = false,
    val phase: VoiceRecognitionPhase = VoiceRecognitionPhase.IDLE,
    val activeTargetId: String? = null,
    val activeLanguage: AppLanguage = AppLanguage.GUJARATI,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f
) {
    val isActive: Boolean
        get() = phase != VoiceRecognitionPhase.IDLE

    fun isActiveFor(targetId: String): Boolean =
        isActive && activeTargetId == targetId

    fun isListeningFor(targetId: String): Boolean =
        (phase == VoiceRecognitionPhase.PREPARING || phase == VoiceRecognitionPhase.LISTENING) &&
            activeTargetId == targetId

    fun isProcessingFor(targetId: String): Boolean =
        phase == VoiceRecognitionPhase.PROCESSING && activeTargetId == targetId
}

class VoiceController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _voiceSession = MutableStateFlow(VoiceSessionState())
    val voiceSession: StateFlow<VoiceSessionState> = _voiceSession.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _speakingItemId = MutableStateFlow<String?>(null)
    val speakingItemId: StateFlow<String?> = _speakingItemId.asStateFlow()

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var currentSpeechRate: Float = 1.0f
    private var currentSpeechPitch: Float = 1.0f

    private var sessionToken: Long = 0L
    private var latestPartialText: String = ""
    private var activeOnResult: ((String) -> Unit)? = null
    private var activeOnError: ((String) -> Unit)? = null
    private var pendingFinishTimeout: Runnable? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                _ttsReady.value = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        _speakingItemId.value = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingItemId.value = null
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _speakingItemId.value = null
                    }
                })
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate.coerceIn(0.5f, 2.0f)
        tts?.setSpeechRate(currentSpeechRate)
    }

    fun setPitch(pitch: Float) {
        currentSpeechPitch = pitch.coerceIn(0.6f, 1.5f)
        tts?.setPitch(currentSpeechPitch)
    }

    fun speak(
        text: String,
        language: AppLanguage,
        itemId: String,
        onError: (String) -> Unit = {}
    ) {
        val engine = tts
        if (!_ttsReady.value || engine == null) {
            onError(localizedTtsInitializing(language))
            return
        }
        if (_speakingItemId.value == itemId) {
            stopSpeaking()
            return
        }
        val cleaned = text
            .replace(Regex("[#*`_~]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return

        val langResult = engine.setLanguage(language.toLocale())
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(AppLanguage.ENGLISH.toLocale())
        }
        engine.setSpeechRate(currentSpeechRate)
        engine.setPitch(currentSpeechPitch)
        val utteranceId = "${itemId}_${UUID.randomUUID()}"
        _speakingItemId.value = itemId
        val result = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _speakingItemId.value = null
            onError(localizedTtsPlaybackError(language))
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _speakingItemId.value = null
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun canLaunchRecognizerIntent(language: AppLanguage): Boolean {
        val intent = buildRecognizerIntent(language)
        return appContext.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
    }

    fun buildRecognizerIntent(
        language: AppLanguage,
        prompt: String? = null
    ): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
        putExtra(RecognizerIntent.EXTRA_PROMPT, prompt ?: AppStrings.of(language).voiceListening)
    }

    fun startListening(
        language: AppLanguage,
        targetId: String = DEFAULT_TARGET_ID,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onFallbackRequired: (() -> Unit)? = null
    ) {
        runOnMain {
            stopSpeaking()
            if (!isSpeechRecognitionAvailable()) {
                if (onFallbackRequired != null && canLaunchRecognizerIntent(language)) {
                    onFallbackRequired()
                } else {
                    onError(localizedError(language, ERROR_SERVICE_UNAVAILABLE))
                }
                return@runOnMain
            }

            teardownRecognizerInternal()

            val token = ++sessionToken
            latestPartialText = ""
            activeOnResult = onResult
            activeOnError = onError

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer
                updateSession(
                    VoiceSessionState(
                        isListening = true,
                        phase = VoiceRecognitionPhase.PREPARING,
                        activeTargetId = targetId,
                        activeLanguage = language,
                        partialTranscript = "",
                        rmsLevel = 0.08f
                    )
                )

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        if (token != sessionToken) return
                        updateSession(
                            _voiceSession.value.copy(
                                isListening = true,
                                phase = VoiceRecognitionPhase.LISTENING,
                                partialTranscript = latestPartialText,
                                rmsLevel = 0.14f
                            )
                        )
                    }

                    override fun onBeginningOfSpeech() {
                        if (token != sessionToken) return
                        updateSession(
                            _voiceSession.value.copy(
                                isListening = true,
                                phase = VoiceRecognitionPhase.LISTENING,
                                rmsLevel = 0.35f
                            )
                        )
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        if (token != sessionToken) return
                        // Android SpeechRecognizer typically reports -2 dB (quiet) to 10 dB (loud)
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        val smoothed = (_voiceSession.value.rmsLevel * 0.35f) + (normalized * 0.65f)
                        updateSession(_voiceSession.value.copy(rmsLevel = smoothed))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        if (token != sessionToken) return
                        updateSession(
                            _voiceSession.value.copy(
                                isListening = false,
                                phase = VoiceRecognitionPhase.PROCESSING,
                                rmsLevel = 0.05f
                            )
                        )
                        scheduleProcessingSafetyTimeout(token, language)
                    }

                    override fun onError(error: Int) {
                        if (token != sessionToken) return
                        clearPendingTimeout()
                        val recoveredPartial = latestPartialText.trim()
                        val resultCb = activeOnResult
                        val errorCb = activeOnError
                        teardownRecognizerInternal()

                        if (recoveredPartial.isNotEmpty() &&
                            (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                                error == SpeechRecognizer.ERROR_CLIENT)
                        ) {
                            resultCb?.invoke(recoveredPartial)
                            return
                        }

                        val shouldOfferFallback = onFallbackRequired != null &&
                            canLaunchRecognizerIntent(language) &&
                            (error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                                error == SpeechRecognizer.ERROR_SERVER)

                        if (shouldOfferFallback) {
                            onFallbackRequired.invoke()
                        } else {
                            errorCb?.invoke(localizedError(language, error))
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        if (token != sessionToken) return
                        clearPendingTimeout()
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val finalText = matches?.firstOrNull()?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: latestPartialText.trim()
                        val resultCb = activeOnResult
                        val errorCb = activeOnError
                        teardownRecognizerInternal()

                        if (finalText.isNotEmpty()) {
                            resultCb?.invoke(finalText)
                        } else {
                            errorCb?.invoke(localizedError(language, SpeechRecognizer.ERROR_NO_MATCH))
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (token != sessionToken) return
                        val matches =
                            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotEmpty()) {
                            latestPartialText = partial
                            updateSession(
                                _voiceSession.value.copy(
                                    partialTranscript = partial
                                )
                            )
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                recognizer.startListening(buildRecognizerIntent(language))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start speech recognition", e)
                teardownRecognizerInternal()
                if (onFallbackRequired != null && canLaunchRecognizerIntent(language)) {
                    onFallbackRequired()
                } else {
                    onError(e.localizedMessage ?: localizedError(language, SpeechRecognizer.ERROR_CLIENT))
                }
            }
        }
    }

    /**
     * Gracefully finishes listening so the recognizer commits final results.
     * Falls back to delivering any captured partial transcript if the recognizer stalls.
     */
    fun finishListening() {
        runOnMain {
            val current = _voiceSession.value
            if (!current.isActive) return@runOnMain
            val token = sessionToken
            val language = current.activeLanguage
            val recognizer = speechRecognizer
            if (recognizer == null) {
                val partial = latestPartialText.trim()
                val cb = activeOnResult
                teardownRecognizerInternal()
                if (partial.isNotEmpty()) cb?.invoke(partial)
                return@runOnMain
            }

            updateSession(
                current.copy(
                    isListening = false,
                    phase = VoiceRecognitionPhase.PROCESSING,
                    rmsLevel = 0.05f
                )
            )
            try {
                recognizer.stopListening()
                scheduleProcessingSafetyTimeout(token, language)
            } catch (_: Exception) {
                val partial = latestPartialText.trim()
                val cb = activeOnResult
                teardownRecognizerInternal()
                if (partial.isNotEmpty()) cb?.invoke(partial)
            }
        }
    }

    /**
     * Immediately stops and discards any in-flight voice recognition session.
     */
    fun stopListening() {
        cancelListening()
    }

    fun cancelListening() {
        runOnMain {
            sessionToken++
            teardownRecognizerInternal()
        }
    }

    fun cancelListeningIfTarget(targetId: String) {
        runOnMain {
            if (_voiceSession.value.activeTargetId == targetId) {
                sessionToken++
                teardownRecognizerInternal()
            }
        }
    }

    fun release() {
        cancelListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }

    private fun scheduleProcessingSafetyTimeout(token: Long, language: AppLanguage) {
        clearPendingTimeout()
        val runnable = Runnable {
            if (token != sessionToken) return@Runnable
            val recovered = latestPartialText.trim()
            val resultCb = activeOnResult
            val errorCb = activeOnError
            teardownRecognizerInternal()
            if (recovered.isNotEmpty()) {
                resultCb?.invoke(recovered)
            } else {
                errorCb?.invoke(localizedError(language, SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
            }
        }
        pendingFinishTimeout = runnable
        mainHandler.postDelayed(runnable, PROCESSING_TIMEOUT_MS)
    }

    private fun clearPendingTimeout() {
        pendingFinishTimeout?.let { mainHandler.removeCallbacks(it) }
        pendingFinishTimeout = null
    }

    private fun teardownRecognizerInternal() {
        clearPendingTimeout()
        latestPartialText = ""
        activeOnResult = null
        activeOnError = null
        updateSession(VoiceSessionState())
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
            // Safe cleanup
        }
        speechRecognizer = null
    }

    private fun updateSession(state: VoiceSessionState) {
        _voiceSession.value = state
        _isListening.value = state.isListening
        _partialTranscript.value = state.partialTranscript
        _rmsLevel.value = state.rmsLevel
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun localizedTtsInitializing(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "ટેક્સ્ટ-ટુ-સ્પીચ તૈયાર થઈ રહ્યું છે. કૃપા કરીને ફરી પ્રયાસ કરો."
        AppLanguage.HINDI -> "टेक्स्ट-टू-स्पीच तैयार हो रहा है। कृपया फिर प्रयास करें।"
        AppLanguage.ENGLISH -> "Text-to-Speech engine is initializing. Please try again."
    }

    private fun localizedTtsPlaybackError(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> "આ ડિવાઇસ પર અવાજ ચલાવી શકાયો નહીં."
        AppLanguage.HINDI -> "इस डिवाइस पर ऑडियो चलाया नहीं जा सका।"
        AppLanguage.ENGLISH -> "Unable to play speech on this device."
    }

    private fun localizedError(language: AppLanguage, errorCode: Int): String = when (errorCode) {
        ERROR_SERVICE_UNAVAILABLE -> when (language) {
            AppLanguage.GUJARATI -> "આ ડિવાઇસ પર સ્પીચ રેકગ્નિશન સેવા ઉપલબ્ધ નથી."
            AppLanguage.HINDI -> "इस डिवाइस पर स्पीच रिकग्निशन सेवा उपलब्ध नहीं है।"
            AppLanguage.ENGLISH -> "Speech recognition service is not available on this device."
        }
        SpeechRecognizer.ERROR_AUDIO -> when (language) {
            AppLanguage.GUJARATI -> "માઇક્રોફોન ઓડિયો રેકોર્ડિંગમાં ભૂલ આવી."
            AppLanguage.HINDI -> "माइक्रोफ़ोन ऑडियो रिकॉर्डिंग में त्रुटि आई।"
            AppLanguage.ENGLISH -> "Audio recording error. Please check your microphone."
        }
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> when (language) {
            AppLanguage.GUJARATI -> "વોઇસ ઇનપુટ માટે માઇક્રોફોનની પરવાનગી જરૂરી છે."
            AppLanguage.HINDI -> "वॉइस इनपुट के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।"
            AppLanguage.ENGLISH -> "Microphone permission is required for voice input."
        }
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> when (language) {
            AppLanguage.GUJARATI -> "વોઇસ રેકગ્નિશન દરમિયાન નેટવર્ક ભૂલ આવી."
            AppLanguage.HINDI -> "वॉइस रिकग्निशन के दौरान नेटवर्क त्रुटि हुई।"
            AppLanguage.ENGLISH -> "Network error during voice recognition."
        }
        SpeechRecognizer.ERROR_NO_MATCH -> when (language) {
            AppLanguage.GUJARATI -> "અવાજ સ્પષ્ટ સંભળાયો નહીં. કૃપા કરીને ફરી બોલો."
            AppLanguage.HINDI -> "आवाज़ स्पष्ट नहीं सुनी गई। कृपया फिर से बोलें।"
            AppLanguage.ENGLISH -> "No speech recognized. Please speak clearly and try again."
        }
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> when (language) {
            AppLanguage.GUJARATI -> "કોઈ અવાજ સંભળાયો નહીં. ફરી પ્રયાસ કરો."
            AppLanguage.HINDI -> "कोई आवाज़ सुनाई नहीं दी। कृपया फिर प्रयास करें।"
            AppLanguage.ENGLISH -> "No speech input heard. Tap the mic to try again."
        }
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> when (language) {
            AppLanguage.GUJARATI -> "વોઇસ સેવા હાલ વ્યસ્ત છે. એક ક્ષણ પછી ફરી પ્રયાસ કરો."
            AppLanguage.HINDI -> "वॉइस सेवा अभी व्यस्त है। एक क्षण बाद प्रयास करें।"
            AppLanguage.ENGLISH -> "Speech recognizer is busy. Please try again in a moment."
        }
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> when (language) {
            AppLanguage.GUJARATI -> "આ ભાષા માટે ઓફલાઇન સ્પીચ પેક ઉપલબ્ધ નથી."
            AppLanguage.HINDI -> "इस भाषा के लिए स्पीच पैक उपलब्ध नहीं है।"
            AppLanguage.ENGLISH -> "Selected speech recognition language is unavailable on this device."
        }
        else -> when (language) {
            AppLanguage.GUJARATI -> "વોઇસ રેકગ્નિશન ઉપલબ્ધ નથી (કોડ $errorCode)."
            AppLanguage.HINDI -> "वॉइस रिकग्निशन उपलब्ध नहीं है (कोड $errorCode)।"
            AppLanguage.ENGLISH -> "Voice recognition unavailable (code $errorCode)."
        }
    }

    private companion object {
        const val TAG = "VoiceController"
        const val DEFAULT_TARGET_ID = "default"
        const val ERROR_SERVICE_UNAVAILABLE = -1001
        const val PROCESSING_TIMEOUT_MS = 1800L
    }
}
