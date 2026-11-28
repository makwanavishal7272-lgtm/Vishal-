package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VideoCameraFront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.FeatureFlags
import com.example.data.AgentPersona
import com.example.data.AvatarPreference
import com.example.data.CalendarEntry
import com.example.data.CreatorToolType
import com.example.data.PersonalItem
import com.example.ui.components.AvatarPortraitImage
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.creatorToolAccent
import com.example.ui.components.creatorToolIcon
import com.example.ui.components.platformColor
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@Composable
fun HomeScreen(
    displayName: String,
    language: AppLanguage,
    chatCount: Int,
    personalItems: List<PersonalItem>,
    draftCount: Int,
    calendarEntries: List<CalendarEntry>,
    avatarPreference: AvatarPreference = AvatarPreference(),
    avatarVideoEnabled: Boolean = FeatureFlags.AVATAR_VIDEO_ENABLED,
    onOpenAvatarStudio: () -> Unit = {},
    onOpenAvatarVideoCreator: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit,
    onQuickVoiceAsk: () -> Unit,
    onOpenPersona: (AgentPersona) -> Unit,
    onOpenCreatorTool: (CreatorToolType) -> Unit,
    onViewAllCreator: () -> Unit,
    onViewSaved: () -> Unit,
    onTogglePersonalItem: (PersonalItem) -> Unit
) {
    val copy = AppStrings.of(language)
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "Creator" }
    val pendingTasks = personalItems.filter { !it.completed }.take(3)
    val upcomingCalendar = calendarEntries.take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Brand + Greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vishal_ai_icon_1795803602207),
                        contentDescription = "Vishal AI Agent",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.dp, PureWhite, CircleShape)
                    )
                    Column {
                        Text(
                            text = copy.appBrandTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = LightGray
                        )
                        Text(
                            text = "${copy.greetingMorning}, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Dedicated Home Screen Avatar Button
                Surface(
                    onClick = onOpenAvatarStudio,
                    shape = RoundedCornerShape(24.dp),
                    color = PureBlack,
                    border = BorderStroke(1.dp, PureWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_avatar_button")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarPortraitImage(
                            preference = avatarPreference,
                            contentDescription = avatarPreference.displayName(language),
                            borderWidth = 1.dp,
                            borderColor = NeutralBorder,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.GUJARATI -> "અવતાર"
                                AppLanguage.HINDI -> "अवतार"
                                AppLanguage.ENGLISH -> "Avatar"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Quick Language Selector
        item {
            LanguageSwitcherRow(
                selected = language,
                onSelect = onSelectLanguage
            )
        }

        // Minimalist Hero Command Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(PureWhite)
                    )
                    Text(
                        text = "GEMINI AI LOGIC • ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightGray
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = copy.appTagline,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
                Spacer(Modifier.height(14.dp))
                NeonGradientButton(
                    text = copy.quickVoiceAsk,
                    icon = Icons.Default.Mic,
                    testTagName = "home_quick_voice_button",
                    onClick = onQuickVoiceAsk
                )
                Spacer(Modifier.height(10.dp))
                // Home Quick Shortcuts Row (Black background with crisp White border & text)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (avatarVideoEnabled) {
                        Surface(
                            onClick = onOpenAvatarVideoCreator,
                            shape = RoundedCornerShape(14.dp),
                            color = PureBlack,
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_shortcut_avatar_video")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoCameraFront,
                                    contentDescription = "AI Avatar Video",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "AI Avatar Video",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onOpenPersona(AgentPersona.GENERAL) },
                            shape = RoundedCornerShape(14.dp),
                            color = PureBlack,
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_shortcut_ai_chat")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = copy.navAssistant,
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = copy.navAssistant,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onViewAllCreator,
                        shape = RoundedCornerShape(14.dp),
                        color = PureBlack,
                        border = BorderStroke(1.dp, PureWhite),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_shortcut_creator_hub")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = copy.navCreator,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = copy.navCreator,
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Live Workspace KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillCard(
                    value = chatCount.toString(),
                    label = copy.statChats,
                    accent = PureWhite,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenPersona(AgentPersona.GENERAL) }
                )
                StatPillCard(
                    value = personalItems.size.toString(),
                    label = copy.statNotesTasks,
                    accent = PureWhite,
                    modifier = Modifier.weight(1f),
                    onClick = onViewSaved
                )
                StatPillCard(
                    value = draftCount.toString(),
                    label = copy.statSavedContent,
                    accent = PureWhite,
                    modifier = Modifier.weight(1f),
                    onClick = onViewSaved
                )
                StatPillCard(
                    value = calendarEntries.size.toString(),
                    label = copy.statCalendar,
                    accent = PureWhite,
                    modifier = Modifier.weight(1f),
                    onClick = onViewSaved
                )
            }
        }

        // Module 1: Separate Personal AI Agents
        item {
            SectionHeaderRow(
                title = copy.sectionPersonalModule,
                actionLabel = copy.chatTab,
                onAction = { onOpenPersona(AgentPersona.GENERAL) }
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(AgentPersona.entries) { persona ->
                    NeonGlassCard(
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("home_persona_${persona.name.lowercase()}"),
                        onClick = { onOpenPersona(persona) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureBlack)
                                .border(1.dp, NeutralBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = persona.title(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = persona.subtitle(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = LightGray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Module 2: Social Media Creator Tools Quick Launch + Featured AI Avatar Video Card
        item {
            SectionHeaderRow(
                title = copy.sectionCreatorModule,
                actionLabel = copy.navCreator,
                onAction = onViewAllCreator
            )
            Spacer(Modifier.height(10.dp))

            if (avatarVideoEnabled) {
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_avatar_video_card"),
                    onClick = onOpenAvatarVideoCreator,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(PureBlack)
                                .border(
                                    width = 1.dp,
                                    color = PureWhite,
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoCameraFront,
                                contentDescription = "AI Avatar Video",
                                tint = PureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "AI Avatar Video",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PureBlack,
                                    border = BorderStroke(1.dp, NeutralBorder)
                                ) {
                                    Text(
                                        text = "D-ID API",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightGray,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (language) {
                                    AppLanguage.GUJARATI -> "ગુજરાતી, હિન્દી અને અંગ્રેજી સ્ક્રિપ્ટથી રિયલ ટોકિંગ અવતાર વિડિઓ બનાવો"
                                    AppLanguage.HINDI -> "गुजराती, हिंदी और अंग्रेज़ी स्क्रिप्ट से रियल टॉकिंग अवतार वीडियो बनाएं"
                                    AppLanguage.ENGLISH -> "Create real talking avatar MP4 videos in Gujarati, Hindi & English"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LightGray,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open AI Avatar Video Creator",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CreatorToolType.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tool ->
                            val accent = creatorToolAccent(tool)
                            NeonGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tool_${tool.name.lowercase()}"),
                                onClick = { onOpenCreatorTool(tool) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PureBlack)
                                        .border(1.dp, NeutralBorder, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = creatorToolIcon(tool),
                                        contentDescription = tool.title(language),
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tool.title(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tool.defaultPlatform.label(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LightGray
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Upcoming Tasks & Content Calendar Preview
        if (pendingTasks.isNotEmpty() || upcomingCalendar.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = copy.sectionUpcomingTasks,
                    actionLabel = copy.navSaved,
                    onAction = onViewSaved
                )
                Spacer(Modifier.height(10.dp))
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pendingTasks.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePersonalItem(task) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = "Toggle task",
                                tint = if (task.completed) LightGray else PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!task.dueDateText.isNullOrBlank()) {
                                    Text(
                                        text = task.dueDateText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LightGray
                                    )
                                }
                            }
                        }
                    }
                    upcomingCalendar.forEach { cal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onViewSaved)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = platformColor(cal.platformEnum()),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cal.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cal.scheduledDate} • ${cal.platformEnum().label(language)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LightGray
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatPillCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NeonGlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LightGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onAction) {
            Text(actionLabel, color = PureWhite, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
