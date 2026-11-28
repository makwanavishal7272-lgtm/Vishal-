package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.CosmicBackground
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageSwitcherRow
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.LightGray
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var language by remember { mutableStateOf(AppLanguage.GUJARATI) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val copy = AppStrings.of(language)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Interactive button below remains ready */ },
            scope = scope
        )
    }

    CosmicBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LanguageSwitcherRow(
                    selected = language,
                    onSelect = { language = it }
                )

                Spacer(Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(PureBlack)
                        .border(
                            width = 1.5.dp,
                            color = PureWhite,
                            shape = CircleShape
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vishal_ai_icon_1795803602207),
                        contentDescription = "Vishal AI Agent Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = copy.appBrandTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = copy.appTagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LightGray,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = copy.signInTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = copy.signInSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LightGray
                    )

                    Spacer(Modifier.height(18.dp))

                    FeatureBullet(
                        icon = Icons.Default.Mic,
                        tint = PureWhite,
                        text = when (language) {
                            AppLanguage.GUJARATI -> "Gemini AI ચેટ, ગુજરાતી-હિન્દી-અંગ્રેજી વોઇસ અને નોટ્સ/ટાસ્ક"
                            AppLanguage.HINDI -> "Gemini AI चैट, हिंदी-गुजराती-अंग्रेजी वॉइस और नोट्स/टास्क"
                            AppLanguage.ENGLISH -> "Gemini AI chat, voice I/O, notes, reminders & tasks"
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureBullet(
                        icon = Icons.Default.AutoAwesome,
                        tint = PureWhite,
                        text = when (language) {
                            AppLanguage.GUJARATI -> "10 સોશિયલ મીડિયા ક્રિએટર ટૂલ્સ: રીલ્સ, શોર્ટ્સ, Veo અને SEO"
                            AppLanguage.HINDI -> "10 सोशल मीडिया क्रिएटर टूल्स: रील्स, शॉर्ट्स, Veo और SEO"
                            AppLanguage.ENGLISH -> "10 Social Creator tools: Reels, Shorts, 10s Scenes, Veo & SEO"
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureBullet(
                        icon = Icons.Default.CloudDone,
                        tint = PureWhite,
                        text = when (language) {
                            AppLanguage.GUJARATI -> "Firebase ક્લાઉડમાં સુરક્ષિત પર્સનલ હિસ્ટ્રી અને કન્ટેન્ટ કેલેન્ડર"
                            AppLanguage.HINDI -> "Firebase क्लाउड में सुरक्षित पर्सनल हिस्ट्री और कंटेंट कैलेंडर"
                            AppLanguage.ENGLISH -> "Private per-user Firebase cloud sync & content calendar"
                        }
                    )

                    if (errorMessage != null) {
                        Spacer(Modifier.height(14.dp))
                        ErrorBannerCard(
                            message = errorMessage.orEmpty(),
                            retryLabel = copy.retry,
                            onRetry = { errorMessage = null }
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    NeonGradientButton(
                        text = copy.signInWithGoogle,
                        icon = Icons.AutoMirrored.Filled.Login,
                        isLoading = isLoading,
                        testTagName = "google_sign_in_button",
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureBullet(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PureBlack)
                .border(1.dp, NeutralBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = PureWhite
        )
    }
}
