package com.example

import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceRecognitionPhase
import com.example.core.VoiceSessionState
import com.example.data.AgentPersona
import com.example.data.AiErrorKind
import com.example.data.AiGenerationException
import com.example.data.AiModelMode
import com.example.data.AiStreamEvent
import com.example.data.AvatarPreference
import com.example.data.AvatarPreset
import com.example.data.AvatarVideoRepository
import com.example.data.CalendarStatus
import com.example.data.ChatMessage
import com.example.data.CreatorRequest
import com.example.data.CreatorToolType
import com.example.data.GeminiAiRepository
import com.example.data.GeminiStreamClient
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SocialPlatform
import com.example.data.VideoVoiceGender
import com.example.ui.navigation.AppScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `default language fallback is Gujarati and all 3 languages have complete localized copy`() {
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromName(null))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromName("UNKNOWN"))
        assertEquals("gu-IN", AppLanguage.GUJARATI.localeTag)
        assertEquals("hi-IN", AppLanguage.HINDI.localeTag)
        assertEquals("en-US", AppLanguage.ENGLISH.localeTag)

        AppLanguage.entries.forEach { lang ->
            val copy = AppStrings.of(lang)
            assertEquals("VISHAL AI AGENT", copy.appBrandTitle)
            assertTrue(copy.quickVoiceAsk.isNotBlank())
            assertTrue(copy.copy.isNotBlank())
            assertTrue(copy.save.isNotBlank())
            assertTrue(copy.share.isNotBlank())
            assertTrue(copy.edit.isNotBlank())
            assertTrue(copy.done.isNotBlank())
            assertTrue(copy.voiceListening.isNotBlank())
            assertTrue(copy.aiErrorHighDemand.isNotBlank())
            assertTrue(copy.aiErrorUnavailable.isNotBlank())
            assertTrue(copy.aiRetryingFastModel.isNotBlank())
            assertTrue(copy.aiTryFastModel.isNotBlank())
        }
    }

    @Test
    fun `GeminiAiRepository builds assistant prompts with persona, language, and chat context`() {
        val repo = GeminiAiRepository()
        val history = listOf(
            ChatMessage(id = "m1", role = "USER", content = "નમસ્તે"),
            ChatMessage(id = "m2", role = "MODEL", content = "નમસ્તે! કેવી રીતે મદદ કરું?")
        )

        AgentPersona.entries.forEach { persona ->
            val prompt = repo.buildAssistantPrompt(
                persona = persona,
                language = AppLanguage.GUJARATI,
                history = history,
                userMessage = "મારા દિવસનું પ્લાનિંગ બનાવો"
            )
            assertTrue(prompt.contains(persona.systemPrompt))
            assertTrue(prompt.contains(AppLanguage.GUJARATI.promptInstruction))
            assertTrue(prompt.contains("Previous Conversation Context"))
            assertTrue(prompt.contains("મારા દિવસનું પ્લાનિંગ બનાવો"))
        }
    }

    @Test
    fun `GeminiAiRepository builds tailored prompts for all 10 social media creator tools`() {
        val repo = GeminiAiRepository()
        assertEquals(10, CreatorToolType.entries.size)

        CreatorToolType.entries.forEach { tool ->
            val req = CreatorRequest(
                toolType = tool,
                topic = "સવારની સારી આદતો",
                language = AppLanguage.GUJARATI,
                platform = tool.defaultPlatform,
                tone = "Motivational",
                targetAudience = "યુવાનો",
                durationSeconds = 60,
                aspectRatio = "9:16",
                promptSubMode = "Thumbnail Prompt"
            )
            val prompt = repo.buildCreatorPrompt(req)
            assertTrue("Missing topic for $tool", prompt.contains("સવારની સારી આદતો"))
            assertTrue("Missing audience for $tool", prompt.contains("યુવાનો"))
            when (tool) {
                CreatorToolType.TEN_SEC_SCENES -> {
                    assertTrue(prompt.contains("6 consecutive 10-second scenes"))
                    assertTrue(prompt.contains("Total: 60 seconds"))
                }
                CreatorToolType.VEO_VIDEO_PROMPT -> {
                    assertTrue(prompt.contains("Google Veo"))
                    assertTrue(prompt.contains("9:16"))
                }
                CreatorToolType.IMAGE_THUMBNAIL_PROMPT -> {
                    assertTrue(prompt.contains("Thumbnail Prompt"))
                    assertTrue(prompt.contains("9:16"))
                }
                CreatorToolType.CONTENT_CALENDAR -> {
                    assertTrue(prompt.contains("7-Day"))
                }
                CreatorToolType.SEO_KIT -> {
                    assertTrue(prompt.contains("SEO Titles"))
                }
                else -> assertTrue(prompt.length > 150)
            }
        }
    }

    @Test
    fun `GeminiAiRepository uses supported models and classifies high-demand errors with Gujarati messages`() {
        assertEquals("gemini-3.8-flash", GeminiAiRepository.PRIMARY_MODEL_NAME)
        assertEquals("gemini-3.5-flash-lite", GeminiAiRepository.FALLBACK_MODEL_NAME)

        assertEquals(
            AiErrorKind.HIGH_DEMAND,
            GeminiAiRepository.classifyError(RuntimeException("503 The model is overloaded due to high demand"))
        )
        assertEquals(
            AiErrorKind.HIGH_DEMAND,
            GeminiAiRepository.classifyError(RuntimeException("HTTP 429 RESOURCE_EXHAUSTED"))
        )
        assertEquals(
            AiErrorKind.APP_CHECK_OR_AUTH,
            GeminiAiRepository.classifyError(RuntimeException("403 App Check token invalid"))
        )
        assertEquals(
            AiErrorKind.TIMEOUT,
            GeminiAiRepository.classifyError(RuntimeException("DEADLINE_EXCEEDED timed out"))
        )

        val guMessage = GeminiAiRepository.friendlyErrorMessage(AiErrorKind.HIGH_DEMAND, AppLanguage.GUJARATI)
        assertTrue(guMessage.contains("વ્યસ્ત") || guMessage.contains("AI"))
        assertFalse(guMessage.contains("503"))
    }

    @Test
    fun `GeminiAiRepository automatically falls back to gemini-3-5-flash-lite on high demand error`() = runBlocking {
        val calledModels = mutableListOf<String>()
        val client = GeminiStreamClient { modelName, _ ->
            calledModels += modelName
            flow {
                if (modelName == GeminiAiRepository.PRIMARY_MODEL_NAME) {
                    throw RuntimeException("503 Model experiencing high demand, please try again later")
                }
                emit("નમસ્તે! ")
                emit("હું મદદ કરવા તૈયાર છું.")
            }
        }
        val repo = GeminiAiRepository(
            streamClient = client,
            retryDelaysMs = listOf(0L, 0L)
        )

        val events = repo.streamAssistantReply(
            persona = AgentPersona.GENERAL,
            language = AppLanguage.GUJARATI,
            history = emptyList(),
            userMessage = "હેલો",
            modelMode = AiModelMode.AUTO
        ).toList()

        assertEquals(
            listOf(GeminiAiRepository.PRIMARY_MODEL_NAME, GeminiAiRepository.FALLBACK_MODEL_NAME),
            calledModels
        )
        assertTrue(events.first() is AiStreamEvent.Retrying)
        val finalPartial = events.last() as AiStreamEvent.Partial
        assertEquals("નમસ્તે! હું મદદ કરવા તૈયાર છું.", finalPartial.fullText)
        assertEquals(GeminiAiRepository.FALLBACK_MODEL_NAME, finalPartial.modelName)
    }

    @Test
    fun `GeminiAiRepository throws retryable HIGH_DEMAND exception when all fallback attempts fail`() = runBlocking {
        val calledModels = mutableListOf<String>()
        val client = GeminiStreamClient { modelName, _ ->
            calledModels += modelName
            flow {
                throw RuntimeException("503 Service unavailable due to high demand")
            }
        }
        val repo = GeminiAiRepository(
            streamClient = client,
            retryDelaysMs = listOf(0L, 0L)
        )

        var caught: AiGenerationException? = null
        try {
            repo.streamAssistantReply(
                persona = AgentPersona.GENERAL,
                language = AppLanguage.GUJARATI,
                history = emptyList(),
                userMessage = "ટેસ્ટ",
                modelMode = AiModelMode.AUTO
            ).toList()
        } catch (e: AiGenerationException) {
            caught = e
        }

        assertEquals(3, calledModels.size)
        assertEquals(AiErrorKind.HIGH_DEMAND, caught?.kind)
        assertEquals(true, caught?.isRetryable)
    }

    @Test
    fun `GeminiAiRepository rethrows CancellationException without retrying`() = runBlocking {
        var calls = 0
        val client = GeminiStreamClient { _, _ ->
            calls++
            flow {
                throw CancellationException("User cancelled")
            }
        }
        val repo = GeminiAiRepository(streamClient = client, retryDelaysMs = listOf(0L, 0L))

        var cancelled = false
        try {
            repo.streamAssistantReply(
                persona = AgentPersona.GENERAL,
                language = AppLanguage.GUJARATI,
                history = emptyList(),
                userMessage = "રદ કરો"
            ).toList()
        } catch (_: CancellationException) {
            cancelled = true
        }

        assertTrue(cancelled)
        assertEquals(1, calls)
    }

    @Test
    fun `Avatar presets, neural voice IDs, and D-ID API key validator work across all languages`() {
        assertEquals(4, AvatarPreset.entries.size)
        assertEquals(AvatarPreset.MALE, AvatarPreset.fromId(null))
        assertEquals(AvatarPreset.FEMALE, AvatarPreset.fromId("female"))
        assertEquals(AvatarPreset.CYBER_AI, AvatarPreset.fromId("cyber_ai"))
        assertEquals(AvatarPreset.CUSTOM, AvatarPreset.fromId("custom"))

        AvatarPreset.entries.forEach { preset ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(preset.defaultName(lang).isNotBlank())
                assertTrue(preset.roleSubtitle(lang).isNotBlank())
            }
        }

        assertEquals("gu-IN-NiranjanNeural", VideoVoiceGender.MALE.microsoftNeuralVoiceId(AppLanguage.GUJARATI))
        assertEquals("gu-IN-DhwaniNeural", VideoVoiceGender.FEMALE.microsoftNeuralVoiceId(AppLanguage.GUJARATI))
        assertEquals("hi-IN-MadhurNeural", VideoVoiceGender.MALE.microsoftNeuralVoiceId(AppLanguage.HINDI))
        assertEquals("hi-IN-SwaraNeural", VideoVoiceGender.FEMALE.microsoftNeuralVoiceId(AppLanguage.HINDI))
        assertEquals("en-US-GuyNeural", VideoVoiceGender.MALE.microsoftNeuralVoiceId(AppLanguage.ENGLISH))
        assertEquals("en-US-JennyNeural", VideoVoiceGender.FEMALE.microsoftNeuralVoiceId(AppLanguage.ENGLISH))

        val customPref = AvatarPreference(selectedPreset = AvatarPreset.CUSTOM, customAvatarName = "Vishal Studio")
        assertEquals("Vishal Studio", customPref.displayName(AppLanguage.GUJARATI))

        assertFalse(AvatarVideoRepository.isValidProxyUrl(null))
        assertFalse(AvatarVideoRepository.isValidProxyUrl(""))
        assertFalse(AvatarVideoRepository.isValidProxyUrl("YOUR_DID_BACKEND_PROXY_URL"))
        assertFalse(AvatarVideoRepository.isValidProxyUrl("http://insecure.example.com"))
        assertFalse(AvatarVideoRepository.isValidProxyUrl("https://localhost:8080/didProxy"))
        assertTrue(AvatarVideoRepository.isValidProxyUrl("https://us-central1-demo.cloudfunctions.net/didProxy"))
    }

    @Test
    fun `AvatarVideoRepository classifies D-ID insufficient credits, auth, face, and rate limit errors in Gujarati`() {
        assertEquals(
            com.example.data.DidErrorKind.INSUFFICIENT_CREDITS,
            AvatarVideoRepository.classifyDidError(402, """{"description":"Insufficient credits"}""")
        )
        assertEquals(
            com.example.data.DidErrorKind.UNAUTHORIZED,
            AvatarVideoRepository.classifyDidError(401, """{"message":"Unauthorized"}""")
        )
        assertEquals(
            com.example.data.DidErrorKind.FACE_NOT_DETECTED,
            AvatarVideoRepository.classifyDidError(422, """{"description":"Face not detected in source image"}""")
        )
        assertEquals(
            com.example.data.DidErrorKind.RATE_LIMITED,
            AvatarVideoRepository.classifyDidError(429, """{"message":"Too many requests"}""")
        )

        val guCreditEx = AvatarVideoRepository.buildDidApiException(
            402,
            """{"description":"Insufficient credits"}""",
            AppLanguage.GUJARATI
        )
        assertEquals(com.example.data.DidErrorKind.INSUFFICIENT_CREDITS, guCreditEx.kind)
        assertEquals(402, guCreditEx.httpCode)
        assertTrue(guCreditEx.message.contains("ક્રેડિટ્સ"))

        val guAuthEx = AvatarVideoRepository.buildDidApiException(
            401,
            """{"message":"Unauthorized"}""",
            AppLanguage.GUJARATI
        )
        assertEquals(com.example.data.DidErrorKind.UNAUTHORIZED, guAuthEx.kind)
        assertTrue(guAuthEx.message.contains("DID_API_KEY"))
    }

    @Test
    fun `VoiceSessionState isolates active listening state per targetId`() {
        val activeChat = VoiceSessionState(
            isListening = true,
            phase = VoiceRecognitionPhase.LISTENING,
            activeTargetId = "chat_composer",
            activeLanguage = AppLanguage.GUJARATI,
            partialTranscript = "હેલો વિશાલ",
            rmsLevel = 0.6f
        )

        assertTrue(activeChat.isActive)
        assertTrue(activeChat.isActiveFor("chat_composer"))
        assertTrue(activeChat.isListeningFor("chat_composer"))
        assertFalse(activeChat.isProcessingFor("chat_composer"))
        assertFalse(activeChat.isActiveFor("creator_topic"))
        assertFalse(activeChat.isListeningFor("creator_topic"))
    }

    @Test
    fun `CalendarStatus and domain enums cycle and localize cleanly`() {
        assertEquals(CalendarStatus.DRAFT, CalendarStatus.IDEA.next())
        assertEquals(CalendarStatus.SCHEDULED, CalendarStatus.DRAFT.next())
        assertEquals(CalendarStatus.PUBLISHED, CalendarStatus.SCHEDULED.next())
        assertEquals(CalendarStatus.IDEA, CalendarStatus.PUBLISHED.next())

        PersonalItemType.entries.forEach { type ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(type.label(lang).isNotBlank())
            }
        }
        PriorityLevel.entries.forEach { priority ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(priority.label(lang).isNotBlank())
            }
        }
        SocialPlatform.entries.forEach { platform ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(platform.label(lang).isNotBlank())
            }
        }
    }

    @Test
    fun `AppScreen sealed class defines all 5 Navigation Compose routes and localized labels`() {
        assertEquals(5, AppScreen.topLevelDestinations.size)
        assertEquals(
            listOf(
                AppScreen.Home,
                AppScreen.Assistant,
                AppScreen.Creator,
                AppScreen.Saved,
                AppScreen.Settings
            ),
            AppScreen.topLevelDestinations
        )

        val uniqueRoutes = AppScreen.topLevelDestinations.map { it.route }.toSet()
        assertEquals(5, uniqueRoutes.size)

        AppScreen.topLevelDestinations.forEach { screen ->
            assertEquals(screen, AppScreen.fromRoute(screen.route))
            AppLanguage.entries.forEach { lang ->
                assertTrue(screen.label(AppStrings.of(lang)).isNotBlank())
            }
        }
        assertEquals(AppScreen.Home, AppScreen.fromRoute(null))
        assertEquals(AppScreen.Home, AppScreen.fromRoute("invalid_route"))
    }

    @Test
    fun `VideoAspectRatio defines Reels 9x16, YouTube 16x9, Square 1x1, and Original export presets`() {
        assertEquals(4, com.example.data.VideoAspectRatio.entries.size)

        val portrait = com.example.data.VideoAspectRatio.PORTRAIT_9_16
        assertEquals("9:16", portrait.ratioLabel)
        assertEquals("9x16", portrait.fileSuffix)
        assertEquals(720, portrait.outputWidth)
        assertEquals(1280, portrait.outputHeight)
        assertEquals("720×1280", portrait.resolutionLabel)
        assertTrue(portrait.requiresTranscode)

        val landscape = com.example.data.VideoAspectRatio.LANDSCAPE_16_9
        assertEquals("16:9", landscape.ratioLabel)
        assertEquals("16x9", landscape.fileSuffix)
        assertEquals(1280, landscape.outputWidth)
        assertEquals(720, landscape.outputHeight)
        assertEquals("1280×720", landscape.resolutionLabel)
        assertTrue(landscape.requiresTranscode)

        val square = com.example.data.VideoAspectRatio.SQUARE_1_1
        assertEquals("1:1", square.ratioLabel)
        assertEquals("1x1", square.fileSuffix)
        assertEquals(720, square.outputWidth)
        assertEquals(720, square.outputHeight)
        assertEquals("720×720", square.resolutionLabel)
        assertTrue(square.requiresTranscode)

        val original = com.example.data.VideoAspectRatio.ORIGINAL
        assertEquals("Original", original.ratioLabel)
        assertEquals("original", original.fileSuffix)
        assertEquals("Source MP4", original.resolutionLabel)
        assertFalse(original.requiresTranscode)

        com.example.data.VideoAspectRatio.entries.forEach { ratio ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(ratio.platformHint(lang).isNotBlank())
            }
        }
    }
}
