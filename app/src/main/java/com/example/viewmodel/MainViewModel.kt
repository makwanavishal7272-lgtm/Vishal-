package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.ConnectivityObserver
import com.example.core.FeatureFlags
import com.example.data.AgentPersona
import com.example.data.AiErrorKind
import com.example.data.AiGenerationException
import com.example.data.AiModelMode
import com.example.data.AiStreamEvent
import com.example.data.AvatarPreference
import com.example.data.AvatarPreferencesRepository
import com.example.data.AvatarPreset
import com.example.data.AvatarVideoRepository
import com.example.data.AvatarVideoResult
import com.example.data.AvatarVideoState
import com.example.data.CalendarEntry
import com.example.data.CalendarStatus
import com.example.data.ChatConversation
import com.example.data.ChatMessage
import com.example.data.CreatorRequest
import com.example.data.CreatorToolType
import com.example.data.DidConnectionState
import com.example.data.DidErrorKind
import com.example.data.FirestoreRepository
import com.example.data.GeminiAiRepository
import com.example.data.PersonalItem
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SavedDraft
import com.example.data.SocialPlatform
import com.example.data.TaskCategory
import com.example.data.UserPreferences
import com.example.data.VideoAspectRatio
import com.example.data.VideoDownloadState
import com.example.data.VideoGenerationStage
import com.example.data.VideoVoiceGender
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data object Loading : GenerationState
    data class Retrying(val attempt: Int, val modelName: String) : GenerationState
    data class Streaming(val text: String, val modelName: String = "") : GenerationState
    data class Success(val text: String, val modelName: String = "") : GenerationState
    data class Error(
        val message: String,
        val technicalDetail: String? = null,
        val isRetryable: Boolean = true,
        val canSwitchFastModel: Boolean = false
    ) : GenerationState
}

