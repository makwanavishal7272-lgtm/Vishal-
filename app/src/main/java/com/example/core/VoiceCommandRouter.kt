package com.example.core

import com.example.data.CreatorToolType
import com.example.data.TaskCategory

sealed interface VoiceShortcutAction {
    data class OpenAssistant(val initialPrompt: String? = null) : VoiceShortcutAction
    data class OpenContentCreator(val tool: CreatorToolType? = null) : VoiceShortcutAction
    data object OpenNotes : VoiceShortcutAction
    data class OpenTasks(val category: TaskCategory? = null) : VoiceShortcutAction
    data object OpenSaved : VoiceShortcutAction
    data object OpenSettings : VoiceShortcutAction
}

object VoiceCommandRouter {

    /**
     * Parses a live multilingual voice transcript (Gujarati, Hindi, or English) into a concrete
     * navigation or assistant shortcut action. Non-navigation spoken queries route to AI Assistant
     * so users can seamlessly ask Gemini questions from the Home voice shortcut bar too.
     */
    fun parse(rawTranscript: String): VoiceShortcutAction {
        val trimmed = rawTranscript.trim()
        val q = trimmed.lowercase()

        if (q.isEmpty()) return VoiceShortcutAction.OpenAssistant()

        // 1. Specific Content Creator tools
        if (containsAny(q, "facebook post", "ફેસબુક પોસ્ટ", "फेसबुक पोस्ट")) {
            return VoiceShortcutAction.OpenContentCreator(CreatorToolType.FACEBOOK_POST)
        }
        if (containsAny(q, "instagram reel", "reel script", "ઇન્સ્ટાગ્રામ રીલ", "રીલ સ્ક્રિપ્ટ", "इंस्टाग्राम रील", "रील स्क्रिप्ट")) {
            return VoiceShortcutAction.OpenContentCreator(CreatorToolType.INSTAGRAM_REEL)
        }
        if (containsAny(q, "youtube short", "shorts script", "યુટ્યુબ શોર્ટ", "શોર્ટ્સ", "यूट्यूब शॉर्ट", "शॉर्ट्स")) {
            return VoiceShortcutAction.OpenContentCreator(CreatorToolType.YOUTUBE_SHORTS)
        }
        if (containsAny(q, "motivational", "motivation", "મોટિવેશન", "સુવિચાર", "मोटिवेशन")) {
            if (isNavigationPhrase(q) || q.split(" ").size <= 4) {
                return VoiceShortcutAction.OpenContentCreator(CreatorToolType.GUJARATI_MOTIVATION)
            }
        }
        if (containsAny(q, "thumbnail", "image prompt", "થંબનેલ", "ઇમેજ પ્રોમ્પ્ટ", "थंबनेल", "इमेज प्रॉम्प्ट")) {
            if (isNavigationPhrase(q) || q.split(" ").size <= 4) {
                return VoiceShortcutAction.OpenContentCreator(CreatorToolType.IMAGE_THUMBNAIL_PROMPT)
            }
        }
        if (containsAny(q, "seo", "hashtag", "હેશટેગ", "हैशटैग")) {
            if (isNavigationPhrase(q) || q.split(" ").size <= 4) {
                return VoiceShortcutAction.OpenContentCreator(CreatorToolType.SEO_KIT)
            }
        }

        // 2. Content Creator Hub
        if (containsAny(
                q,
                "content creator",
                "creator hub",
                "creator studio",
                "open creator",
                "social media creator",
                "કન્ટેન્ટ ક્રિએટર",
                "ક્રિએટર ખોલો",
                "ક્રિએટર",
                "कंटेंट क्रिएटर",
                "क्रिएटर खोलो",
                "क्रिएटर"
            )
        ) {
            return VoiceShortcutAction.OpenContentCreator(null)
        }

        // 3. Reminders -> Tasks filtered to Reminders category
        if (containsAny(
                q,
                "open reminder",
                "show reminder",
                "my reminder",
                "reminders",
                "રિમાઇન્ડર ખોલો",
                "રિમાઇન્ડર્સ",
                "રિમાઇન્ડર",
                "रिमाइंडर खोलो",
                "रिमाइंडर्स",
                "रिमाइंडर"
            ) && (isNavigationPhrase(q) || q.split(" ").size <= 4)
        ) {
            return VoiceShortcutAction.OpenTasks(TaskCategory.REMINDERS)
        }

        // 4. Notes
        if (containsAny(
                q,
                "open note",
                "show note",
                "my note",
                "notes",
                "નોટ્સ ખોલો",
                "નોટ ખોલો",
                "મારી નોટ",
                "નોટ્સ",
                "नोट्स खोलो",
                "नोट खोलो",
                "मेरे नोट्स",
                "नोट्स"
            ) && (isNavigationPhrase(q) || q.split(" ").size <= 4)
        ) {
            return VoiceShortcutAction.OpenNotes
        }

        // 5. Tasks (with optional category match)
        if (containsAny(
                q,
                "open task",
                "show task",
                "my task",
                "tasks",
                "to do",
                "todo",
                "ટાસ્ક ખોલો",
                "મારા ટાસ્ક",
                "ટાસ્ક",
                "टास्क खोलो",
                "मेरे टास्क",
                "टास्क"
            ) && (isNavigationPhrase(q) || q.split(" ").size <= 5)
        ) {
            val matchedCategory = when {
                containsAny(q, "work", "કામ", "काम") -> TaskCategory.WORK
                containsAny(q, "personal", "પર્સનલ", "पर्सनल") -> TaskCategory.PERSONAL
                containsAny(q, "content", "કન્ટેન્ટ", "कंटेंट") -> TaskCategory.CONTENT_CREATION
                containsAny(q, "reminder", "રિમાઇન્ડર", "रिमाइंडर") -> TaskCategory.REMINDERS
                else -> null
            }
            return VoiceShortcutAction.OpenTasks(matchedCategory)
        }

        // 6. Saved content library
        if (containsAny(
                q,
                "open saved",
                "saved content",
                "saved drafts",
                "my drafts",
                "સેવ કરેલ ખોલો",
                "સેવ ડ્રાફ્ટ",
                "सेव्ड खोलो",
                "सेव्ड ड्राफ्ट"
            )
        ) {
            return VoiceShortcutAction.OpenSaved
        }

        // 7. Settings
        if (containsAny(
                q,
                "open settings",
                "settings",
                "સેટિંગ્સ ખોલો",
                "સેટિંગ્સ",
                "सेटिंग्स खोलो",
                "सेटिंग्स"
            ) && (isNavigationPhrase(q) || q.split(" ").size <= 3)
        ) {
            return VoiceShortcutAction.OpenSettings
        }

        // 8. Explicit AI Assistant navigation
        if (containsAny(
                q,
                "open ai assistant",
                "open assistant",
                "open ai chat",
                "open chat",
                "ai assistant",
                "ai આસિસ્ટન્ટ ખોલો",
                "આસિસ્ટન્ટ ખોલો",
                "ચેટ ખોલો",
                "एआई असिस्टेंट खोलो",
                "असिस्टेंट खोलो",
                "चैट खोलो"
            ) && (isNavigationPhrase(q) || q.split(" ").size <= 4)
        ) {
            return VoiceShortcutAction.OpenAssistant(initialPrompt = null)
        }

        // 9. Fallback: open AI Assistant and pass spoken question directly to Gemini
        return VoiceShortcutAction.OpenAssistant(initialPrompt = trimmed)
    }

