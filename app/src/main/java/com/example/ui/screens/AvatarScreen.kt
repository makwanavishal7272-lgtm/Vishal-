package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.FeatureFlags
import com.example.core.VoiceController
import com.example.data.AvatarPreference
import com.example.data.AvatarPreset
import com.example.data.AvatarVideoResult
import com.example.data.AvatarVideoState
import com.example.data.DidConnectionState
import com.example.data.DidErrorKind
import com.example.data.VideoAspectRatio
import com.example.data.VideoDownloadState
import com.example.data.VideoVoiceGender
import com.example.ui.components.AiStreamingIndicator
import com.example.ui.components.AvatarPortraitImage
import com.example.ui.components.ConversationalAvatarOrb
import com.example.ui.components.DidVideoStatusTracker
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VideoAspectRatioSelector
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.GenerationState

@Composable
fun AvatarScreen(
    language: AppLanguage,
    avatarPreference: AvatarPreference,
    isVideoApiConfigured: Boolean,
    avatarVideoState: AvatarVideoState,
    avatarScriptDraftState: GenerationState,
    voiceController: VoiceController,
    speakingItemId: String?,
    onBack: () -> Unit,
    onSelectPreset: (AvatarPreset) -> Unit,
    onUploadCustomPhoto: (Uri) -> Unit,
    onUpdateCustomName: (String) -> Unit,
    onToggleVoiceConversation: (Boolean) -> Unit,
    onStartConversationWithAvatar: (Boolean) -> Unit,
    onDraftVideoScript: (String, AppLanguage) -> Unit,
    onConsumeVideoScriptDraft: () -> Unit,
    onGenerateTalkingVideo: (AvatarPreset, String?, String, AppLanguage, VideoVoiceGender) -> Unit,
    onResetVideoState: () -> Unit,
    onShowMessage: (String) -> Unit,
    didConnectionState: DidConnectionState = DidConnectionState.Idle,
    videoDownloadState: VideoDownloadState = VideoDownloadState.Idle,
    isUsingBackendProxy: Boolean = false,
    onVerifyDidConnection: () -> Unit = {},
    onCancelVideoGeneration: () -> Unit = {},
    onDownloadVideo: (AvatarVideoResult) -> Unit = {},
    onSaveVideoToLibrary: (AvatarVideoResult) -> Unit = {},
    selectedExportAspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    onSelectExportAspectRatio: (VideoAspectRatio) -> Unit = {},
    initialTab: Int = 0,
    avatarVideoEnabled: Boolean = FeatureFlags.AVATAR_VIDEO_ENABLED
) {
    BackHandler(onBack = onBack)

    var activeTab by rememberSaveable(initialTab, avatarVideoEnabled) {
        mutableIntStateOf(if (avatarVideoEnabled) initialTab.coerceIn(0, 1) else 0)
    } // 0 = Conversational Avatar, 1 = AI Avatar Video Creator (when enabled)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomPhoto(uri)
        }
    }

    val titleText = when (language) {
        AppLanguage.GUJARATI -> "AI અવતાર સ્ટુડિયો"
        AppLanguage.HINDI -> "AI अवतार स्टूडियो"
        AppLanguage.ENGLISH -> "AI Avatar Studio"
    }
    val conversationalTabLabel = when (language) {
        AppLanguage.GUJARATI -> "વાતચીત અવતાર"
        AppLanguage.HINDI -> "वार्तालाप अवतार"
        AppLanguage.ENGLISH -> "Chat Avatar"
    }
    val videoTabLabel = when (language) {
        AppLanguage.GUJARATI -> "અવતાર વિડિઓ ક્રિએટર"
        AppLanguage.HINDI -> "अवतार वीडियो क्रिएटर"
        AppLanguage.ENGLISH -> "Video Creator"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header with Back Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CharcoalSurface)
                    .border(1.dp, NeutralBorder, CircleShape)
                    .testTag("avatar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (avatarVideoEnabled) {
                        when (language) {
                            AppLanguage.GUJARATI -> "વાતચીત અવતાર અને અલગ ટોકિંગ વિડિઓ ક્રિએટર"
                            AppLanguage.HINDI -> "वार्तालाप अवतार और अलग टॉकिंग वीडियो क्रिएटर"
                            AppLanguage.ENGLISH -> "Conversational Avatar & Separate Video Creator"
                        }
                    } else {
                        when (language) {
                            AppLanguage.GUJARATI -> "તમારો પર્સનલ AI ચેટ અને વોઇસ અવતાર પસંદ કરો"
                            AppLanguage.HINDI -> "अपना पर्सनल AI चैट और वॉइस अवतार चुनें"
                            AppLanguage.ENGLISH -> "Customize your personal AI Chat & Voice Avatar"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LightGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (avatarVideoEnabled) {
            // 2-Tab Distinction Bar: Conversational Avatar vs AI Avatar Video Creator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarModeTabButton(
                    label = conversationalTabLabel,
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("avatar_tab_conversational")
                )
                AvatarModeTabButton(
                    label = videoTabLabel,
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("avatar_tab_video")
                )
            }
        }

        if (!avatarVideoEnabled || activeTab == 0) {
            ConversationalAvatarTab(
                language = language,
                preference = avatarPreference,
                voiceController = voiceController,
                isSpeakingPreview = speakingItemId == "avatar_voice_preview",
                onSelectPreset = onSelectPreset,
                onLaunchPhotoPicker = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onUpdateCustomName = onUpdateCustomName,
                onToggleVoiceConversation = onToggleVoiceConversation,
                onStartChat = { startVoiceImmediately ->
                    onStartConversationWithAvatar(startVoiceImmediately)
                },
                onShowMessage = onShowMessage
            )
        } else {
            AvatarVideoCreatorTab(
                language = language,
                preference = avatarPreference,
                isVideoApiConfigured = isVideoApiConfigured,
                isUsingBackendProxy = isUsingBackendProxy,
                didConnectionState = didConnectionState,
                videoState = avatarVideoState,
                videoDownloadState = videoDownloadState,
                scriptDraftState = avatarScriptDraftState,
                onVerifyDidConnection = onVerifyDidConnection,
                onLaunchPhotoPicker = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDraftScript = onDraftVideoScript,
                onConsumeScriptDraft = onConsumeVideoScriptDraft,
                onGenerateVideo = onGenerateTalkingVideo,
                onCancelVideoGeneration = onCancelVideoGeneration,
                onDownloadVideo = onDownloadVideo,
                onSaveVideoToLibrary = onSaveVideoToLibrary,
                onResetVideoState = onResetVideoState,
                selectedExportAspectRatio = selectedExportAspectRatio,
                onSelectExportAspectRatio = onSelectExportAspectRatio,
                onShowMessage = onShowMessage
            )
        }
    }
}

