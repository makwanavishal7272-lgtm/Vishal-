package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.AvatarVideoResult
import com.example.data.AvatarVideoState
import com.example.data.DidErrorKind
import com.example.data.VideoAspectRatio
import com.example.data.VideoDownloadState
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Reusable progress, status, error, and final MP4 video preview tracker
 * for the D-ID talking avatar video generation pipeline.
 */
@Composable
fun DidVideoStatusTracker(
    videoState: AvatarVideoState,
    videoDownloadState: VideoDownloadState,
    language: AppLanguage,
    canRetry: Boolean,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDownload: (AvatarVideoResult) -> Unit,
    onSaveToLibrary: (AvatarVideoResult) -> Unit,
    onReset: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    showIdlePipelinePreview: Boolean = true,
    selectedAspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    onSelectAspectRatio: (VideoAspectRatio) -> Unit = {}
) {
    AnimatedContent(
        targetState = videoState,
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
        },
        modifier = modifier.fillMaxWidth(),
        label = "did_video_status_transition"
    ) { state ->
        when (state) {
            AvatarVideoState.Idle -> {
                if (showIdlePipelinePreview) {
                    DidIdlePipelineCard(language = language)
                }
            }
            is AvatarVideoState.Generating -> {
                DidGeneratingProgressCard(
                    state = state,
                    language = language,
                    onCancel = onCancel
                )
            }
            is AvatarVideoState.Error -> {
                DidErrorStatusCard(
                    state = state,
                    language = language,
                    canRetry = canRetry,
                    onRetry = onRetry,
                    onDismiss = onReset
                )
            }
            is AvatarVideoState.Success -> {
                DidVideoPreviewResultCard(
                    result = state.result,
                    videoDownloadState = videoDownloadState,
                    selectedAspectRatio = selectedAspectRatio,
                    onSelectAspectRatio = onSelectAspectRatio,
                    language = language,
                    onDownload = onDownload,
                    onSaveToLibrary = onSaveToLibrary,
                    onReset = onReset,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}

/**
 * Reusable aspect-ratio selector strip for exporting talking avatar videos in
 * 9:16 (Reels/Shorts), 16:9 (YouTube), 1:1 (Feed), or Original MP4 format.
 */
@Composable
fun VideoAspectRatioSelector(
    selected: VideoAspectRatio,
    language: AppLanguage,
    onSelect: (VideoAspectRatio) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "aspect_ratio"
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_selector"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AspectRatio,
                    contentDescription = null,
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "વિડિઓ એક્સપોર્ટ રેશિયો (Aspect Ratio)"
                        AppLanguage.HINDI -> "वीडियो एक्सपोर्ट रेशियो (Aspect Ratio)"
                        AppLanguage.ENGLISH -> "Export Aspect Ratio"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = StarlightWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = selected.resolutionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricBlue,
                modifier = Modifier.testTag("${testTagPrefix}_resolution_label")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoAspectRatio.entries.forEach { ratio ->
                val isSelected = ratio == selected
                Surface(
                    onClick = { onSelect(ratio) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) StarlightWhite else CosmicVoid,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) StarlightWhite else GlassBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 68.dp)
                        .testTag("${testTagPrefix}_${ratio.fileSuffix}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val (frameW, frameH) = when (ratio) {
                            VideoAspectRatio.PORTRAIT_9_16 -> 12.dp to 20.dp
                            VideoAspectRatio.LANDSCAPE_16_9 -> 22.dp to 13.dp
                            VideoAspectRatio.SQUARE_1_1 -> 16.dp to 16.dp
                            VideoAspectRatio.ORIGINAL -> 20.dp to 14.dp
                        }
                        Box(
                            modifier = Modifier.height(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = frameW, height = frameH)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (isSelected) CosmicVoid.copy(alpha = 0.12f)
                                        else NebulaSurface
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) CosmicVoid else MutedSlate,
                                        shape = RoundedCornerShape(3.dp)
                                    )
                            )
                        }
                        Text(
                            text = ratio.ratioLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) CosmicVoid else StarlightWhite,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            text = ratio.platformHint(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) CosmicVoid.copy(alpha = 0.8f) else MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DidIdlePipelineCard(language: AppLanguage) {
    NeonGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("did_tracker_idle_pipeline"),
        accentColor = NeonPurple.copy(alpha = 0.7f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MovieCreation,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = when (language) {
                    AppLanguage.GUJARATI -> "D-ID વિડિઓ રેન્ડર પાઇપલાઇન"
                    AppLanguage.HINDI -> "D-ID वीडियो रेंडर पाइपलाइन"
                    AppLanguage.ENGLISH -> "D-ID Video Render Pipeline"
                },
                style = MaterialTheme.typography.titleSmall,
                color = StarlightWhite
            )
        }
        Spacer(Modifier.height(10.dp))
        DidPipelineStepper(
            activeStep = 0,
            completedAll = false,
            language = language
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (language) {
                AppLanguage.GUJARATI -> "સ્ક્રિપ્ટ લખીને 'ટોકિંગ અવતાર વિડિઓ બનાવો' દબાવો — અહીં લાઇવ પ્રોગ્રેસ, સ્ટેજ સ્ટેટસ અને MP4 પ્રિવ્યુ દેખાશે."
                AppLanguage.HINDI -> "स्क्रिप्ट लिखकर 'टॉकिंग अवतार वीडियो बनाएं' दबाएं — यहां लाइव प्रोग्रेस, स्टेज स्टेटस और MP4 प्रीव्यू दिखेगा।"
                AppLanguage.ENGLISH -> "Enter a script and start generation — live stage progress, D-ID job status, and in-app MP4 preview will appear here."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlate
        )
    }
}

