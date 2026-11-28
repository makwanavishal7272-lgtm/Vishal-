package com.example

import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.LocalizedCopy
import com.example.core.VoiceCommandRouter
import com.example.core.VoiceShortcutAction
import com.example.data.AgentPersona
import com.example.data.AiErrorKind
import com.example.data.AiModelMode
import com.example.data.AvatarPreset
import com.example.data.CalendarStatus
import com.example.data.CreatorToolType
import com.example.data.GeminiAiRepository
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SocialPlatform
import com.example.data.TaskCategory
import com.example.data.UserPreferences
import com.example.data.VideoAspectRatio
import com.example.data.VideoVoiceGender
import com.example.ui.navigation.AppScreen
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Systematic multilingual localization verification suite.
 *
 * Iterates through every String field on [LocalizedCopy] (via reflection so newly added UI strings
 * are checked automatically) and every localized domain enum across Gujarati, Hindi, and English
 * to guarantee non-blank mappings, proper script usage, and distinct translations.
 */
class LanguageLocalizationTest {

    private val brandInvariantFields = setOf("appBrandTitle")

    private fun containsGujaratiScript(text: String): Boolean =
        text.any { it in '\u0A80'..'\u0AFF' }

    private fun containsDevanagariScript(text: String): Boolean =
        text.any { it in '\u0900'..'\u097F' }

    private fun containsLatinLetters(text: String): Boolean =
        text.any { it in 'A'..'Z' || it in 'a'..'z' }

    private fun assertValidTrilingualEntry(
        key: String,
        gujarati: String,
        hindi: String,
        english: String,
        allowSharedBrandValue: Boolean = false
    ) {
        val allByLang = mapOf(
            AppLanguage.GUJARATI to gujarati,
            AppLanguage.HINDI to hindi,
            AppLanguage.ENGLISH to english
        )

        allByLang.forEach { (lang, value) ->
            assertTrue("[$key][$lang] must not be blank", value.isNotBlank())
            assertFalse(
                "[$key][$lang] contains placeholder text: $value",
                value.contains("TODO", ignoreCase = true) || value.contains("FIXME", ignoreCase = true)
            )
        }

        if (allowSharedBrandValue) {
            assertEquals("[$key] brand title should match across languages", english, gujarati)
            assertEquals("[$key] brand title should match across languages", english, hindi)
            return
        }

        assertTrue(
            "[$key][GUJARATI] expected Gujarati script (\\u0A80-\\u0AFF), got: '$gujarati'",
            containsGujaratiScript(gujarati)
        )
        assertTrue(
            "[$key][HINDI] expected Devanagari script (\\u0900-\\u097F), got: '$hindi'",
            containsDevanagariScript(hindi)
        )
        assertTrue(
            "[$key][ENGLISH] expected Latin characters, got: '$english'",
            containsLatinLetters(english)
        )
        assertFalse(
            "[$key][ENGLISH] must not contain stray Gujarati characters, got: '$english'",
            containsGujaratiScript(english)
        )
        assertFalse(
            "[$key][ENGLISH] must not contain stray Devanagari characters, got: '$english'",
            containsDevanagariScript(english)
        )

        assertNotEquals("[$key] Gujarati and Hindi translations must be distinct", gujarati, hindi)
        assertNotEquals("[$key] Gujarati and English translations must be distinct", gujarati, english)
        assertNotEquals("[$key] Hindi and English translations must be distinct", hindi, english)
    }

