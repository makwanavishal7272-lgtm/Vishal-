package com.example

import android.os.Bundle
import android.view.ActionMode
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.ConnectivityObserver
import com.example.core.FeatureFlags
import com.example.core.VoiceController
import com.example.core.configureAppCheck
import com.example.data.AvatarPreference
import com.example.data.AvatarPreferencesRepository
import com.example.data.AvatarVideoRepository
import com.example.data.AvatarVideoState
import com.example.data.DidConnectionState
import com.example.data.FirestoreRepository
import com.example.data.GeminiAiRepository
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SocialPlatform
import com.example.data.VideoAspectRatio
import com.example.data.VideoDownloadState
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.components.CosmicBackground
import com.example.ui.components.OfflineBanner
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.AppScreen
import com.example.ui.navigation.NavigationHost
import com.example.ui.navigation.navigateToScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AvatarScreen
import com.example.ui.screens.CreatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VishalAiTheme
import com.example.viewmodel.DataState
import com.example.viewmodel.GenerationState
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var activeActionMode: ActionMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring BEFORE Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        setContent {
            VishalAiTheme {
                val textToolbar = LocalTextToolbar.current
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, textToolbar) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                            runCatching { textToolbar.hide() }
                            dismissActiveActionMode()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        runCatching { textToolbar.hide() }
                        dismissActiveActionMode()
                    }
                }
                VishalAiRoot()
            }
        }
    }

    override fun onActionModeStarted(mode: ActionMode?) {
        super.onActionModeStarted(mode)
        activeActionMode = mode
    }

    override fun onActionModeFinished(mode: ActionMode?) {
        if (activeActionMode == mode) {
            activeActionMode = null
        }
        super.onActionModeFinished(mode)
    }

    override fun onPause() {
        dismissActiveActionMode()
        super.onPause()
    }

    override fun onStop() {
        dismissActiveActionMode()
        super.onStop()
    }

    override fun finish() {
        dismissActiveActionMode()
        super.finish()
    }

    override fun onDetachedFromWindow() {
        dismissActiveActionMode()
        super.onDetachedFromWindow()
    }

    override fun onDestroy() {
        dismissActiveActionMode()
        super.onDestroy()
    }

    private fun dismissActiveActionMode() {
        val mode = activeActionMode ?: return
        activeActionMode = null
        runCatching { mode.finish() }
    }
}