@Composable
private fun DidGeneratingProgressCard(
    state: AvatarVideoState.Generating,
    language: AppLanguage,
    onCancel: () -> Unit
) {
    val copy = AppStrings.of(language)
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0.05f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "did_progress_bar"
    )
    val progressPct = (state.progress * 100f).toInt().coerceIn(5, 100)

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }
    val formattedElapsed = remember(elapsedSeconds) {
        String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    }

    NeonGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("avatar_video_progress_card"),
        accentColor = ElectricBlue
    ) {
        // Header row: Active spinner + Stage badge + Elapsed time
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = ElectricBlue,
                    strokeWidth = 2.5.dp
                )
                Column {
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> "સ્ટેપ ${state.stage.stepNumber}/4 • D-ID રેન્ડરિંગ"
                            AppLanguage.HINDI -> "चरण ${state.stage.stepNumber}/4 • D-ID रेंडरिंग"
                            AppLanguage.ENGLISH -> "Step ${state.stage.stepNumber}/4 • D-ID Rendering"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StarlightWhite
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$progressPct%",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("did_tracker_progress_percent")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("did_tracker_elapsed_time")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formattedElapsed,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 4-step visual pipeline stepper
        DidPipelineStepper(
            activeStep = state.stage.stepNumber,
            completedAll = false,
            language = language
        )

        Spacer(Modifier.height(14.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = ElectricBlue,
            trackColor = DeepSpace
        )

        if (!state.talkId.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            MetadataPill(
                icon = Icons.Default.Tag,
                text = "D-ID Job ID: ${state.talkId}",
                tint = SilverMist
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("avatar_video_cancel_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.55f))
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = copy.cancel,
                tint = RoseAlert,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(copy.cancel, color = RoseAlert)
        }
    }
}

@Composable
private fun DidPipelineStepper(
    activeStep: Int,
    completedAll: Boolean,
    language: AppLanguage
) {
    val steps = remember(language) {
        when (language) {
            AppLanguage.GUJARATI -> listOf("અપલોડ", "ટૉક બનાવો", "લિપ-સિંક", "પ્રિવ્યુ")
            AppLanguage.HINDI -> listOf("अपलोड", "टॉक बनाएं", "लिप-सिंक", "प्रीव्यू")
            AppLanguage.ENGLISH -> listOf("Upload", "Create", "Lip-Sync", "Preview")
        }
    }
    val pulseTransition = rememberInfiniteTransition(label = "stepper_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stepper_pulse_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("did_tracker_stepper"),
        verticalAlignment = Alignment.Top
    ) {
        steps.forEachIndexed { index, label ->
            val stepNumber = index + 1
            val isCompleted = completedAll || (activeStep > stepNumber)
            val isCurrent = !completedAll && (activeStep == stepNumber)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left connector
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                when {
                                    index == 0 -> Color.Transparent
                                    completedAll || activeStep >= stepNumber -> EmeraldPulse
                                    else -> GlassBorder
                                }
                            )
                    )

                    // Node circle
                    val circleBg = when {
                        isCompleted -> EmeraldPulse
                        isCurrent -> ElectricBlue
                        else -> DeepSpace
                    }
                    val borderColor = when {
                        isCompleted -> EmeraldPulse
                        isCurrent -> ElectricBlue.copy(alpha = pulseAlpha)
                        else -> GlassBorder
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(circleBg)
                            .border(
                                width = if (isCurrent) 2.5.dp else 1.dp,
                                color = borderColor,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = CosmicVoid,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "$stepNumber",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) CosmicVoid else MutedSlate,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Right connector
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                when {
                                    index == steps.lastIndex -> Color.Transparent
                                    completedAll || activeStep > stepNumber -> EmeraldPulse
                                    else -> GlassBorder
                                }
                            )
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isCompleted -> EmeraldPulse
                        isCurrent -> StarlightWhite
                        else -> MutedSlate
                    },
                    fontWeight = if (isCurrent || isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DidErrorStatusCard(
    state: AvatarVideoState.Error,
    language: AppLanguage,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val copy = AppStrings.of(language)
    val effectiveKind = if (state.isInsufficientCredits) {
        DidErrorKind.INSUFFICIENT_CREDITS
    } else if (state.isApiKeyMissing) {
        DidErrorKind.MISSING_KEY
    } else {
        state.kind
    }

    val accent = when (effectiveKind) {
        DidErrorKind.INSUFFICIENT_CREDITS,
        DidErrorKind.MISSING_KEY,
        DidErrorKind.FACE_NOT_DETECTED,
        DidErrorKind.RATE_LIMITED,
        DidErrorKind.TIMEOUT -> AmberSpark
        DidErrorKind.UNAUTHORIZED,
        DidErrorKind.NETWORK,
        DidErrorKind.SERVER_ERROR -> RoseAlert
    }

    val errorIcon: ImageVector = when (effectiveKind) {
        DidErrorKind.INSUFFICIENT_CREDITS -> Icons.Default.AccountBalanceWallet
        DidErrorKind.UNAUTHORIZED, DidErrorKind.MISSING_KEY -> Icons.Default.VpnKey
        DidErrorKind.FACE_NOT_DETECTED -> Icons.Default.Face
        DidErrorKind.RATE_LIMITED -> Icons.Default.Speed
        DidErrorKind.TIMEOUT -> Icons.Default.HourglassEmpty
        DidErrorKind.NETWORK -> Icons.Default.WifiOff
        DidErrorKind.SERVER_ERROR -> Icons.Default.ErrorOutline
    }

    val title = when (effectiveKind) {
        DidErrorKind.INSUFFICIENT_CREDITS -> when (language) {
            AppLanguage.GUJARATI -> "અપૂરતા D-ID ક્રેડિટ્સ"
            AppLanguage.HINDI -> "अपर्याप्त D-ID क्रेडिट्स"
            AppLanguage.ENGLISH -> "Insufficient D-ID Credits"
        }
        DidErrorKind.UNAUTHORIZED -> when (language) {
            AppLanguage.GUJARATI -> "D-ID API કી અમાન્ય"
            AppLanguage.HINDI -> "D-ID API कुंजी अमान्य"
            AppLanguage.ENGLISH -> "Invalid D-ID API Key"
        }
        DidErrorKind.MISSING_KEY -> when (language) {
            AppLanguage.GUJARATI -> "D-ID કન્ફિગરેશન બાકી છે"
            AppLanguage.HINDI -> "D-ID कॉन्फ़िगरेशन बाकी है"
            AppLanguage.ENGLISH -> "D-ID Not Configured"
        }
        DidErrorKind.FACE_NOT_DETECTED -> when (language) {
            AppLanguage.GUJARATI -> "અવતારમાં ચહેરો ઓળખાયો નથી"
            AppLanguage.HINDI -> "अवतार में चेहरा नहीं मिला"
            AppLanguage.ENGLISH -> "Face Not Detected"
        }
        DidErrorKind.RATE_LIMITED -> when (language) {
            AppLanguage.GUJARATI -> "થોડી રાહ જુઓ (Rate Limit)"
            AppLanguage.HINDI -> "थोड़ा प्रतीक्षा करें (Rate Limit)"
            AppLanguage.ENGLISH -> "Rate Limit Reached"
        }
        DidErrorKind.TIMEOUT -> when (language) {
            AppLanguage.GUJARATI -> "વિડિઓ રેન્ડર ટાઇમઆઉટ"
            AppLanguage.HINDI -> "वीडियो रेंडर टाइमआउट"
            AppLanguage.ENGLISH -> "Video Render Timed Out"
        }
        DidErrorKind.NETWORK -> when (language) {
            AppLanguage.GUJARATI -> "ઇન્ટરનેટ કનેક્શન ભૂલ"
            AppLanguage.HINDI -> "नेटवर्क कनेक्शन त्रुटि"
            AppLanguage.ENGLISH -> "Network Connection Error"
        }
        DidErrorKind.SERVER_ERROR -> when (language) {
            AppLanguage.GUJARATI -> "વિડિઓ બનાવવામાં ભૂલ"
            AppLanguage.HINDI -> "वीडियो जनरेशन त्रुटि"
            AppLanguage.ENGLISH -> "Video Generation Error"
        }
    }

    val resolutionHint = when (effectiveKind) {
        DidErrorKind.INSUFFICIENT_CREDITS -> when (language) {
            AppLanguage.GUJARATI -> "સૂચન: D-ID Studio એકાઉન્ટમાં ક્રેડિટ્સ ઉમેરીને ફરી કનેક્શન તપાસો."
            AppLanguage.HINDI -> "सुझाव: D-ID Studio खाते में क्रेडिट्स जोड़कर पुनः कनेक्शन जांचें।"
            AppLanguage.ENGLISH -> "Tip: Top up credits in D-ID Studio, then refresh your connection status."
        }
        DidErrorKind.FACE_NOT_DETECTED -> when (language) {
            AppLanguage.GUJARATI -> "સૂચન: સ્પષ્ટ, સીધો ચહેરો દેખાતો હોય તેવો પોટ્રેટ ફોટો અથવા પ્રીસેટ પસંદ કરો."
            AppLanguage.HINDI -> "सुझाव: स्पष्ट सामने वाला चेहरा दिखाने वाला पोर्ट्रेट फोटो या प्रीसेट चुनें।"
            AppLanguage.ENGLISH -> "Tip: Pick a built-in presenter or upload a well-lit, front-facing portrait."
        }
        DidErrorKind.TIMEOUT -> when (language) {
            AppLanguage.GUJARATI -> "સૂચન: ટૂંકી સ્ક્રિપ્ટ સાથે ફરી પ્રયાસ કરો."
            AppLanguage.HINDI -> "सुझाव: छोटी स्क्रिप्ट के साथ फिर से प्रयास करें।"
            AppLanguage.ENGLISH -> "Tip: Try retrying with a slightly shorter script."
        }
        DidErrorKind.UNAUTHORIZED, DidErrorKind.MISSING_KEY -> when (language) {
            AppLanguage.GUJARATI -> "સૂચન: Firebase Cloud Function Secret Manager માં DID_API_KEY અને AI Studio Secrets માં DID_BACKEND_PROXY_URL ચકાસો."
            AppLanguage.HINDI -> "सुझाव: Firebase Cloud Function Secret Manager में DID_API_KEY और AI Studio Secrets में DID_BACKEND_PROXY_URL जांचें।"
            AppLanguage.ENGLISH -> "Tip: Verify DID_API_KEY in Firebase Secret Manager and DID_BACKEND_PROXY_URL in AI Studio Secrets."
        }
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NebulaSurface,
        border = BorderStroke(1.dp, StarlightWhite),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("avatar_video_error_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = errorIcon,
                        contentDescription = null,
                        tint = StarlightWhite,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = StarlightWhite,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (state.httpCode != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CosmicVoid,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.testTag("did_tracker_error_http_badge")
                    ) {
                        Text(
                            text = "HTTP ${state.httpCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StarlightWhite,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = StarlightWhite
            )

            if (resolutionHint != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CosmicVoid.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = resolutionHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            val showRetry = canRetry && !state.isApiKeyMissing && !state.isInsufficientCredits
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showRetry) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("avatar_video_retry_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = copy.retry,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(copy.retry, color = StarlightWhite)
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("avatar_video_dismiss_error_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> "બંધ કરો"
                            AppLanguage.HINDI -> "बंद करें"
                            AppLanguage.ENGLISH -> "Dismiss"
                        },
                        color = SilverMist
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DidVideoPreviewResultCard(
    result: AvatarVideoResult,
    videoDownloadState: VideoDownloadState,
    selectedAspectRatio: VideoAspectRatio,
    onSelectAspectRatio: (VideoAspectRatio) -> Unit,
    language: AppLanguage,
    onDownload: (AvatarVideoResult) -> Unit,
    onSaveToLibrary: (AvatarVideoResult) -> Unit,
    onReset: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val copy = AppStrings.of(language)

    NeonGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("avatar_video_result_card"),
        accentColor = EmeraldPulse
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
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPulse
                )
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "ટોકિંગ અવતાર વિડિઓ તૈયાર છે!"
                        AppLanguage.HINDI -> "टॉकिंग अवतार वीडियो तैयार है!"
                        AppLanguage.ENGLISH -> "Talking Avatar Video Ready!"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = StarlightWhite
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StarlightWhite,
                border = BorderStroke(1.dp, StarlightWhite)
            ) {
                Text(
                    text = "${selectedAspectRatio.ratioLabel} MP4",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicVoid,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Completed pipeline indicator
        DidPipelineStepper(
            activeStep = 4,
            completedAll = true,
            language = language
        )

        Spacer(Modifier.height(10.dp))

        // Metadata chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetadataPill(
                icon = Icons.Default.Tag,
                text = "Job: ${result.talkId}",
                tint = ElectricBlue
            )
            MetadataPill(
                icon = Icons.Default.MovieCreation,
                text = result.voiceId,
                tint = SilverMist
            )
            result.durationSeconds?.let { seconds ->
                MetadataPill(
                    icon = Icons.Default.Timer,
                    text = String.format(Locale.US, "%.1fs", seconds),
                    tint = EmeraldPulse
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Embedded In-App MP4 Video Preview Player with dynamic export aspect-ratio framing
        TalkingAvatarVideoPreviewPlayer(
            videoUrl = result.videoUrl,
            language = language,
            aspectRatio = selectedAspectRatio
        )

        Spacer(Modifier.height(14.dp))

        // Export Aspect Ratio Selector (9:16 Reels/Shorts, 16:9 YouTube, 1:1 Feed, Original)
        VideoAspectRatioSelector(
            selected = selectedAspectRatio,
            language = language,
            onSelect = onSelectAspectRatio,
            testTagPrefix = "did_export_aspect_ratio"
        )

        Spacer(Modifier.height(12.dp))

        // Primary Row: Export MP4 (selected aspect ratio) + Save to Library
        val isDownloading = videoDownloadState is VideoDownloadState.Downloading
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onDownload(result) },
                enabled = !isDownloading,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_download_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.65f))
            ) {
                if (videoDownloadState is VideoDownloadState.Downloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = EmeraldPulse,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${videoDownloadState.progressPercent}%",
                        color = EmeraldPulse,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Export ${selectedAspectRatio.ratioLabel} MP4",
                        tint = EmeraldPulse,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> "${selectedAspectRatio.ratioLabel} નિકાસ"
                            AppLanguage.HINDI -> "${selectedAspectRatio.ratioLabel} एक्सपोर्ट"
                            AppLanguage.ENGLISH -> "Export ${selectedAspectRatio.ratioLabel}"
                        },
                        color = StarlightWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = { onSaveToLibrary(result) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_save_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Default.BookmarkAdded,
                    contentDescription = copy.save,
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = copy.save,
                    color = StarlightWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Export / transcode progress / saved / error feedback
        when (videoDownloadState) {
            is VideoDownloadState.Downloading -> {
                Spacer(Modifier.height(8.dp))
                if (videoDownloadState.stageLabel.isNotBlank()) {
                    Text(
                        text = "${videoDownloadState.stageLabel} (${videoDownloadState.progressPercent}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Spacer(Modifier.height(4.dp))
                }
                LinearProgressIndicator(
                    progress = { (videoDownloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = EmeraldPulse,
                    trackColor = DeepSpace
                )
            }
            is VideoDownloadState.Saved -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${videoDownloadState.aspectRatio.ratioLabel} • ${videoDownloadState.locationLabel}/${videoDownloadState.fileName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPulse
                )
            }
            is VideoDownloadState.Error -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = videoDownloadState.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoseAlert
                )
            }
            VideoDownloadState.Idle -> Unit
        }

        Spacer(Modifier.height(10.dp))

        // Secondary Row: Open Full-Screen + Copy URL + Share
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(result.videoUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(viewIntent)
                    }.onFailure {
                        onShowMessage(
                            when (language) {
                                AppLanguage.GUJARATI -> "બાહ્ય પ્લેયર ખૂલી શક્યું નથી. ડાઉનલોડ અથવા કૉપિ વાપરો."
                                AppLanguage.HINDI -> "बाहरी प्लेयर नहीं खुल सका। डाउनलोड या कॉपी लिंक का उपयोग करें।"
                                AppLanguage.ENGLISH -> "Unable to open external player. Use Download or Copy Link."
                            }
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_watch_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open external player",
                    tint = SilverMist,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when (language) {
                        AppLanguage.GUJARATI -> "ખોલો"
                        AppLanguage.HINDI -> "खोलें"
                        AppLanguage.ENGLISH -> "Open"
                    },
                    color = SilverMist,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "Avatar Video URL", result.videoUrl)
                    onShowMessage(copy.copied)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_copy_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = copy.copy,
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(copy.copy, color = StarlightWhite, maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    sharePlainText(context, "Vishal AI Avatar Video", result.videoUrl)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_share_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = copy.share,
                    tint = NeonPurple,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(copy.share, color = StarlightWhite, maxLines = 1)
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = onReset,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("avatar_video_reset_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.GUJARATI -> "નવો વિડિઓ બનાવો"
                    AppLanguage.HINDI -> "नया वीडियो बनाएं"
                    AppLanguage.ENGLISH -> "Create Another Video"
                },
                color = SilverMist
            )
        }
    }
}

@Composable
private fun MetadataPill(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NebulaSurface,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TalkingAvatarVideoPreviewPlayer(
    videoUrl: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    aspectRatio: VideoAspectRatio = VideoAspectRatio.ORIGINAL
) {
    var isPrepared by remember(videoUrl) { mutableStateOf(false) }
    var isPlaying by remember(videoUrl) { mutableStateOf(false) }
    var playerError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaControllerRef by remember { mutableStateOf<MediaController?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(videoUrl, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                runCatching { mediaControllerRef?.hide() }
                runCatching { videoViewRef?.pause() }
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mediaControllerRef?.hide() }
            runCatching { videoViewRef?.setMediaController(null) }
            runCatching { videoViewRef?.stopPlayback() }
            runCatching { videoViewRef?.suspend() }
            mediaControllerRef = null
            videoViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("avatar_video_preview_player"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val frameWidthModifier = when (aspectRatio) {
            VideoAspectRatio.PORTRAIT_9_16 -> Modifier.widthIn(max = 176.dp)
            VideoAspectRatio.SQUARE_1_1 -> Modifier.widthIn(max = 240.dp)
            VideoAspectRatio.LANDSCAPE_16_9, VideoAspectRatio.ORIGINAL -> Modifier.fillMaxWidth()
        }
        Box(
            modifier = frameWidthModifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio.previewAspectFloat)
                .clip(RoundedCornerShape(14.dp))
                .background(CosmicVoid)
                .border(1.dp, ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (playerError == null) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            mediaControllerRef = controller
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                isPrepared = true
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                isPlaying = false
                            }
                            setOnErrorListener { _, _, _ ->
                                isPrepared = false
                                isPlaying = false
                                playerError = when (language) {
                                    AppLanguage.GUJARATI -> "ઇન-એપ પ્રિવ્યુ ઉપલબ્ધ નથી. નીચે 'ડાઉનલોડ MP4' અથવા 'ખોલો' બટન વાપરો."
                                    AppLanguage.HINDI -> "इन-ऐप प्रीव्यू उपलब्ध नहीं है। नीचे 'डाउनलोड MP4' या 'खोलें' बटन का उपयोग करें।"
                                    AppLanguage.ENGLISH -> "In-app preview unavailable on this device. Use Download MP4 or Open below."
                                }
                                true
                            }
                            setVideoURI(Uri.parse(videoUrl))
                            videoViewRef = this
                        }
                    },
                    update = { view ->
                        videoViewRef = view
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (!isPrepared && playerError == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = ElectricBlue,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.GUJARATI -> "વિડિઓ લોડ થઈ રહ્યો છે..."
                            AppLanguage.HINDI -> "वीडियो लोड हो रहा है..."
                            AppLanguage.ENGLISH -> "Buffering MP4 preview..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist
                    )
                }
            }

            if (playerError != null) {
                Text(
                    text = playerError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        if (playerError == null) {
            OutlinedButton(
                onClick = {
                    val vv = videoViewRef ?: return@OutlinedButton
                    if (vv.isPlaying) {
                        vv.pause()
                        isPlaying = false
                    } else {
                        vv.start()
                        isPlaying = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("avatar_video_toggle_play_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                    tint = ElectricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isPlaying) {
                        when (language) {
                            AppLanguage.GUJARATI -> "વિડિઓ થોભાવો (Pause)"
                            AppLanguage.HINDI -> "वीडियो रोकें (Pause)"
                            AppLanguage.ENGLISH -> "Pause Preview"
                        }
                    } else {
                        when (language) {
                            AppLanguage.GUJARATI -> "ઇન-એપ વિડિઓ ચલાવો (Play)"
                            AppLanguage.HINDI -> "इन-ऐप वीडियो चलाएं (Play)"
                            AppLanguage.ENGLISH -> "Play In-App Preview"
                        }
                    },
                    color = StarlightWhite
                )
            }
        }
    }
}
