package com.example.data

import android.util.Log
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class AiModelMode(
    val primaryModel: String,
    val fallbackModel: String
) {
    AUTO(
        primaryModel = GeminiAiRepository.PRIMARY_MODEL_NAME,
        fallbackModel = GeminiAiRepository.FALLBACK_MODEL_NAME
    ),
    FAST_LITE(
        primaryModel = GeminiAiRepository.FALLBACK_MODEL_NAME,
        fallbackModel = GeminiAiRepository.PRIMARY_MODEL_NAME
    );

    fun title(language: AppLanguage): String = when (this) {
        AUTO -> when (language) {
            AppLanguage.GUJARATI -> "ઓટો (Gemini 3.8 Flash + 3.5 Lite ફોલબેક)"
            AppLanguage.HINDI -> "ऑटो (Gemini 3.8 Flash + 3.5 Lite फ़ॉलबैक)"
            AppLanguage.ENGLISH -> "Auto (Gemini 3.8 Flash + 3.5 Lite fallback)"
        }
        FAST_LITE -> when (language) {
            AppLanguage.GUJARATI -> "ઝડપી હાઈ-અવેલેબિલિટી (Gemini 3.5 Flash-Lite)"
            AppLanguage.HINDI -> "तेज़ हाई-अवेलेबिलिटी (Gemini 3.5 Flash-Lite)"
            AppLanguage.ENGLISH -> "High-Availability Fast (Gemini 3.5 Flash-Lite)"
        }
    }

    fun subtitle(language: AppLanguage): String = when (this) {
        AUTO -> when (language) {
            AppLanguage.GUJARATI -> "શ્રેષ્ઠ ગુણવત્તા; વધુ ભારણ હોય તો આપોઆપ 3.5 Flash-Lite પર સ્વિચ થાય છે."
            AppLanguage.HINDI -> "सर्वश्रेष्ठ गुणवत्ता; अधिक लोड होने पर अपने आप 3.5 Flash-Lite पर स्विच होता है।"
            AppLanguage.ENGLISH -> "Best quality; automatically switches to 3.5 Flash-Lite during high demand."
        }
        FAST_LITE -> when (language) {
            AppLanguage.GUJARATI -> "અલ્ટ્રા-ફાસ્ટ અને વધુ ટ્રાફિક માટે સ્થિર મોડેલ."
            AppLanguage.HINDI -> "अल्ट्रा-फास्ट और अधिक ट्रैफ़िक के लिए स्थिर मॉडल।"
            AppLanguage.ENGLISH -> "Ultra-fast workhorse model engineered for high-traffic reliability."
        }
    }
}

enum class AiErrorKind {
    HIGH_DEMAND,
    TIMEOUT,
    NETWORK,
    APP_CHECK_OR_AUTH,
    MODEL_NOT_FOUND,
    EMPTY_RESPONSE,
    UNKNOWN
}

class AiGenerationException(
    val kind: AiErrorKind,
    val technicalMessage: String?,
    val isRetryable: Boolean,
    cause: Throwable? = null
) : Exception(technicalMessage ?: kind.name, cause)

sealed interface AiStreamEvent {
    data class Retrying(val attempt: Int, val modelName: String) : AiStreamEvent
    data class Partial(val fullText: String, val modelName: String) : AiStreamEvent
}

fun interface GeminiStreamClient {
    fun streamText(modelName: String, prompt: String): Flow<String>
}

private class FirebaseGeminiStreamClient : GeminiStreamClient {
    // Lazy initialization ensures FirebaseApp & App Check finish before Firebase.ai is touched.
    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(GeminiAiRepository.PRIMARY_MODEL_NAME)
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(GeminiAiRepository.FALLBACK_MODEL_NAME)
    }

    private fun resolveModel(modelName: String): GenerativeModel = when (modelName) {
        GeminiAiRepository.PRIMARY_MODEL_NAME -> primaryModel
        GeminiAiRepository.FALLBACK_MODEL_NAME -> fallbackModel
        else -> Firebase.ai.generativeModel(modelName)
    }

    override fun streamText(modelName: String, prompt: String): Flow<String> = flow {
        resolveModel(modelName)
            .generateContentStream(content { text(prompt) })
            .collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    emit(piece)
                }
            }
    }
}

