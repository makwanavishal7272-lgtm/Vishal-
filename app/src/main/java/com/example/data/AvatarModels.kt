package com.example.data

import androidx.annotation.DrawableRes
import com.example.R
import com.example.core.AppLanguage
import java.io.File

enum class AvatarPreset(
    val id: String,
    @DrawableRes val drawableRes: Int,
    val ttsPitch: Float,
    val defaultVideoVoiceGender: VideoVoiceGender
) {
    MALE(
        id = "male",
        drawableRes = R.drawable.img_avatar_male_1795810902685,
        ttsPitch = 0.90f,
        defaultVideoVoiceGender = VideoVoiceGender.MALE
    ),
    FEMALE(
        id = "female",
        drawableRes = R.drawable.img_avatar_female_1795810903558,
        ttsPitch = 1.12f,
        defaultVideoVoiceGender = VideoVoiceGender.FEMALE
    ),
    CYBER_AI(
        id = "cyber_ai",
        drawableRes = R.drawable.img_avatar_cyber_1795810903168,
        ttsPitch = 1.00f,
        defaultVideoVoiceGender = VideoVoiceGender.MALE
    ),
    CUSTOM(
        id = "custom",
        drawableRes = R.drawable.img_avatar_cyber_1795810903168,
        ttsPitch = 1.00f,
        defaultVideoVoiceGender = VideoVoiceGender.FEMALE
    );

    fun defaultName(language: AppLanguage): String = when (this) {
        MALE -> when (language) {
            AppLanguage.GUJARATI -> "આરવ (પુરુષ AI)"
            AppLanguage.HINDI -> "आरव (पुरुष AI)"
            AppLanguage.ENGLISH -> "Aarav (Male AI)"
        }
        FEMALE -> when (language) {
            AppLanguage.GUJARATI -> "મીરા (મહિલા AI)"
            AppLanguage.HINDI -> "मीरा (महिला AI)"
            AppLanguage.ENGLISH -> "Meera (Female AI)"
        }
        CYBER_AI -> when (language) {
            AppLanguage.GUJARATI -> "વિશાલ કોર (ફ્યુચરિસ્ટિક AI)"
            AppLanguage.HINDI -> "विशाल कोर (फ्यूचरिस्टिक AI)"
            AppLanguage.ENGLISH -> "Vishal Core (Futuristic AI)"
        }
        CUSTOM -> when (language) {
            AppLanguage.GUJARATI -> "મારો કસ્ટમ અવતાર"
            AppLanguage.HINDI -> "मेरा कस्टम अवतार"
            AppLanguage.ENGLISH -> "Custom Photo Avatar"
        }
    }

    fun roleSubtitle(language: AppLanguage): String = when (this) {
        MALE -> when (language) {
            AppLanguage.GUJARATI -> "શાંત અને વિશ્વાસપાત્ર અવાજ • ચેટ અને વોઇસ"
            AppLanguage.HINDI -> "संतुलित व स्पष्ट आवाज़ • चैट और वॉइस"
            AppLanguage.ENGLISH -> "Calm & confident tone • Chat & Voice"
        }
        FEMALE -> when (language) {
            AppLanguage.GUJARATI -> "ઉષ્માભર્યો અને મૈત્રીપૂર્ણ અવાજ • ચેટ અને વોઇસ"
            AppLanguage.HINDI -> "सौम्य व मित्रवत आवाज़ • चैट और वॉइस"
            AppLanguage.ENGLISH -> "Warm & expressive tone • Chat & Voice"
        }
        CYBER_AI -> when (language) {
            AppLanguage.GUJARATI -> "સ્માર્ટ ડિજિટલ AI કમ્પેનિયન • ચેટ અને વોઇસ"
            AppLanguage.HINDI -> "स्मार्ट डिजिटल AI साथी • चैट और वॉइस"
            AppLanguage.ENGLISH -> "Futuristic AI companion • Chat & Voice"
        }
        CUSTOM -> when (language) {
            AppLanguage.GUJARATI -> "તમારો અપલોડ કરેલો ફોટો અવતાર"
            AppLanguage.HINDI -> "आपका अपलोड किया गया फोटो अवतार"
            AppLanguage.ENGLISH -> "Your uploaded personal avatar photo"
        }
    }

    companion object {
        fun fromId(raw: String?): AvatarPreset =
            entries.firstOrNull { it.id == raw } ?: MALE
    }
}

enum class VideoVoiceGender {
    MALE,
    FEMALE;

    fun label(language: AppLanguage): String = when (this) {
        MALE -> when (language) {
            AppLanguage.GUJARATI -> "પુરુષ અવાજ"
            AppLanguage.HINDI -> "पुरुष आवाज़"
            AppLanguage.ENGLISH -> "Male Voice"
        }
        FEMALE -> when (language) {
            AppLanguage.GUJARATI -> "મહિલા અવાજ"
            AppLanguage.HINDI -> "महिला आवाज़"
            AppLanguage.ENGLISH -> "Female Voice"
        }
    }

    fun microsoftNeuralVoiceId(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> if (this == MALE) "gu-IN-NiranjanNeural" else "gu-IN-DhwaniNeural"
        AppLanguage.HINDI -> if (this == MALE) "hi-IN-MadhurNeural" else "hi-IN-SwaraNeural"
        AppLanguage.ENGLISH -> if (this == MALE) "en-US-GuyNeural" else "en-US-JennyNeural"
    }
}

