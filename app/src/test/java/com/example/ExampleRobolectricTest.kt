package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.VoiceController
import com.example.core.VoiceRecognitionPhase
import com.example.core.VoiceSessionState
import com.example.data.AgentPersona
import com.example.data.AiErrorKind
import com.example.data.AvatarPreference
import com.example.data.AvatarPreset
import com.example.data.AvatarVideoRepository
import com.example.data.AvatarVideoResult
import com.example.data.AvatarVideoState
import com.example.data.CalendarEntry
import com.example.data.CalendarStatus
import com.example.data.ChatMessage
import com.example.data.CreatorRequest
import com.example.data.CreatorToolType
import com.example.data.DidConnectionState
import com.example.data.DidCreditsInfo
import com.example.data.DidErrorKind
import com.example.data.GeminiAiRepository
import com.example.data.PersonalItem
import com.example.data.PersonalItemType
import com.example.data.SavedDraft
import com.example.data.SocialPlatform
import com.example.data.VideoDownloadState
import com.example.data.VideoGenerationStage
import androidx.compose.material3.Text
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.DidVideoStatusTracker
import com.example.ui.components.copyToClipboard
import com.example.ui.components.sharePlainText
import com.example.ui.navigation.AppScreen
import com.example.ui.navigation.NavigationHost
import com.example.ui.navigation.navigateToScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AvatarScreen
import com.example.ui.screens.CreatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VishalAiTheme
import com.example.viewmodel.DataState
import com.example.viewmodel.GenerationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app metadata and Firebase applet configuration resources are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Vishal AI Agent", context.getString(R.string.app_name))

        val dbId = context.getString(R.string.firestore_database_id)
        val siteKey = context.getString(R.string.recaptcha_site_key)
        assertTrue(dbId.isNotBlank())
        assertTrue(siteKey.isNotBlank())
    }

    @Test
    fun `copyToClipboard and sharePlainText invoke real Android clipboard and share chooser`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleText = "સફળતા માટે દરરોજ નાના પગલાં ભરો!"

        copyToClipboard(context, "Vishal AI", sampleText)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        assertNotNull(clip)
        assertEquals(sampleText, clip?.getItemAt(0)?.text?.toString())

        sharePlainText(context, "Vishal AI Post", sampleText)
        val startedIntent = shadowOf(context as android.app.Application).nextStartedActivity
        assertNotNull(startedIntent)
        assertEquals(Intent.ACTION_CHOOSER, startedIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = startedIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        assertEquals("text/plain", targetIntent?.type)
        assertEquals(sampleText, targetIntent?.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `VoiceController builds multilingual SpeechRecognizer intents cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = VoiceController(context)
        try {
            val guIntent = controller.buildRecognizerIntent(AppLanguage.GUJARATI)
            assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, guIntent.action)
            assertEquals("gu-IN", guIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            assertEquals(true, guIntent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
            assertEquals(context.packageName, guIntent.getStringExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE))

            val hiIntent = controller.buildRecognizerIntent(AppLanguage.HINDI)
            assertEquals("hi-IN", hiIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))

            val enIntent = controller.buildRecognizerIntent(AppLanguage.ENGLISH)
            assertEquals("en-US", enIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
        } finally {
            controller.release()
        }
    }

    @Test
    fun `AvatarVideoRepository validates secure backend proxy URLs and classifies server secret errors`() {
        assertTrue(
            AvatarVideoRepository.isValidProxyUrl("https://us-central1-gen-lang-client-0435375275.cloudfunctions.net/didProxy")
        )
        assertEquals(false, AvatarVideoRepository.isValidProxyUrl(""))
        assertEquals(false, AvatarVideoRepository.isValidProxyUrl("YOUR_DID_BACKEND_PROXY_URL"))
        assertEquals(false, AvatarVideoRepository.isValidProxyUrl("http://insecure.example.com/didProxy"))
        assertEquals(false, AvatarVideoRepository.isValidProxyUrl("https://localhost:8080/didProxy"))
        assertEquals(false, AvatarVideoRepository.isValidProxyUrl("https://169.254.169.254/latest"))

        assertEquals(
            DidErrorKind.MISSING_KEY,
            AvatarVideoRepository.classifyDidError(
                503,
                """{"error_code":"SERVER_SECRET_MISSING","message":"Server secret DID_API_KEY is not configured."}"""
            )
        )
        assertEquals(
            DidErrorKind.UNAUTHORIZED,
            AvatarVideoRepository.classifyDidError(401, """{"message":"Unauthorized"}""")
        )
        assertEquals(
            DidErrorKind.INSUFFICIENT_CREDITS,
            AvatarVideoRepository.classifyDidError(402, """{"description":"Insufficient credits"}""")
        )
    }

    @Test
    fun `HomeScreen hides paused AI Avatar Video by default and shows Assistant, Creator Hub, Avatar, and core tools`() {
        var openedAvatarStudio = false
        var openedAssistant = false
        var openedCreatorHub = false
        var openedTool: CreatorToolType? = null

        assertEquals(false, com.example.core.FeatureFlags.AVATAR_VIDEO_ENABLED)

        composeTestRule.setContent {
            VishalAiTheme {
                HomeScreen(
                    displayName = "Vishal",
                    language = AppLanguage.GUJARATI,
                    chatCount = 2,
                    personalItems = emptyList(),
                    draftCount = 1,
                    calendarEntries = emptyList(),
                    avatarPreference = AvatarPreference(selectedPreset = AvatarPreset.FEMALE),
                    onOpenAvatarStudio = { openedAvatarStudio = true },
                    onOpenAvatarVideoCreator = {},
                    onSelectLanguage = {},
                    onQuickVoiceAsk = {},
                    onOpenPersona = { openedAssistant = true },
                    onOpenCreatorTool = { openedTool = it },
                    onViewAllCreator = { openedCreatorHub = true },
                    onViewSaved = {},
                    onTogglePersonalItem = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        // AI Avatar Video entry points are hidden while paused
        composeTestRule.onNodeWithTag("home_shortcut_avatar_video").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_avatar_video_card").assertDoesNotExist()

        // Active Home shortcuts and Conversational Avatar Studio work
        composeTestRule.onNodeWithTag("home_avatar_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_shortcut_ai_chat").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_shortcut_creator_hub").assertIsDisplayed().performClick()

        // Core Social Media Creator tools are visible & clickable
        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_tool_facebook_post"))
        composeTestRule.onNodeWithTag("home_tool_facebook_post").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertTrue(openedAvatarStudio)
        assertTrue(openedAssistant)
        assertTrue(openedCreatorHub)
        assertEquals(CreatorToolType.FACEBOOK_POST, openedTool)
    }

    @Test
    fun `Preserved AI Avatar Video card navigates directly to video tab when feature flag is enabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        lateinit var navController: NavHostController

        try {
            composeTestRule.setContent {
                navController = rememberNavController()
                VishalAiTheme {
                    NavigationHost(
                        navController = navController,
                        homeContent = {
                            HomeScreen(
                                displayName = "Vishal",
                                language = AppLanguage.GUJARATI,
                                chatCount = 1,
                                personalItems = emptyList(),
                                draftCount = 0,
                                calendarEntries = emptyList(),
                                avatarVideoEnabled = true,
                                onOpenAvatarVideoCreator = {
                                    navController.navigate(AppScreen.ROUTE_AVATAR_VIDEO) {
                                        launchSingleTop = true
                                    }
                                },
                                onSelectLanguage = {},
                                onQuickVoiceAsk = {},
                                onOpenPersona = {},
                                onOpenCreatorTool = {},
                                onViewAllCreator = {},
                                onViewSaved = {},
                                onTogglePersonalItem = {}
                            )
                        },
                        assistantContent = {},
                        creatorContent = {},
                        savedContent = {},
                        settingsContent = {},
                        avatarVideoContent = {
                            AvatarScreen(
                                language = AppLanguage.GUJARATI,
                                avatarPreference = AvatarPreference(),
                                isVideoApiConfigured = true,
                                avatarVideoState = AvatarVideoState.Idle,
                                avatarScriptDraftState = GenerationState.Idle,
                                voiceController = voiceController,
                                speakingItemId = null,
                                initialTab = 1,
                                avatarVideoEnabled = true,
                                onBack = { navController.popBackStack() },
                                onSelectPreset = {},
                                onUploadCustomPhoto = {},
                                onUpdateCustomName = {},
                                onToggleVoiceConversation = {},
                                onStartConversationWithAvatar = {},
                                onDraftVideoScript = { _, _ -> },
                                onConsumeVideoScriptDraft = {},
                                onGenerateTalkingVideo = { _, _, _, _, _ -> },
                                onResetVideoState = {},
                                onShowMessage = {}
                            )
                        }
                    )
                }
            }

            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_dashboard_list")
                .performScrollToNode(hasTestTag("home_avatar_video_card"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_avatar_video_card").performClick()
            composeTestRule.waitForIdle()

            assertEquals(AppScreen.ROUTE_AVATAR_VIDEO, navController.currentDestination?.route)
            // Opens directly on the D-ID AI Avatar Video Creator tab without a second tap
            composeTestRule.onNodeWithTag("avatar_video_creator_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("avatar_video_api_status_card").assertIsDisplayed()
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `AssistantScreen renders chat, selected avatar presence bar, Gujarati high-demand retry, and bubble actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var sentMessage = ""
        var savedNote = ""
        var savedDraft = ""
        var toastMessage = ""
        var retryClicked = false
        var retryFastClicked = false

        val sampleReply = "તમારા આજના દિવસ માટે સુંદર ગુજરાતી પ્લાન તૈયાર છે."
        val activeVoice = VoiceSessionState(
            isListening = true,
            phase = VoiceRecognitionPhase.LISTENING,
            activeTargetId = "chat_composer",
            activeLanguage = AppLanguage.GUJARATI,
            partialTranscript = "મારા દિવસનું પ્લાનિંગ",
            rmsLevel = 0.7f
        )
        val guHighDemandError = GeminiAiRepository.friendlyErrorMessage(
            AiErrorKind.HIGH_DEMAND,
            AppLanguage.GUJARATI
        )

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    AssistantScreen(
                        language = AppLanguage.GUJARATI,
                        selectedPersona = AgentPersona.GENERAL,
                        avatarPreference = AvatarPreference(selectedPreset = AvatarPreset.FEMALE),
                        conversationsState = DataState.Success(emptyList()),
                        activeConversationId = "conv_1",
                        messagesState = DataState.Success(
                            listOf(
                                ChatMessage(id = "m1", role = "USER", content = "હેલો AI"),
                                ChatMessage(id = "m2", role = "MODEL", content = sampleReply)
                            )
                        ),
                        streamingState = GenerationState.Error(
                            message = guHighDemandError,
                            isRetryable = true,
                            canSwitchFastModel = true
                        ),
                        personalItemsState = DataState.Success(emptyList()),
                        voiceController = voiceController,
                        voiceSession = activeVoice,
                        speakingItemId = null,
                        autoTriggerVoice = false,
                        onConsumeAutoTriggerVoice = {},
                        onOpenAvatarStudio = {},
                        onSelectPersona = {},
                        onNewChat = {},
                        onSelectConversation = {},
                        onDeleteConversation = {},
                        onClearAllChats = {},
                        onSendMessage = { sentMessage = it },
                        onRetryLastMessage = { retryClicked = true },
                        onRetryWithFastModel = { retryFastClicked = true },
                        onSaveMessageAsNote = { savedNote = it },
                        onSaveMessageAsDraft = { savedDraft = it },
                        onSavePersonalItem = { _, _, _, _, _, _, _ -> },
                        onTogglePersonalItem = {},
                        onDeletePersonalItem = {},
                        onShowMessage = { toastMessage = it }
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Selected conversational avatar presence bar visible
            composeTestRule.onNodeWithTag("chat_avatar_presence_bar").assertIsDisplayed()

            // Friendly Gujarati high-demand error and retry / fast-model switch buttons work
            composeTestRule.onNodeWithTag("chat_messages_list")
                .performScrollToNode(hasTestTag("ai_retry_button"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText(guHighDemandError).assertIsDisplayed()
            composeTestRule.onNodeWithTag("ai_retry_button").performClick()
            composeTestRule.waitForIdle()
            assertTrue(retryClicked)

            composeTestRule.onNodeWithTag("ai_switch_fast_model_button").performClick()
            composeTestRule.waitForIdle()
            assertTrue(retryFastClicked)

            // Live SpeechRecognizer banner and partial transcript visible
            composeTestRule.onNodeWithTag("chat_voice_banner").assertIsDisplayed()
            composeTestRule.onNodeWithText("મારા દિવસનું પ્લાનિંગ").assertIsDisplayed()

            // Scroll to AI bubble and verify Copy, Save Note, Save Draft actions work
            composeTestRule.onNodeWithTag("chat_messages_list")
                .performScrollToNode(hasTestTag("chat_bubble_copy"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("chat_bubble_copy").performClick()
            composeTestRule.waitForIdle()
            assertTrue(toastMessage.isNotBlank())

            composeTestRule.onNodeWithTag("chat_bubble_save_note").performClick()
            composeTestRule.onNodeWithTag("chat_bubble_save_draft").performClick()
            composeTestRule.waitForIdle()
            assertEquals(sampleReply, savedNote)
            assertEquals(sampleReply, savedDraft)

            // Type and send a message
            composeTestRule.onNodeWithTag("chat_message_input").performTextInput("નવો પ્રશ્ન")
            composeTestRule.onNodeWithTag("chat_send_button").assertIsEnabled().performClick()
            composeTestRule.waitForIdle()
            assertEquals("નવો પ્રશ્ન", sentMessage)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `AvatarScreen clearly separates Conversational Avatar picker and AI Avatar Video Creator`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var selectedPreset: AvatarPreset? = null

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    AvatarScreen(
                        language = AppLanguage.GUJARATI,
                        avatarPreference = AvatarPreference(selectedPreset = AvatarPreset.MALE),
                        isVideoApiConfigured = false,
                        avatarVideoState = AvatarVideoState.Idle,
                        avatarScriptDraftState = GenerationState.Idle,
                        voiceController = voiceController,
                        speakingItemId = null,
                        avatarVideoEnabled = true,
                        onBack = {},
                        onSelectPreset = { selectedPreset = it },
                        onUploadCustomPhoto = {},
                        onUpdateCustomName = {},
                        onToggleVoiceConversation = {},
                        onStartConversationWithAvatar = {},
                        onDraftVideoScript = { _, _ -> },
                        onConsumeVideoScriptDraft = {},
                        onGenerateTalkingVideo = { _, _, _, _, _ -> },
                        onResetVideoState = {},
                        onShowMessage = {}
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Both distinct tabs are shown
            composeTestRule.onNodeWithTag("avatar_tab_conversational").assertIsDisplayed()
            composeTestRule.onNodeWithTag("avatar_tab_video").assertIsDisplayed()

            // Scroll to and select Female conversational avatar preset
            composeTestRule.onNodeWithTag("avatar_conversational_list")
                .performScrollToNode(hasTestTag("avatar_option_female"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_option_female").performClick()
            composeTestRule.waitForIdle()
            assertEquals(AvatarPreset.FEMALE, selectedPreset)

            // Switch to separate AI Avatar Video Creator tab
            composeTestRule.onNodeWithTag("avatar_tab_video").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_video_api_status_card").assertIsDisplayed()
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `AvatarVideoRepository parses D-ID credits JSON and AvatarScreen renders preview, download, and save actions`() {
        val parsed = AvatarVideoRepository.parseCreditsJson("""{"remaining":18.5,"total":20,"owner_id":"usr_1"}""")
        assertEquals(18.5, parsed.remaining, 0.001)
        assertEquals(20.0, parsed.total, 0.001)
        assertTrue(parsed.hasCredits)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var downloadedId = ""
        var savedId = ""

        val sampleResult = AvatarVideoResult(
            talkId = "tlk_real_123",
            videoUrl = "https://example.com/talk.mp4",
            voiceId = "gu-IN-NiranjanNeural",
            durationSeconds = 9.4,
            scriptText = "નમસ્તે! વિશાલ AI એજન્ટમાં આપનું સ્વાગત છે.",
            language = AppLanguage.GUJARATI,
            presenterName = "Aarav"
        )

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    AvatarScreen(
                        language = AppLanguage.GUJARATI,
                        avatarPreference = AvatarPreference(selectedPreset = AvatarPreset.MALE),
                        isVideoApiConfigured = true,
                        didConnectionState = DidConnectionState.Ready(
                            credits = DidCreditsInfo(remaining = 18.0, total = 20.0),
                            viaBackendProxy = false
                        ),
                        avatarVideoState = AvatarVideoState.Success(sampleResult),
                        videoDownloadState = VideoDownloadState.Idle,
                        avatarScriptDraftState = GenerationState.Idle,
                        voiceController = voiceController,
                        speakingItemId = null,
                        avatarVideoEnabled = true,
                        onBack = {},
                        onSelectPreset = {},
                        onUploadCustomPhoto = {},
                        onUpdateCustomName = {},
                        onToggleVoiceConversation = {},
                        onStartConversationWithAvatar = {},
                        onDraftVideoScript = { _, _ -> },
                        onConsumeVideoScriptDraft = {},
                        onGenerateTalkingVideo = { _, _, _, _, _ -> },
                        onDownloadVideo = { downloadedId = it.talkId },
                        onSaveVideoToLibrary = { savedId = it.talkId },
                        onResetVideoState = {},
                        onShowMessage = {}
                    )
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_tab_video").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("avatar_video_creator_list")
                .performScrollToNode(hasTestTag("avatar_video_preview_player"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_video_preview_player").assertIsDisplayed()

            composeTestRule.onNodeWithTag("avatar_video_creator_list")
                .performScrollToNode(hasTestTag("avatar_video_download_button"))
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_video_download_button").performClick()
            composeTestRule.onNodeWithTag("avatar_video_save_button").performClick()
            composeTestRule.waitForIdle()

            assertEquals("tlk_real_123", downloadedId)
            assertEquals("tlk_real_123", savedId)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `CreatorScreen workspace supports voice banner, Gemini generation request, Copy, Save, and Share`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var capturedRequest: CreatorRequest? = null
        var savedDraftContent = ""
        var toastMessage = ""

        val generatedScript = "Scene 1 (00:00 - 00:10): સવારની શક્તિશાળી શરૂઆત!"
        val activeCreatorVoice = VoiceSessionState(
            isListening = true,
            phase = VoiceRecognitionPhase.LISTENING,
            activeTargetId = "creator_topic",
            activeLanguage = AppLanguage.GUJARATI,
            partialTranscript = "મોટિવેશનલ રીલ સ્ક્રિપ્ટ",
            rmsLevel = 0.55f
        )

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    CreatorScreen(
                        appLanguage = AppLanguage.GUJARATI,
                        activeTool = CreatorToolType.TEN_SEC_SCENES,
                        generationState = GenerationState.Success(generatedScript),
                        editableOutput = generatedScript,
                        lastPrompt = "સફળતાની આદતો",
                        voiceController = voiceController,
                        voiceSession = activeCreatorVoice,
                        speakingItemId = null,
                        onOpenTool = {},
                        onCloseTool = {},
                        onGenerate = { capturedRequest = it },
                        onUpdateEditableOutput = {},
                        onSaveDraft = { _, _, _, _, _, content -> savedDraftContent = content },
                        onAddToCalendar = { _, _, _, _, _ -> },
                        onShowMessage = { toastMessage = it }
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Creator voice banner shows live partial transcription
            composeTestRule.onNodeWithTag("creator_voice_banner").assertIsDisplayed()
            composeTestRule.onNodeWithText("મોટિવેશનલ રીલ સ્ક્રિપ્ટ").assertIsDisplayed()

            // Scroll to and trigger Gemini generation
            composeTestRule.onNodeWithTag("creator_workspace_list")
                .performScrollToNode(hasTestTag("creator_generate_button"))
            composeTestRule.onNodeWithTag("creator_generate_button").assertIsEnabled().performClick()
            composeTestRule.waitForIdle()
            assertNotNull(capturedRequest)
            assertEquals(CreatorToolType.TEN_SEC_SCENES, capturedRequest?.toolType)
            assertEquals("સફળતાની આદતો", capturedRequest?.topic)

            // Scroll to generated output and verify Copy & Save buttons
            composeTestRule.onNodeWithTag("creator_workspace_list")
                .performScrollToNode(hasTestTag("action_copy"))
            composeTestRule.onNodeWithTag("action_copy").performClick()
            composeTestRule.onNodeWithTag("action_save").performClick()
            composeTestRule.waitForIdle()
            assertTrue(toastMessage.isNotBlank())
            assertEquals(generatedScript, savedDraftContent)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `SavedScreen switches across Drafts, Calendar, and Notes tabs and supports Copy, Edit, and Delete`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var updatedTitle = ""
        var deletedDraftId = ""
        var toastMessage = ""
        val copy = com.example.core.AppStrings.of(AppLanguage.GUJARATI)

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    SavedScreen(
                        language = AppLanguage.GUJARATI,
                        draftsState = DataState.Success(
                            listOf(
                                SavedDraft(
                                    id = "d1",
                                    toolType = CreatorToolType.INSTAGRAM_REEL.name,
                                    platform = SocialPlatform.INSTAGRAM.name,
                                    language = AppLanguage.GUJARATI.name,
                                    title = "મોટિવેશનલ રીલ",
                                    content = "0-3s Hook: આજથી જ શરૂઆત કરો!"
                                )
                            )
                        ),
                        calendarState = DataState.Success(
                            listOf(
                                CalendarEntry(
                                    id = "c1",
                                    title = "YouTube Short Upload",
                                    platform = SocialPlatform.YOUTUBE.name,
                                    scheduledDate = "2026-11-28",
                                    status = CalendarStatus.SCHEDULED.name,
                                    notes = "Evening 7 PM"
                                )
                            )
                        ),
                        personalItemsState = DataState.Success(
                            listOf(
                                PersonalItem(
                                    id = "p1",
                                    itemType = PersonalItemType.TASK.name,
                                    title = "રેકોર્ડિંગ પૂર્ણ કરો",
                                    content = "3 રીલ્સ શૂટ કરવા"
                                )
                            )
                        ),
                        voiceController = voiceController,
                        voiceSession = VoiceSessionState(),
                        speakingItemId = null,
                        onUpdateDraft = { _, title, _ -> updatedTitle = title },
                        onDeleteDraft = { deletedDraftId = it },
                        onSaveCalendarEntry = { _, _, _, _, _, _, _ -> },
                        onAdvanceCalendarStatus = {},
                        onDeleteCalendarEntry = {},
                        onSavePersonalItem = { _, _, _, _, _, _, _ -> },
                        onTogglePersonalItem = {},
                        onDeletePersonalItem = {},
                        onShowMessage = { toastMessage = it }
                    )
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("મોટિવેશનલ રીલ").assertIsDisplayed()

            // Verify Copy, Share, Edit button availability, and Delete on saved draft
            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription(copy.copy)).performClick()
            composeTestRule.waitForIdle()
            assertEquals(copy.copied, toastMessage)

            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription(copy.share)).performClick()
            composeTestRule.waitForIdle()
            val shareIntent = shadowOf(context as android.app.Application).nextStartedActivity
            assertNotNull(shareIntent)
            assertEquals(Intent.ACTION_CHOOSER, shareIntent.action)

            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription(copy.edit))
                .assertIsDisplayed()
                .assertIsEnabled()

            composeTestRule.onNode(androidx.compose.ui.test.hasContentDescription(copy.delete)).performClick()
            composeTestRule.waitForIdle()
            assertEquals("d1", deletedDraftId)

            composeTestRule.onNodeWithTag("saved_tab_calendar").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("YouTube Short Upload").assertIsDisplayed()

            composeTestRule.onNodeWithTag("saved_tab_notes").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("રેકોર્ડિંગ પૂર્ણ કરો").assertIsDisplayed()
            assertEquals("", updatedTitle)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `NavigationHost switches across Home, Assistant, Creator, Saved, Settings, and Avatar Studio via NavHost`() {
        lateinit var navController: NavHostController

        composeTestRule.setContent {
            navController = rememberNavController()
            VishalAiTheme {
                NavigationHost(
                    navController = navController,
                    homeContent = { Text("SCREEN_HOME") },
                    assistantContent = { Text("SCREEN_ASSISTANT") },
                    creatorContent = { Text("SCREEN_CREATOR") },
                    savedContent = { Text("SCREEN_SAVED") },
                    settingsContent = { Text("SCREEN_SETTINGS") },
                    avatarContent = { Text("SCREEN_AVATAR") }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("navigation_host").assertIsDisplayed()
        composeTestRule.onNodeWithText("SCREEN_HOME").assertIsDisplayed()

        composeTestRule.runOnIdle { navController.navigate(AppScreen.ROUTE_AVATAR) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_AVATAR").assertIsDisplayed()
        assertEquals(AppScreen.ROUTE_AVATAR, navController.currentDestination?.route)

        composeTestRule.runOnIdle { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_HOME").assertIsDisplayed()

        composeTestRule.runOnIdle { navController.navigateToScreen(AppScreen.Assistant) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_ASSISTANT").assertIsDisplayed()
        assertEquals(AppScreen.Assistant.route, navController.currentDestination?.route)

        composeTestRule.runOnIdle { navController.navigateToScreen(AppScreen.Creator) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_CREATOR").assertIsDisplayed()
        assertEquals(AppScreen.Creator.route, navController.currentDestination?.route)

        composeTestRule.runOnIdle { navController.navigateToScreen(AppScreen.Saved) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_SAVED").assertIsDisplayed()
        assertEquals(AppScreen.Saved.route, navController.currentDestination?.route)

        composeTestRule.runOnIdle { navController.navigateToScreen(AppScreen.Settings) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_SETTINGS").assertIsDisplayed()
        assertEquals(AppScreen.Settings.route, navController.currentDestination?.route)

        composeTestRule.runOnIdle { navController.popBackStack() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SCREEN_HOME").assertIsDisplayed()
        assertEquals(AppScreen.Home.route, navController.currentDestination?.route)
    }

    @Test
    fun `DidVideoStatusTracker renders idle pipeline and live 4-step generating progress with cancel action`() {
        var currentState by mutableStateOf<AvatarVideoState>(AvatarVideoState.Idle)
        var cancelled = false

        composeTestRule.setContent {
            VishalAiTheme {
                DidVideoStatusTracker(
                    videoState = currentState,
                    videoDownloadState = VideoDownloadState.Idle,
                    language = AppLanguage.GUJARATI,
                    canRetry = true,
                    onCancel = { cancelled = true },
                    onRetry = {},
                    onDownload = {},
                    onSaveToLibrary = {},
                    onReset = {},
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("did_tracker_idle_pipeline").assertIsDisplayed()
        composeTestRule.onNodeWithTag("did_tracker_stepper").assertIsDisplayed()

        composeTestRule.runOnIdle {
            currentState = AvatarVideoState.Generating(
                statusMessage = "D-ID અવતાર વિડિઓ રેન્ડર કરી રહ્યું છે...",
                progress = 0.68f,
                stage = VideoGenerationStage.RENDERING,
                talkId = "tlk_progress_1"
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("avatar_video_progress_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("did_tracker_stepper").assertIsDisplayed()
        composeTestRule.onNodeWithText("68%").assertIsDisplayed()
        composeTestRule.onNodeWithText("D-ID Job ID: tlk_progress_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_video_cancel_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cancelled)
    }

    @Test
    fun `DidVideoStatusTracker handles insufficient credits and retryable errors distinctly`() {
        var currentState by mutableStateOf<AvatarVideoState>(
            AvatarVideoState.Error(
                message = "તમારા D-ID એકાઉન્ટમાં પૂરતા ક્રેડિટ્સ નથી.",
                kind = DidErrorKind.INSUFFICIENT_CREDITS,
                isInsufficientCredits = true,
                httpCode = 402
            )
        )
        var retried = false
        var dismissed = false

        composeTestRule.setContent {
            VishalAiTheme {
                DidVideoStatusTracker(
                    videoState = currentState,
                    videoDownloadState = VideoDownloadState.Idle,
                    language = AppLanguage.GUJARATI,
                    canRetry = true,
                    onCancel = {},
                    onRetry = { retried = true },
                    onDownload = {},
                    onSaveToLibrary = {},
                    onReset = { dismissed = true },
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("avatar_video_error_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("did_tracker_error_http_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("HTTP 402").assertIsDisplayed()
        composeTestRule.onNodeWithText("અપૂરતા D-ID ક્રેડિટ્સ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_video_retry_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("avatar_video_dismiss_error_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)

        composeTestRule.runOnIdle {
            currentState = AvatarVideoState.Error(
                message = "ઇન્ટરનેટ કનેક્શન તપાસો.",
                kind = DidErrorKind.NETWORK,
                isInsufficientCredits = false,
                httpCode = 503
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("HTTP 503").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_video_retry_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(retried)
    }

    @Test
    fun `DidVideoStatusTracker renders final MP4 preview state with download progress, save, and reset`() {
        var downloadState by mutableStateOf<VideoDownloadState>(VideoDownloadState.Idle)
        var downloadedId = ""
        var savedId = ""
        var resetCalled = false

        val result = AvatarVideoResult(
            talkId = "tlk_done_99",
            videoUrl = "https://example.com/final.mp4",
            voiceId = "gu-IN-DhwaniNeural",
            durationSeconds = 11.2,
            scriptText = "નમસ્તે મિત્રો!",
            language = AppLanguage.GUJARATI,
            presenterName = "Meera"
        )

        composeTestRule.setContent {
            VishalAiTheme {
                DidVideoStatusTracker(
                    videoState = AvatarVideoState.Success(result),
                    videoDownloadState = downloadState,
                    language = AppLanguage.GUJARATI,
                    canRetry = true,
                    onCancel = {},
                    onRetry = {},
                    onDownload = { downloadedId = it.talkId },
                    onSaveToLibrary = { savedId = it.talkId },
                    onReset = { resetCalled = true },
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("avatar_video_result_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_video_preview_player").assertIsDisplayed()
        composeTestRule.onNodeWithText("Job: tlk_done_99").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_video_download_button").performClick()
        composeTestRule.onNodeWithTag("avatar_video_save_button").performClick()
        composeTestRule.onNodeWithTag("avatar_video_reset_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("tlk_done_99", downloadedId)
        assertEquals("tlk_done_99", savedId)
        assertTrue(resetCalled)

        composeTestRule.runOnIdle {
            downloadState = VideoDownloadState.Downloading(progressPercent = 65)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("65%").assertIsDisplayed()
    }

    @Test
    fun `DidVideoStatusTracker allows selecting 9x16, 16x9, 1x1, and Original aspect ratios and shows export stage`() {
        var selectedRatio by mutableStateOf(com.example.data.VideoAspectRatio.PORTRAIT_9_16)
        var downloadState by mutableStateOf<VideoDownloadState>(VideoDownloadState.Idle)

        val result = AvatarVideoResult(
            talkId = "tlk_ratio_42",
            videoUrl = "https://example.com/ratio.mp4",
            voiceId = "en-US-GuyNeural",
            durationSeconds = 8.5,
            scriptText = "Welcome to Vishal AI Agent!",
            language = AppLanguage.ENGLISH,
            presenterName = "Aarav"
        )

        composeTestRule.setContent {
            VishalAiTheme {
                DidVideoStatusTracker(
                    videoState = AvatarVideoState.Success(result),
                    videoDownloadState = downloadState,
                    selectedAspectRatio = selectedRatio,
                    onSelectAspectRatio = { selectedRatio = it },
                    language = AppLanguage.ENGLISH,
                    canRetry = true,
                    onCancel = {},
                    onRetry = {},
                    onDownload = {},
                    onSaveToLibrary = {},
                    onReset = {},
                    onShowMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("did_export_aspect_ratio_selector").assertIsDisplayed()
        composeTestRule.onNodeWithText("720×1280").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export 9:16").assertIsDisplayed()

        // Switch to 16:9 YouTube landscape
        composeTestRule.onNodeWithTag("did_export_aspect_ratio_16x9").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.VideoAspectRatio.LANDSCAPE_16_9, selectedRatio)
        composeTestRule.onNodeWithText("1280×720").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export 16:9").assertIsDisplayed()

        // Switch to 1:1 Square feed
        composeTestRule.onNodeWithTag("did_export_aspect_ratio_1x1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.VideoAspectRatio.SQUARE_1_1, selectedRatio)
        composeTestRule.onNodeWithText("720×720").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export 1:1").assertIsDisplayed()

        // Switch to Original MP4
        composeTestRule.onNodeWithTag("did_export_aspect_ratio_original").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.VideoAspectRatio.ORIGINAL, selectedRatio)
        composeTestRule.onNodeWithText("Source MP4").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export Original").assertIsDisplayed()

        // Switch back to 9:16 Reels/Shorts and verify transcode stage progress UI
        composeTestRule.onNodeWithTag("did_export_aspect_ratio_9x16").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.VideoAspectRatio.PORTRAIT_9_16, selectedRatio)

        composeTestRule.runOnIdle {
            downloadState = VideoDownloadState.Downloading(
                progressPercent = 72,
                stageLabel = "Exporting 9:16 (720×1280) MP4...",
                aspectRatio = com.example.data.VideoAspectRatio.PORTRAIT_9_16
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("72%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Exporting 9:16 (720×1280) MP4... (72%)").assertIsDisplayed()
    }

    @Test
    fun `AvatarScreen hides video tab by default while preserving Conversational Avatar selection`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var selectedPreset: AvatarPreset? = null
        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    AvatarScreen(
                        language = AppLanguage.GUJARATI,
                        avatarPreference = AvatarPreference(selectedPreset = AvatarPreset.MALE),
                        isVideoApiConfigured = false,
                        avatarVideoState = AvatarVideoState.Idle,
                        avatarScriptDraftState = GenerationState.Idle,
                        voiceController = voiceController,
                        speakingItemId = null,
                        onBack = {},
                        onSelectPreset = { selectedPreset = it },
                        onUploadCustomPhoto = {},
                        onUpdateCustomName = {},
                        onToggleVoiceConversation = {},
                        onStartConversationWithAvatar = {},
                        onDraftVideoScript = { _, _ -> },
                        onConsumeVideoScriptDraft = {},
                        onGenerateTalkingVideo = { _, _, _, _, _ -> },
                        onResetVideoState = {},
                        onShowMessage = {}
                    )
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("avatar_tab_video").assertDoesNotExist()
            composeTestRule.onNodeWithTag("avatar_conversational_list")
                .performScrollToNode(hasTestTag("avatar_option_female"))
            composeTestRule.onNodeWithTag("avatar_option_female").performClick()
            composeTestRule.waitForIdle()
            assertEquals(AvatarPreset.FEMALE, selectedPreset)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `CreatorScreen catalog exposes all core social media generators and opens selected tool`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var openedTool: CreatorToolType? = null

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    CreatorScreen(
                        appLanguage = AppLanguage.GUJARATI,
                        activeTool = null,
                        generationState = GenerationState.Idle,
                        editableOutput = "",
                        lastPrompt = "",
                        voiceController = voiceController,
                        voiceSession = VoiceSessionState(),
                        speakingItemId = null,
                        onOpenTool = { openedTool = it },
                        onCloseTool = {},
                        onGenerate = {},
                        onUpdateEditableOutput = {},
                        onSaveDraft = { _, _, _, _, _, _ -> },
                        onAddToCalendar = { _, _, _, _, _ -> },
                        onShowMessage = {}
                    )
                }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("creator_card_facebook_post").assertIsDisplayed()
            composeTestRule.onNodeWithTag("creator_card_instagram_reel").assertIsDisplayed()
            composeTestRule.onNodeWithTag("creator_card_youtube_shorts").assertIsDisplayed()

            composeTestRule.onNodeWithTag("creator_catalog_list")
                .performScrollToNode(hasTestTag("creator_card_gujarati_motivation"))
            composeTestRule.onNodeWithTag("creator_card_gujarati_motivation").assertIsDisplayed()

            composeTestRule.onNodeWithTag("creator_catalog_list")
                .performScrollToNode(hasTestTag("creator_card_image_thumbnail_prompt"))
            composeTestRule.onNodeWithTag("creator_card_image_thumbnail_prompt").assertIsDisplayed()

            composeTestRule.onNodeWithTag("creator_catalog_list")
                .performScrollToNode(hasTestTag("creator_card_seo_kit"))
            composeTestRule.onNodeWithTag("creator_card_seo_kit").assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()
            assertEquals(CreatorToolType.SEO_KIT, openedTool)
        } finally {
            voiceController.release()
        }
    }

    @Test
    fun `SettingsScreen supports language switching, Auto-Speak, Test Voice, AI engine mode, and Sign Out`() {
        var selectedLanguage = AppLanguage.GUJARATI
        var autoSpeak = false
        var testedVoice = false
        var selectedMode = com.example.data.AiModelMode.AUTO
        var signedOut = false

        composeTestRule.setContent {
            VishalAiTheme {
                SettingsScreen(
                    userName = "Vishal Makwana",
                    userEmail = "vishal@example.com",
                    language = selectedLanguage,
                    autoSpeak = autoSpeak,
                    speechRate = 1.0f,
                    isOnline = true,
                    selectedAiModelMode = selectedMode,
                    onSelectAiModelMode = { selectedMode = it },
                    onSelectLanguage = { selectedLanguage = it },
                    onToggleAutoSpeak = { autoSpeak = it },
                    onChangeSpeechRate = {},
                    onTestVoice = { testedVoice = true },
                    onClearAllChats = {},
                    onSignOut = { signedOut = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_sign_out_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("lang_hindi").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_test_voice_button"))
        composeTestRule.onNodeWithTag("settings_autospeak_switch").performClick()
        composeTestRule.onNodeWithTag("settings_test_voice_button").performClick()

        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_model_fast_lite"))
        composeTestRule.onNodeWithTag("settings_model_fast_lite").performClick()
        composeTestRule.waitForIdle()

        assertTrue(signedOut)
        assertEquals(AppLanguage.HINDI, selectedLanguage)
        assertTrue(autoSpeak)
        assertTrue(testedVoice)
        assertEquals(com.example.data.AiModelMode.FAST_LITE, selectedMode)
    }
}
