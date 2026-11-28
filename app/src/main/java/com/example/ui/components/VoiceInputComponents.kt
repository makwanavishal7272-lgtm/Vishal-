package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.VoiceController
import com.example.core.VoiceRecognitionPhase
import com.example.core.VoiceSessionState
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.MutedGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

class VoiceInputHandle(
    val isActiveForTarget: Boolean,
    val isListeningForTarget: Boolean,
    val isProcessingForTarget: Boolean,
    val onToggleMic: () -> Unit,
    val onStartListening: () -> Unit,
    val onStopAndCommit: () -> Unit,
    val onCancel: () -> Unit
)

@Composable
fun rememberVoiceInputController(
    voiceController: VoiceController,
    targetId: String,
    language: AppLanguage,
    voiceSession: VoiceSessionState,
    onTranscript: (String) -> Unit,
    onError: (String) -> Unit
): VoiceInputHandle {
    val context = LocalContext.current
    val latestLanguage by rememberUpdatedState(language)
    val latestOnTranscript by rememberUpdatedState(onTranscript)
    val latestOnError by rememberUpdatedState(onError)

    DisposableEffect(voiceController, targetId) {
        onDispose {
            voiceController.cancelListeningIfTarget(targetId)
        }
    }

    val recognizerActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                latestOnTranscript(spoken)
            }
        }
    }

    val launchInlineOrFallback: () -> Unit = {
        val lang = latestLanguage
        val launchFallback: () -> Unit = {
            try {
                recognizerActivityLauncher.launch(voiceController.buildRecognizerIntent(lang))
            } catch (_: Exception) {
                latestOnError(localizedVoiceUnavailable(lang))
            }
        }
        voiceController.startListening(
            language = lang,
            targetId = targetId,
            onResult = { spoken -> latestOnTranscript(spoken) },
            onError = { err -> latestOnError(err) },
            onFallbackRequired = launchFallback
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchInlineOrFallback()
        } else {
            latestOnError(localizedMicPermissionMessage(latestLanguage))
        }
    }

    val startWithPermissionCheck: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchInlineOrFallback()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val isActiveForTarget = voiceSession.isActiveFor(targetId)
    val isListeningForTarget = voiceSession.isListeningFor(targetId)
    val isProcessingForTarget = voiceSession.isProcessingFor(targetId)

    return VoiceInputHandle(
        isActiveForTarget = isActiveForTarget,
        isListeningForTarget = isListeningForTarget,
        isProcessingForTarget = isProcessingForTarget,
        onToggleMic = {
            if (isListeningForTarget) {
                voiceController.finishListening()
            } else if (isProcessingForTarget) {
                voiceController.cancelListeningIfTarget(targetId)
            } else {
                startWithPermissionCheck()
            }
        },
        onStartListening = {
            if (!isActiveForTarget) {
                startWithPermissionCheck()
            }
        },
        onStopAndCommit = {
            voiceController.finishListening()
        },
        onCancel = {
            voiceController.cancelListeningIfTarget(targetId)
        }
    )
}

@Composable
fun VoiceMicButton(
    isListening: Boolean,
    isProcessing: Boolean,
    onClick: () -> Unit,
    accentColor: Color = PureWhite,
    contentDescription: String = "Voice Input",
    testTagName: String = "voice_mic_button",
    buttonSize: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier.size(buttonSize),
        contentAlignment = Alignment.Center
    ) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = pulseAlpha))
            )
        }

        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(
                    when {
                        isListening -> PureWhite
                        isProcessing -> CharcoalSurface
                        else -> PureBlack
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isListening || isProcessing -> PureWhite
                        else -> NeutralBorder
                    },
                    shape = CircleShape
                )
                .testTag(testTagName)
        ) {
            when {
                isProcessing -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PureWhite,
                        strokeWidth = 2.dp
                    )
                }
                isListening -> {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = contentDescription,
                        tint = PureBlack
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = contentDescription,
                        tint = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceListeningBanner(
    visible: Boolean,
    voiceSession: VoiceSessionState,
    language: AppLanguage,
    onStopAndCommit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    bannerTestTag: String = "voice_listening_banner"
) {
    val copy = AppStrings.of(language)
    val isProcessing = voiceSession.phase == VoiceRecognitionPhase.PROCESSING

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(bannerTestTag),
            shape = RoundedCornerShape(16.dp),
            color = CharcoalSurface,
            border = BorderStroke(width = 1.dp, color = PureWhite)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VoiceRmsEqualizer(
                    rmsLevel = voiceSession.rmsLevel,
                    isProcessing = isProcessing
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, PureWhite)
                        ) {
                            Text(
                                text = voiceSession.activeLanguage.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlack,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = if (isProcessing) {
                                localizedProcessingLabel(language)
                            } else {
                                copy.voiceListening
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LightGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (voiceSession.partialTranscript.isNotBlank()) {
                        Text(
                            text = voiceSession.partialTranscript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("${bannerTestTag}_transcript")
                        )
                    }
                }

                TextButton(
                    onClick = onStopAndCommit,
                    modifier = Modifier.testTag("${bannerTestTag}_stop")
                ) {
                    Text(
                        text = copy.stopSpeaking,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${bannerTestTag}_cancel")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = copy.cancel,
                        tint = LightGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceRmsEqualizer(
    rmsLevel: Float,
    isProcessing: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "eqWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqPhase"
    )
    val weights = listOf(0.45f, 0.85f, 1.0f, 0.72f, 0.55f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(26.dp)
    ) {
        weights.forEachIndexed { index, weight ->
            val dynamicBoost = if (isProcessing) {
                0.28f + 0.35f * if (index % 2 == 0) phase else (1f - phase)
            } else {
                val wave = if (index % 2 == 0) phase * 0.22f else (1f - phase) * 0.22f
                (rmsLevel.coerceIn(0.08f, 1f) * weight + wave).coerceIn(0.18f, 1f)
            }
            val barHeight by animateDpAsState(
                targetValue = (6 + (dynamicBoost * 18)).dp,
                animationSpec = tween(durationMillis = 90),
                label = "barHeight_$index"
            )
            val barColor = when (index) {
                0, 4 -> MutedGray
                1, 3 -> LightGray
                else -> PureWhite
            }
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

private fun localizedMicPermissionMessage(language: AppLanguage): String = when (language) {
    AppLanguage.GUJARATI -> "વોઇસ ઇનપુટ માટે માઇક્રોફોનની પરવાનગી જરૂરી છે."
    AppLanguage.HINDI -> "वॉइस इनपुट के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।"
    AppLanguage.ENGLISH -> "Microphone permission is needed for voice input."
}

private fun localizedVoiceUnavailable(language: AppLanguage): String = when (language) {
    AppLanguage.GUJARATI -> "આ ડિવાઇસ પર વોઇસ રેકગ્નિશન ઉપલબ્ધ નથી."
    AppLanguage.HINDI -> "इस डिवाइस पर वॉइस रिकग्निशन उपलब्ध नहीं है।"
    AppLanguage.ENGLISH -> "Voice recognition is not available on this device."
}

private fun localizedProcessingLabel(language: AppLanguage): String = when (language) {
    AppLanguage.GUJARATI -> "અવાજ સમજી રહ્યું છે..."
    AppLanguage.HINDI -> "आवाज़ प्रोसेस हो रही है..."
    AppLanguage.ENGLISH -> "Processing speech..."
}
