package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalizedCopy
import com.example.data.CreatorToolType
import com.example.data.SocialPlatform
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.LightGray
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun sharePlainText(context: Context, title: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, title)
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}

fun creatorToolIcon(tool: CreatorToolType): ImageVector = when (tool) {
    CreatorToolType.FACEBOOK_POST -> Icons.Default.ThumbUp
    CreatorToolType.INSTAGRAM_REEL -> Icons.Default.MovieCreation
    CreatorToolType.YOUTUBE_SHORTS -> Icons.Default.PlayCircle
    CreatorToolType.GUJARATI_MOTIVATION -> Icons.Default.AutoAwesome
    CreatorToolType.TEN_SEC_SCENES -> Icons.Default.Theaters
    CreatorToolType.VEO_VIDEO_PROMPT -> Icons.Default.Videocam
    CreatorToolType.IMAGE_THUMBNAIL_PROMPT -> Icons.Default.Image
    CreatorToolType.SEO_KIT -> Icons.Default.Tag
    CreatorToolType.CAPTION -> Icons.AutoMirrored.Filled.ShortText
    CreatorToolType.CONTENT_CALENDAR -> Icons.Default.CalendarMonth
}

fun creatorToolAccent(tool: CreatorToolType): Color = when (tool) {
    CreatorToolType.FACEBOOK_POST,
    CreatorToolType.INSTAGRAM_REEL,
    CreatorToolType.YOUTUBE_SHORTS,
    CreatorToolType.GUJARATI_MOTIVATION,
    CreatorToolType.TEN_SEC_SCENES,
    CreatorToolType.VEO_VIDEO_PROMPT,
    CreatorToolType.IMAGE_THUMBNAIL_PROMPT,
    CreatorToolType.SEO_KIT,
    CreatorToolType.CAPTION,
    CreatorToolType.CONTENT_CALENDAR -> PureWhite
}

fun platformColor(platform: SocialPlatform): Color = when (platform) {
    SocialPlatform.FACEBOOK,
    SocialPlatform.INSTAGRAM,
    SocialPlatform.YOUTUBE,
    SocialPlatform.GENERAL -> LightGray
}

@Composable
fun CosmicBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        content()
    }
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeutralBorder,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (highlighted) PureWhite else NeutralBorder
    val cardModifier = modifier
        .clip(shape)
        .background(CharcoalSurface)
        .border(width = 1.dp, color = borderColor, shape = shape)
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }

    Column(
        modifier = cardModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTagName: String = "neon_button"
) {
    val shape = RoundedCornerShape(14.dp)
    val isActive = enabled || isLoading
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = shape,
        border = if (isActive) null else BorderStroke(1.dp, NeutralBorder),
        colors = ButtonDefaults.buttonColors(
            containerColor = PureWhite,
            contentColor = PureBlack,
            disabledContainerColor = if (isLoading) PureWhite else ElevatedCharcoal,
            disabledContentColor = if (isLoading) PureBlack else MutedGray
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(testTagName)
    ) {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = PureBlack,
                    strokeWidth = 2.dp
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = PureBlack
                )
            }
        } else {
            val fg = if (enabled) PureBlack else MutedGray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = fg
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LanguageSwitcherRow(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CharcoalSurface)
            .border(1.dp, NeutralBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val active = lang == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) PureWhite else Color.Transparent)
                    .clickable { onSelect(lang) }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("lang_${lang.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.nativeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) PureBlack else LightGray
                )
            }
        }
    }
}

@Composable
fun OfflineBanner(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, NeutralBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = "Offline",
                tint = PureWhite,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentActionBar(
    copy: LocalizedCopy,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSpeakToggle: () -> Unit,
    onEdit: (() -> Unit)? = null,
    isEditing: Boolean = false,
    onSave: (() -> Unit)? = null,
    onScheduleCalendar: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ActionChipButton(
            icon = Icons.Default.ContentCopy,
            label = copy.copy,
            tint = PureWhite,
            onClick = onCopy,
            tag = "action_copy"
        )
        if (onEdit != null) {
            ActionChipButton(
                icon = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                label = if (isEditing) copy.done else copy.edit,
                tint = PureWhite,
                active = isEditing,
                onClick = onEdit,
                tag = "action_edit"
            )
        }
        ActionChipButton(
            icon = if (isSpeaking) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
            label = if (isSpeaking) copy.stopSpeaking else copy.speak,
            tint = PureWhite,
            active = isSpeaking,
            onClick = onSpeakToggle,
            tag = "action_speak"
        )
        if (onSave != null) {
            ActionChipButton(
                icon = Icons.Default.BookmarkAdded,
                label = copy.save,
                tint = PureWhite,
                onClick = onSave,
                tag = "action_save"
            )
        }
        if (onScheduleCalendar != null) {
            ActionChipButton(
                icon = Icons.Default.CalendarMonth,
                label = copy.scheduleToCalendar,
                tint = LightGray,
                onClick = onScheduleCalendar,
                tag = "action_schedule"
            )
        }
        ActionChipButton(
            icon = Icons.Default.Share,
            label = copy.share,
            tint = LightGray,
            onClick = onShare,
            tag = "action_share"
        )
    }
}

@Composable
fun ActionChipButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
    active: Boolean = false
) {
    val bgColor = if (active) PureWhite else PureBlack
    val fgColor = if (active) PureBlack else PureWhite
    val iconColor = if (active) PureBlack else tint
    val borderColor = if (active) PureWhite else NeutralBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor
            )
        }
    }
}

@Composable
fun AiStreamingIndicator(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CharcoalSurface)
            .border(1.dp, NeutralBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = alpha))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = PureWhite
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErrorBannerCard(
    message: String,
    retryLabel: String,
    onRetry: (() -> Unit)? = null,
    technicalDetail: String? = null,
    retryTestTag: String = "ai_retry_button",
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryTestTag: String = "ai_switch_fast_model_button",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_banner_card"),
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, PureWhite)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Error",
                    tint = PureWhite,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                    if (!technicalDetail.isNullOrBlank()) {
                        Text(
                            text = technicalDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = LightGray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (onRetry != null || (secondaryActionLabel != null && onSecondaryAction != null)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onRetry != null) {
                        Surface(
                            onClick = onRetry,
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(retryTestTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = retryLabel,
                                    tint = PureBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = retryLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PureBlack
                                )
                            }
                        }
                    }
                    if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                        Surface(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(12.dp),
                            color = PureBlack,
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(secondaryTestTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = secondaryActionLabel,
                                    tint = PureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = secondaryActionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.AutoMirrored.Filled.Article,
    message: String,
    modifier: Modifier = Modifier
) {
    NeonGlassCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(PureBlack)
                    .border(1.dp, NeutralBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = LightGray
            )
        }
    }
}
