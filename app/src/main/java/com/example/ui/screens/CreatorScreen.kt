package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceController
import com.example.core.VoiceSessionState
import com.example.data.CalendarStatus
import com.example.data.CreatorRequest
import com.example.data.CreatorToolType
import com.example.data.SocialPlatform
import com.example.ui.components.AiStreamingIndicator
import com.example.ui.components.ContentActionBar
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VoiceListeningBanner
import com.example.ui.components.VoiceMicButton
import com.example.ui.components.copyToClipboard
import com.example.ui.components.creatorToolAccent
import com.example.ui.components.creatorToolIcon
import com.example.ui.components.platformColor
import com.example.ui.components.rememberVoiceInputController
import com.example.ui.components.sharePlainText
import androidx.compose.foundation.border
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.GenerationState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CreatorScreen(
    appLanguage: AppLanguage,
    activeTool: CreatorToolType?,
    generationState: GenerationState,
    editableOutput: String,
    lastPrompt: String,
    voiceController: VoiceController,
    voiceSession: VoiceSessionState,
    speakingItemId: String?,
    onOpenTool: (CreatorToolType) -> Unit,
    onCloseTool: () -> Unit,
    onGenerate: (CreatorRequest) -> Unit,
    onUpdateEditableOutput: (String) -> Unit,
    onSaveDraft: (CreatorToolType, SocialPlatform, AppLanguage, String, String, String) -> Unit,
    onAddToCalendar: (String, SocialPlatform, String, CalendarStatus, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onRetryLastGeneration: () -> Unit = {},
    onRetryWithFastModel: () -> Unit = {}
) {
    if (activeTool == null) {
        CreatorToolCatalog(
            language = appLanguage,
            onOpenTool = onOpenTool
        )
    } else {
        BackHandler {
            voiceController.cancelListening()
            onCloseTool()
        }
        CreatorToolWorkspace(
            tool = activeTool,
            appLanguage = appLanguage,
            generationState = generationState,
            editableOutput = editableOutput,
            initialTopic = lastPrompt,
            voiceController = voiceController,
            voiceSession = voiceSession,
            speakingItemId = speakingItemId,
            onBack = {
                voiceController.cancelListening()
                onCloseTool()
            },
            onGenerate = onGenerate,
            onUpdateEditableOutput = onUpdateEditableOutput,
            onSaveDraft = onSaveDraft,
            onAddToCalendar = onAddToCalendar,
            onShowMessage = onShowMessage,
            onRetryLastGeneration = onRetryLastGeneration,
            onRetryWithFastModel = onRetryWithFastModel
        )
    }
}

@Composable
private fun CreatorToolCatalog(
    language: AppLanguage,
    onOpenTool: (CreatorToolType) -> Unit
) {
    val copy = AppStrings.of(language)
    var selectedPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    val tools = remember(selectedPlatform) {
        if (selectedPlatform == null) CreatorToolType.entries
        else CreatorToolType.entries.filter { it.defaultPlatform == selectedPlatform }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creator_catalog_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = copy.sectionCreatorModule,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
                Text(
                    text = "10 Gemini AI tools for Facebook, Instagram, YouTube, Veo & SEO",
                    style = MaterialTheme.typography.bodySmall,
                    color = LightGray
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedPlatform == null,
                        onClick = { selectedPlatform = null },
                        label = { Text("All (10)") },
                        colors = chipColors(),
                        border = chipBorder(selectedPlatform == null)
                    )
                }
                items(SocialPlatform.entries) { platform ->
                    FilterChip(
                        selected = selectedPlatform == platform,
                        onClick = { selectedPlatform = platform },
                        label = { Text(platform.label(language)) },
                        colors = chipColors(),
                        border = chipBorder(selectedPlatform == platform)
                    )
                }
            }
        }

        items(tools, key = { it.name }) { tool ->
            val accent = creatorToolAccent(tool)
            NeonGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creator_card_${tool.name.lowercase()}"),
                onClick = { onOpenTool(tool) },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PureBlack)
                            .border(1.dp, NeutralBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = creatorToolIcon(tool),
                            contentDescription = tool.title(language),
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tool.defaultPlatform.label(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = platformColor(tool.defaultPlatform)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tool.title(language),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tool.description(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = LightGray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorToolWorkspace(
    tool: CreatorToolType,
    appLanguage: AppLanguage,
    generationState: GenerationState,
    editableOutput: String,
    initialTopic: String,
    voiceController: VoiceController,
    voiceSession: VoiceSessionState,
    speakingItemId: String?,
    onBack: () -> Unit,
    onGenerate: (CreatorRequest) -> Unit,
    onUpdateEditableOutput: (String) -> Unit,
    onSaveDraft: (CreatorToolType, SocialPlatform, AppLanguage, String, String, String) -> Unit,
    onAddToCalendar: (String, SocialPlatform, String, CalendarStatus, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onRetryLastGeneration: () -> Unit,
    onRetryWithFastModel: () -> Unit
) {
    val context = LocalContext.current
    val copy = AppStrings.of(appLanguage)
    val accent = creatorToolAccent(tool)

    var topic by remember(tool) { mutableStateOf(initialTopic) }
    var audience by remember(tool) { mutableStateOf("") }
    var outputLang by remember(tool, appLanguage) { mutableStateOf(appLanguage) }
    var platform by remember(tool) { mutableStateOf(tool.defaultPlatform) }
    var tone by remember(tool) { mutableStateOf("Motivational") }
    var durationSeconds by remember(tool) { mutableIntStateOf(if (tool == CreatorToolType.TEN_SEC_SCENES) 60 else 30) }
    var aspectRatio by remember(tool) { mutableStateOf("9:16") }
    var promptSubMode by remember(tool) { mutableStateOf("Thumbnail Prompt") }
    var isEditingOutput by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    LaunchedEffect(generationState) {
        if (generationState is GenerationState.Loading ||
            generationState is GenerationState.Retrying ||
            generationState is GenerationState.Streaming
        ) {
            isEditingOutput = false
        }
    }

    val topicVoice = rememberVoiceInputController(
        voiceController = voiceController,
        targetId = "creator_topic",
        language = outputLang,
        voiceSession = voiceSession,
        onTranscript = { spoken ->
            topic = if (topic.isBlank()) spoken else "$topic $spoken"
        },
        onError = onShowMessage
    )

    val audienceVoice = rememberVoiceInputController(
        voiceController = voiceController,
        targetId = "creator_audience",
        language = outputLang,
        voiceSession = voiceSession,
        onTranscript = { spoken ->
            audience = if (audience.isBlank()) spoken else "$audience $spoken"
        },
        onError = onShowMessage
    )

    LaunchedEffect(outputLang) {
        if (topicVoice.isActiveForTarget || audienceVoice.isActiveForTarget) {
            voiceController.cancelListening()
        }
    }

    if (showScheduleDialog) {
        val defaultDate = remember {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        var calTitle by remember { mutableStateOf(topic.trim().ifBlank { tool.title(outputLang) }.take(80)) }
        var calDate by remember { mutableStateOf(defaultDate) }
        var calStatus by remember { mutableStateOf(CalendarStatus.SCHEDULED) }

        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            containerColor = CharcoalSurface,
            title = { Text(copy.scheduleToCalendar, color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = calTitle,
                        onValueChange = { calTitle = it },
                        label = { Text("Post Title", color = LightGray) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = calDate,
                        onValueChange = { calDate = it },
                        label = { Text("Date (YYYY-MM-DD)", color = LightGray) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CalendarStatus.entries.forEach { st ->
                            FilterChip(
                                selected = calStatus == st,
                                onClick = { calStatus = st },
                                label = { Text(st.label(appLanguage), style = MaterialTheme.typography.labelSmall) },
                                colors = chipColors(),
                                border = chipBorder(calStatus == st)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = calTitle.isNotBlank(),
                    onClick = {
                        onAddToCalendar(
                            calTitle.trim(),
                            platform,
                            calDate.trim().ifBlank { defaultDate },
                            calStatus,
                            editableOutput.take(4000)
                        )
                        showScheduleDialog = false
                    }
                ) {
                    Text(copy.save, color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleDialog = false }) {
                    Text(copy.cancel, color = LightGray)
                }
            }
        )
    }

    val isGenerating = generationState is GenerationState.Loading ||
        generationState is GenerationState.Retrying ||
        generationState is GenerationState.Streaming

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creator_workspace_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Back Header
        item {
            Row(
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
                        .testTag("creator_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title(appLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.description(appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = LightGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Input Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Output Language",
                    style = MaterialTheme.typography.labelMedium,
                    color = LightGray
                )
                Spacer(Modifier.height(6.dp))
                LanguageSwitcherRow(
                    selected = outputLang,
                    onSelect = { outputLang = it }
                )

                Spacer(Modifier.height(14.dp))

                VoiceListeningBanner(
                    visible = topicVoice.isActiveForTarget || audienceVoice.isActiveForTarget,
                    voiceSession = voiceSession,
                    language = outputLang,
                    onStopAndCommit = { voiceController.finishListening() },
                    onCancel = { voiceController.cancelListening() },
                    bannerTestTag = "creator_voice_banner",
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("creator_topic_input"),
                        placeholder = { Text(copy.topicHint, color = LightGray) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors()
                    )
                    VoiceMicButton(
                        isListening = topicVoice.isListeningForTarget,
                        isProcessing = topicVoice.isProcessingForTarget,
                        onClick = topicVoice.onToggleMic,
                        accentColor = accent,
                        contentDescription = "Voice Topic Input",
                        testTagName = "creator_voice_button"
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = audience,
                        onValueChange = { audience = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("creator_audience_input"),
                        placeholder = { Text(copy.audienceHint, color = LightGray) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors()
                    )
                    VoiceMicButton(
                        isListening = audienceVoice.isListeningForTarget,
                        isProcessing = audienceVoice.isProcessingForTarget,
                        onClick = audienceVoice.onToggleMic,
                        accentColor = PureWhite,
                        contentDescription = "Voice Audience Input",
                        testTagName = "creator_audience_voice_button"
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Platform Chips
                Text("Platform", style = MaterialTheme.typography.labelMedium, color = LightGray)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SocialPlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.label(appLanguage)) },
                            colors = chipColors(),
                            border = chipBorder(platform == p)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tone Chips
                Text("Tone & Style", style = MaterialTheme.typography.labelMedium, color = LightGray)
                Spacer(Modifier.height(6.dp))
                val tones = listOf("Motivational", "Viral Hook", "Professional", "Storytelling", "Bold & Witty")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tones.forEach { t ->
                        FilterChip(
                            selected = tone == t,
                            onClick = { tone = t },
                            label = { Text(t) },
                            colors = chipColors(),
                            border = chipBorder(tone == t)
                        )
                    }
                }

                // Tool-Specific Parameters
                if (tool.supportsDuration) {
                    Spacer(Modifier.height(10.dp))
                    Text("Video Duration", style = MaterialTheme.typography.labelMedium, color = LightGray)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90).forEach { sec ->
                            FilterChip(
                                selected = durationSeconds == sec,
                                onClick = { durationSeconds = sec },
                                label = { Text("${sec}s (${sec / 10} scenes)") },
                                colors = chipColors(),
                                border = chipBorder(durationSeconds == sec)
                            )
                        }
                    }
                }

                if (tool.supportsAspectRatio) {
                    Spacer(Modifier.height(10.dp))
                    Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium, color = LightGray)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("9:16", "16:9", "1:1").forEach { ratio ->
                            FilterChip(
                                selected = aspectRatio == ratio,
                                onClick = { aspectRatio = ratio },
                                label = { Text(ratio) },
                                colors = chipColors(),
                                border = chipBorder(aspectRatio == ratio)
                            )
                        }
                    }
                }

                if (tool.supportsPromptMode) {
                    Spacer(Modifier.height(10.dp))
                    Text("Prompt Mode", style = MaterialTheme.typography.labelMedium, color = LightGray)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Thumbnail Prompt", "AI Image Prompt").forEach { mode ->
                            FilterChip(
                                selected = promptSubMode == mode,
                                onClick = { promptSubMode = mode },
                                label = { Text(mode) },
                                colors = chipColors(),
                                border = chipBorder(promptSubMode == mode)
                            )
                        }
                    }
                }

                // Honest disclaimer for Veo / Image / Facebook tools
                if (tool == CreatorToolType.VEO_VIDEO_PROMPT ||
                    tool == CreatorToolType.IMAGE_THUMBNAIL_PROMPT ||
                    tool == CreatorToolType.FACEBOOK_POST
                ) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureBlack,
                        border = BorderStroke(1.dp, NeutralBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (tool) {
                                    CreatorToolType.VEO_VIDEO_PROMPT ->
                                        "Generates ready-to-paste Google Veo prompts. Copy and paste into Google Veo to render video."
                                    CreatorToolType.IMAGE_THUMBNAIL_PROMPT ->
                                        "Generates ready-to-paste AI image & thumbnail prompts for your preferred image tool."
                                    else ->
                                        "Generates ready-to-publish Facebook post copy. Use Copy or Share to post in the Facebook app."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LightGray
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                NeonGradientButton(
                    text = if (isGenerating) copy.generating else copy.generate,
                    icon = Icons.Default.AutoAwesome,
                    enabled = topic.isNotBlank(),
                    isLoading = isGenerating,
                    testTagName = "creator_generate_button",
                    onClick = {
                        voiceController.cancelListening()
                        onGenerate(
                            CreatorRequest(
                                toolType = tool,
                                topic = topic.trim(),
                                language = outputLang,
                                platform = platform,
                                tone = tone,
                                targetAudience = audience.trim(),
                                durationSeconds = durationSeconds,
                                aspectRatio = aspectRatio,
                                promptSubMode = promptSubMode
                            )
                        )
                    }
                )
            }
        }

        // Error Banner
        if (generationState is GenerationState.Error) {
            item {
                ErrorBannerCard(
                    message = generationState.message,
                    technicalDetail = generationState.technicalDetail,
                    retryLabel = copy.retry,
                    onRetry = {
                        if (topic.isNotBlank()) {
                            onGenerate(
                                CreatorRequest(
                                    toolType = tool,
                                    topic = topic.trim(),
                                    language = outputLang,
                                    platform = platform,
                                    tone = tone,
                                    targetAudience = audience.trim(),
                                    durationSeconds = durationSeconds,
                                    aspectRatio = aspectRatio,
                                    promptSubMode = promptSubMode
                                )
                            )
                        } else {
                            onRetryLastGeneration()
                        }
                    },
                    secondaryActionLabel = if (generationState.canSwitchFastModel) {
                        copy.aiTryFastModel
                    } else {
                        null
                    },
                    onSecondaryAction = if (generationState.canSwitchFastModel) {
                        { onRetryWithFastModel() }
                    } else {
                        null
                    }
                )
            }
        }

        // Loading / Retrying / Streaming / Final Editable Output Card
        if (generationState is GenerationState.Loading) {
            item {
                AiStreamingIndicator(label = copy.generating)
            }
        }

        if (generationState is GenerationState.Retrying) {
            item {
                AiStreamingIndicator(label = copy.aiRetryingFastModel)
            }
        }

        if (editableOutput.isNotBlank()) {
            item {
                val speakId = "creator_${tool.name}"
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (generationState is GenerationState.Streaming) {
                        AiStreamingIndicator(label = copy.generating)
                        Spacer(Modifier.height(10.dp))
                    }

                    if (isEditingOutput) {
                        OutlinedTextField(
                            value = editableOutput,
                            onValueChange = onUpdateEditableOutput,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_editable_output"),
                            minLines = 8,
                            colors = darkFieldColors(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    } else {
                        Text(
                            text = editableOutput,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite
                        )
                    }

                    if (!isGenerating) {
                        Spacer(Modifier.height(14.dp))
                        ContentActionBar(
                            copy = copy,
                            isSpeaking = speakingItemId == speakId,
                            isEditing = isEditingOutput,
                            onCopy = {
                                copyToClipboard(context, tool.title(outputLang), editableOutput)
                                onShowMessage(copy.copied)
                            },
                            onEdit = { isEditingOutput = !isEditingOutput },
                            onSpeakToggle = {
                                voiceController.speak(
                                    text = editableOutput,
                                    language = outputLang,
                                    itemId = speakId,
                                    onError = onShowMessage
                                )
                            },
                            onSave = {
                                onSaveDraft(
                                    tool,
                                    platform,
                                    outputLang,
                                    topic.trim().ifBlank { tool.title(outputLang) }.take(120),
                                    topic.trim(),
                                    editableOutput
                                )
                            },
                            onScheduleCalendar = { showScheduleDialog = true },
                            onShare = {
                                sharePlainText(context, tool.title(outputLang), editableOutput)
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