    fun confirmationMessage(action: VoiceShortcutAction, language: AppLanguage): String = when (action) {
        is VoiceShortcutAction.OpenAssistant -> when (language) {
            AppLanguage.GUJARATI -> if (action.initialPrompt == null) "AI આસિસ્ટન્ટ ખોલી રહ્યું છે" else "AI આસિસ્ટન્ટને પૂછી રહ્યું છે..."
            AppLanguage.HINDI -> if (action.initialPrompt == null) "AI असिस्टेंट खोल रहा है" else "AI असिस्टेंट से पूछ रहा है..."
            AppLanguage.ENGLISH -> if (action.initialPrompt == null) "Opening AI Assistant" else "Asking AI Assistant..."
        }
        is VoiceShortcutAction.OpenContentCreator -> {
            val toolTitle = action.tool?.title(language)
            when (language) {
                AppLanguage.GUJARATI -> if (toolTitle != null) "$toolTitle ખોલી રહ્યું છે" else "કન્ટેન્ટ ક્રિએટર ખોલી રહ્યું છે"
                AppLanguage.HINDI -> if (toolTitle != null) "$toolTitle खोल रहा है" else "कंटेंट क्रिएटर खोल रहा है"
                AppLanguage.ENGLISH -> if (toolTitle != null) "Opening $toolTitle" else "Opening Content Creator"
            }
        }
        VoiceShortcutAction.OpenNotes -> when (language) {
            AppLanguage.GUJARATI -> "નોટ્સ ખોલી રહ્યું છે"
            AppLanguage.HINDI -> "नोट्स खोल रहा है"
            AppLanguage.ENGLISH -> "Opening Notes"
        }
        is VoiceShortcutAction.OpenTasks -> {
            val catLabel = action.category?.label(language)
            when (language) {
                AppLanguage.GUJARATI -> if (catLabel != null) "$catLabel ટાસ્ક ખોલી રહ્યું છે" else "ટાસ્ક ખોલી રહ્યું છે"
                AppLanguage.HINDI -> if (catLabel != null) "$catLabel टास्क खोल रहा है" else "टास्क खोल रहा है"
                AppLanguage.ENGLISH -> if (catLabel != null) "Opening $catLabel Tasks" else "Opening Tasks"
            }
        }
        VoiceShortcutAction.OpenSaved -> when (language) {
            AppLanguage.GUJARATI -> "સેવ કરેલ કન્ટેન્ટ ખોલી રહ્યું છે"
            AppLanguage.HINDI -> "सेव्ड कंटेंट खोल रहा है"
            AppLanguage.ENGLISH -> "Opening Saved Content"
        }
        VoiceShortcutAction.OpenSettings -> when (language) {
            AppLanguage.GUJARATI -> "સેટિંગ્સ ખોલી રહ્યું છે"
            AppLanguage.HINDI -> "सेटिंग्स खोल रहा है"
            AppLanguage.ENGLISH -> "Opening Settings"
        }
    }

    private fun isNavigationPhrase(q: String): Boolean = containsAny(
        q,
        "open",
        "show",
        "go to",
        "launch",
        "start",
        "ખોલો",
        "બતાવો",
        "જાઓ",
        "खोलो",
        "खोलें",
        "दिखाओ",
        "जाओ"
    )

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}
