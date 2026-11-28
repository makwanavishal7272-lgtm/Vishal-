package com.example

import android.content.Context
import android.speech.RecognizerIntent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceController
import com.example.core.VoiceSessionState
import com.example.data.AgentPersona
import com.example.data.AiModelMode
import com.example.data.AvatarPreference
import com.example.data.CreatorToolType
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CreatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VishalAiTheme
import com.example.viewmodel.DataState
import com.example.viewmodel.GenerationState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric Compose UI test suite that systematically exercises the live language switcher
 * across Gujarati, Hindi, and English, confirming application state updates and immediate UI
 * string recomposition across Home, Assistant, Creator, Saved, and Settings screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class LanguageSwitcherRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val fullCycle = listOf(
        AppLanguage.GUJARATI,
        AppLanguage.HINDI,
        AppLanguage.ENGLISH,
        AppLanguage.GUJARATI
    )

    @Test
    fun `LanguageSwitcherRow updates hoisted application language state across Gujarati, Hindi, and English`() {
        var activeLanguage by mutableStateOf(AppLanguage.GUJARATI)
        val recordedSelections = mutableListOf<AppLanguage>()

        composeTestRule.setContent {
            VishalAiTheme {
                LanguageSwitcherRow(
                    selected = activeLanguage,
                    onSelect = { next ->
                        activeLanguage = next
                        recordedSelections += next
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        // All 3 native script labels are always visible in the switcher
        composeTestRule.onNodeWithText("ગુજરાતી").assertIsDisplayed()
        composeTestRule.onNodeWithText("हिन्दी").assertIsDisplayed()
        composeTestRule.onNodeWithText("English").assertIsDisplayed()

        listOf(AppLanguage.HINDI, AppLanguage.ENGLISH, AppLanguage.GUJARATI).forEach { target ->
            composeTestRule.onNodeWithTag("lang_${target.name.lowercase()}").performClick()
            composeTestRule.waitForIdle()
            assertEquals(target, activeLanguage)
        }

        assertEquals(
            listOf(AppLanguage.HINDI, AppLanguage.ENGLISH, AppLanguage.GUJARATI),
            recordedSelections
        )
    }

    @Test
    fun `HomeScreen language switcher updates primary dashboard UI strings for every language`() {
        var activeLanguage by mutableStateOf(AppLanguage.GUJARATI)

        composeTestRule.setContent {
            VishalAiTheme {
                HomeScreen(
                    displayName = "Vishal",
                    language = activeLanguage,
                    chatCount = 3,
                    personalItems = emptyList(),
                    draftCount = 2,
                    calendarEntries = emptyList(),
                    avatarPreference = AvatarPreference(),
                    onSelectLanguage = { activeLanguage = it },
                    onQuickVoiceAsk = {},
                    onOpenPersona = {},
                    onOpenCreatorTool = {},
                    onViewAllCreator = {},
                    onViewSaved = {},
                    onTogglePersonalItem = {}
                )
            }
        }

        fullCycle.forEach { target ->
            composeTestRule.onNodeWithTag("lang_${target.name.lowercase()}").performClick()
            composeTestRule.waitForIdle()

            assertEquals(target, activeLanguage)
            val copy = AppStrings.of(target)

            composeTestRule.onNodeWithText("${copy.greetingMorning}, Vishal").assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.appTagline).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.quickVoiceAsk).assertIsDisplayed()
            composeTestRule.onNodeWithTag("home_shortcut_ai_chat")
                .assertIsDisplayed()
                .assertTextContains(copy.navAssistant)
            composeTestRule.onNodeWithTag("home_shortcut_creator_hub")
                .assertIsDisplayed()
                .assertTextContains(copy.navCreator)
            composeTestRule.onNodeWithText(copy.statChats).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.statSavedContent).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.sectionPersonalModule).assertIsDisplayed()
            composeTestRule.onNodeWithText(AgentPersona.GENERAL.title(target)).assertIsDisplayed()
        }
    }

    @Test
    fun `SettingsScreen language switcher updates Settings, Voice, AI Engine, and Sign Out strings`() {
        var activeLanguage by mutableStateOf(AppLanguage.GUJARATI)

        composeTestRule.setContent {
            VishalAiTheme {
                SettingsScreen(
                    userName = "Vishal Makwana",
                    userEmail = "vishal@example.com",
                    language = activeLanguage,
                    autoSpeak = false,
                    speechRate = 1.0f,
                    isOnline = true,
                    selectedAiModelMode = AiModelMode.AUTO,
                    onSelectAiModelMode = {},
                    onSelectLanguage = { activeLanguage = it },
                    onToggleAutoSpeak = {},
                    onChangeSpeechRate = {},
                    onTestVoice = {},
                    onClearAllChats = {},
                    onSignOut = {}
                )
            }
        }

        fullCycle.forEach { target ->
            composeTestRule.onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("lang_${target.name.lowercase()}"))
            composeTestRule.onNodeWithTag("lang_${target.name.lowercase()}").performClick()
            composeTestRule.waitForIdle()

            assertEquals(target, activeLanguage)
            val copy = AppStrings.of(target)

            composeTestRule.onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("settings_sign_out_button"))
            composeTestRule.onNodeWithText(copy.navSettings).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.signOut).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.languageSetting).assertIsDisplayed()

            composeTestRule.onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("settings_test_voice_button"))
            composeTestRule.onNodeWithText(copy.voiceSettings).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.autoSpeakLabel).assertIsDisplayed()
            composeTestRule.onNodeWithText(copy.testVoice).assertIsDisplayed()

            composeTestRule.onNodeWithTag("settings_list")
                .performScrollToNode(hasTestTag("settings_model_auto"))
            composeTestRule.onNodeWithText(copy.aiEngineSetting).assertIsDisplayed()
            composeTestRule.onNodeWithText(AiModelMode.AUTO.title(target)).assertIsDisplayed()
        }
    }

    @Test
    fun `Shared app language state propagates localized primary UI strings across Assistant, Creator, and Saved screens`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceController = VoiceController(context)
        var activeLanguage by mutableStateOf(AppLanguage.GUJARATI)
        var activeScreenIndex by mutableIntStateOf(0)

        try {
            composeTestRule.setContent {
                VishalAiTheme {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LanguageSwitcherRow(
                            selected = activeLanguage,
                            onSelect = { activeLanguage = it }
                        )
                        when (activeScreenIndex) {
                            0 -> AssistantScreen(
                                language = activeLanguage,
                                selectedPersona = AgentPersona.GENERAL,
                                conversationsState = DataState.Success(emptyList()),
                                activeConversationId = null,
                                messagesState = DataState.Success(emptyList()),
                                streamingState = GenerationState.Idle,
                                personalItemsState = DataState.Success(emptyList()),
                                voiceController = voiceController,
                                voiceSession = VoiceSessionState(),
                                speakingItemId = null,
                                autoTriggerVoice = false,
                                onConsumeAutoTriggerVoice = {},
                                onSelectPersona = {},
                                onNewChat = {},
                                onSelectConversation = {},
                                onDeleteConversation = {},
                                onClearAllChats = {},
                                onSendMessage = {},
                                onSaveMessageAsNote = {},
                                onSaveMessageAsDraft = {},
                                onSavePersonalItem = { _, _, _, _, _, _, _ -> },
                                onTogglePersonalItem = {},
                                onDeletePersonalItem = {},
                                onShowMessage = {}
                            )
                            1 -> CreatorScreen(
                                appLanguage = activeLanguage,
                                activeTool = null,
                                generationState = GenerationState.Idle,
                                editableOutput = "",
                                lastPrompt = "",
                                voiceController = voiceController,
                                voiceSession = VoiceSessionState(),
                                speakingItemId = null,
                                onOpenTool = {},
                                onCloseTool = {},
                                onGenerate = {},
                                onUpdateEditableOutput = {},
                                onSaveDraft = { _, _, _, _, _, _ -> },
                                onAddToCalendar = { _, _, _, _, _ -> },
                                onShowMessage = {}
                            )
                            else -> SavedScreen(
                                language = activeLanguage,
                                draftsState = DataState.Success(emptyList()),
                                calendarState = DataState.Success(emptyList()),
                                personalItemsState = DataState.Success(emptyList()),
                                voiceController = voiceController,
                                voiceSession = VoiceSessionState(),
                                speakingItemId = null,
                                onUpdateDraft = { _, _, _ -> },
                                onDeleteDraft = {},
                                onSaveCalendarEntry = { _, _, _, _, _, _, _ -> },
                                onAdvanceCalendarStatus = {},
                                onDeleteCalendarEntry = {},
                                onSavePersonalItem = { _, _, _, _, _, _, _ -> },
                                onTogglePersonalItem = {},
                                onDeletePersonalItem = {},
                                onShowMessage = {}
                            )
                        }
                    }
                }
            }

            AppLanguage.entries.forEach { target ->
                composeTestRule.onNodeWithTag("lang_${target.name.lowercase()}").performClick()
                composeTestRule.waitForIdle()
                assertEquals(target, activeLanguage)
                val copy = AppStrings.of(target)

                // 1. Assistant screen reflects selected language
                composeTestRule.runOnIdle { activeScreenIndex = 0 }
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithText(copy.chatTab).assertIsDisplayed()
                composeTestRule.onNodeWithText("${copy.notesTasksTab} (0)").assertIsDisplayed()
                composeTestRule.onNodeWithText(copy.newChat).assertIsDisplayed()
                composeTestRule.onNodeWithText("${copy.history} (0)").assertIsDisplayed()

                // 2. Creator catalog reflects selected language
                composeTestRule.runOnIdle { activeScreenIndex = 1 }
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithText(copy.sectionCreatorModule).assertIsDisplayed()
                composeTestRule.onNodeWithText(CreatorToolType.FACEBOOK_POST.title(target)).assertIsDisplayed()
                composeTestRule.onNodeWithText(CreatorToolType.INSTAGRAM_REEL.title(target)).assertIsDisplayed()

                // 3. Saved screen reflects selected language
                composeTestRule.runOnIdle { activeScreenIndex = 2 }
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithText("${copy.draftsTab} (0)").assertIsDisplayed()
                composeTestRule.onNodeWithText("${copy.calendarTab} (0)").assertIsDisplayed()
                composeTestRule.onNodeWithText("${copy.notesTasksTab} (0)").assertIsDisplayed()
                composeTestRule.onNodeWithText(copy.emptyDrafts).assertIsDisplayed()

                // 4. VoiceController SpeechRecognizer intent stays synced to selected language locale
                val intent = voiceController.buildRecognizerIntent(activeLanguage)
                assertEquals(target.localeTag, intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            }
        } finally {
            voiceController.release()
        }
    }
}