private data class PendingChatRetry(
    val conversationId: String?,
    val userMessage: String,
    val historyBeforeMessage: List<ChatMessage>,
    val persona: AgentPersona,
    val language: AppLanguage,
    val messageCountAfterUser: Long,
    val userMessageAlreadySaved: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val aiRepository: GeminiAiRepository,
    private val avatarPreferencesRepository: AvatarPreferencesRepository,
    private val avatarVideoRepository: AvatarVideoRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeOnlineStatus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    val avatarPreference: StateFlow<AvatarPreference> = avatarPreferencesRepository.avatarPreferenceFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AvatarPreference()
        )

    val isAvatarVideoApiConfigured: Boolean
        get() = FeatureFlags.AVATAR_VIDEO_ENABLED && avatarVideoRepository.isApiConfigured()

    private val _selectedLanguage = MutableStateFlow(AppLanguage.GUJARATI)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _autoSpeak = MutableStateFlow(false)
    val autoSpeak: StateFlow<Boolean> = _autoSpeak.asStateFlow()

    private val _speechRate = MutableStateFlow(1.0f)
    val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private val _selectedAiModelMode = MutableStateFlow(AiModelMode.AUTO)
    val selectedAiModelMode: StateFlow<AiModelMode> = _selectedAiModelMode.asStateFlow()

    // Snackbar / toast messages
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // Auto-speak signal when AI chat finishes a reply
    private val _autoSpeakSignal = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 4)
    val autoSpeakSignal: SharedFlow<Pair<String, String>> = _autoSpeakSignal.asSharedFlow()

    // --- FIRESTORE REALTIME STREAMS ---

    val conversationsState: StateFlow<DataState<List<ChatConversation>>> =
        firestoreRepository.observeConversations(currentUserId)
            .toDataStateFlow("Failed to load conversations")

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _selectedPersona = MutableStateFlow(AgentPersona.GENERAL)
    val selectedPersona: StateFlow<AgentPersona> = _selectedPersona.asStateFlow()

    val activeMessagesState: StateFlow<DataState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(DataState.Success(emptyList()))
            } else {
                firestoreRepository.observeMessages(currentUserId, convId)
                    .map<List<ChatMessage>, DataState<List<ChatMessage>>> { DataState.Success(it) }
                    .catch { error ->
                        emit(unwrapFirestoreError(error, "Failed to load messages"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataState.Success(emptyList()))

    val personalItemsState: StateFlow<DataState<List<PersonalItem>>> =
        firestoreRepository.observePersonalItems(currentUserId)
            .toDataStateFlow("Failed to load notes & tasks")

    val savedDraftsState: StateFlow<DataState<List<SavedDraft>>> =
        firestoreRepository.observeSavedDrafts(currentUserId)
            .toDataStateFlow("Failed to load saved drafts")

    val calendarEntriesState: StateFlow<DataState<List<CalendarEntry>>> =
        firestoreRepository.observeCalendarEntries(currentUserId)
            .toDataStateFlow("Failed to load content calendar")

    // --- MODULE 1: CHAT STREAMING STATE ---

    private val _chatStreamingState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val chatStreamingState: StateFlow<GenerationState> = _chatStreamingState.asStateFlow()

    private var chatJob: Job? = null
    private var lastFailedChatRetry: PendingChatRetry? = null

    // --- MODULE 2: CREATOR STUDIO STATE ---

    private val _activeCreatorTool = MutableStateFlow<CreatorToolType?>(null)
    val activeCreatorTool: StateFlow<CreatorToolType?> = _activeCreatorTool.asStateFlow()

    private val _creatorGenerationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val creatorGenerationState: StateFlow<GenerationState> = _creatorGenerationState.asStateFlow()

    private val _creatorEditableOutput = MutableStateFlow("")
    val creatorEditableOutput: StateFlow<String> = _creatorEditableOutput.asStateFlow()

    private val _creatorLastPrompt = MutableStateFlow("")
    val creatorLastPrompt: StateFlow<String> = _creatorLastPrompt.asStateFlow()

    private var creatorJob: Job? = null
    private var lastCreatorRequest: CreatorRequest? = null

    // --- MODULE 3: AI AVATAR VIDEO CREATOR (SEPARATE VIDEO API) ---

    val isUsingBackendProxy: Boolean
        get() = avatarVideoRepository.isUsingBackendProxy()

    private val _didConnectionState = MutableStateFlow<DidConnectionState>(DidConnectionState.Idle)
    val didConnectionState: StateFlow<DidConnectionState> = _didConnectionState.asStateFlow()

    private val _avatarVideoState = MutableStateFlow<AvatarVideoState>(AvatarVideoState.Idle)
    val avatarVideoState: StateFlow<AvatarVideoState> = _avatarVideoState.asStateFlow()

    private val _videoDownloadState = MutableStateFlow<VideoDownloadState>(VideoDownloadState.Idle)
    val videoDownloadState: StateFlow<VideoDownloadState> = _videoDownloadState.asStateFlow()

    private val _selectedExportAspectRatio = MutableStateFlow(VideoAspectRatio.PORTRAIT_9_16)
    val selectedExportAspectRatio: StateFlow<VideoAspectRatio> = _selectedExportAspectRatio.asStateFlow()

    private val _avatarScriptDraftState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val avatarScriptDraftState: StateFlow<GenerationState> = _avatarScriptDraftState.asStateFlow()

    private var didVerifyJob: Job? = null
    private var avatarVideoJob: Job? = null
    private var videoDownloadJob: Job? = null
    private var avatarScriptJob: Job? = null

    init {
        viewModelScope.launch {
            firestoreRepository.ensureUserPreferences(initialDisplayName)
        }
        viewModelScope.launch {
            firestoreRepository.observeUserPreferences(currentUserId)
                .catch { error ->
                    val fsErr = findFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Unable to observe user preferences", fsErr ?: error)
                }
                .collect { prefs: UserPreferences? ->
                    if (prefs != null) {
                        _selectedLanguage.value = prefs.appLanguage()
                        _autoSpeak.value = prefs.autoSpeak
                        _speechRate.value = prefs.speechRate.toFloat().coerceIn(0.5f, 2.0f)
                    }
                }
        }
    }

    // --- PREFERENCES ---

    fun setLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(language = language)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        _autoSpeak.value = enabled
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(autoSpeak = enabled)
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.0f)
        _speechRate.value = clamped
        viewModelScope.launch {
            firestoreRepository.updateUserPreferences(speechRate = clamped.toDouble())
        }
    }

    fun setAiModelMode(mode: AiModelMode) {
        _selectedAiModelMode.value = mode
    }

    // --- CONVERSATIONAL AVATAR PREFERENCES ---

    fun selectAvatarPreset(preset: AvatarPreset) {
        viewModelScope.launch {
            avatarPreferencesRepository.selectPreset(preset)
        }
    }

    fun uploadCustomAvatarPhoto(
        uri: Uri,
        successMessage: String,
        errorFallback: String
    ) {
        viewModelScope.launch {
            val result = avatarPreferencesRepository.saveCustomAvatarFromUri(uri)
            if (result.isSuccess) {
                emitEvent(successMessage)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: errorFallback)
            }
        }
    }

    fun updateCustomAvatarName(name: String) {
        viewModelScope.launch {
            avatarPreferencesRepository.updateCustomAvatarName(name)
        }
    }

    fun setVoiceConversationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            avatarPreferencesRepository.setVoiceConversationEnabled(enabled)
        }
    }

    // --- SEPARATE AI AVATAR VIDEO CREATOR (D-ID TALKS API) ---

    fun draftAvatarVideoScript(topic: String, language: AppLanguage) {
        val cleaned = topic.trim()
        if (cleaned.isEmpty()) return
        if (!isOnline.value) {
            _avatarScriptDraftState.value = GenerationState.Error(
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, language),
                isRetryable = true
            )
            return
        }

        avatarScriptJob?.cancel()
        avatarScriptJob = viewModelScope.launch {
            _avatarScriptDraftState.value = GenerationState.Loading
            var latest = ""
            try {
                val prompt = "Write a natural, engaging 20-second spoken talking-avatar video script (plain spoken dialogue only, no stage directions, no markdown, 45-70 words) about: $cleaned"
                aiRepository.streamAssistantReply(
                    persona = AgentPersona.GENERAL,
                    language = language,
                    history = emptyList(),
                    userMessage = prompt,
                    modelMode = _selectedAiModelMode.value
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Retrying -> {
                            _avatarScriptDraftState.value = GenerationState.Retrying(
                                attempt = event.attempt,
                                modelName = event.modelName
                            )
                        }
                        is AiStreamEvent.Partial -> {
                            latest = event.fullText
                            _avatarScriptDraftState.value = GenerationState.Streaming(
                                text = event.fullText,
                                modelName = event.modelName
                            )
                        }
                    }
                }
                _avatarScriptDraftState.value = GenerationState.Success(latest)
            } catch (e: CancellationException) {
                _avatarScriptDraftState.value = GenerationState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Avatar script drafting failed", e)
                _avatarScriptDraftState.value = mapGenerationError(e, language)
            }
        }
    }

    fun consumeAvatarScriptDraft() {
        _avatarScriptDraftState.value = GenerationState.Idle
    }

    fun verifyDidConnection() {
        if (!FeatureFlags.AVATAR_VIDEO_ENABLED) return
        val lang = _selectedLanguage.value
        if (!avatarVideoRepository.isApiConfigured()) {
            _didConnectionState.value = DidConnectionState.NotConfigured(
                when (lang) {
                    AppLanguage.GUJARATI -> "સુરક્ષિત D-ID બેકએન્ડ પ્રોક્સી (DID_BACKEND_PROXY_URL) સેટ નથી. DID_API_KEY ફક્ત Firebase Cloud Function બેકએન્ડ પર સેટ કરો."
                    AppLanguage.HINDI -> "सुरक्षित D-ID बैकएंड प्रॉक्सी (DID_BACKEND_PROXY_URL) सेट नहीं है। DID_API_KEY केवल Firebase Cloud Function बैकएंड पर सेट करें।"
                    AppLanguage.ENGLISH -> "Secure D-ID backend proxy (DID_BACKEND_PROXY_URL) is not configured. Keep DID_API_KEY only on the Firebase Cloud Function backend."
                }
            )
            return
        }
        if (!isOnline.value) {
            _didConnectionState.value = DidConnectionState.Error(
                kind = DidErrorKind.NETWORK,
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, lang)
            )
            return
        }

        didVerifyJob?.cancel()
        didVerifyJob = viewModelScope.launch {
            _didConnectionState.value = DidConnectionState.Checking
            try {
                val credits = avatarVideoRepository.fetchAccountCredits(lang)
                _didConnectionState.value = DidConnectionState.Ready(
                    credits = credits,
                    viaBackendProxy = avatarVideoRepository.isUsingBackendProxy()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: AvatarVideoRepository.MissingVideoApiKeyException) {
                _didConnectionState.value = DidConnectionState.NotConfigured(e.message)
            } catch (e: AvatarVideoRepository.DidApiException) {
                _didConnectionState.value = DidConnectionState.Error(
                    kind = e.kind,
                    message = e.message
                )
            } catch (e: Exception) {
                _didConnectionState.value = DidConnectionState.Error(
                    kind = DidErrorKind.SERVER_ERROR,
                    message = e.localizedMessage ?: "D-ID verification failed."
                )
            }
        }
    }

    fun generateTalkingAvatarVideo(
        presenterPreset: AvatarPreset,
        optionalHttpsSourceUrl: String?,
        scriptText: String,
        language: AppLanguage,
        voiceGender: VideoVoiceGender
    ) {
        if (!FeatureFlags.AVATAR_VIDEO_ENABLED) return
        if (!isOnline.value) {
            _avatarVideoState.value = AvatarVideoState.Error(
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, language),
                kind = DidErrorKind.NETWORK
            )
            return
        }

        val presenterDisplayName = if (presenterPreset == AvatarPreset.CUSTOM && avatarPreference.value.customAvatarName.isNotBlank()) {
            avatarPreference.value.customAvatarName
        } else {
            presenterPreset.defaultName(language)
        }

        avatarVideoJob?.cancel()
        _videoDownloadState.value = VideoDownloadState.Idle
        avatarVideoJob = viewModelScope.launch {
            _avatarVideoState.value = AvatarVideoState.Generating(
                statusMessage = when (language) {
                    AppLanguage.GUJARATI -> "D-ID Talks API સાથે કનેક્ટ થઈ રહ્યું છે..."
                    AppLanguage.HINDI -> "D-ID Talks API से कनेक्ट हो रहा है..."
                    AppLanguage.ENGLISH -> "Connecting to D-ID Talks Video API..."
                },
                progress = 0.08f,
                stage = VideoGenerationStage.PREPARING
            )
            try {
                val result = avatarVideoRepository.generateTalkingAvatarVideo(
                    presenterPreset = presenterPreset,
                    presenterDisplayName = presenterDisplayName,
                    customAvatarPath = avatarPreference.value.customAvatarPath,
                    optionalHttpsSourceUrl = optionalHttpsSourceUrl,
                    scriptText = scriptText,
                    language = language,
                    voiceGender = voiceGender,
                    onProgress = { stage, progress, status, talkId ->
                        _avatarVideoState.value = AvatarVideoState.Generating(
                            statusMessage = status,
                            progress = progress,
                            stage = stage,
                            talkId = talkId
                        )
                    }
                )
                _avatarVideoState.value = AvatarVideoState.Success(result)
                verifyDidConnection() // Refresh live credit count after generation
            } catch (e: CancellationException) {
                _avatarVideoState.value = AvatarVideoState.Idle
                throw e
            } catch (e: AvatarVideoRepository.MissingVideoApiKeyException) {
                _avatarVideoState.value = AvatarVideoState.Error(
                    message = e.message,
                    kind = DidErrorKind.MISSING_KEY,
                    isApiKeyMissing = true
                )
            } catch (e: AvatarVideoRepository.DidApiException) {
                _avatarVideoState.value = AvatarVideoState.Error(
                    message = e.message,
                    kind = e.kind,
                    isApiKeyMissing = e.kind == DidErrorKind.MISSING_KEY,
                    isInsufficientCredits = e.kind == DidErrorKind.INSUFFICIENT_CREDITS,
                    httpCode = e.httpCode
                )
                if (e.kind == DidErrorKind.INSUFFICIENT_CREDITS || e.kind == DidErrorKind.UNAUTHORIZED) {
                    _didConnectionState.value = DidConnectionState.Error(e.kind, e.message)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Avatar video generation error", e)
                _avatarVideoState.value = AvatarVideoState.Error(
                    message = e.localizedMessage ?: GeminiAiRepository.friendlyErrorMessage(AiErrorKind.UNKNOWN, language),
                    kind = DidErrorKind.SERVER_ERROR
                )
            }
        }
    }

    fun cancelTalkingAvatarVideo() {
        avatarVideoJob?.cancel()
        _avatarVideoState.value = AvatarVideoState.Idle
    }

    fun setExportAspectRatio(aspectRatio: VideoAspectRatio) {
        _selectedExportAspectRatio.value = aspectRatio
    }

    fun downloadAvatarVideo(
        result: AvatarVideoResult,
        aspectRatio: VideoAspectRatio = _selectedExportAspectRatio.value
    ) {
        if (!FeatureFlags.AVATAR_VIDEO_ENABLED) return
        val lang = _selectedLanguage.value
        videoDownloadJob?.cancel()
        videoDownloadJob = viewModelScope.launch {
            _videoDownloadState.value = VideoDownloadState.Downloading(
                progressPercent = 0,
                aspectRatio = aspectRatio
            )
            try {
                val (location, fileName) = avatarVideoRepository.exportVideoWithAspectRatio(
                    videoUrl = result.videoUrl,
                    talkId = result.talkId,
                    aspectRatio = aspectRatio,
                    language = lang,
                    onProgress = { pct, stageLabel ->
                        _videoDownloadState.value = VideoDownloadState.Downloading(
                            progressPercent = pct,
                            stageLabel = stageLabel,
                            aspectRatio = aspectRatio
                        )
                    }
                )
                _videoDownloadState.value = VideoDownloadState.Saved(
                    locationLabel = location,
                    fileName = fileName,
                    aspectRatio = aspectRatio
                )
                emitEvent(
                    when (lang) {
                        AppLanguage.GUJARATI -> "${aspectRatio.ratioLabel} વિડિઓ સેવ થયો: $location/$fileName"
                        AppLanguage.HINDI -> "${aspectRatio.ratioLabel} वीडियो सेव हो गया: $location/$fileName"
                        AppLanguage.ENGLISH -> "${aspectRatio.ratioLabel} MP4 exported to $location/$fileName"
                    }
                )
            } catch (e: CancellationException) {
                _videoDownloadState.value = VideoDownloadState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video export failed", e)
                val msg = e.localizedMessage ?: "Export failed"
                _videoDownloadState.value = VideoDownloadState.Error(msg)
                emitEvent(msg)
            }
        }
    }

    fun saveAvatarVideoToLibrary(result: AvatarVideoResult) {
        val lang = _selectedLanguage.value
        val ratio = _selectedExportAspectRatio.value
        val title = buildString {
            append("AI Avatar Video (${ratio.ratioLabel})")
            if (result.presenterName.isNotBlank()) {
                append(" • ")
                append(result.presenterName.substringBefore(" ("))
            }
        }.take(180)
        val content = buildString {
            appendLine("D-ID Talking Avatar Video")
            appendLine("Export Aspect Ratio: ${ratio.ratioLabel} (${ratio.resolutionLabel})")
            appendLine("Job ID: ${result.talkId}")
            appendLine("Voice: ${result.voiceId}")
            result.durationSeconds?.let { appendLine("Duration: ${"%.1f".format(it)}s") }
            appendLine()
            appendLine("MP4 Video URL:")
            appendLine(result.videoUrl)
            if (result.scriptText.isNotBlank()) {
                appendLine()
                appendLine("Spoken Script:")
                appendLine(result.scriptText)
            }
        }.trim()
        saveDraft(
            toolType = CreatorToolType.VEO_VIDEO_PROMPT.name,
            platform = SocialPlatform.GENERAL,
            language = result.language,
            title = title,
            promptInput = result.scriptText.take(2800),
            content = content,
            tags = listOf("avatar-video", "d-id", ratio.fileSuffix, result.language.name.lowercase()),
            successMessage = when (lang) {
                AppLanguage.GUJARATI -> "અવતાર વિડિઓ Saved લાઇબ્રેરીમાં સેવ થયો!"
                AppLanguage.HINDI -> "अवतार वीडियो Saved लाइब्रेरी में सेव हो गया!"
                AppLanguage.ENGLISH -> "Avatar video saved to your Saved library!"
            }
        )
    }

    fun resetAvatarVideoState() {
        avatarVideoJob?.cancel()
        videoDownloadJob?.cancel()
        _avatarVideoState.value = AvatarVideoState.Idle
        _videoDownloadState.value = VideoDownloadState.Idle
    }

    // --- MODULE 1: AI ASSISTANT CHAT ---

    fun selectPersona(persona: AgentPersona) {
        _selectedPersona.value = persona
    }

    fun startNewConversation(persona: AgentPersona = _selectedPersona.value) {
        chatJob?.cancel()
        lastFailedChatRetry = null
        _selectedPersona.value = persona
        _activeConversationId.value = null
        _chatStreamingState.value = GenerationState.Idle
    }

    fun selectConversation(conversation: ChatConversation) {
        chatJob?.cancel()
        lastFailedChatRetry = null
        _activeConversationId.value = conversation.id
        _selectedPersona.value = conversation.persona()
        _chatStreamingState.value = GenerationState.Idle
    }

    fun sendChatMessage(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        val lang = _selectedLanguage.value
        val persona = _selectedPersona.value
        val currentMessages = (activeMessagesState.value as? DataState.Success)?.data.orEmpty()

        if (!isOnline.value) {
            lastFailedChatRetry = PendingChatRetry(
                conversationId = _activeConversationId.value,
                userMessage = text,
                historyBeforeMessage = currentMessages,
                persona = persona,
                language = lang,
                messageCountAfterUser = currentMessages.size.toLong(),
                userMessageAlreadySaved = false
            )
            _chatStreamingState.value = GenerationState.Error(
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, lang),
                isRetryable = true
            )
            return
        }

        executeChatTurn(
            pending = PendingChatRetry(
                conversationId = _activeConversationId.value,
                userMessage = text,
                historyBeforeMessage = currentMessages,
                persona = persona,
                language = lang,
                messageCountAfterUser = currentMessages.size.toLong(),
                userMessageAlreadySaved = false
            )
        )
    }

    fun retryLastChatMessage(useFastModel: Boolean = false) {
        if (useFastModel) {
            _selectedAiModelMode.value = AiModelMode.FAST_LITE
        }
        val pending = lastFailedChatRetry ?: run {
            val messages = (activeMessagesState.value as? DataState.Success)?.data.orEmpty()
            val lastUserIndex = messages.indexOfLast { it.isFromUser() }
            if (lastUserIndex < 0) return
            PendingChatRetry(
                conversationId = _activeConversationId.value,
                userMessage = messages[lastUserIndex].content,
                historyBeforeMessage = messages.take(lastUserIndex),
                persona = _selectedPersona.value,
                language = _selectedLanguage.value,
                messageCountAfterUser = messages.size.toLong(),
                userMessageAlreadySaved = true
            )
        }

        if (!isOnline.value) {
            _chatStreamingState.value = GenerationState.Error(
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, _selectedLanguage.value),
                isRetryable = true
            )
            return
        }

        executeChatTurn(pending.copy(language = _selectedLanguage.value))
    }

    private fun executeChatTurn(pending: PendingChatRetry) {
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val lang = pending.language
            val persona = pending.persona
            val text = pending.userMessage

            _chatStreamingState.value = GenerationState.Loading

            var convId = pending.conversationId ?: _activeConversationId.value
            var messageCount = pending.messageCountAfterUser
            var userAlreadySaved = pending.userMessageAlreadySaved

            if (!userAlreadySaved) {
                // 1. Ensure conversation document exists
                if (convId.isNullOrBlank()) {
                    val created = firestoreRepository.createConversation(
                        title = text.take(80),
                        persona = persona,
                        language = lang,
                        initialPreview = text
                    )
                    convId = created.getOrElse { err ->
                        lastFailedChatRetry = pending.copy(userMessageAlreadySaved = false)
                        _chatStreamingState.value = GenerationState.Error(
                            message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.UNKNOWN, lang),
                            technicalDetail = err.localizedMessage,
                            isRetryable = true
                        )
                        return@launch
                    }
                    _activeConversationId.value = convId
                    messageCount = 0L
                }

                // 2. Persist user message once
                messageCount += 1L
                val userSaveResult = firestoreRepository.appendMessage(
                    conversationId = convId,
                    role = "USER",
                    content = text,
                    language = lang,
                    newMessageCount = messageCount
                )
                if (userSaveResult.isFailure) {
                    lastFailedChatRetry = pending.copy(
                        conversationId = convId,
                        userMessageAlreadySaved = false
                    )
                    _chatStreamingState.value = GenerationState.Error(
                        message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.UNKNOWN, lang),
                        technicalDetail = userSaveResult.exceptionOrNull()?.localizedMessage,
                        isRetryable = true
                    )
                    return@launch
                }
                userAlreadySaved = true
            }

            val savedRetryState = pending.copy(
                conversationId = convId,
                messageCountAfterUser = messageCount,
                userMessageAlreadySaved = true
            )

            // 3. Stream Gemini AI reply via Firebase AI Logic with auto-retry & fallback
            var finalReply = ""
            try {
                aiRepository.streamAssistantReply(
                    persona = persona,
                    language = lang,
                    history = pending.historyBeforeMessage,
                    userMessage = text,
                    modelMode = _selectedAiModelMode.value
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Retrying -> {
                            _chatStreamingState.value = GenerationState.Retrying(
                                attempt = event.attempt,
                                modelName = event.modelName
                            )
                        }
                        is AiStreamEvent.Partial -> {
                            finalReply = event.fullText
                            _chatStreamingState.value = GenerationState.Streaming(
                                text = event.fullText,
                                modelName = event.modelName
                            )
                        }
                    }
                }

                // 4. Persist AI response
                val targetConvId = convId
                if (!targetConvId.isNullOrBlank()) {
                    messageCount += 1L
                    val aiSaveResult = firestoreRepository.appendMessage(
                        conversationId = targetConvId,
                        role = "MODEL",
                        content = finalReply,
                        language = lang,
                        newMessageCount = messageCount
                    )
                    val savedMsgId = aiSaveResult.getOrNull() ?: "latest_reply"
                    if ((_autoSpeak.value || avatarPreference.value.voiceConversationEnabled) &&
                        finalReply.isNotBlank()
                    ) {
                        _autoSpeakSignal.tryEmit(savedMsgId to finalReply)
                    }
                }

                lastFailedChatRetry = null
                _chatStreamingState.value = GenerationState.Idle
            } catch (e: CancellationException) {
                _chatStreamingState.value = GenerationState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation error", e)
                lastFailedChatRetry = savedRetryState
                _chatStreamingState.value = mapGenerationError(e, lang)
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            val result = firestoreRepository.deleteConversation(conversationId)
            if (result.isFailure) {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Could not delete chat")
            }
        }
    }

    fun clearAllChatHistory(successMessage: String) {
        chatJob?.cancel()
        viewModelScope.launch {
            _activeConversationId.value = null
            _chatStreamingState.value = GenerationState.Idle
            val result = firestoreRepository.clearAllConversations()
            if (result.isSuccess) {
                emitEvent(successMessage)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to clear chat history")
            }
        }
    }

    // --- MODULE 1: PERSONAL NOTES, REMINDERS & TASKS ---

    fun savePersonalItem(
        itemId: String? = null,
        itemType: PersonalItemType,
        category: TaskCategory = if (itemType == PersonalItemType.REMINDER) TaskCategory.REMINDERS else TaskCategory.PERSONAL,
        title: String,
        content: String,
        completed: Boolean = false,
        dueDateText: String? = null,
        priority: PriorityLevel = PriorityLevel.MEDIUM,
        successMessage: String
    ) {
        viewModelScope.launch {
            val result = firestoreRepository.savePersonalItem(
                itemId = itemId,
                itemType = itemType,
                category = category,
                title = title,
                content = content,
                completed = completed,
                dueDateText = dueDateText,
                priority = priority
            )
            if (result.isSuccess) {
                emitEvent(successMessage)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to save item")
            }
        }
    }

    fun togglePersonalItem(item: PersonalItem) {
        viewModelScope.launch {
            val result = firestoreRepository.togglePersonalItemCompleted(item.id, !item.completed)
            if (result.isFailure) {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to update status")
            }
        }
    }

    fun deletePersonalItem(itemId: String) {
        viewModelScope.launch {
            val result = firestoreRepository.deletePersonalItem(itemId)
            if (result.isSuccess) {
                emitEvent(com.example.core.AppStrings.of(_selectedLanguage.value).deletedMsg)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to delete item")
            }
        }
    }

    // --- MODULE 2: SOCIAL MEDIA CREATOR STUDIO ---

    fun openCreatorTool(tool: CreatorToolType, prefillTopic: String? = null) {
        creatorJob?.cancel()
        _activeCreatorTool.value = tool
        _creatorGenerationState.value = GenerationState.Idle
        _creatorEditableOutput.value = ""
        if (!prefillTopic.isNullOrBlank()) {
            _creatorLastPrompt.value = prefillTopic
        }
    }

    fun closeCreatorTool() {
        creatorJob?.cancel()
        _activeCreatorTool.value = null
    }

    fun updateEditableCreatorOutput(newText: String) {
        _creatorEditableOutput.value = newText
    }

    fun generateCreatorContent(request: CreatorRequest) {
        if (request.topic.isBlank()) return
        lastCreatorRequest = request
        val lang = _selectedLanguage.value
        if (!isOnline.value) {
            _creatorGenerationState.value = GenerationState.Error(
                message = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.NETWORK, lang),
                isRetryable = true
            )
            return
        }

        creatorJob?.cancel()
        _creatorLastPrompt.value = request.topic
        creatorJob = viewModelScope.launch {
            _creatorGenerationState.value = GenerationState.Loading
            _creatorEditableOutput.value = ""
            var latest = ""
            var usedModel = ""
            try {
                aiRepository.streamCreatorOutput(
                    request = request,
                    modelMode = _selectedAiModelMode.value
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Retrying -> {
                            _creatorGenerationState.value = GenerationState.Retrying(
                                attempt = event.attempt,
                                modelName = event.modelName
                            )
                        }
                        is AiStreamEvent.Partial -> {
                            latest = event.fullText
                            usedModel = event.modelName
                            _creatorEditableOutput.value = event.fullText
                            _creatorGenerationState.value = GenerationState.Streaming(
                                text = event.fullText,
                                modelName = event.modelName
                            )
                        }
                    }
                }
                _creatorGenerationState.value = GenerationState.Success(latest, usedModel)
            } catch (e: CancellationException) {
                _creatorGenerationState.value = GenerationState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Creator AI generation failed", e)
                _creatorGenerationState.value = mapGenerationError(e, lang)
            }
        }
    }

    fun retryLastCreatorGeneration(useFastModel: Boolean = false) {
        if (useFastModel) {
            _selectedAiModelMode.value = AiModelMode.FAST_LITE
        }
        val req = lastCreatorRequest ?: return
        generateCreatorContent(req)
    }

    private fun mapGenerationError(error: Throwable, language: AppLanguage): GenerationState.Error {
        val kind = GeminiAiRepository.classifyError(error)
        val friendly = GeminiAiRepository.friendlyErrorMessage(kind, language)
        val detail = (error as? AiGenerationException)?.technicalMessage
            ?: GeminiAiRepository.extractTechnicalDetail(error)
        val canSwitchFast = (kind == AiErrorKind.HIGH_DEMAND || kind == AiErrorKind.TIMEOUT) &&
            _selectedAiModelMode.value != AiModelMode.FAST_LITE
        return GenerationState.Error(
            message = friendly,
            technicalDetail = detail,
            isRetryable = true,
            canSwitchFastModel = canSwitchFast
        )
    }

    // --- SAVED DRAFTS & CONTENT CALENDAR ---

    fun saveDraft(
        draftId: String? = null,
        toolType: String,
        platform: SocialPlatform,
        language: AppLanguage = _selectedLanguage.value,
        title: String,
        promptInput: String,
        content: String,
        tags: List<String> = emptyList(),
        successMessage: String
    ) {
        viewModelScope.launch {
            val result = firestoreRepository.saveDraft(
                draftId = draftId,
                toolType = toolType,
                platform = platform,
                language = language,
                title = title,
                promptInput = promptInput,
                content = content,
                tags = tags
            )
            if (result.isSuccess) {
                emitEvent(successMessage)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to save draft")
            }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            val result = firestoreRepository.deleteDraft(draftId)
            if (result.isSuccess) {
                emitEvent(com.example.core.AppStrings.of(_selectedLanguage.value).deletedMsg)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to delete draft")
            }
        }
    }

    fun saveCalendarEntry(
        entryId: String? = null,
        title: String,
        platform: SocialPlatform,
        scheduledDate: String,
        status: CalendarStatus,
        notes: String,
        linkedDraftId: String? = null,
        successMessage: String
    ) {
        viewModelScope.launch {
            val result = firestoreRepository.saveCalendarEntry(
                entryId = entryId,
                title = title,
                platform = platform,
                scheduledDate = scheduledDate,
                status = status,
                notes = notes,
                linkedDraftId = linkedDraftId
            )
            if (result.isSuccess) {
                emitEvent(successMessage)
            } else {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to save calendar item")
            }
        }
    }

    fun advanceCalendarStatus(entry: CalendarEntry) {
        viewModelScope.launch {
            val result = firestoreRepository.updateCalendarStatus(entry.id, entry.statusEnum().next())
            if (result.isFailure) {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to update status")
            }
        }
    }

    fun deleteCalendarEntry(entryId: String) {
        viewModelScope.launch {
            val result = firestoreRepository.deleteCalendarEntry(entryId)
            if (result.isFailure) {
                emitEvent(result.exceptionOrNull()?.localizedMessage ?: "Failed to delete calendar entry")
            }
        }
    }

    fun emitEvent(message: String) {
        _events.tryEmit(message)
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toDataStateFlow(
        fallbackError: String
    ): StateFlow<DataState<T>> =
        this.map<T, DataState<T>> { DataState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, fallbackError)) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataState.Loading
            )

    private fun unwrapFirestoreError(error: Throwable, fallbackMessage: String): DataState.Error {
        val firestoreError = findFirestoreException(error)
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackMessage, rootError)
        return DataState.Error(rootError.localizedMessage ?: fallbackMessage)
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
