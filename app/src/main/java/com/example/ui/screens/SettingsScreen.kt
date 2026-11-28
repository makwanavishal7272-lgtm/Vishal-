package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontWeight
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.AiModelMode
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import java.util.Locale

@Composable
fun SettingsScreen(
    userName: String,
    userEmail: String,
    language: AppLanguage,
    autoSpeak: Boolean,
    speechRate: Float,
    isOnline: Boolean,
    selectedAiModelMode: AiModelMode = AiModelMode.AUTO,
    onSelectAiModelMode: (AiModelMode) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onChangeSpeechRate: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onClearAllChats: () -> Unit,
    onSignOut: () -> Unit
) {
    val copy = AppStrings.of(language)
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = CharcoalSurface,
            title = { Text(copy.clearAllConfirmTitle, color = PureWhite) },
            text = { Text(copy.clearAllConfirmBody, color = LightGray) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllChats()
                    }
                ) {
                    Text(copy.confirm, color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(copy.cancel, color = LightGray)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = copy.navSettings,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )
        }

        // Account Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(PureBlack)
                            .border(1.dp, NeutralBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "User account",
                            tint = PureWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName.ifBlank { "Google User" },
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = LightGray
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isOnline) "Cloud Sync & App Check Active" else "Offline Cache Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PureWhite),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureBlack,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = copy.signOut,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(copy.signOut)
                }
            }
        }

        // Default Language
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Text(
                        text = copy.languageSetting,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(12.dp))
                LanguageSwitcherRow(
                    selected = language,
                    onSelect = onSelectLanguage
                )
            }
        }

        // Voice & TTS Settings
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Text(
                        text = copy.voiceSettings,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = copy.autoSpeakLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LightGray,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoSpeak,
                        onCheckedChange = onToggleAutoSpeak,
                        modifier = Modifier.testTag("settings_autospeak_switch"),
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
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = copy.speechRateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LightGray
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", speechRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite
                    )
                }
                Slider(
                    value = speechRate,
                    onValueChange = onChangeSpeechRate,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = PureWhite,
                        activeTrackColor = PureWhite,
                        inactiveTrackColor = NeutralBorder
                    )
                )
                OutlinedButton(
                    onClick = onTestVoice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_test_voice_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PureWhite),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureBlack,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = copy.testVoice,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(copy.testVoice, color = PureWhite)
                }
            }
        }

        // Gemini AI Engine Model Mode Card
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Text(
                        text = copy.aiEngineSetting,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiModelMode.entries.forEach { mode ->
                        val active = mode == selectedAiModelMode
                        androidx.compose.material3.Surface(
                            onClick = { onSelectAiModelMode(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = PureBlack,
                            border = BorderStroke(
                                if (active) 1.5.dp else 1.dp,
                                if (active) PureWhite else NeutralBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_model_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (active) PureWhite else LightGray,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.title(language),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = mode.subtitle(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LightGray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Data & Security
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = PureWhite
                    )
                    Text(
                        text = "Firebase Security & History",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Protected by Google Sign-In, per-user Firestore rules, and Firebase AI Logic with App Check.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LightGray
                )
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_history_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PureWhite),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureBlack,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = copy.clearAllHistory,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(copy.clearAllHistory)
                }
            }
        }

        // Transparent Capability Notice
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = copy.disclaimerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = copy.disclaimerBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = LightGray
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