class GeminiAiRepository(
    private val streamClient: GeminiStreamClient = FirebaseGeminiStreamClient(),
    private val retryDelaysMs: List<Long> = DEFAULT_RETRY_DELAYS_MS,
    private val attemptTimeoutMs: Long = TIMEOUT_MS
) {

    fun streamAssistantReply(
        persona: AgentPersona,
        language: AppLanguage,
        history: List<ChatMessage>,
        userMessage: String,
        modelMode: AiModelMode = AiModelMode.AUTO
    ): Flow<AiStreamEvent> {
        val prompt = buildAssistantPrompt(persona, language, history, userMessage)
        return streamWithResilience(prompt = prompt, modelMode = modelMode)
    }

    fun streamCreatorOutput(
        request: CreatorRequest,
        modelMode: AiModelMode = AiModelMode.AUTO
    ): Flow<AiStreamEvent> {
        val prompt = buildCreatorPrompt(request)
        return streamWithResilience(prompt = prompt, modelMode = modelMode)
    }

    internal fun buildExecutionPlan(modelMode: AiModelMode): List<String> = listOf(
        modelMode.primaryModel,
        modelMode.fallbackModel,
        modelMode.fallbackModel
    )

    private fun streamWithResilience(
        prompt: String,
        modelMode: AiModelMode
    ): Flow<AiStreamEvent> = flow {
        val plan = buildExecutionPlan(modelMode)
        var lastError: Throwable? = null
        var lastKind = AiErrorKind.UNKNOWN

        for (index in plan.indices) {
            val modelName = plan[index]
            val accumulated = StringBuilder()

            try {
                withTimeout(attemptTimeoutMs) {
                    streamClient.streamText(modelName, prompt).collect { piece ->
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(AiStreamEvent.Partial(accumulated.toString(), modelName))
                        }
                    }
                }

                if (accumulated.isBlank()) {
                    throw AiGenerationException(
                        kind = AiErrorKind.EMPTY_RESPONSE,
                        technicalMessage = "Model $modelName returned an empty response.",
                        isRetryable = true
                    )
                }
                return@flow
            } catch (e: TimeoutCancellationException) {
                lastError = e
                lastKind = AiErrorKind.TIMEOUT
                logWarn("Attempt ${index + 1}/${plan.size} timed out on $modelName", e)
            } catch (e: CancellationException) {
                // ALWAYS rethrow cooperative coroutine cancellation
                throw e
            } catch (e: Exception) {
                lastError = e
                lastKind = classifyError(e)
                logWarn("Attempt ${index + 1}/${plan.size} failed on $modelName ($lastKind)", e)
            }

            // Never splice a new model attempt if partial text was already streamed to the user.
            val hasNextAttempt = index < plan.lastIndex
            val canAutoRecover = accumulated.isEmpty() && shouldRetryOrFallback(lastKind)

            if (hasNextAttempt && canAutoRecover) {
                val nextModel = plan[index + 1]
                emit(AiStreamEvent.Retrying(attempt = index + 2, modelName = nextModel))
                val backoffMs = retryDelaysMs.getOrElse(index) { retryDelaysMs.lastOrNull() ?: 1_200L }
                if (backoffMs > 0L) {
                    delay(backoffMs)
                }
            } else {
                break
            }
        }

        val technical = extractTechnicalDetail(lastError)
        logError("All Gemini AI attempts failed ($lastKind): $technical", lastError)
        throw AiGenerationException(
            kind = lastKind,
            technicalMessage = technical,
            isRetryable = lastKind != AiErrorKind.APP_CHECK_OR_AUTH,
            cause = lastError
        )
    }

    internal fun buildAssistantPrompt(
        persona: AgentPersona,
        language: AppLanguage,
        history: List<ChatMessage>,
        userMessage: String
    ): String = buildString {
        appendLine(persona.systemPrompt)
        appendLine(language.promptInstruction)
        appendLine("Keep your response helpful, well-structured, concise, and easy to read on a mobile screen.")
        appendLine()
        if (history.isNotEmpty()) {
            appendLine("--- Previous Conversation Context ---")
            history.takeLast(10).forEach { msg ->
                val speaker = if (msg.isFromUser()) "User" else "Assistant"
                appendLine("$speaker: ${msg.content}")
            }
            appendLine("--- End Context ---")
            appendLine()
        }
        appendLine("User's new message:")
        appendLine(userMessage)
    }

    internal fun buildCreatorPrompt(req: CreatorRequest): String {
        val audienceLine = req.targetAudience.takeIf { it.isNotBlank() }
            ?: "General mobile social media audience"

        val baseHeader = buildString {
            appendLine("You are Vishal AI Agent's elite Social Media Content Creator & Viral Strategist.")
            appendLine("Topic / Idea: ${req.topic}")
            appendLine("Target Platform: ${req.platform.labelEn}")
            appendLine("Tone / Style: ${req.tone}")
            appendLine("Target Audience: $audienceLine")
        }

        val specificInstructions = when (req.toolType) {
            CreatorToolType.FACEBOOK_POST -> """
                ${req.language.promptInstruction}
                Create a high-engagement Facebook post package:
                1. Scroll-stopping opening hook line
                2. Engaging, emotionally resonant main post body formatted with short mobile-friendly paragraphs
                3. Clear Call-to-Action question to spark comments and shares
                4. 8-12 relevant hashtags
                5. Best posting tip for Facebook reach
            """.trimIndent()

            CreatorToolType.INSTAGRAM_REEL -> """
                ${req.language.promptInstruction}
                Create a viral Instagram Reel script (${req.durationSeconds} seconds):
                1. 0-3s Visual & Spoken Hook (pattern interrupt)
                2. Main Script (spoken voiceover + on-screen text cues)
                3. Visual/Shot Direction & B-Roll cues
                4. Ending CTA (save, share, follow)
                5. Suggested Caption + Trending Audio Vibe + 12 Instagram Hashtags
            """.trimIndent()

            CreatorToolType.YOUTUBE_SHORTS -> """
                ${req.language.promptInstruction}
                Create a high-retention YouTube Shorts script (${req.durationSeconds} seconds):
                1. Immediate 2-second Retention Hook
                2. Fast-paced Script with pacing beats & visual cues
                3. Seamless loop or curiosity-gap ending + Subscribe CTA
                4. 3 Viral Shorts Titles + Short Description + Pinned Comment idea
                5. 10 YouTube Tags & Hashtags
            """.trimIndent()

            CreatorToolType.GUJARATI_MOTIVATION -> """
                ${req.language.promptInstruction}
                Note: Specialize in powerful, authentic Gujarati motivational wisdom (if language is Gujarati, use deeply inspiring, poetic, modern Gujarati; if Hindi or English is selected, keep the authentic Gujarati motivational cultural warmth in the requested language).
                Deliver:
                1. Main Motivational Post / Short Speech (memorable & shareable)
                2. 3 Short Powerful Suvichar / One-liner Quotes ready for status or reels
                3. 30-Second Motivational Reel Voiceover Script
                4. Suggested Hashtags
            """.trimIndent()

            CreatorToolType.TEN_SEC_SCENES -> {
                val sceneCount = (req.durationSeconds / 10).coerceIn(3, 9)
                """
                    ${req.language.promptInstruction}
                    Create a structured Video Script broken down STRICTLY into $sceneCount consecutive 10-second scenes (Total: ${sceneCount * 10} seconds: 0-10s, 10-20s, etc.).
                    For EVERY 10-second scene, clearly include:
                    - Scene Number & Timestamp (e.g., Scene 1: 00:00 - 00:10)
                    - Visual & Camera Direction
                    - Spoken Voiceover / Dialogue (timed naturally for ~10 seconds)
                    - On-Screen Text Overlay
                    - Sound / Music Mood
                    Finish with a brief Closing CTA & Caption.
                """.trimIndent()
            }

            CreatorToolType.VEO_VIDEO_PROMPT -> """
                Create production-ready video generation prompts specifically engineered for Google Veo (${req.aspectRatio} aspect ratio).
                Include:
                1. Master Google Veo Prompt (in ultra-vivid, precise cinematic English for optimal Veo video fidelity): subject, action, camera movement (tracking, dolly, aerial, macro), lens & lighting, color palette, atmosphere, motion pacing, aspect ratio (${req.aspectRatio}), no text artifacts.
                2. 2 Alternative Creative Variation Prompts (e.g., Dramatic & Futuristic).
                3. Scene-by-Scene Continuity Tip & Negative Prompt Guidance.
                4. Provide a concise explanation/summary in ${req.language.nativeLabel} (${req.language.name}) so the creator understands every shot clearly.
            """.trimIndent()

            CreatorToolType.IMAGE_THUMBNAIL_PROMPT -> """
                Mode: ${req.promptSubMode} | Aspect Ratio: ${req.aspectRatio}
                Generate high-impact visual prompts:
                1. Primary Ultra-Detailed AI Prompt (in crisp descriptive English for best image model accuracy) detailing subject expression/pose, foreground/background depth, studio lighting, color contrast, camera angle, and style.
                2. High-CTR Thumbnail Text Overlay Ideas (3 punchy 2-4 word options in ${req.language.nativeLabel}).
                3. 2 Alternative Visual Style Prompts (3D Futuristic Neon & Editorial Realistic).
                4. Short Creative Direction notes in ${req.language.nativeLabel}.
            """.trimIndent()

            CreatorToolType.SEO_KIT -> """
                ${req.language.promptInstruction}
                Build a complete Social & YouTube SEO Kit:
                1. 5 High-CTR SEO Titles (with curiosity + primary keywords)
                2. Keyword-Rich SEO Description (ready to paste, with key takeaways & CTA)
                3. 15 High-Reach + Niche Hashtags grouped clearly
                4. 15 Comma-Separated Search Keywords / Tags
                5. Short Caption Hook for cross-posting
            """.trimIndent()

            CreatorToolType.CAPTION -> """
                ${req.language.promptInstruction}
                Generate 5 distinct ready-to-paste Captions for ${req.platform.labelEn}:
                1. Short & Punchy (1-2 lines)
                2. Storytelling & Emotional
                3. Question / Engagement Booster
                4. Motivational / Value-Driven
                5. Bold & Trendy with tasteful emojis
                Also include a curated Hashtag block (12 hashtags).
            """.trimIndent()

            CreatorToolType.CONTENT_CALENDAR -> """
                ${req.language.promptInstruction}
                Generate an actionable 7-Day Multi-Platform Content Calendar (Day 1 to Day 7) across Facebook, Instagram Reels, and YouTube Shorts for this niche/topic.
                For each day provide:
                - Day & Best Platform
                - Catchy Content Title & Format (Post / Reel / Short)
                - 1-Line Hook Idea
                - Core Value / CTA
                - 3 Key Hashtags
                Keep each day crisp so the creator can add any day directly into their Content Calendar!
            """.trimIndent()
        }

        return "$baseHeader\n$specificInstructions"
    }

    private fun logWarn(message: String, error: Throwable) {
        runCatching { Log.w(TAG, message, error) }
    }

    private fun logError(message: String, error: Throwable?) {
        runCatching { Log.e(TAG, message, error) }
    }

    companion object {
        private const val TAG = "GeminiAiRepository"

        // Officially supported Firebase AI Logic Gemini 3.x models (no billing required).
        const val PRIMARY_MODEL_NAME = "gemini-3.8-flash"
        const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

        const val TIMEOUT_MS = 60_000L
        private val DEFAULT_RETRY_DELAYS_MS = listOf(900L, 1_800L)

        fun shouldRetryOrFallback(kind: AiErrorKind): Boolean = when (kind) {
            AiErrorKind.HIGH_DEMAND,
            AiErrorKind.TIMEOUT,
            AiErrorKind.MODEL_NOT_FOUND,
            AiErrorKind.EMPTY_RESPONSE -> true
            AiErrorKind.NETWORK,
            AiErrorKind.APP_CHECK_OR_AUTH,
            AiErrorKind.UNKNOWN -> false
        }

        fun classifyError(error: Throwable): AiErrorKind {
            if (error is AiGenerationException) return error.kind

            val chain = generateSequence(error) { it.cause }.toList()
            if (chain.any { it is TimeoutCancellationException || it is SocketTimeoutException }) {
                return AiErrorKind.TIMEOUT
            }
            if (chain.any { it is UnknownHostException || it is ConnectException || it is SocketException }) {
                return AiErrorKind.NETWORK
            }

            val combined = chain
                .mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()

            return when {
                combined.contains("high demand") ||
                    combined.contains("overloaded") ||
                    combined.contains("503") ||
                    combined.contains("429") ||
                    combined.contains("unavailable") ||
                    combined.contains("resource_exhausted") ||
                    combined.contains("resource exhausted") ||
                    combined.contains("quota") ||
                    combined.contains("rate limit") ||
                    combined.contains("too many requests") ||
                    combined.contains("capacity") ||
                    combined.contains("try again later") -> AiErrorKind.HIGH_DEMAND

                combined.contains("app check") ||
                    combined.contains("appcheck") ||
                    combined.contains("attestation") ||
                    combined.contains("403") ||
                    combined.contains("401") ||
                    combined.contains("permission_denied") ||
                    combined.contains("unauthenticated") -> AiErrorKind.APP_CHECK_OR_AUTH

                combined.contains("404") ||
                    combined.contains("not found") ||
                    combined.contains("not supported") ||
                    combined.contains("deprecated") ||
                    combined.contains("invalid model") -> AiErrorKind.MODEL_NOT_FOUND

                combined.contains("timeout") ||
                    combined.contains("timed out") ||
                    combined.contains("deadline_exceeded") -> AiErrorKind.TIMEOUT

                combined.contains("unable to resolve host") ||
                    combined.contains("failed to connect") ||
                    combined.contains("network") ||
                    combined.contains("offline") ||
                    chain.any { it is IOException } -> AiErrorKind.NETWORK

                combined.contains("empty response") -> AiErrorKind.EMPTY_RESPONSE

                else -> AiErrorKind.UNKNOWN
            }
        }

        fun friendlyErrorMessage(kind: AiErrorKind, language: AppLanguage): String {
            val copy = AppStrings.of(language)
            return when (kind) {
                AiErrorKind.HIGH_DEMAND -> copy.aiErrorHighDemand
                AiErrorKind.TIMEOUT -> copy.aiErrorTimeout
                AiErrorKind.NETWORK -> copy.aiErrorNetwork
                AiErrorKind.APP_CHECK_OR_AUTH -> copy.aiErrorAppCheck
                AiErrorKind.EMPTY_RESPONSE -> copy.aiErrorEmpty
                AiErrorKind.MODEL_NOT_FOUND,
                AiErrorKind.UNKNOWN -> copy.aiErrorUnavailable
            }
        }

        fun extractTechnicalDetail(error: Throwable?): String? {
            if (error == null) return null
            val raw = generateSequence(error) { it.cause }
                .mapNotNull { it.localizedMessage?.trim() }
                .firstOrNull { it.isNotBlank() }
                ?: return null
            return raw.replace("\n", " ").take(180)
        }
    }
}
