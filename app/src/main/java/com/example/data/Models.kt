package com.example.data

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AgentPersona(
    val titleGu: String,
    val titleHi: String,
    val titleEn: String,
    val subtitleGu: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val systemPrompt: String
) {
    GENERAL(
        titleGu = "પર્સનલ આસિસ્ટન્ટ",
        titleHi = "पर्सनल असिस्टेंट",
        titleEn = "Personal Assistant",
        subtitleGu = "દૈનિક પ્રશ્નો, પ્લાનિંગ અને માર્ગદર્શન",
        subtitleHi = "दैनिक सवाल, प्लानिंग और मार्गदर्शन",
        subtitleEn = "Daily questions, planning & guidance",
        systemPrompt = "You are Vishal AI Agent, a sharp, warm, and highly capable personal AI assistant. Give clear, actionable, structured answers."
    ),
    PRODUCTIVITY(
        titleGu = "ટાસ્ક અને સ્ટડી કોચ",
        titleHi = "टास्क और स्टडी कोच",
        titleEn = "Productivity Coach",
        subtitleGu = "ટાઇમ મેનેજમેન્ટ, નોટ્સ અને અભ્યાસ",
        subtitleHi = "टाइम मैनेजमेंट, नोट्स और पढ़ाई",
        subtitleEn = "Time management, study plans & focus",
        systemPrompt = "You are an expert Productivity and Study Coach inside Vishal AI Agent. Help break goals into concrete steps, study schedules, and actionable checklists."
    ),
    BUSINESS(
        titleGu = "બિઝનેસ સ્ટ્રેટેજિસ્ટ",
        titleHi = "बिज़नेस स्ट्रैटेजिस्ट",
        titleEn = "Business Strategist",
        subtitleGu = "માર્કેટિંગ, ગ્રોથ અને ઓનલાઇન કમાણી",
        subtitleHi = "मार्केटिंग, ग्रोथ और ऑनलाइन रणनीति",
        subtitleEn = "Marketing, brand growth & monetization",
        systemPrompt = "You are a sharp Business & Digital Growth Strategist inside Vishal AI Agent. Deliver practical strategies, hooks, offers, and conversion ideas."
    ),
    GUJARATI_WRITER(
        titleGu = "ગુજરાતી લેખક AI",
        titleHi = "गुजराती लेखक AI",
        titleEn = "Gujarati Writer AI",
        subtitleGu = "કવિતા, સુવિચાર, ભાષણ અને વાર્તા",
        subtitleHi = "कविता, सुविचार, भाषण और कहानी",
        subtitleEn = "Poetry, speeches, quotes & storytelling",
        systemPrompt = "You are an eloquent Gujarati literary writer and orator inside Vishal AI Agent. Craft rich, emotional, culturally authentic writing with memorable rhythm."
    ),
    CODING(
        titleGu = "ટેક અને કોડિંગ AI",
        titleHi = "टेक और कोडिंग AI",
        titleEn = "Tech & Coding AI",
        subtitleGu = "એપ, વેબ, કોડ અને ટેકનિકલ ઉકેલ",
        subtitleHi = "ऐप, वेब, कोड और तकनीकी समाधान",
        subtitleEn = "Apps, code debugging & tech explainers",
        systemPrompt = "You are a senior software engineer and tech mentor inside Vishal AI Agent. Explain technical concepts clearly and provide clean, accurate code."
    );

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> titleGu
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    fun subtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> subtitleGu
        AppLanguage.HINDI -> subtitleHi
        AppLanguage.ENGLISH -> subtitleEn
    }

    companion object {
        fun fromName(raw: String?): AgentPersona =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class SocialPlatform(
    val labelGu: String,
    val labelHi: String,
    val labelEn: String
) {
    FACEBOOK("ફેસબુક", "फेसबुक", "Facebook"),
    INSTAGRAM("ઇન્સ્ટાગ્રામ", "इंस्टाग्राम", "Instagram"),
    YOUTUBE("યુટ્યુબ", "यूट्यूब", "YouTube"),
    GENERAL("સામાન્ય", "सामान्य", "General");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> labelGu
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromName(raw: String?): SocialPlatform =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class CreatorToolType(
    val defaultPlatform: SocialPlatform,
    val titleGu: String,
    val titleHi: String,
    val titleEn: String,
    val descGu: String,
    val descHi: String,
    val descEn: String,
    val supportsDuration: Boolean = false,
    val supportsAspectRatio: Boolean = false,
    val supportsPromptMode: Boolean = false
) {
    FACEBOOK_POST(
        defaultPlatform = SocialPlatform.FACEBOOK,
        titleGu = "ફેસબુક પોસ્ટ જનરેટર",
        titleHi = "फेसबुक पोस्ट जनरेटर",
        titleEn = "Facebook Post Generator",
        descGu = "વાઇરલ સ્ટોરી, સવાલ અને એંગેજિંગ ફેસબુક પોસ્ટ",
        descHi = "वायरल स्टोरी, सवाल और एंगेजिंग फेसबुक पोस्ट",
        descEn = "Viral storytelling, questions & engaging posts"
    ),
    INSTAGRAM_REEL(
        defaultPlatform = SocialPlatform.INSTAGRAM,
        titleGu = "ઇન્સ્ટાગ્રામ રીલ સ્ક્રિપ્ટ",
        titleHi = "इंस्टाग्राम रील स्क्रिप्ट",
        titleEn = "Instagram Reel Script",
        descGu = "3-સેકન્ડ હૂક, બોડી, વિઝ્યુઅલ અને CTA સ્ક્રિપ્ટ",
        descHi = "3-सेकंड हुक, बॉडी, विजुअल और CTA स्क्रिप्ट",
        descEn = "3-second hook, pacing, visual cues & CTA",
        supportsDuration = true
    ),
    YOUTUBE_SHORTS(
        defaultPlatform = SocialPlatform.YOUTUBE,
        titleGu = "યુટ્યુબ શોર્ટ્સ સ્ક્રિપ્ટ",
        titleHi = "यूट्यूब शॉर्ट्स स्क्रिप्ट",
        titleEn = "YouTube Shorts Script",
        descGu = "હાઇ-રિટેન્શન શોર્ટ્સ સ્ક્રિપ્ટ, B-roll અને પિન કોમેન્ટ",
        descHi = "हाई-रिटेंशन शॉर्ट्स स्क्रिप्ट, B-roll और पिन कमेंट",
        descEn = "High-retention script, B-roll & loop ending",
        supportsDuration = true
    ),
    GUJARATI_MOTIVATION(
        defaultPlatform = SocialPlatform.INSTAGRAM,
        titleGu = "ગુજરાતી મોટિવેશનલ કન્ટેન્ટ",
        titleHi = "गुजराती मोटिवेशनल कंटेंट",
        titleEn = "Gujarati Motivation Creator",
        descGu = "દિલને સ્પર્શી જાય તેવા ગુજરાતી સુવિચાર અને સ્પીચ",
        descHi = "दिल को छू लेने वाले गुजराती सुविचार और स्पीच",
        descEn = "Heartfelt Gujarati quotes, reels & speeches"
    ),
    TEN_SEC_SCENES(
        defaultPlatform = SocialPlatform.YOUTUBE,
        titleGu = "10-સેકન્ડ સીન વિડિઓ સ્ક્રિપ્ટ",
        titleHi = "10-सेकंड सीन वीडियो स्क्रिप्ट",
        titleEn = "10-Second Scene Script",
        descGu = "દરેક 10 સેકન્ડ માટે સીન, વોઇસઓવર, કેમેરા અને ટેક્સ્ટ",
        descHi = "हर 10 सेकंड के लिए सीन, वॉइसओवर, कैमरा और टेक्स्ट",
        descEn = "Scene-by-scene 10s visual, voice & camera guide",
        supportsDuration = true
    ),
    VEO_VIDEO_PROMPT(
        defaultPlatform = SocialPlatform.YOUTUBE,
        titleGu = "Google Veo વિડિઓ પ્રોમ્પ્ટ",
        titleHi = "Google Veo वीडियो प्रॉम्प्ट",
        titleEn = "Google Veo Video Prompt",
        descGu = "સિનેમેટિક કેમેરા મોશન, લાઇટિંગ અને Veo પ્રોમ્પ્ટ્સ",
        descHi = "सिनेमैटिक कैमरा मोशन, लाइटिंग और Veo प्रॉम्प्ट्स",
        descEn = "Cinematic camera, lighting & Veo-ready prompts",
        supportsAspectRatio = true
    ),
    IMAGE_THUMBNAIL_PROMPT(
        defaultPlatform = SocialPlatform.YOUTUBE,
        titleGu = "AI ઇમેજ અને થંબનેલ પ્રોમ્પ્ટ",
        titleHi = "AI इमेज और थंबनेल प्रॉम्प्ट",
        titleEn = "Image & Thumbnail Prompt",
        descGu = "હાઇ-CTR થંબનેલ અને અલ્ટ્રા-ડિટેઇલ્ડ AI આર્ટ પ્રોમ્પ્ટ",
        descHi = "हाई-CTR थंबनेल और अल्ट्रा-डिटेल्ड AI आर्ट प्रॉम्प्ट",
        descEn = "High-CTR thumbnail concepts & AI image prompts",
        supportsAspectRatio = true,
        supportsPromptMode = true
    ),
    SEO_KIT(
        defaultPlatform = SocialPlatform.YOUTUBE,
        titleGu = "SEO ટાઇટલ, ડિસ્ક્રિપ્શન અને હેશટેગ",
        titleHi = "SEO टाइटल, डिस्क्रिप्शन और हैशटैग",
        titleEn = "SEO Titles, Desc & Hashtags",
        descGu = "સર્ચ-રેન્કિંગ ટાઇટલ, કીવર્ડ ડિસ્ક્રિપ્શન અને હેશટેગ્સ",
        descHi = "सर्च-रैंकिंग टाइटल, कीवर्ड डिस्क्रिप्शन और हैशटैग्स",
        descEn = "Clickable SEO titles, descriptions & hashtags"
    ),
    CAPTION(
        defaultPlatform = SocialPlatform.INSTAGRAM,
        titleGu = "કેપ્શન જનરેટર",
        titleHi = "कैप्शन जनरेटर",
        titleEn = "Caption Generator",
        descGu = "ટૂંકા, સ્ટોરીટેલિંગ અને આકર્ષક સોશિયલ કેપ્શન્સ",
        descHi = "शॉर्ट, स्टोरीटेलिंग और आकर्षक सोशल कैप्शन्स",
        descEn = "Punchy, storytelling & engaging social captions"
    ),
    CONTENT_CALENDAR(
        defaultPlatform = SocialPlatform.GENERAL,
        titleGu = "AI કન્ટેન્ટ કેલેન્ડર પ્લાનર",
        titleHi = "AI कंटेंट कैलेंडर प्लानर",
        titleEn = "Content Calendar Planner",
        descGu = "7 દિવસનો સંપૂર્ણ પોસ્ટ, રીલ અને શોર્ટ્સ પ્લાન",
        descHi = "7 दिनों का पूरा पोस्ट, रील और शॉर्ट्स प्लान",
        descEn = "Complete 7-day multi-platform content roadmap"
    );

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> titleGu
        AppLanguage.HINDI -> titleHi
        AppLanguage.ENGLISH -> titleEn
    }

    fun description(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> descGu
        AppLanguage.HINDI -> descHi
        AppLanguage.ENGLISH -> descEn
    }

    companion object {
        fun fromName(raw: String?): CreatorToolType =
            entries.firstOrNull { it.name == raw } ?: FACEBOOK_POST
    }
}

enum class PersonalItemType(
    val labelGu: String,
    val labelHi: String,
    val labelEn: String
) {
    NOTE("નોટ", "नोट", "Note"),
    REMINDER("રિમાઇન્ડર", "रिमाइंडर", "Reminder"),
    TASK("ટાસ્ક", "टास्क", "Task");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> labelGu
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromName(raw: String?): PersonalItemType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class TaskCategory(
    val labelGu: String,
    val labelHi: String,
    val labelEn: String
) {
    PERSONAL("પર્સનલ", "पर्सनल", "Personal"),
    WORK("કામ", "काम", "Work"),
    CONTENT_CREATION("કન્ટેન્ટ ક્રિએશન", "कंटेंट क्रिएशन", "Content Creation"),
    REMINDERS("રિમાઇન્ડર્સ", "रिमाइंडर्स", "Reminders");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> labelGu
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromName(raw: String?, fallbackItemType: String? = null): TaskCategory {
            val matched = entries.firstOrNull { it.name == raw }
            if (matched != null) return matched
            return if (fallbackItemType == PersonalItemType.REMINDER.name) REMINDERS else PERSONAL
        }
    }
}

enum class PriorityLevel(
    val labelGu: String,
    val labelHi: String,
    val labelEn: String
) {
    LOW("ઓછી", "कम", "Low"),
    MEDIUM("મધ્યમ", "मध्यम", "Medium"),
    HIGH("ઊંચી", "उच्च", "High");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> labelGu
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromName(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class CalendarStatus(
    val labelGu: String,
    val labelHi: String,
    val labelEn: String
) {
    IDEA("આઈડિયા", "आइडिया", "Idea"),
    DRAFT("ડ્રાફ્ટ", "ड्राफ्ट", "Draft"),
    SCHEDULED("શેડ્યૂલ", "शेड्यूल", "Scheduled"),
    PUBLISHED("પોસ્ટ થયું", "पब्लिश", "Published");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.GUJARATI -> labelGu
        AppLanguage.HINDI -> labelHi
        AppLanguage.ENGLISH -> labelEn
    }

    fun next(): CalendarStatus = when (this) {
        IDEA -> DRAFT
        DRAFT -> SCHEDULED
        SCHEDULED -> PUBLISHED
        PUBLISHED -> IDEA
    }

    companion object {
        fun fromName(raw: String?): CalendarStatus =
            entries.firstOrNull { it.name == raw } ?: IDEA
    }
}

data class CreatorRequest(
    val toolType: CreatorToolType,
    val topic: String,
    val language: AppLanguage,
    val platform: SocialPlatform,
    val tone: String,
    val targetAudience: String,
    val durationSeconds: Int = 30,
    val aspectRatio: String = "9:16",
    val promptSubMode: String = "Thumbnail"
)

// --- FIRESTORE DATA MODELS (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val language: String = AppLanguage.GUJARATI.name,
    val autoSpeak: Boolean = false,
    val speechRate: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appLanguage(): AppLanguage = AppLanguage.fromName(language)
}

@Keep
@IgnoreExtraProperties
data class ChatConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val agentType: String = AgentPersona.GENERAL.name,
    val language: String = AppLanguage.GUJARATI.name,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun persona(): AgentPersona = AgentPersona.fromName(agentType)
    fun appLanguage(): AppLanguage = AppLanguage.fromName(language)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "USER",
    val content: String = "",
    val language: String = AppLanguage.GUJARATI.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun isFromUser(): Boolean = role == "USER"
    fun appLanguage(): AppLanguage = AppLanguage.fromName(language)
}

@Keep
@IgnoreExtraProperties
data class PersonalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = PersonalItemType.NOTE.name,
    val category: String = "",
    val title: String = "",
    val content: String = "",
    val completed: Boolean = false,
    val dueDateText: String? = null,
    val priority: String = PriorityLevel.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): PersonalItemType = PersonalItemType.fromName(itemType)
    fun categoryEnum(): TaskCategory = TaskCategory.fromName(category, itemType)
    fun priorityEnum(): PriorityLevel = PriorityLevel.fromName(priority)
}

@Keep
@IgnoreExtraProperties
data class SavedDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolType: String = CreatorToolType.FACEBOOK_POST.name,
    val platform: String = SocialPlatform.GENERAL.name,
    val language: String = AppLanguage.GUJARATI.name,
    val title: String = "",
    val promptInput: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.fromName(platform)
    fun appLanguage(): AppLanguage = AppLanguage.fromName(language)
}

@Keep
@IgnoreExtraProperties
data class CalendarEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val scheduledDate: String = "",
    val status: String = CalendarStatus.IDEA.name,
    val notes: String = "",
    val linkedDraftId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = SocialPlatform.fromName(platform)
    fun statusEnum(): CalendarStatus = CalendarStatus.fromName(status)
}