data class AvatarPreference(
    val selectedPreset: AvatarPreset = AvatarPreset.MALE,
    val customAvatarPath: String? = null,
    val customAvatarName: String = "",
    val customAvatarUpdatedAt: Long = 0L,
    val voiceConversationEnabled: Boolean = false
) {
    val hasCustomImage: Boolean
        get() = !customAvatarPath.isNullOrBlank() && File(customAvatarPath).exists()

    fun displayName(language: AppLanguage): String =
        if (selectedPreset == AvatarPreset.CUSTOM && customAvatarName.isNotBlank()) {
            customAvatarName
        } else {
            selectedPreset.defaultName(language)
        }
}

enum class VideoGenerationStage(val stepNumber: Int) {
    PREPARING(1),
    UPLOADING_AVATAR(1),
    CREATING_TALK(2),
    RENDERING(3),
    FINALIZING(4)
}

enum class DidErrorKind {
    MISSING_KEY,
    UNAUTHORIZED,
    INSUFFICIENT_CREDITS,
    FACE_NOT_DETECTED,
    RATE_LIMITED,
    TIMEOUT,
    NETWORK,
    SERVER_ERROR
}

data class DidCreditsInfo(
    val remaining: Double,
    val total: Double,
    val ownerId: String? = null
) {
    val hasCredits: Boolean get() = remaining > 0.0
}

sealed interface DidConnectionState {
    data object Idle : DidConnectionState
    data object Checking : DidConnectionState
    data class Ready(
        val credits: DidCreditsInfo,
        val viaBackendProxy: Boolean
    ) : DidConnectionState
    data class NotConfigured(val message: String) : DidConnectionState
    data class Error(
        val kind: DidErrorKind,
        val message: String
    ) : DidConnectionState
}

enum class VideoAspectRatio(
    val ratioLabel: String,
    val fileSuffix: String,
    val outputWidth: Int,
    val outputHeight: Int,
    val previewAspectFloat: Float
) {
    PORTRAIT_9_16(
        ratioLabel = "9:16",
        fileSuffix = "9x16",
        outputWidth = 720,
        outputHeight = 1280,
        previewAspectFloat = 9f / 16f
    ),
    LANDSCAPE_16_9(
        ratioLabel = "16:9",
        fileSuffix = "16x9",
        outputWidth = 1280,
        outputHeight = 720,
        previewAspectFloat = 16f / 9f
    ),
    SQUARE_1_1(
        ratioLabel = "1:1",
        fileSuffix = "1x1",
        outputWidth = 720,
        outputHeight = 720,
        previewAspectFloat = 1f
    ),
    ORIGINAL(
        ratioLabel = "Original",
        fileSuffix = "original",
        outputWidth = 0,
        outputHeight = 0,
        previewAspectFloat = 16f / 10f
    );

    val requiresTranscode: Boolean
        get() = outputWidth > 0 && outputHeight > 0

    val resolutionLabel: String
        get() = if (requiresTranscode) "${outputWidth}×${outputHeight}" else "Source MP4"

    fun platformHint(language: AppLanguage): String = when (this) {
        PORTRAIT_9_16 -> when (language) {
            AppLanguage.GUJARATI -> "રીલ્સ / શોર્ટ્સ"
            AppLanguage.HINDI -> "रील्स / शॉर्ट्स"
            AppLanguage.ENGLISH -> "Reels / Shorts"
        }
        LANDSCAPE_16_9 -> when (language) {
            AppLanguage.GUJARATI -> "યુટ્યુબ વિડિઓ"
            AppLanguage.HINDI -> "यूट्यूब वीडियो"
            AppLanguage.ENGLISH -> "YouTube"
        }
        SQUARE_1_1 -> when (language) {
            AppLanguage.GUJARATI -> "ફીડ / પોસ્ટ"
            AppLanguage.HINDI -> "फ़ीड / पोस्ट"
            AppLanguage.ENGLISH -> "Feed / Post"
        }
        ORIGINAL -> when (language) {
            AppLanguage.GUJARATI -> "મૂળ MP4"
            AppLanguage.HINDI -> "मूल MP4"
            AppLanguage.ENGLISH -> "Original"
        }
    }
}

sealed interface VideoDownloadState {
    data object Idle : VideoDownloadState
    data class Downloading(
        val progressPercent: Int,
        val stageLabel: String = "",
        val aspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16
    ) : VideoDownloadState
    data class Saved(
        val locationLabel: String,
        val fileName: String,
        val aspectRatio: VideoAspectRatio = VideoAspectRatio.ORIGINAL
    ) : VideoDownloadState
    data class Error(val message: String) : VideoDownloadState
}

data class AvatarVideoResult(
    val talkId: String,
    val videoUrl: String,
    val voiceId: String,
    val durationSeconds: Double? = null,
    val scriptText: String = "",
    val language: AppLanguage = AppLanguage.GUJARATI,
    val presenterName: String = "",
    val preferredAspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    val createdAtMs: Long = System.currentTimeMillis()
)

sealed interface AvatarVideoState {
    data object Idle : AvatarVideoState
    data class Generating(
        val statusMessage: String,
        val progress: Float = 0.1f,
        val stage: VideoGenerationStage = VideoGenerationStage.PREPARING,
        val talkId: String? = null
    ) : AvatarVideoState
    data class Success(val result: AvatarVideoResult) : AvatarVideoState
    data class Error(
        val message: String,
        val kind: DidErrorKind = DidErrorKind.SERVER_ERROR,
        val isApiKeyMissing: Boolean = false,
        val isInsufficientCredits: Boolean = false,
        val httpCode: Int? = null
    ) : AvatarVideoState
}
