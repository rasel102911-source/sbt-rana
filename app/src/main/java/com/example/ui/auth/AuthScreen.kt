package com.example.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.RiyaCyan
import com.example.ui.theme.RiyaEmerald
import com.example.ui.theme.RiyaMidnight
import com.example.ui.theme.RiyaObsidian
import com.example.ui.theme.RiyaOrchid
import com.example.ui.theme.RiyaRose
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onSignedIn: (GoogleSignInResult.Success) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val silent = runCatching { attemptAutoSignIn(context) }.getOrNull()
        if (silent is GoogleSignInResult.Success) {
            onSignedIn(silent)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "auth_orb_pulse")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auth_orb_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RiyaMidnight, RiyaObsidian, RiyaObsidian),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .scale(orbScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                RiyaOrchid.copy(alpha = 0.35f),
                                RiyaCyan.copy(alpha = 0.16f),
                                RiyaObsidian,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = RiyaMidnight,
                    border = BorderStroke(1.5.dp, RiyaCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.size(92.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_riya_fg_1797931086050),
                            contentDescription = "Riya emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Riya · রিয়া",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "আপনার ব্যক্তিগত বাংলা ও ইংরেজি ভয়েস সহচর",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = NotoSansBengaliFontFamily,
                    ),
                    color = RiyaCyan,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "আপনার ভয়েস টিউনিং, মেমোরি ও রুটিন ক্লাউডে সুরক্ষিতভাবে সিঙ্ক করতে Google অ্যাকাউন্ট দিয়ে সাইন ইন করুন।",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = NotoSansBengaliFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FeatureRow(
                        icon = Icons.Outlined.CloudSync,
                        tint = RiyaCyan,
                        text = "মেমোরি ও রুটিন রিয়েল-টাইম ক্লাউড সিঙ্ক",
                    )
                    FeatureRow(
                        icon = Icons.Outlined.RecordVoiceOver,
                        tint = RiyaOrchid,
                        text = "মেয়ে কণ্ঠের পিচ ও স্পিড পছন্দ সব ডিভাইসে সংরক্ষিত",
                    )
                    FeatureRow(
                        icon = Icons.Outlined.Lock,
                        tint = RiyaEmerald,
                        text = "জিরো-ট্রাস্ট প্রাইভেসি — শুধু আপনার অ্যাকাউন্টেই অ্যাক্সেস",
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = RiyaRose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RiyaRose.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = NotoSansBengaliFontFamily,
                        ),
                        color = RiyaRose,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Button(
                onClick = {
                    if (!isLoading) {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            when (val result = signInWithGoogleInteractive(context)) {
                                is GoogleSignInResult.Success -> onSignedIn(result)
                                is GoogleSignInResult.Cancelled -> Unit
                                is GoogleSignInResult.Error -> errorMessage = result.messageBnEn
                            }
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RiyaCyan,
                    contentColor = RiyaObsidian,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = RiyaObsidian,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "সাইন ইন হচ্ছে…",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = NotoSansBengaliFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                } else {
                    Text(
                        text = "Continue with Google",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = NotoSansBengaliFontFamily,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
