package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceController
import com.example.core.VoiceSessionState
import com.example.data.AgentPersona
import com.example.data.AvatarPreference
import com.example.data.ChatConversation
import com.example.data.ChatMessage
import com.example.data.PersonalItem
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SocialPlatform
import com.example.ui.components.AiStreamingIndicator
import com.example.ui.components.AvatarPortraitImage
import com.example.ui.components.ConversationalAvatarOrb
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.VoiceListeningBanner
import com.example.ui.components.VoiceMicButton
import com.example.ui.components.copyToClipboard
import com.example.ui.components.rememberVoiceInputController
import com.example.ui.components.sharePlainText
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LightGray
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.DataState
import com.example.viewmodel.GenerationState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    language: AppLanguage,
    selectedPersona: AgentPersona,
    conversationsState: DataState<List<ChatConversation>>,
    activeConversationId: String?,
    messagesState: DataState<List<ChatMessage>>,
    streamingState: GenerationState,
    personalItemsState: DataState<List<PersonalItem>>,
    voiceController: VoiceController,
    voiceSession: VoiceSessionState,
    speakingItemId: String?,
    autoTriggerVoice: Boolean,
    onConsumeAutoTriggerVoice: () -> Unit,
    onSelectPersona: (AgentPersona) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (ChatConversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearAllChats: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSaveMessageAsNote: (String) -> Unit,
    onSaveMessageAsDraft: (String) -> Unit,
    onSavePersonalItem: (String?, PersonalItemType, String, String, Boolean, String?, PriorityLevel) -> Unit,
    onTogglePersonalItem: (PersonalItem) -> Unit,
    onDeletePersonalItem: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    avatarPreference: AvatarPreference = AvatarPreference(),
    onOpenAvatarStudio: () -> Unit = {},
    onRetryLastMessage: () -> Unit = {},
    onRetryWithFastModel: () -> Unit = {}
) {
    val context = LocalContext.current
    val copy = AppStrings.of(language)

    var subTab by remember { mutableIntStateOf(0) } // 0 = AI Chat, 1 = Notes & Tasks
    var inputText by remember { mutableStateOf("") }
    var autoSendVoiceTranscript by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var editingPersonalItem by remember { mutableStateOf<PersonalItem?>(null) }
    var showPersonalDialog by remember { mutableStateOf(false) }

    val chatVoice = rememberVoiceInputController(
        voiceController = voiceController,
        targetId = "chat_composer",
        language = language,
        voiceSession = voiceSession,
        onTranscript = { spoken ->
            if (autoSendVoiceTranscript || avatarPreference.voiceConversationEnabled) {
                autoSendVoiceTranscript = false
                if (spoken.isNotBlank()) {
                    onSendMessage(spoken.trim())
                }
            } else {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        },
        onError = { err ->
            autoSendVoiceTranscript = false
            onShowMessage(err)
        }
    )

    LaunchedEffect(subTab) {
        if (subTab != 0) {
            chatVoice.onCancel()
        }
    }

    LaunchedEffect(autoTriggerVoice) {
        if (autoTriggerVoice) {
            subTab = 0
            onConsumeAutoTriggerVoice()
            chatVoice.onStartListening()
        }
    }

    val conversations = (conversationsState as? DataState.Success)?.data.orEmpty()
    val messages = (messagesState as? DataState.Success)?.data.orEmpty()
    val personalItems = (personalItemsState as? DataState.Success)?.data.orEmpty()

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = CharcoalSurface,
            title = { Text(copy.clearAllConfirmTitle, color = PureWhite) },
            text = { Text(copy.clearAllConfirmBody, color = LightGray) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        showHistorySheet = false
                        onClearAllChats()
                    }
                ) {
                    Text(copy.confirm, color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(copy.cancel, color = LightGray)
                }
            }
        )
    }

    if (showPersonalDialog) {
        PersonalItemEditorDialog(
            language = language,
            existing = editingPersonalItem,
            voiceController = voiceController,
            voiceSession = voiceSession,
            onShowMessage = onShowMessage,
            onDismiss = {
                showPersonalDialog = false
                editingPersonalItem = null
            },
            onSave = { type, title, content, dueDate, priority ->
                onSavePersonalItem(
                    editingPersonalItem?.id,
                    type,
                    title,
                    content,
                    editingPersonalItem?.completed ?: false,
                    dueDate,
                    priority
                )
                showPersonalDialog = false
                editingPersonalItem = null
            }
        )
    }

    if (showHistorySheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filtered = remember(conversations, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) conversations
            else conversations.filter {
                it.title.lowercase().contains(q) ||
                    it.lastMessagePreview.lowercase().contains(q) ||
                    it.persona().title(language).lowercase().contains(q)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = PureBlack
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${copy.history} (${conversations.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    if (conversations.isNotEmpty()) {
                        TextButton(onClick = { showClearAllDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = copy.clearAllHistory,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(copy.delete, color = PureWhite)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_conversations_input"),
                    placeholder = { Text(copy.searchChatsHint, color = LightGray) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = PureWhite)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = LightGray)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkFieldColors()
                )

                if (filtered.isEmpty()) {
                    EmptyStateCard(message = copy.emptyChats)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            val isSelected = conv.id == activeConversationId
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlighted = isSelected,
                                onClick = {
                                    onSelectConversation(conv)
                                    showHistorySheet = false
                                },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = conv.lastMessagePreview.ifBlank { conv.persona().title(language) },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LightGray,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${conv.persona().title(language)} • ${conv.appLanguage().nativeLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LightGray
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteConversation(conv.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = copy.delete,
                                            tint = LightGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Segmented Sub-Tab Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubTabPill(
                label = copy.chatTab,
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_tab_chat")
            )
            SubTabPill(
                label = "${copy.notesTasksTab} (${personalItems.size})",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_tab_notes")
            )
        }

        if (subTab == 0) {
            // --- CONVERSATIONAL AI AVATAR PRESENCE BAR ---
            val avatarIsThinking = streamingState is GenerationState.Loading ||
                streamingState is GenerationState.Retrying ||
                streamingState is GenerationState.Streaming
            val avatarIsSpeaking = speakingItemId != null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
                    .testTag("chat_avatar_presence_bar"),
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (chatVoice.isListeningForTarget || avatarIsSpeaking) PureWhite else NeutralBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConversationalAvatarOrb(
                        preference = avatarPreference,
                        contentDescription = avatarPreference.displayName(language),
                        size = 44.dp,
                        isListening = chatVoice.isListeningForTarget,
                        isThinking = avatarIsThinking,
                        isSpeaking = avatarIsSpeaking,
                        rmsLevel = voiceSession.rmsLevel
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = avatarPreference.displayName(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                chatVoice.isListeningForTarget -> copy.voiceListening
                                avatarIsThinking -> copy.generating
                                avatarIsSpeaking -> when (language) {
                                    AppLanguage.GUJARATI -> "અવતાર બોલી રહ્યો છે..."
                                    AppLanguage.HINDI -> "अवतार बोल रहा है..."
                                    AppLanguage.ENGLISH -> "Avatar speaking..."
                                }
                                else -> when (language) {
                                    AppLanguage.GUJARATI -> "વાતચીત AI અવતાર"
                                    AppLanguage.HINDI -> "वार्तालाप AI अवतार"
                                    AppLanguage.ENGLISH -> "Conversational AI Avatar"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chatVoice.isListeningForTarget || avatarIsSpeaking) PureWhite else LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = {
                            if (chatVoice.isActiveForTarget) {
                                chatVoice.onStopAndCommit()
                            } else {
                                autoSendVoiceTranscript = true
                                chatVoice.onStartListening()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chatVoice.isActiveForTarget) PureWhite else PureBlack,
                        border = BorderStroke(1.dp, PureWhite),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("avatar_voice_conversation_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> if (chatVoice.isActiveForTarget) "રોકો" else "વાત કરો"
                                    AppLanguage.HINDI -> if (chatVoice.isActiveForTarget) "रोकें" else "बात करें"
                                    AppLanguage.ENGLISH -> if (chatVoice.isActiveForTarget) "Stop" else "Talk"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (chatVoice.isActiveForTarget) PureBlack else PureWhite
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenAvatarStudio,
                        shape = RoundedCornerShape(12.dp),
                        color = PureBlack,
                        border = BorderStroke(1.dp, NeutralBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chat_change_avatar_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> "બદલો"
                                    AppLanguage.HINDI -> "बदलें"
                                    AppLanguage.ENGLISH -> "Switch"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            // --- AI CHAT VIEW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = { showHistorySheet = true },
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, NeutralBorder),
                    modifier = Modifier.testTag("chat_history_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = copy.history,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${copy.history} (${conversations.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                }

                Surface(
                    onClick = onNewChat,
                    shape = RoundedCornerShape(12.dp),
                    color = PureBlack,
                    border = BorderStroke(1.dp, PureWhite),
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddComment,
                            contentDescription = copy.newChat,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = copy.newChat,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Agent Persona Selector Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AgentPersona.entries) { persona ->
                    val active = persona == selectedPersona
                    FilterChip(
                        selected = active,
                        onClick = { onSelectPersona(persona) },
                        label = {
                            Text(
                                text = persona.title(language),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        colors = chipColors(),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = NeutralBorder,
                            selectedBorderColor = PureWhite
                        )
                    )
                }
            }

            // Message List
            val listState = rememberLazyListState()
            val streamingText = (streamingState as? GenerationState.Streaming)?.text
            val hasErrorBanner = streamingState is GenerationState.Error
            LaunchedEffect(messages.size, streamingText?.length, hasErrorBanner) {
                val total = messages.size +
                    (if (streamingText != null) 1 else 0) +
                    (if (hasErrorBanner) 1 else 0)
                if (total > 0) {
                    listState.animateScrollToItem(total - 1)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messagesState is DataState.Error) {
                    item {
                        ErrorBannerCard(
                            message = messagesState.message,
                            retryLabel = copy.retry
                        )
                    }
                }

                if (messages.isEmpty() && streamingState is GenerationState.Idle) {
                    item {
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PureWhite
                                )
                                Text(
                                    text = selectedPersona.title(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = selectedPersona.subtitle(language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LightGray
                            )
                            Spacer(Modifier.height(12.dp))
                            val quickPrompts = remember(language, selectedPersona) {
                                quickStarterPrompts(language)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickPrompts.forEach { suggestion ->
                                    Surface(
                                        onClick = { onSendMessage(suggestion) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = PureBlack,
                                        border = BorderStroke(1.dp, NeutralBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubbleCard(
                        message = msg,
                        language = language,
                        avatarPreference = avatarPreference,
                        copy = copy,
                        isSpeaking = speakingItemId == msg.id,
                        onCopy = {
                            copyToClipboard(context, "AI Message", msg.content)
                            onShowMessage(copy.copied)
                        },
                        onSpeakToggle = {
                            voiceController.setPitch(avatarPreference.selectedPreset.ttsPitch)
                            voiceController.speak(
                                text = msg.content,
                                language = msg.appLanguage(),
                                itemId = msg.id,
                                onError = onShowMessage
                            )
                        },
                        onSaveAsNote = { onSaveMessageAsNote(msg.content) },
                        onSaveAsDraft = { onSaveMessageAsDraft(msg.content) },
                        onShare = { sharePlainText(context, "Vishal AI Agent", msg.content) }
                    )
                }

                if (streamingState is GenerationState.Loading) {
                    item {
                        AiStreamingIndicator(label = copy.generating)
                    }
                }

                if (streamingState is GenerationState.Retrying) {
                    item {
                        AiStreamingIndicator(label = copy.aiRetryingFastModel)
                    }
                }

                if (streamingState is GenerationState.Streaming) {
                    item {
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AiStreamingIndicator(label = copy.generating)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = streamingState.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = PureWhite
                            )
                        }
                    }
                }

                if (streamingState is GenerationState.Error) {
                    item {
                        ErrorBannerCard(
                            message = streamingState.message,
                            technicalDetail = streamingState.technicalDetail,
                            retryLabel = copy.retry,
                            onRetry = if (streamingState.isRetryable) {
                                { onRetryLastMessage() }
                            } else {
                                null
                            },
                            secondaryActionLabel = if (streamingState.canSwitchFastModel) {
                                copy.aiTryFastModel
                            } else {
                                null
                            },
                            onSecondaryAction = if (streamingState.canSwitchFastModel) {
                                { onRetryWithFastModel() }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            // Live Voice Listening Banner with RMS waveform & partial transcript
            VoiceListeningBanner(
                visible = chatVoice.isActiveForTarget,
                voiceSession = voiceSession,
                language = language,
                onStopAndCommit = chatVoice.onStopAndCommit,
                onCancel = chatVoice.onCancel,
                bannerTestTag = "chat_voice_banner",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Chat Composer Bar
            HorizontalDivider(thickness = 1.dp, color = NeutralBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PureBlack)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceMicButton(
                    isListening = chatVoice.isListeningForTarget,
                    isProcessing = chatVoice.isProcessingForTarget,
                    onClick = chatVoice.onToggleMic,
                    accentColor = PureWhite,
                    contentDescription = copy.quickVoiceAsk,
                    testTagName = "chat_voice_mic_button"
                )

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    placeholder = {
                        Text(
                            text = copy.askAnythingHint,
                            color = LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = darkFieldColors()
                )

                val canSend = inputText.isNotBlank() &&
                    streamingState !is GenerationState.Loading &&
                    streamingState !is GenerationState.Retrying &&
                    streamingState !is GenerationState.Streaming
                IconButton(
                    onClick = {
                        chatVoice.onCancel()
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (canSend) PureWhite else CharcoalSurface)
                        .border(1.dp, if (canSend) PureWhite else NeutralBorder, CircleShape)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = copy.send,
                        tint = if (canSend) PureBlack else MutedGray
                    )
                }
            }
        } else {
            // --- NOTES, REMINDERS & PERSONAL TASKS VIEW ---
            var filterType by remember { mutableStateOf<PersonalItemType?>(null) }
            val filteredItems = remember(personalItems, filterType) {
                if (filterType == null) personalItems
                else personalItems.filter { it.typeEnum() == filterType }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            FilterChip(
                                selected = filterType == null,
                                onClick = { filterType = null },
                                label = { Text("All (${personalItems.size})") },
                                colors = chipColors(),
                                border = chipBorder(filterType == null)
                            )
                        }
                        items(PersonalItemType.entries) { type ->
                            FilterChip(
                                selected = filterType == type,
                                onClick = { filterType = type },
                                label = { Text(type.label(language)) },
                                colors = chipColors(),
                                border = chipBorder(filterType == type)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            editingPersonalItem = null
                            showPersonalDialog = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PureWhite)
                            .testTag("add_personal_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = copy.addNoteOrTask,
                            tint = PureBlack
                        )
                    }
                }

                if (personalItemsState is DataState.Error) {
                    ErrorBannerCard(message = personalItemsState.message, retryLabel = copy.retry)
                }

                if (filteredItems.isEmpty()) {
                    EmptyStateCard(message = copy.emptyNotes)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            PersonalItemCard(
                                item = item,
                                language = language,
                                copy = copy,
                                onToggle = { onTogglePersonalItem(item) },
                                onEdit = {
                                    editingPersonalItem = item
                                    showPersonalDialog = true
                                },
                                onAskAi = {
                                    subTab = 0
                                    onSendMessage("${item.title}\n${item.content}")
                                },
                                onCopy = {
                                    copyToClipboard(context, item.title, "${item.title}\n${item.content}")
                                    onShowMessage(copy.copied)
                                },
                                onShare = {
                                    sharePlainText(context, item.title, "${item.title}\n\n${item.content}")
                                },
                                onDelete = { onDeletePersonalItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(
    message: ChatMessage,
    language: AppLanguage,
    avatarPreference: AvatarPreference,
    copy: com.example.core.LocalizedCopy,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onSpeakToggle: () -> Unit,
    onSaveAsNote: () -> Unit,
    onSaveAsDraft: () -> Unit,
    onShare: () -> Unit
) {
    val isUser = message.isFromUser()
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(
                modifier = Modifier.padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AvatarPortraitImage(
                    preference = avatarPreference,
                    contentDescription = avatarPreference.displayName(language),
                    borderWidth = 1.dp,
                    borderColor = NeutralBorder,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = avatarPreference.displayName(language),
                    style = MaterialTheme.typography.labelSmall,
                    color = LightGray
                )
            }
        }
        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isUser) 18.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 18.dp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.88f else 0.96f)
                .clip(bubbleShape)
                .background(if (isUser) PureWhite else CharcoalSurface)
                .border(
                    width = 1.dp,
                    color = if (isUser) PureWhite else NeutralBorder,
                    shape = bubbleShape
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isUser) PureBlack else PureWhite
                )
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SmallBubbleIconAction(
                            icon = if (isSpeaking) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                            desc = copy.speak,
                            tint = PureWhite,
                            tag = "chat_bubble_speak",
                            onClick = onSpeakToggle
                        )
                        SmallBubbleIconAction(
                            icon = Icons.Default.ContentCopy,
                            desc = copy.copy,
                            tint = PureWhite,
                            tag = "chat_bubble_copy",
                            onClick = onCopy
                        )
                        SmallBubbleIconAction(
                            icon = Icons.AutoMirrored.Filled.NoteAdd,
                            desc = copy.notesTasksTab,
                            tint = LightGray,
                            tag = "chat_bubble_save_note",
                            onClick = onSaveAsNote
                        )
                        SmallBubbleIconAction(
                            icon = Icons.Default.BookmarkAdded,
                            desc = copy.save,
                            tint = LightGray,
                            tag = "chat_bubble_save_draft",
                            onClick = onSaveAsDraft
                        )
                        SmallBubbleIconAction(
                            icon = Icons.Default.Share,
                            desc = copy.share,
                            tint = LightGray,
                            tag = "chat_bubble_share",
                            onClick = onShare
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBubbleIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun PersonalItemCard(
    item: PersonalItem,
    language: AppLanguage,
    copy: com.example.core.LocalizedCopy,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onAskAi: (() -> Unit)? = null,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Toggle completion",
                    tint = if (item.completed) LightGray else PureWhite
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.typeEnum().label(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "• ${item.priorityEnum().label(language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightGray
                    )
                    if (!item.dueDateText.isNullOrBlank()) {
                        Text(
                            text = "• ${item.dueDateText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LightGray
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.completed) LightGray else PureWhite,
                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                )
                if (item.content.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = LightGray,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (onAskAi != null) {
                IconButton(onClick = onAskAi) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Ask AI", tint = PureWhite)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = copy.edit, tint = PureWhite)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = copy.copy, tint = PureWhite)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = copy.share, tint = LightGray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = copy.delete, tint = LightGray)
            }
        }
    }
}

@Composable
fun PersonalItemEditorDialog(
    language: AppLanguage,
    existing: PersonalItem?,
    onDismiss: () -> Unit,
    onSave: (PersonalItemType, String, String, String?, PriorityLevel) -> Unit,
    voiceController: VoiceController? = null,
    voiceSession: VoiceSessionState = VoiceSessionState(),
    onShowMessage: (String) -> Unit = {}
) {
    val copy = AppStrings.of(language)
    var itemType by remember { mutableStateOf(existing?.typeEnum() ?: PersonalItemType.TASK) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var dueDate by remember { mutableStateOf(existing?.dueDateText ?: "") }
    var priority by remember { mutableStateOf(existing?.priorityEnum() ?: PriorityLevel.MEDIUM) }

    val noteVoice = if (voiceController != null) {
        rememberVoiceInputController(
            voiceController = voiceController,
            targetId = "personal_item_dialog",
            language = language,
            voiceSession = voiceSession,
            onTranscript = { spoken ->
                if (title.isBlank()) {
                    title = spoken.take(100)
                } else {
                    content = if (content.isBlank()) spoken else "$content $spoken"
                }
            },
            onError = onShowMessage
        )
    } else null

    AlertDialog(
        onDismissRequest = {
            noteVoice?.onCancel()
            onDismiss()
        },
        containerColor = CharcoalSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = copy.addNoteOrTask,
                    color = PureWhite,
                    modifier = Modifier.weight(1f)
                )
                if (noteVoice != null) {
                    VoiceMicButton(
                        isListening = noteVoice.isListeningForTarget,
                        isProcessing = noteVoice.isProcessingForTarget,
                        onClick = noteVoice.onToggleMic,
                        accentColor = PureWhite,
                        contentDescription = copy.quickVoiceAsk,
                        testTagName = "note_dialog_voice_button",
                        buttonSize = 44.dp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (noteVoice != null) {
                    VoiceListeningBanner(
                        visible = noteVoice.isActiveForTarget,
                        voiceSession = voiceSession,
                        language = language,
                        onStopAndCommit = noteVoice.onStopAndCommit,
                        onCancel = noteVoice.onCancel,
                        bannerTestTag = "note_dialog_voice_banner"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PersonalItemType.entries.forEach { t ->
                        FilterChip(
                            selected = itemType == t,
                            onClick = { itemType = t },
                            label = { Text(t.label(language), style = MaterialTheme.typography.labelSmall) },
                            colors = chipColors(),
                            border = chipBorder(itemType == t)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title", color = LightGray) },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Details", color = LightGray) },
                    minLines = 3,
                    maxLines = 5,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Reminder / Due (e.g. Tomorrow 9 AM)", color = LightGray) },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label(language), style = MaterialTheme.typography.labelSmall) },
                            colors = chipColors(),
                            border = chipBorder(priority == p)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    noteVoice?.onCancel()
                    onSave(itemType, title.trim(), content.trim(), dueDate.trim().ifBlank { null }, priority)
                }
            ) {
                Text(copy.save, color = PureWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    noteVoice?.onCancel()
                    onDismiss()
                }
            ) {
                Text(copy.cancel, color = LightGray)
            }
        }
    )
}

@Composable
internal fun SubTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PureWhite else CharcoalSurface)
            .border(
                1.dp,
                if (selected) PureWhite else NeutralBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 10.dp, horizontal = 10.dp),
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

@Composable
internal fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PureWhite,
    unfocusedBorderColor = NeutralBorder,
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    cursorColor = PureWhite,
    focusedContainerColor = PureBlack,
    unfocusedContainerColor = PureBlack,
    focusedPlaceholderColor = LightGray,
    unfocusedPlaceholderColor = LightGray,
    focusedLabelColor = PureWhite,
    unfocusedLabelColor = LightGray
)

@Composable
internal fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = PureWhite,
    selectedLabelColor = PureBlack,
    selectedLeadingIconColor = PureBlack,
    containerColor = PureBlack,
    labelColor = LightGray,
    iconColor = LightGray
)

@Composable
internal fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NeutralBorder,
    selectedBorderColor = PureWhite
)

private fun quickStarterPrompts(language: AppLanguage): List<String> = when (language) {
    AppLanguage.GUJARATI -> listOf(
        "મારા આજના દિવસ માટે સુંદર ગુજરાતી સુવિચાર અને ટાસ્ક પ્લાન આપો",
        "ઇન્સ્ટાગ્રામ રીલ માટે 3 વાઇરલ મોટિવેશનલ આઈડિયા આપો",
        "નાના બિઝનેસ માટે ઓનલાઇન ગ્રોથની 5 સરળ ટિપ્સ સમજાવો"
    )
    AppLanguage.HINDI -> listOf(
        "आज के लिए एक प्रेरणादायक विचार और प्रोडक्टिव डेली प्लान बनाएं",
        "इंस्टाग्राम रील के लिए 3 वायरल टॉपिक आइडिया बताएं",
        "छोटे बिज़नेस को ऑनलाइन बढ़ाने के 5 आसान तरीके बताएं"
    )
    AppLanguage.ENGLISH -> listOf(
        "Create a focused morning routine and top 3 priorities for today",
        "Give me 3 viral Reel hooks for personal growth creators",
        "Summarize a practical 5-step plan to grow a small business online"
    )
}