    @Test
    fun `every LocalizedCopy UI string is mapped to Gujarati, Hindi, and English with correct scripts`() {
        val guCopy = AppStrings.of(AppLanguage.GUJARATI)
        val hiCopy = AppStrings.of(AppLanguage.HINDI)
        val enCopy = AppStrings.of(AppLanguage.ENGLISH)

        val stringFields = LocalizedCopy::class.java.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) && it.type == String::class.java }
            .sortedBy { it.name }

        assertTrue(
            "Expected at least 80 LocalizedCopy UI strings, found ${stringFields.size}",
            stringFields.size >= 80
        )

        stringFields.forEach { field ->
            field.isAccessible = true
            val guValue = field.get(guCopy) as String
            val hiValue = field.get(hiCopy) as String
            val enValue = field.get(enCopy) as String

            assertValidTrilingualEntry(
                key = "LocalizedCopy.${field.name}",
                gujarati = guValue,
                hindi = hiValue,
                english = enValue,
                allowSharedBrandValue = field.name in brandInvariantFields
            )
        }
    }

    @Test
    fun `AppLanguage enum exposes complete metadata, locales, and safe fallback`() {
        assertEquals(
            listOf(AppLanguage.GUJARATI, AppLanguage.HINDI, AppLanguage.ENGLISH),
            AppLanguage.entries
        )

        assertValidTrilingualEntry(
            key = "AppLanguage.nativeLabel",
            gujarati = AppLanguage.GUJARATI.nativeLabel,
            hindi = AppLanguage.HINDI.nativeLabel,
            english = AppLanguage.ENGLISH.nativeLabel
        )

        assertEquals("GU", AppLanguage.GUJARATI.shortCode)
        assertEquals("HI", AppLanguage.HINDI.shortCode)
        assertEquals("EN", AppLanguage.ENGLISH.shortCode)

        assertEquals("gu-IN", AppLanguage.GUJARATI.localeTag)
        assertEquals("hi-IN", AppLanguage.HINDI.localeTag)
        assertEquals("en-US", AppLanguage.ENGLISH.localeTag)

        AppLanguage.entries.forEach { lang ->
            assertEquals(lang, AppLanguage.fromName(lang.name))
            assertEquals(lang, UserPreferences(language = lang.name).appLanguage())
            assertTrue(lang.toLocale().toLanguageTag().equals(lang.localeTag, ignoreCase = true))
            assertTrue("Prompt instruction missing for $lang", lang.promptInstruction.isNotBlank())
        }

        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromName(null))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromName(""))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromName("UNSUPPORTED_LANG"))
    }

    @Test
    fun `all navigation destinations and domain enums localize accurately across Gujarati, Hindi, and English`() {
        AppScreen.topLevelDestinations.forEach { screen ->
            assertValidTrilingualEntry(
                key = "AppScreen.${screen.route}",
                gujarati = screen.label(AppStrings.of(AppLanguage.GUJARATI)),
                hindi = screen.label(AppStrings.of(AppLanguage.HINDI)),
                english = screen.label(AppStrings.of(AppLanguage.ENGLISH))
            )
        }

        AgentPersona.entries.forEach { persona ->
            assertValidTrilingualEntry(
                key = "AgentPersona.${persona.name}.title",
                gujarati = persona.title(AppLanguage.GUJARATI),
                hindi = persona.title(AppLanguage.HINDI),
                english = persona.title(AppLanguage.ENGLISH)
            )
            assertValidTrilingualEntry(
                key = "AgentPersona.${persona.name}.subtitle",
                gujarati = persona.subtitle(AppLanguage.GUJARATI),
                hindi = persona.subtitle(AppLanguage.HINDI),
                english = persona.subtitle(AppLanguage.ENGLISH)
            )
        }

        SocialPlatform.entries.forEach { platform ->
            assertValidTrilingualEntry(
                key = "SocialPlatform.${platform.name}",
                gujarati = platform.label(AppLanguage.GUJARATI),
                hindi = platform.label(AppLanguage.HINDI),
                english = platform.label(AppLanguage.ENGLISH)
            )
        }

        CreatorToolType.entries.forEach { tool ->
            assertValidTrilingualEntry(
                key = "CreatorToolType.${tool.name}.title",
                gujarati = tool.title(AppLanguage.GUJARATI),
                hindi = tool.title(AppLanguage.HINDI),
                english = tool.title(AppLanguage.ENGLISH)
            )
            assertValidTrilingualEntry(
                key = "CreatorToolType.${tool.name}.description",
                gujarati = tool.description(AppLanguage.GUJARATI),
                hindi = tool.description(AppLanguage.HINDI),
                english = tool.description(AppLanguage.ENGLISH)
            )
        }

        PersonalItemType.entries.forEach { itemType ->
            assertValidTrilingualEntry(
                key = "PersonalItemType.${itemType.name}",
                gujarati = itemType.label(AppLanguage.GUJARATI),
                hindi = itemType.label(AppLanguage.HINDI),
                english = itemType.label(AppLanguage.ENGLISH)
            )
        }

        TaskCategory.entries.forEach { category ->
            assertValidTrilingualEntry(
                key = "TaskCategory.${category.name}",
                gujarati = category.label(AppLanguage.GUJARATI),
                hindi = category.label(AppLanguage.HINDI),
                english = category.label(AppLanguage.ENGLISH)
            )
        }

        PriorityLevel.entries.forEach { priority ->
            assertValidTrilingualEntry(
                key = "PriorityLevel.${priority.name}",
                gujarati = priority.label(AppLanguage.GUJARATI),
                hindi = priority.label(AppLanguage.HINDI),
                english = priority.label(AppLanguage.ENGLISH)
            )
        }

        CalendarStatus.entries.forEach { status ->
            assertValidTrilingualEntry(
                key = "CalendarStatus.${status.name}",
                gujarati = status.label(AppLanguage.GUJARATI),
                hindi = status.label(AppLanguage.HINDI),
                english = status.label(AppLanguage.ENGLISH)
            )
        }

        AiModelMode.entries.forEach { mode ->
            assertValidTrilingualEntry(
                key = "AiModelMode.${mode.name}.title",
                gujarati = mode.title(AppLanguage.GUJARATI),
                hindi = mode.title(AppLanguage.HINDI),
                english = mode.title(AppLanguage.ENGLISH)
            )
            assertValidTrilingualEntry(
                key = "AiModelMode.${mode.name}.subtitle",
                gujarati = mode.subtitle(AppLanguage.GUJARATI),
                hindi = mode.subtitle(AppLanguage.HINDI),
                english = mode.subtitle(AppLanguage.ENGLISH)
            )
        }

        AvatarPreset.entries.forEach { preset ->
            assertValidTrilingualEntry(
                key = "AvatarPreset.${preset.name}.defaultName",
                gujarati = preset.defaultName(AppLanguage.GUJARATI),
                hindi = preset.defaultName(AppLanguage.HINDI),
                english = preset.defaultName(AppLanguage.ENGLISH)
            )
            assertValidTrilingualEntry(
                key = "AvatarPreset.${preset.name}.roleSubtitle",
                gujarati = preset.roleSubtitle(AppLanguage.GUJARATI),
                hindi = preset.roleSubtitle(AppLanguage.HINDI),
                english = preset.roleSubtitle(AppLanguage.ENGLISH)
            )
        }

        VideoVoiceGender.entries.forEach { gender ->
            assertValidTrilingualEntry(
                key = "VideoVoiceGender.${gender.name}",
                gujarati = gender.label(AppLanguage.GUJARATI),
                hindi = gender.label(AppLanguage.HINDI),
                english = gender.label(AppLanguage.ENGLISH)
            )
        }

        VideoAspectRatio.entries.forEach { ratio ->
            assertValidTrilingualEntry(
                key = "VideoAspectRatio.${ratio.name}.platformHint",
                gujarati = ratio.platformHint(AppLanguage.GUJARATI),
                hindi = ratio.platformHint(AppLanguage.HINDI),
                english = ratio.platformHint(AppLanguage.ENGLISH)
            )
        }
    }

    @Test
    fun `Gemini error messages and VoiceCommandRouter confirmations localize across all 3 languages`() {
        AiErrorKind.entries.forEach { errorKind ->
            assertValidTrilingualEntry(
                key = "GeminiAiRepository.friendlyErrorMessage.${errorKind.name}",
                gujarati = GeminiAiRepository.friendlyErrorMessage(errorKind, AppLanguage.GUJARATI),
                hindi = GeminiAiRepository.friendlyErrorMessage(errorKind, AppLanguage.HINDI),
                english = GeminiAiRepository.friendlyErrorMessage(errorKind, AppLanguage.ENGLISH)
            )
        }

        val voiceActions = listOf(
            VoiceShortcutAction.OpenAssistant(null),
            VoiceShortcutAction.OpenAssistant("Hello"),
            VoiceShortcutAction.OpenContentCreator(null),
            VoiceShortcutAction.OpenContentCreator(CreatorToolType.FACEBOOK_POST),
            VoiceShortcutAction.OpenNotes,
            VoiceShortcutAction.OpenTasks(null),
            VoiceShortcutAction.OpenTasks(TaskCategory.WORK),
            VoiceShortcutAction.OpenSaved,
            VoiceShortcutAction.OpenSettings
        )
        voiceActions.forEachIndexed { index, action ->
            assertValidTrilingualEntry(
                key = "VoiceCommandRouter.confirmationMessage[$index]",
                gujarati = VoiceCommandRouter.confirmationMessage(action, AppLanguage.GUJARATI),
                hindi = VoiceCommandRouter.confirmationMessage(action, AppLanguage.HINDI),
                english = VoiceCommandRouter.confirmationMessage(action, AppLanguage.ENGLISH)
            )
        }
    }
}