@Composable
private fun ConversationalAvatarTab(
    language: AppLanguage,
    preference: AvatarPreference,
    voiceController: VoiceController,
    isSpeakingPreview: Boolean,
    onSelectPreset: (AvatarPreset) -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onUpdateCustomName: (String) -> Unit,
    onToggleVoiceConversation: (Boolean) -> Unit,
    onStartChat: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var customNameDraft by remember(preference.customAvatarName) {
        mutableStateOf(preference.customAvatarName)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("avatar_conversational_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Explicit Distinction Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, NeutralBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI ->
                                "આ 'વાતચીત AI અવતાર' છે — તે AI ચેટ અને લાઇવ વોઇસ વાતચીતમાં દેખાય છે. અવતાર પસંદ કરવાથી આપોઆપ વિડિઓ બનતો નથી; ટોકિંગ વિડિઓ માટે ઉપર 'અવતાર વિડિઓ ક્રિએટર' ટેબ વાપરો."
                            AppLanguage.HINDI ->
                                "यह 'वार्तालाप AI अवतार' है — यह AI चैट और लाइव वॉइस बातचीत में दिखता है। अवतार चुनने से अपने आप वीडियो नहीं बनता; टॉकिंग वीडियो के लिए ऊपर 'अवतार वीडियो क्रिएटर' टैब का उपयोग करें।"
                            AppLanguage.ENGLISH ->
                                "This is your Conversational AI Avatar for real-time AI chat and voice interaction. Selecting an avatar here does NOT generate a video — use the separate 'Video Creator' tab above for talking avatar videos."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LightGray
                    )
                }
            }
        }

        // Active Avatar Live Preview Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConversationalAvatarOrb(
                        preference = preference,
                        contentDescription = preference.displayName(language),
                        size = 104.dp,
                        isSpeaking = isSpeakingPreview
                    )
                    Text(
                        text = preference.displayName(language),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = preference.selectedPreset.roleSubtitle(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = LightGray
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val sample = when (language) {
                                    AppLanguage.GUJARATI -> "નમસ્તે! હું ${preference.displayName(language)} છું. ચાલો આજે સાથે મળીને કામ કરીએ."
                                    AppLanguage.HINDI -> "नमस्ते! मैं ${preference.displayName(language)} हूँ। आइए आज साथ मिलकर काम करें।"
                                    AppLanguage.ENGLISH -> "Hello! I am ${preference.displayName(language)}, your conversational AI companion."
                                }
                                voiceController.setPitch(preference.selectedPreset.ttsPitch)
                                voiceController.speak(
                                    text = sample,
                                    language = language,
                                    itemId = "avatar_voice_preview",
                                    onError = onShowMessage
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("avatar_test_voice_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PureWhite),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PureBlack,
                                contentColor = PureWhite
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> "અવાજ સાંભળો"
                                    AppLanguage.HINDI -> "आवाज़ सुनें"
                                    AppLanguage.ENGLISH -> "Preview Voice"
                                },
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { onStartChat(true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("avatar_live_voice_chat_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PureWhite),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = PureBlack,
                                contentColor = PureWhite
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> "વોઇસ વાતચીત"
                                    AppLanguage.HINDI -> "वॉइस चैट"
                                    AppLanguage.ENGLISH -> "Voice Chat"
                                },
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Avatar Selection Grid (Male, Female, Futuristic AI, Custom Upload)
        item {
            Text(
                text = when (language) {
                    AppLanguage.GUJARATI -> "તમારો પસંદગીનો AI અવતાર પસંદ કરો"
                    AppLanguage.HINDI -> "अपना पसंदीदा AI अवतार चुनें"
                    AppLanguage.ENGLISH -> "Choose Your Conversational AI Avatar"
                },
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarPreset.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            val isSelected = preference.selectedPreset == preset
                            NeonGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("avatar_option_${preset.id}"),
                                highlighted = isSelected,
                                onClick = {
                                    if (preset == AvatarPreset.CUSTOM && !preference.hasCustomImage) {
                                        onLaunchPhotoPicker()
                                    } else {
                                        onSelectPreset(preset)
                                    }
                                },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AvatarPortraitImage(
                                            preference = preference,
                                            presetOverride = preset,
                                            contentDescription = preset.defaultName(language),
                                            borderColor = if (isSelected) PureWhite else NeutralBorder,
                                            borderWidth = if (isSelected) 2.dp else 1.dp,
                                            modifier = Modifier.size(72.dp)
                                        )
                                        Text(
                                            text = if (preset == AvatarPreset.CUSTOM && preference.customAvatarName.isNotBlank()) {
                                                preference.customAvatarName
                                            } else {
                                                preset.defaultName(language)
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.roleSubtitle(language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LightGray,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = PureWhite,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Avatar Photo Upload (Zero-Permission Android Photo Picker)
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> "તમારો કસ્ટમ અવતાર ફોટો અપલોડ કરો"
                            AppLanguage.HINDI -> "अपनी कस्टम अवतार फोटो अपलोड करें"
                            AppLanguage.ENGLISH -> "Upload Your Own Avatar Image"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "Android Photo Picker દ્વારા સુરક્ષિત રીતે ફોટો પસંદ કરો (કોઈ સ્ટોરેજ પરવાનગીની જરૂર નથી). તમારી પસંદગી આપોઆપ સેવ થશે."
                        AppLanguage.HINDI -> "Android Photo Picker से सुरक्षित रूप से फोटो चुनें (स्टोरेज अनुमति की आवश्यकता नहीं)। आपकी पसंद अपने आप सेव होगी।"
                        AppLanguage.ENGLISH -> "Pick any portrait securely using the Android Photo Picker (no storage permissions required). Your preference is saved automatically."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LightGray
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customNameDraft,
                    onValueChange = {
                        customNameDraft = it
                        onUpdateCustomName(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("avatar_custom_name_input"),
                    label = {
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "કસ્ટમ અવતારનું નામ (વૈકલ્પિક)"
                                AppLanguage.HINDI -> "कस्टम अवतार का नाम (वैकल्पिक)"
                                AppLanguage.ENGLISH -> "Custom Avatar Name (optional)"
                            },
                            color = LightGray
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkFieldColors()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onLaunchPhotoPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("avatar_upload_photo_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PureWhite),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureBlack,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> if (preference.hasCustomImage) "નવો ફોટો બદલો" else "ગેલેરીમાંથી ફોટો અપલોડ કરો"
                            AppLanguage.HINDI -> if (preference.hasCustomImage) "नई फोटो बदलें" else "गैलरी से फोटो अपलोड करें"
                            AppLanguage.ENGLISH -> if (preference.hasCustomImage) "Change Custom Avatar Photo" else "Upload Custom Avatar Photo"
                        },
                        color = PureWhite
                    )
                }
            }
        }

        // Voice Conversation Mode Toggle
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "વોઇસ અવતાર વાતચીત મોડ"
                                AppLanguage.HINDI -> "वॉइस अवतार बातचीत मोड"
                                AppLanguage.ENGLISH -> "Avatar Voice Conversation Mode"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "બોલીને પૂછો અને અવતારના અવાજમાં આપોઆપ જવાબ સાંભળો."
                                AppLanguage.HINDI -> "बोलकर पूछें और अवतार की आवाज़ में अपने आप जवाब सुनें।"
                                AppLanguage.ENGLISH -> "Speak to your avatar via SpeechRecognizer and auto-speak replies."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LightGray
                        )
                    }
                    Switch(
                        checked = preference.voiceConversationEnabled,
                        onCheckedChange = onToggleVoiceConversation,
                        modifier = Modifier.testTag("avatar_voice_mode_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureBlack,
                            checkedTrackColor = PureWhite,
                            checkedBorderColor = PureWhite,
                            uncheckedThumbColor = LightGray,
                            uncheckedTrackColor = PureBlack,
                            uncheckedBorderColor = NeutralBorder
                        )
                    )
                }
            }
        }

        // Launch AI Conversation CTA
        item {
            NeonGradientButton(
                text = when (language) {
                    AppLanguage.GUJARATI -> "આ અવતાર સાથે AI વાતચીત શરૂ કરો"
                    AppLanguage.HINDI -> "इस अवतार के साथ AI बातचीत शुरू करें"
                    AppLanguage.ENGLISH -> "Start Conversation with This Avatar"
                },
                icon = Icons.Default.SmartToy,
                testTagName = "avatar_start_chat_button",
                onClick = { onStartChat(false) }
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvatarVideoCreatorTab(
    language: AppLanguage,
    preference: AvatarPreference,
    isVideoApiConfigured: Boolean,
    isUsingBackendProxy: Boolean,
    didConnectionState: DidConnectionState,
    videoState: AvatarVideoState,
    videoDownloadState: VideoDownloadState,
    scriptDraftState: GenerationState,
    onVerifyDidConnection: () -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onDraftScript: (String, AppLanguage) -> Unit,
    onConsumeScriptDraft: () -> Unit,
    onGenerateVideo: (AvatarPreset, String?, String, AppLanguage, VideoVoiceGender) -> Unit,
    onCancelVideoGeneration: () -> Unit,
    onDownloadVideo: (AvatarVideoResult) -> Unit,
    onSaveVideoToLibrary: (AvatarVideoResult) -> Unit,
    onResetVideoState: () -> Unit,
    selectedExportAspectRatio: VideoAspectRatio,
    onSelectExportAspectRatio: (VideoAspectRatio) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val copy = AppStrings.of(language)

    var presenterPreset by remember(preference.selectedPreset) { mutableStateOf(preference.selectedPreset) }
    var videoLanguage by remember(language) { mutableStateOf(language) }
    var voiceGender by remember(presenterPreset) { mutableStateOf(presenterPreset.defaultVideoVoiceGender) }
    var scriptTopic by rememberSaveable { mutableStateOf("") }
    var spokenScript by rememberSaveable { mutableStateOf("") }
    var optionalImageUrl by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (didConnectionState is DidConnectionState.Idle) {
            onVerifyDidConnection()
        }
    }

    LaunchedEffect(scriptDraftState) {
        when (scriptDraftState) {
            is GenerationState.Streaming -> spokenScript = scriptDraftState.text
            is GenerationState.Success -> {
                spokenScript = scriptDraftState.text
                onConsumeScriptDraft()
            }
            else -> Unit
        }
    }

    val isDraftingScript = scriptDraftState is GenerationState.Loading ||
        scriptDraftState is GenerationState.Retrying ||
        scriptDraftState is GenerationState.Streaming
    val isRenderingVideo = videoState is AvatarVideoState.Generating

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("avatar_video_creator_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Explicit Separation & Real Video API Disclosure Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, NeutralBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "અલગ AI અવતાર વિડિઓ ક્રિએટર (D-ID Talks API)"
                                AppLanguage.HINDI -> "अलग AI अवतार वीडियो क्रिएटर (D-ID Talks API)"
                                AppLanguage.ENGLISH -> "Separate AI Avatar Video Creator (D-ID Talks API)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "આ મોડ્યુલ વાતચીત અવતારથી સંપૂર્ણ અલગ છે. તે D-ID Talks વિડિઓ જનરેશન API દ્વારા વાસ્તવિક લિપ-સિંક ટોકિંગ MP4 વિડિઓ બનાવે છે."
                                AppLanguage.HINDI -> "यह मॉड्यूल वार्तालाप अवतार से बिल्कुल अलग है। यह D-ID Talks वीडियो जनरेशन API से असली लिप-सिंक टॉकिंग MP4 वीडियो बनाता है।"
                                AppLanguage.ENGLISH -> "Completely separate from Conversational Chat Avatars. Calls the real D-ID Talks Video API to render lip-synced MP4 talking avatar videos."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LightGray
                        )
                    }
                }
            }
        }

        // Live D-ID Connection, Transport Mode & Credits Verification Card
        item {
            val (badgeColor, statusTitle, statusSubtitle) = when (didConnectionState) {
                is DidConnectionState.Checking -> Triple(
                    PureWhite,
                    when (language) {
                        AppLanguage.GUJARATI -> "D-ID API અને ક્રેડિટ્સ તપાસાઈ રહ્યા છે..."
                        AppLanguage.HINDI -> "D-ID API और क्रेडिट्स जाँचे जा रहे हैं..."
                        AppLanguage.ENGLISH -> "Verifying D-ID API & Credits..."
                    },
                    when (language) {
                        AppLanguage.GUJARATI -> "તમારી ગોઠવેલી કી વડે લાઇવ કનેક્શન ચકાસાઈ રહ્યું છે."
                        AppLanguage.HINDI -> "कॉन्फ़िगर की गई कुंजी से लाइव कनेक्शन जांचा जा रहा है।"
                        AppLanguage.ENGLISH -> "Checking live D-ID account status without using credits."
                    }
                )
                is DidConnectionState.Ready -> {
                    val credits = didConnectionState.credits
                    val hasCredits = credits.hasCredits
                    val modeLabel = if (didConnectionState.viaBackendProxy) {
                        "Secure Backend Proxy"
                    } else {
                        "AI Studio Secret"
                    }
                    val remainingFormatted = if (credits.remaining % 1.0 == 0.0) {
                        credits.remaining.toInt().toString()
                    } else {
                        "%.1f".format(credits.remaining)
                    }
                    val totalFormatted = if (credits.total % 1.0 == 0.0) {
                        credits.total.toInt().toString()
                    } else {
                        "%.1f".format(credits.total)
                    }
                    Triple(
                        if (hasCredits) PureWhite else LightGray,
                        if (hasCredits) {
                            when (language) {
                                AppLanguage.GUJARATI -> "D-ID API સક્રિય • $remainingFormatted / $totalFormatted ક્રેડિટ્સ ($modeLabel)"
                                AppLanguage.HINDI -> "D-ID API सक्रिय • $remainingFormatted / $totalFormatted क्रेडिट्स ($modeLabel)"
                                AppLanguage.ENGLISH -> "D-ID API Verified • $remainingFormatted / $totalFormatted credits ($modeLabel)"
                            }
                        } else {
                            when (language) {
                                AppLanguage.GUJARATI -> "D-ID ક્રેડિટ્સ સમાપ્ત (0 બાકી)"
                                AppLanguage.HINDI -> "D-ID क्रेडिट्स समाप्त (0 शेष)"
                                AppLanguage.ENGLISH -> "D-ID Credits Exhausted (0 remaining)"
                            }
                        },
                        if (hasCredits) {
                            when (language) {
                                AppLanguage.GUJARATI -> "અવતાર અને ગુજરાતી/હિન્દી/અંગ્રેજી સ્ક્રિપ્ટ પસંદ કરીને વાસ્તવિક ટોકિંગ વિડિઓ બનાવો."
                                AppLanguage.HINDI -> "अवतार और गुजराती/हिंदी/अंग्रेज़ी स्क्रिप्ट चुनकर असली टॉकिंग वीडियो बनाएं।"
                                AppLanguage.ENGLISH -> "Ready to generate real Gujarati, Hindi, or English lip-synced MP4 videos."
                            }
                        } else {
                            when (language) {
                                AppLanguage.GUJARATI -> "નવો વિડિઓ બનાવવા તમારા D-ID ખાતામાં ક્રેડિટ્સ ઉમેરો."
                                AppLanguage.HINDI -> "नया वीडियो बनाने के लिए अपने D-ID खाते में क्रेडिट्स जोड़ें।"
                                AppLanguage.ENGLISH -> "Top up credits in your D-ID dashboard to generate new talking videos."
                            }
                        }
                    )
                }
                is DidConnectionState.Error -> Triple(
                    PureWhite,
                    when (didConnectionState.kind) {
                        DidErrorKind.INSUFFICIENT_CREDITS -> when (language) {
                            AppLanguage.GUJARATI -> "અપૂરતા D-ID ક્રેડિટ્સ"
                            AppLanguage.HINDI -> "अपर्याप्त D-ID क्रेडिट्स"
                            AppLanguage.ENGLISH -> "Insufficient D-ID Credits"
                        }
                        DidErrorKind.UNAUTHORIZED -> when (language) {
                            AppLanguage.GUJARATI -> "D-ID API કી અમાન્ય છે"
                            AppLanguage.HINDI -> "D-ID API कुंजी अमान्य है"
                            AppLanguage.ENGLISH -> "D-ID API Key Invalid"
                        }
                        else -> when (language) {
                            AppLanguage.GUJARATI -> "D-ID કનેક્શન ચકાસણી નિષ્ફળ"
                            AppLanguage.HINDI -> "D-ID कनेक्शन जांच विफल"
                            AppLanguage.ENGLISH -> "D-ID Verification Failed"
                        }
                    },
                    didConnectionState.message
                )
                is DidConnectionState.NotConfigured -> Triple(
                    LightGray,
                    when (language) {
                        AppLanguage.GUJARATI -> "સુરક્ષિત D-ID બેકએન્ડ સેટઅપ બાકી છે (DID_BACKEND_PROXY_URL)"
                        AppLanguage.HINDI -> "सुरक्षित D-ID बैकएंड सेटअप बाकी है (DID_BACKEND_PROXY_URL)"
                        AppLanguage.ENGLISH -> "Secure D-ID Backend Setup Needed (DID_BACKEND_PROXY_URL)"
                    },
                    didConnectionState.message
                )
                DidConnectionState.Idle -> {
                    val configured = isVideoApiConfigured || isUsingBackendProxy
                    Triple(
                        if (configured) PureWhite else LightGray,
                        if (configured) {
                            "D-ID Secure Backend Proxy • Ready"
                        } else {
                            when (language) {
                                AppLanguage.GUJARATI -> "સુરક્ષિત D-ID બેકએન્ડ સેટઅપ બાકી છે (DID_BACKEND_PROXY_URL)"
                                AppLanguage.HINDI -> "सुरक्षित D-ID बैकएंड सेटअप बाकी है (DID_BACKEND_PROXY_URL)"
                                AppLanguage.ENGLISH -> "Secure D-ID Backend Setup Needed (DID_BACKEND_PROXY_URL)"
                            }
                        },
                        if (configured) {
                            when (language) {
                                AppLanguage.GUJARATI -> "લાઇવ ક્રેડિટ્સ જોવા રીફ્રેશ બટન દબાવો અથવા સીધો વિડિઓ બનાવો."
                                AppLanguage.HINDI -> "लाइव क्रेडिट्स देखने के लिए रीफ़्रेश दबाएं या सीधे वीडियो बनाएं।"
                                AppLanguage.ENGLISH -> "Tap refresh to check live credits or generate a talking avatar video."
                            }
                        } else {
                            when (language) {
                                AppLanguage.GUJARATI -> "DID_API_KEY ફક્ત Firebase બેકએન્ડ પર સેટ કરો અને DID_BACKEND_PROXY_URL AI Studio Secrets માં ઉમેરો."
                                AppLanguage.HINDI -> "DID_API_KEY केवल Firebase बैकएंड पर सेट करें और DID_BACKEND_PROXY_URL AI Studio Secrets में जोड़ें।"
                                AppLanguage.ENGLISH -> "Store DID_API_KEY only on the Firebase backend and set DID_BACKEND_PROXY_URL in AI Studio Secrets."
                            }
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, NeutralBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("avatar_video_api_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (didConnectionState is DidConnectionState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = LightGray
                        )
                    }
                    IconButton(
                        onClick = onVerifyDidConnection,
                        enabled = didConnectionState !is DidConnectionState.Checking,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("avatar_video_verify_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Verify D-ID connection and credits",
                            tint = PureWhite
                        )
                    }
                }
            }
        }

        // Presenter Selection + Voice Configuration Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "1. વિડિઓ પ્રેઝેન્ટર અવતાર પસંદ કરો"
                        AppLanguage.HINDI -> "1. वीडियो प्रेजेंटर अवतार चुनें"
                        AppLanguage.ENGLISH -> "1. Choose Video Presenter Avatar"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarPreset.entries.forEach { preset ->
                        val selected = presenterPreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (preset == AvatarPreset.CUSTOM && !preference.hasCustomImage) {
                                    onLaunchPhotoPicker()
                                }
                                presenterPreset = preset
                                voiceGender = preset.defaultVideoVoiceGender
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AvatarPortraitImage(
                                        preference = preference,
                                        presetOverride = preset,
                                        contentDescription = preset.defaultName(language),
                                        borderWidth = 1.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = preset.defaultName(language).substringBefore(" ("),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = optionalImageUrl,
                    onValueChange = { optionalImageUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "વૈકલ્પિક HTTPS પોર્ટ્રેટ URL (ખાલી રાખો તો પસંદ કરેલ અવતાર વપરાશે)"
                                AppLanguage.HINDI -> "वैकल्पिक HTTPS पोर्ट्रेट URL (खाली रखें तो चुना गया अवतार उपयोग होगा)"
                                AppLanguage.ENGLISH -> "Optional HTTPS portrait URL (leave blank to upload selected avatar)"
                            },
                            color = LightGray
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkFieldColors()
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "2. વિડિઓ ભાષા અને ન્યુરલ અવાજ"
                        AppLanguage.HINDI -> "2. वीडियो भाषा और न्यूरल आवाज़"
                        AppLanguage.ENGLISH -> "2. Video Language & Neural Voice"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Spacer(Modifier.height(8.dp))
                LanguageSwitcherRow(
                    selected = videoLanguage,
                    onSelect = { videoLanguage = it }
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoVoiceGender.entries.forEach { gender ->
                        FilterChip(
                            selected = voiceGender == gender,
                            onClick = { voiceGender = gender },
                            label = {
                                Text(
                                    text = "${gender.label(language)} (${gender.microsoftNeuralVoiceId(videoLanguage)})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = chipColors(),
                            border = chipBorder(voiceGender == gender)
                        )
                    }
                }
            }
        }

        // Script Drafting (Gemini AI) + Spoken Script Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "3. અવતાર બોલવાની સ્ક્રિપ્ટ (Gemini AI સહાય)"
                        AppLanguage.HINDI -> "3. अवतार की बोलने की स्क्रिप्ट (Gemini AI सहायता)"
                        AppLanguage.ENGLISH -> "3. Spoken Script (with Optional Gemini AI Drafting)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = scriptTopic,
                        onValueChange = { scriptTopic = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("avatar_video_topic_input"),
                        placeholder = {
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> "વિષય લખો (દા.ત. YouTube ચેનલ ઇન્ટ્રો)..."
                                    AppLanguage.HINDI -> "विषय लिखें (जैसे YouTube चैनल इंट्रो)..."
                                    AppLanguage.ENGLISH -> "Topic for Gemini script (e.g., Channel intro)..."
                                },
                                color = LightGray
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors()
                    )
                    val canDraft = scriptTopic.isNotBlank() && !isDraftingScript
                    Surface(
                        onClick = {
                            if (canDraft) {
                                onDraftScript(scriptTopic, videoLanguage)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (canDraft) PureWhite else PureBlack,
                        border = BorderStroke(1.dp, if (canDraft) PureWhite else NeutralBorder),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("avatar_video_draft_script_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Draft script with Gemini AI",
                                tint = if (canDraft) PureBlack else MutedGray,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (canDraft) PureBlack else MutedGray
                            )
                        }
                    }
                }

                if (scriptDraftState is GenerationState.Loading) {
                    Spacer(Modifier.height(8.dp))
                    AiStreamingIndicator(label = copy.generating)
                } else if (scriptDraftState is GenerationState.Retrying) {
                    Spacer(Modifier.height(8.dp))
                    AiStreamingIndicator(label = copy.aiRetryingFastModel)
                } else if (scriptDraftState is GenerationState.Error) {
                    Spacer(Modifier.height(8.dp))
                    ErrorBannerCard(
                        message = scriptDraftState.message,
                        technicalDetail = scriptDraftState.technicalDetail,
                        retryLabel = copy.retry,
                        onRetry = {
                            if (scriptTopic.isNotBlank()) onDraftScript(scriptTopic, videoLanguage)
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = spokenScript,
                    onValueChange = { spokenScript = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("avatar_video_script_input"),
                    placeholder = {
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "અહીં સ્ક્રિપ્ટ લખો જે અવતાર વિડિઓમાં બોલશે..."
                                AppLanguage.HINDI -> "यहाँ स्क्रिप्ट लिखें जिसे अवतार वीडियो में बोलेगा..."
                                AppLanguage.ENGLISH -> "Enter the spoken dialogue for your talking avatar video..."
                            },
                            color = LightGray
                        )
                    },
                    minLines = 4,
                    maxLines = 7,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkFieldColors()
                )

                Spacer(Modifier.height(14.dp))
                VideoAspectRatioSelector(
                    selected = selectedExportAspectRatio,
                    language = language,
                    onSelect = onSelectExportAspectRatio,
                    testTagPrefix = "avatar_creator_aspect_ratio"
                )

                Spacer(Modifier.height(14.dp))
                NeonGradientButton(
                    text = if (isRenderingVideo) {
                        when (language) {
                            AppLanguage.GUJARATI -> "વિડિઓ તૈયાર થઈ રહ્યો છે..."
                            AppLanguage.HINDI -> "वीडियो बन रहा है..."
                            AppLanguage.ENGLISH -> "Rendering Talking Video..."
                        }
                    } else {
                        when (language) {
                            AppLanguage.GUJARATI -> "ટોકિંગ અવતાર વિડિઓ બનાવો (D-ID API)"
                            AppLanguage.HINDI -> "टॉकिंग अवतार वीडियो बनाएं (D-ID API)"
                            AppLanguage.ENGLISH -> "Generate Talking Avatar Video (D-ID API)"
                        }
                    },
                    icon = Icons.Default.VideoCall,
                    enabled = spokenScript.isNotBlank() && !isRenderingVideo,
                    isLoading = isRenderingVideo,
                    testTagName = "avatar_video_generate_button",
                    onClick = {
                        onGenerateVideo(
                            presenterPreset,
                            optionalImageUrl.trim().takeIf { it.isNotBlank() },
                            spokenScript.trim(),
                            videoLanguage,
                            voiceGender
                        )
                    }
                )
            }
        }

        // Real D-ID Video Generation Progress, Error Handling, and Final MP4 Preview Tracker
        item {
            DidVideoStatusTracker(
                videoState = videoState,
                videoDownloadState = videoDownloadState,
                language = language,
                canRetry = spokenScript.isNotBlank(),
                selectedAspectRatio = selectedExportAspectRatio,
                onSelectAspectRatio = onSelectExportAspectRatio,
                onCancel = onCancelVideoGeneration,
                onRetry = {
                    onGenerateVideo(
                        presenterPreset,
                        optionalImageUrl.trim().takeIf { it.isNotBlank() },
                        spokenScript.trim(),
                        videoLanguage,
                        voiceGender
                    )
                },
                onDownload = onDownloadVideo,
                onSaveToLibrary = onSaveVideoToLibrary,
                onReset = onResetVideoState,
                onShowMessage = onShowMessage
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AvatarModeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PureWhite else CharcoalSurface)
            .border(
                width = 1.dp,
                color = if (selected) PureWhite else NeutralBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PureBlack else LightGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