@Composable
private fun VishalAiRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userName = user.displayName ?: "",
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    firestoreRepository = FirestoreRepository(db),
                    aiRepository = GeminiAiRepository(),
                    avatarPreferencesRepository = AvatarPreferencesRepository(app),
                    avatarVideoRepository = AvatarVideoRepository(app),
                    connectivityObserver = ConnectivityObserver(app),
                    currentUserId = currentUserId,
                    initialDisplayName = userName.ifBlank { null }
                )
            }
        }
    )

    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeak.collectAsStateWithLifecycle()
    val speechRate by viewModel.speechRate.collectAsStateWithLifecycle()
    val selectedAiModelMode by viewModel.selectedAiModelMode.collectAsStateWithLifecycle()
    val avatarPreference by viewModel.avatarPreference.collectAsStateWithLifecycle()
    val didConnectionState by viewModel.didConnectionState.collectAsStateWithLifecycle()
    val avatarVideoState by viewModel.avatarVideoState.collectAsStateWithLifecycle()
    val videoDownloadState by viewModel.videoDownloadState.collectAsStateWithLifecycle()
    val selectedExportAspectRatio by viewModel.selectedExportAspectRatio.collectAsStateWithLifecycle()
    val avatarScriptDraftState by viewModel.avatarScriptDraftState.collectAsStateWithLifecycle()
    val selectedPersona by viewModel.selectedPersona.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val chatStreamingState by viewModel.chatStreamingState.collectAsStateWithLifecycle()
    val personalItemsState by viewModel.personalItemsState.collectAsStateWithLifecycle()
    val savedDraftsState by viewModel.savedDraftsState.collectAsStateWithLifecycle()
    val calendarEntriesState by viewModel.calendarEntriesState.collectAsStateWithLifecycle()
    val activeCreatorTool by viewModel.activeCreatorTool.collectAsStateWithLifecycle()
    val creatorGenerationState by viewModel.creatorGenerationState.collectAsStateWithLifecycle()
    val creatorEditableOutput by viewModel.creatorEditableOutput.collectAsStateWithLifecycle()
    val creatorLastPrompt by viewModel.creatorLastPrompt.collectAsStateWithLifecycle()

    val voiceSession by voiceController.voiceSession.collectAsStateWithLifecycle()
    val speakingItemId by voiceController.speakingItemId.collectAsStateWithLifecycle()

    LaunchedEffect(speechRate) {
        voiceController.setSpeechRate(speechRate)
    }

    LaunchedEffect(avatarPreference.selectedPreset) {
        voiceController.setPitch(avatarPreference.selectedPreset.ttsPitch)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(language) {
        viewModel.autoSpeakSignal.collect { (msgId, text) ->
            voiceController.speak(
                text = text,
                language = language,
                itemId = msgId
            )
        }
    }

    val copy = AppStrings.of(language)
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentScreen = AppScreen.fromRoute(navBackStackEntry?.destination?.route)
    var triggerVoiceOnAssistant by remember { mutableStateOf(false) }

    val textToolbar = LocalTextToolbar.current
    LaunchedEffect(currentScreen) {
        runCatching { textToolbar.hide() }
        if (!(currentScreen == AppScreen.Assistant && triggerVoiceOnAssistant)) {
            voiceController.cancelListening()
        }
    }

    val conversations = (conversationsState as? DataState.Success)?.data.orEmpty()
    val personalItems = (personalItemsState as? DataState.Success)?.data.orEmpty()
    val savedDrafts = (savedDraftsState as? DataState.Success)?.data.orEmpty()
    val calendarEntries = (calendarEntriesState as? DataState.Success)?.data.orEmpty()

    CosmicBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = CharcoalSurface,
                            contentColor = PureWhite,
                            actionColor = PureWhite
                        )
                    }
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = NeutralBorder)
                            NavigationBar(
                                containerColor = PureBlack,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                AppScreen.topLevelDestinations.forEach { screen ->
                                    val selected = screen == currentScreen
                                    val label = screen.label(copy)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navController.navigateToScreen(screen) },
                                        modifier = Modifier.testTag(screen.testTag),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PureBlack,
                                            selectedTextColor = PureWhite,
                                            indicatorColor = PureWhite,
                                            unselectedIconColor = LightGray,
                                            unselectedTextColor = LightGray
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = PureBlack,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            AppScreen.topLevelDestinations.forEach { screen ->
                                val selected = screen == currentScreen
                                val label = screen.label(copy)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navController.navigateToScreen(screen) },
                                    modifier = Modifier.testTag(screen.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = PureBlack,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = PureWhite,
                                        unselectedIconColor = LightGray,
                                        unselectedTextColor = LightGray
                                    )
                                )
                            }
                        }
                        VerticalDivider(thickness = 1.dp, color = NeutralBorder)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            OfflineBanner(
                                visible = !isOnline,
                                message = copy.offlineBanner
                            )

                            NavigationHost(
                                navController = navController,
                                modifier = Modifier.weight(1f),
                                homeContent = {
                                    HomeScreen(
                                        displayName = userName,
                                        language = language,
                                        chatCount = conversations.size,
                                        personalItems = personalItems,
                                        draftCount = savedDrafts.size,
                                        calendarEntries = calendarEntries,
                                        avatarPreference = avatarPreference,
                                        onOpenAvatarStudio = {
                                            navController.navigate(AppScreen.ROUTE_AVATAR) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenAvatarVideoCreator = {
                                            navController.navigate(AppScreen.ROUTE_AVATAR_VIDEO) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onSelectLanguage = viewModel::setLanguage,
                                        onQuickVoiceAsk = {
                                            triggerVoiceOnAssistant = true
                                            navController.navigateToScreen(AppScreen.Assistant)
                                        },
                                        onOpenPersona = { persona ->
                                            viewModel.startNewConversation(persona)
                                            navController.navigateToScreen(AppScreen.Assistant)
                                        },
                                        onOpenCreatorTool = { tool ->
                                            viewModel.openCreatorTool(tool)
                                            navController.navigateToScreen(AppScreen.Creator)
                                        },
                                        onViewAllCreator = {
                                            viewModel.closeCreatorTool()
                                            navController.navigateToScreen(AppScreen.Creator)
                                        },
                                        onViewSaved = {
                                            navController.navigateToScreen(AppScreen.Saved)
                                        },
                                        onTogglePersonalItem = viewModel::togglePersonalItem
                                    )
                                },
                                assistantContent = {
                                    AssistantScreen(
                                        language = language,
                                        selectedPersona = selectedPersona,
                                        conversationsState = conversationsState,
                                        activeConversationId = activeConversationId,
                                        messagesState = activeMessagesState,
                                        streamingState = chatStreamingState,
                                        personalItemsState = personalItemsState,
                                        voiceController = voiceController,
                                        voiceSession = voiceSession,
                                        speakingItemId = speakingItemId,
                                        autoTriggerVoice = triggerVoiceOnAssistant,
                                        onConsumeAutoTriggerVoice = { triggerVoiceOnAssistant = false },
                                        onSelectPersona = viewModel::selectPersona,
                                        onNewChat = { viewModel.startNewConversation(selectedPersona) },
                                        onSelectConversation = viewModel::selectConversation,
                                        onDeleteConversation = viewModel::deleteConversation,
                                        onClearAllChats = {
                                            viewModel.clearAllChatHistory(copy.clearAllHistory)
                                        },
                                        onSendMessage = viewModel::sendChatMessage,
                                        onSaveMessageAsNote = { content ->
                                            viewModel.savePersonalItem(
                                                itemType = PersonalItemType.NOTE,
                                                title = content.lineSequence().firstOrNull()?.take(80)
                                                    ?: "AI Note",
                                                content = content,
                                                priority = PriorityLevel.MEDIUM,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onSaveMessageAsDraft = { content ->
                                            viewModel.saveDraft(
                                                toolType = "CHAT_EXPORT",
                                                platform = SocialPlatform.GENERAL,
                                                language = language,
                                                title = content.lineSequence().firstOrNull()?.take(80)
                                                    ?: "AI Reply",
                                                promptInput = selectedPersona.title(language),
                                                content = content,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onSavePersonalItem = { id, type, title, content, completed, due, priority ->
                                            viewModel.savePersonalItem(
                                                itemId = id,
                                                itemType = type,
                                                title = title,
                                                content = content,
                                                completed = completed,
                                                dueDateText = due,
                                                priority = priority,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onTogglePersonalItem = viewModel::togglePersonalItem,
                                        onDeletePersonalItem = viewModel::deletePersonalItem,
                                        onShowMessage = viewModel::emitEvent,
                                        avatarPreference = avatarPreference,
                                        onOpenAvatarStudio = {
                                            navController.navigate(AppScreen.ROUTE_AVATAR) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onRetryLastMessage = {
                                            viewModel.retryLastChatMessage(useFastModel = false)
                                        },
                                        onRetryWithFastModel = {
                                            viewModel.retryLastChatMessage(useFastModel = true)
                                        }
                                    )
                                },
                                creatorContent = {
                                    CreatorScreen(
                                        appLanguage = language,
                                        activeTool = activeCreatorTool,
                                        generationState = creatorGenerationState,
                                        editableOutput = creatorEditableOutput,
                                        lastPrompt = creatorLastPrompt,
                                        voiceController = voiceController,
                                        voiceSession = voiceSession,
                                        speakingItemId = speakingItemId,
                                        onOpenTool = { viewModel.openCreatorTool(it) },
                                        onCloseTool = viewModel::closeCreatorTool,
                                        onGenerate = viewModel::generateCreatorContent,
                                        onUpdateEditableOutput = viewModel::updateEditableCreatorOutput,
                                        onSaveDraft = { tool, plat, lang, title, prompt, content ->
                                            viewModel.saveDraft(
                                                toolType = tool.name,
                                                platform = plat,
                                                language = lang,
                                                title = title,
                                                promptInput = prompt,
                                                content = content,
                                                tags = listOf(plat.name.lowercase(), tool.name.lowercase()),
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onAddToCalendar = { title, plat, date, status, notes ->
                                            viewModel.saveCalendarEntry(
                                                title = title,
                                                platform = plat,
                                                scheduledDate = date,
                                                status = status,
                                                notes = notes,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onShowMessage = viewModel::emitEvent,
                                        onRetryLastGeneration = {
                                            viewModel.retryLastCreatorGeneration(useFastModel = false)
                                        },
                                        onRetryWithFastModel = {
                                            viewModel.retryLastCreatorGeneration(useFastModel = true)
                                        }
                                    )
                                },
                                savedContent = {
                                    SavedScreen(
                                        language = language,
                                        draftsState = savedDraftsState,
                                        calendarState = calendarEntriesState,
                                        personalItemsState = personalItemsState,
                                        voiceController = voiceController,
                                        voiceSession = voiceSession,
                                        speakingItemId = speakingItemId,
                                        onUpdateDraft = { draft, newTitle, newContent ->
                                            viewModel.saveDraft(
                                                draftId = draft.id,
                                                toolType = draft.toolType,
                                                platform = draft.platformEnum(),
                                                language = draft.appLanguage(),
                                                title = newTitle,
                                                promptInput = draft.promptInput,
                                                content = newContent,
                                                tags = draft.tags,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onDeleteDraft = viewModel::deleteDraft,
                                        onSaveCalendarEntry = { id, title, plat, date, status, notes, linked ->
                                            viewModel.saveCalendarEntry(
                                                entryId = id,
                                                title = title,
                                                platform = plat,
                                                scheduledDate = date,
                                                status = status,
                                                notes = notes,
                                                linkedDraftId = linked,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onAdvanceCalendarStatus = viewModel::advanceCalendarStatus,
                                        onDeleteCalendarEntry = viewModel::deleteCalendarEntry,
                                        onSavePersonalItem = { id, type, title, content, completed, due, priority ->
                                            viewModel.savePersonalItem(
                                                itemId = id,
                                                itemType = type,
                                                title = title,
                                                content = content,
                                                completed = completed,
                                                dueDateText = due,
                                                priority = priority,
                                                successMessage = copy.savedMsg
                                            )
                                        },
                                        onTogglePersonalItem = viewModel::togglePersonalItem,
                                        onDeletePersonalItem = viewModel::deletePersonalItem,
                                        onShowMessage = viewModel::emitEvent
                                    )
                                },
                                settingsContent = {
                                    SettingsScreen(
                                        userName = userName,
                                        userEmail = userEmail,
                                        language = language,
                                        autoSpeak = autoSpeak,
                                        speechRate = speechRate,
                                        isOnline = isOnline,
                                        selectedAiModelMode = selectedAiModelMode,
                                        onSelectAiModelMode = viewModel::setAiModelMode,
                                        onSelectLanguage = viewModel::setLanguage,
                                        onToggleAutoSpeak = viewModel::setAutoSpeak,
                                        onChangeSpeechRate = viewModel::setSpeechRate,
                                        onTestVoice = {
                                            val sample = when (language) {
                                                AppLanguage.GUJARATI -> "નમસ્તે! વિશાલ AI એજન્ટ તમારી મદદ માટે તૈયાર છે."
                                                AppLanguage.HINDI -> "नमस्ते! विशाल AI एजेंट आपकी सहायता के लिए तैयार है।"
                                                AppLanguage.ENGLISH -> "Hello! Vishal AI Agent is ready to assist you."
                                            }
                                            voiceController.speak(
                                                text = sample,
                                                language = language,
                                                itemId = "settings_voice_test",
                                                onError = viewModel::emitEvent
                                            )
                                        },
                                        onClearAllChats = {
                                            viewModel.clearAllChatHistory(copy.clearAllHistory)
                                        },
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onBeforeSignOut = {
                                                    voiceController.cancelListening()
                                                    voiceController.stopSpeaking()
                                                }
                                            )
                                        }
                                    )
                                },
                                avatarContent = {
                                    AvatarStudioRoute(
                                        initialTab = 0,
                                        language = language,
                                        avatarPreference = avatarPreference,
                                        isVideoApiConfigured = viewModel.isAvatarVideoApiConfigured,
                                        isUsingBackendProxy = viewModel.isUsingBackendProxy,
                                        didConnectionState = didConnectionState,
                                        avatarVideoState = avatarVideoState,
                                        videoDownloadState = videoDownloadState,
                                        selectedExportAspectRatio = selectedExportAspectRatio,
                                        avatarScriptDraftState = avatarScriptDraftState,
                                        voiceController = voiceController,
                                        speakingItemId = speakingItemId,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onStartConversationWithAvatar = { startVoice ->
                                            if (startVoice) {
                                                triggerVoiceOnAssistant = true
                                            }
                                            navController.navigateToScreen(AppScreen.Assistant)
                                        }
                                    )
                                },
                                avatarVideoContent = {
                                    AvatarStudioRoute(
                                        initialTab = if (FeatureFlags.AVATAR_VIDEO_ENABLED) 1 else 0,
                                        language = language,
                                        avatarPreference = avatarPreference,
                                        isVideoApiConfigured = viewModel.isAvatarVideoApiConfigured,
                                        isUsingBackendProxy = viewModel.isUsingBackendProxy,
                                        didConnectionState = didConnectionState,
                                        avatarVideoState = avatarVideoState,
                                        videoDownloadState = videoDownloadState,
                                        selectedExportAspectRatio = selectedExportAspectRatio,
                                        avatarScriptDraftState = avatarScriptDraftState,
                                        voiceController = voiceController,
                                        speakingItemId = speakingItemId,
                                        viewModel = viewModel,
                                        onBack = { navController.popBackStack() },
                                        onStartConversationWithAvatar = { startVoice ->
                                            if (startVoice) {
                                                triggerVoiceOnAssistant = true
                                            }
                                            navController.navigateToScreen(AppScreen.Assistant)
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarStudioRoute(
    initialTab: Int,
    language: AppLanguage,
    avatarPreference: AvatarPreference,
    isVideoApiConfigured: Boolean,
    isUsingBackendProxy: Boolean,
    didConnectionState: DidConnectionState,
    avatarVideoState: AvatarVideoState,
    videoDownloadState: VideoDownloadState,
    selectedExportAspectRatio: VideoAspectRatio,
    avatarScriptDraftState: GenerationState,
    voiceController: VoiceController,
    speakingItemId: String?,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onStartConversationWithAvatar: (Boolean) -> Unit
) {
    AvatarScreen(
        language = language,
        avatarPreference = avatarPreference,
        isVideoApiConfigured = isVideoApiConfigured,
        isUsingBackendProxy = isUsingBackendProxy,
        didConnectionState = didConnectionState,
        avatarVideoState = avatarVideoState,
        videoDownloadState = videoDownloadState,
        avatarScriptDraftState = avatarScriptDraftState,
        voiceController = voiceController,
        speakingItemId = speakingItemId,
        selectedExportAspectRatio = selectedExportAspectRatio,
        onSelectExportAspectRatio = viewModel::setExportAspectRatio,
        initialTab = initialTab,
        onBack = onBack,
        onSelectPreset = viewModel::selectAvatarPreset,
        onUploadCustomPhoto = { uri ->
            val okMsg = when (language) {
                AppLanguage.GUJARATI -> "કસ્ટમ અવતાર ફોટો સેવ થયો!"
                AppLanguage.HINDI -> "कस्टम अवतार फोटो सेव हो गया!"
                AppLanguage.ENGLISH -> "Custom avatar photo saved!"
            }
            val errMsg = when (language) {
                AppLanguage.GUJARATI -> "ફોટો સેવ થઈ શક્યો નહીં."
                AppLanguage.HINDI -> "फोटो सेव नहीं हो सकी।"
                AppLanguage.ENGLISH -> "Could not save avatar photo."
            }
            viewModel.uploadCustomAvatarPhoto(uri, okMsg, errMsg)
        },
        onUpdateCustomName = viewModel::updateCustomAvatarName,
        onToggleVoiceConversation = viewModel::setVoiceConversationEnabled,
        onStartConversationWithAvatar = onStartConversationWithAvatar,
        onVerifyDidConnection = viewModel::verifyDidConnection,
        onDraftVideoScript = viewModel::draftAvatarVideoScript,
        onConsumeVideoScriptDraft = viewModel::consumeAvatarScriptDraft,
        onGenerateTalkingVideo = viewModel::generateTalkingAvatarVideo,
        onCancelVideoGeneration = viewModel::cancelTalkingAvatarVideo,
        onDownloadVideo = { result -> viewModel.downloadAvatarVideo(result, selectedExportAspectRatio) },
        onSaveVideoToLibrary = viewModel::saveAvatarVideoToLibrary,
        onResetVideoState = viewModel::resetAvatarVideoState,
        onShowMessage = viewModel::emitEvent
    )
}
