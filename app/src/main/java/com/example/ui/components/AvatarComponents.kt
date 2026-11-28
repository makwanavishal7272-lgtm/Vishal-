package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AvatarPreference
import com.example.data.AvatarPreset
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import java.io.File

@Composable
fun AvatarPortraitImage(
    preference: AvatarPreference,
    contentDescription: String,
    modifier: Modifier = Modifier,
    presetOverride: AvatarPreset? = null,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color = NeutralBorder
) {
    val activePreset = presetOverride ?: preference.selectedPreset
    val customBitmap: ImageBitmap? = remember(
        activePreset,
        preference.customAvatarPath,
        preference.customAvatarUpdatedAt
    ) {
        if (activePreset == AvatarPreset.CUSTOM && !preference.customAvatarPath.isNullOrBlank()) {
            val file = File(preference.customAvatarPath)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val shape = CircleShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(PureBlack)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = activePreset.drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Animated conversational AI avatar halo that reacts live to listening (RMS audio level),
 * Gemini thinking/streaming, or Text-to-Speech output.
 */
@Composable
fun ConversationalAvatarOrb(
    preference: AvatarPreference,
    contentDescription: String,
    size: Dp,
    isListening: Boolean = false,
    isThinking: Boolean = false,
    isSpeaking: Boolean = false,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "avatar_halo")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_pulse"
    )

    val audioScale by animateFloatAsState(
        targetValue = when {
            isListening -> 1.02f + (rmsLevel.coerceIn(0f, 1f) * 0.16f)
            isSpeaking -> pulse
            isThinking -> pulse
            else -> 1f
        },
        animationSpec = tween(durationMillis = 120),
        label = "avatar_audio_scale"
    )

    val isActive = isListening || isThinking || isSpeaking
    val ringColor = if (isActive) PureWhite else NeutralBorder

    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(size + 10.dp)
                    .scale(audioScale)
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        color = LightGray.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .background(PureWhite.copy(alpha = 0.10f))
            )
        }
        AvatarPortraitImage(
            preference = preference,
            contentDescription = contentDescription,
            borderWidth = if (isActive) 2.dp else 1.5.dp,
            borderColor = ringColor,
            modifier = Modifier.size(size)
        )
    }
}
