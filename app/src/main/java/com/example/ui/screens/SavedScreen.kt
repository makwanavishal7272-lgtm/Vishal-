package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.StopCircle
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
import androidx.compose.foundation.background
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceController
import com.example.core.VoiceSessionState
import com.example.data.CalendarEntry
import com.example.data.CalendarStatus
import com.example.data.CreatorToolType
import com.example.data.PersonalItem
import com.example.data.PersonalItemType
import com.example.data.PriorityLevel
import com.example.data.SavedDraft
import com.example.data.SocialPlatform
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.platformColor
import com.example.ui.components.sharePlainText
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.DataState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(
    language: AppLanguage,
    draftsState: DataState<List<SavedDraft>>,
    calendarState: DataState<List<CalendarEntry>>,
    personalItemsState: DataState<List<PersonalItem>>,
    voiceController: VoiceController,
    voiceSession: VoiceSessionState = VoiceSessionState(),
    speakingItemId: String?,
    onUpdateDraft: (SavedDraft, String, String) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onSaveCalendarEntry: (String?, String, SocialPlatform, String, CalendarStatus, String, String?) -> Unit,
    onAdvanceCalendarStatus: (CalendarEntry) -> Unit,
    onDeleteCalendarEntry: (String) -> Unit,
    onSavePersonalItem: (String?, PersonalItemType, String, String, Boolean, String?, PriorityLevel) -> Unit,
    onTogglePersonalItem: (PersonalItem) -> Unit,
    onDeletePersonalItem: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val copy = AppStrings.of(language)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Drafts, 1 = Calendar, 2 = Notes/Tasks
    var searchQuery by remember { mutableStateOf("") }
    var editingDraft by remember { mutableStateOf<SavedDraft?>(null) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var editingCalendar by remember { mutableStateOf<CalendarEntry?>(null) }
    var calendarPrefillDraft by remember { mutableStateOf<SavedDraft?>(null) }
    var showPersonalDialog by remember { mutableStateOf(false) }
    var editingPersonal by remember { mutableStateOf<PersonalItem?>(null) }

    val drafts = (draftsState as? DataState.Success)?.data.orEmpty()
    val calendarEntries = (calendarState as? DataState.Success)?.data.orEmpty()
    val personalItems = (personalItemsState as? DataState.Success)?.data.orEmpty()

    // Edit Draft Dialog
    editingDraft?.let { draft ->
        var editTitle by remember(draft.id) { mutableStateOf(draft.title) }
        var editContent by remember(draft.id) { mutableStateOf(draft.content) }
        AlertDialog(
            onDismissRequest = { editingDraft = null },
            containerColor = CharcoalSurface,
            title = { Text(copy.edit, color = PureWhite) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title", color = LightGray) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editContent,
                        onValueChange = { editContent = it },
                        label = { Text("Content", color = LightGray) },
                        minLines = 6,
                        maxLines = 10,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editContent.isNotBlank(),
                    onClick = {
                        onUpdateDraft(draft, editTitle.trim(), editContent.trim())
                        editingDraft = null
                    }
                ) {
                    Text(copy.save, color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDraft = null }) {
                    Text(copy.cancel, color = LightGray)
                }
            }
        )
    }

    // Add / Edit Calendar Entry Dialog
    if (showCalendarDialog) {
        val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var calTitle by remember {
            mutableStateOf(editingCalendar?.title ?: calendarPrefillDraft?.title ?: "")
        }
        var calPlatform by remember {
            mutableStateOf(
                editingCalendar?.platformEnum()
                    ?: calendarPrefillDraft?.platformEnum()
                    ?: SocialPlatform.INSTAGRAM
            )
        }
        var calDate by remember {
            mutableStateOf(editingCalendar?.scheduledDate ?: defaultDate)
        }
        var calStatus by remember {
            mutableStateOf(editingCalendar?.statusEnum() ?: CalendarStatus.IDEA)
        }
        var calNotes by remember {
            mutableStateOf(
                editingCalendar?.notes ?: calendarPrefillDraft?.content?.take(3000) ?: ""
            )
        }

        AlertDialog(
            onDismissRequest = {
                showCalendarDialog = false
                editingCalendar = null
                calendarPrefillDraft = null
            },
            containerColor = CharcoalSurface,
            title = { Text(copy.calendarTab, color = PureWhite) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = calTitle,
                        onValueChange = { calTitle = it },
                        label = { Text("Title", color = LightGray) },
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
                        SocialPlatform.entries.forEach { p ->
                            FilterChip(
                                selected = calPlatform == p,
                                onClick = { calPlatform = p },
                                label = { Text(p.label(language), style = MaterialTheme.typography.labelSmall) },
                                colors = chipColors(),
                                border = chipBorder(calPlatform == p)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CalendarStatus.entries.forEach { s ->
                            FilterChip(
                                selected = calStatus == s,
                                onClick = { calStatus = s },
                                label = { Text(s.label(language), style = MaterialTheme.typography.labelSmall) },
                                colors = chipColors(),
                                border = chipBorder(calStatus == s)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = calNotes,
                        onValueChange = { calNotes = it },
                        label = { Text("Notes / Script", color = LightGray) },
                        minLines = 3,
                        maxLines = 5,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = calTitle.isNotBlank(),
                    onClick = {
                        onSaveCalendarEntry(
                            editingCalendar?.id,
                            calTitle.trim(),
                            calPlatform,
                            calDate.trim().ifBlank { defaultDate },
                            calStatus,
                            calNotes.trim(),
                            editingCalendar?.linkedDraftId ?: calendarPrefillDraft?.id
                        )
                        showCalendarDialog = false
                        editingCalendar = null
                        calendarPrefillDraft = null
                    }
                ) {
                    Text(copy.save, color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCalendarDialog = false
                        editingCalendar = null
                        calendarPrefillDraft = null
                    }
                ) {
                    Text(copy.cancel, color = LightGray)
                }
            }
        )
    }

    if (showPersonalDialog) {
        PersonalItemEditorDialog(
            language = language,
            existing = editingPersonal,
            voiceController = voiceController,
            voiceSession = voiceSession,
            onShowMessage = onShowMessage,
            onDismiss = {
                showPersonalDialog = false
                editingPersonal = null
            },
            onSave = { type, title, content, due, priority ->
                onSavePersonalItem(
                    editingPersonal?.id,
                    type,
                    title,
                    content,
                    editingPersonal?.completed ?: false,
                    due,
                    priority
                )
                showPersonalDialog = false
                editingPersonal = null
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3 Segmented Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubTabPill(
                label = "${copy.draftsTab} (${drafts.size})",
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("saved_tab_drafts")
            )
            SubTabPill(
                label = "${copy.calendarTab} (${calendarEntries.size})",
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("saved_tab_calendar")
            )
            SubTabPill(
                label = "${copy.notesTasksTab} (${personalItems.size})",
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("saved_tab_notes")
            )
        }

        // Search + Quick Add row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("saved_search_input"),
                placeholder = { Text("Search...", color = LightGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PureWhite) },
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
            if (selectedTab == 1 || selectedTab == 2) {
                IconButton(
                    onClick = {
                        if (selectedTab == 1) {
                            editingCalendar = null
                            calendarPrefillDraft = null
                            showCalendarDialog = true
                        } else {
                            editingPersonal = null
                            showPersonalDialog = true
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PureWhite)
                        .testTag("saved_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = PureBlack)
                }
            }
        }

        val q = searchQuery.trim().lowercase()

        when (selectedTab) {
            0 -> {
                if (draftsState is DataState.Error) {
                    ErrorBannerCard(message = draftsState.message, retryLabel = copy.retry)
                }
                val filteredDrafts = remember(drafts, q) {
                    if (q.isEmpty()) drafts
                    else drafts.filter {
                        it.title.lowercase().contains(q) ||
                            it.content.lowercase().contains(q) ||
                            it.toolType.lowercase().contains(q)
                    }
                }
                if (filteredDrafts.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.Bookmark, message = copy.emptyDrafts)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredDrafts, key = { it.id }) { draft ->
                            val platColor = platformColor(draft.platformEnum())
                            val isSpeaking = speakingItemId == draft.id
                            val toolLabel = CreatorToolType.entries
                                .firstOrNull { it.name == draft.toolType }
                                ?.title(language) ?: "AI Assistant"

                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = draft.platformEnum().label(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "• $toolLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = platColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = draft.appLanguage().shortCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightGray
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = draft.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LightGray,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            voiceController.speak(
                                                text = draft.content,
                                                language = draft.appLanguage(),
                                                itemId = draft.id,
                                                onError = onShowMessage
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = copy.speak,
                                            tint = PureWhite
                                        )
                                    }
                                    IconButton(onClick = { editingDraft = draft }) {
                                        Icon(Icons.Default.Edit, contentDescription = copy.edit, tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = {
                                            editingCalendar = null
                                            calendarPrefillDraft = draft
                                            showCalendarDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = copy.scheduleToCalendar, tint = LightGray)
                                    }
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, draft.title, draft.content)
                                            onShowMessage(copy.copied)
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = copy.copy, tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { sharePlainText(context, draft.title, draft.content) }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = copy.share, tint = LightGray)
                                    }
                                    IconButton(onClick = { onDeleteDraft(draft.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = copy.delete, tint = LightGray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (calendarState is DataState.Error) {
                    ErrorBannerCard(message = calendarState.message, retryLabel = copy.retry)
                }
                val filteredCal = remember(calendarEntries, q) {
                    if (q.isEmpty()) calendarEntries
                    else calendarEntries.filter {
                        it.title.lowercase().contains(q) ||
                            it.notes.lowercase().contains(q) ||
                            it.scheduledDate.lowercase().contains(q)
                    }
                }
                if (filteredCal.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.CalendarMonth, message = copy.emptyCalendar)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredCal, key = { it.id }) { entry ->
                            val isPublished = entry.statusEnum() == CalendarStatus.PUBLISHED
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${entry.scheduledDate} • ${entry.platformEnum().label(language)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightGray
                                    )
                                    Surface(
                                        onClick = { onAdvanceCalendarStatus(entry) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isPublished) PureWhite else PureBlack,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPublished || entry.statusEnum() == CalendarStatus.SCHEDULED) PureWhite else NeutralBorder
                                        )
                                    ) {
                                        Text(
                                            text = entry.statusEnum().label(language),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isPublished) PureBlack else PureWhite,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                if (entry.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = entry.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LightGray,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingCalendar = entry
                                            calendarPrefillDraft = null
                                            showCalendarDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = copy.edit, tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, entry.title, "${entry.title}\n${entry.notes}")
                                            onShowMessage(copy.copied)
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = copy.copy, tint = PureWhite)
                                    }
                                    IconButton(
                                        onClick = { sharePlainText(context, entry.title, "${entry.title}\n\n${entry.notes}") }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = copy.share, tint = LightGray)
                                    }
                                    IconButton(onClick = { onDeleteCalendarEntry(entry.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = copy.delete, tint = LightGray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (personalItemsState is DataState.Error) {
                    ErrorBannerCard(message = personalItemsState.message, retryLabel = copy.retry)
                }
                val filteredItems = remember(personalItems, q) {
                    if (q.isEmpty()) personalItems
                    else personalItems.filter {
                        it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
                    }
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
                                    editingPersonal = item
                                    showPersonalDialog = true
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
