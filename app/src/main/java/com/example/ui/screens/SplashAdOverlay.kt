package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SapphireDark
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

/**
 * 5-second App Open Ad overlay — NO instant skip button!
 * Locks Back press during the 5-second countdown, then unlocks a large, prominent,
 * high-contrast 56dp "Reklamı bağla və davam et" button.
 */
@Composable
fun SplashAdOverlay(
    isProUser: Boolean = false,
    onDismiss: () -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var secondsLeft by remember { mutableIntStateOf(5) }
    val canClose = secondsLeft == 0
    val progress by animateFloatAsState(
        targetValue = (5 - secondsLeft) / 5f,
        animationSpec = tween(durationMillis = 850),
        label = "splash_countdown_progress",
    )

    // Block Android Back button until 5 seconds have completed
    BackHandler(enabled = true) {
        if (canClose) onDismiss()
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.quaddoc_icon_fg) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SapphireDark, Color(0xFF091326))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag("splash_ad_overlay"),
    ) {
        // Top row: honest label + countdown indicator (NO skip button!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp),
            ) {
                Text(
                    text = if (isProUser) "DƏSTƏK REKLAMI • ADMOB" else "REKLAM • ADMOB APP OPEN",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            Surface(
                color = if (canClose) SuccessGreen.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canClose) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hazırdır",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6EE7B7),
                        )
                    } else {
                        Icon(
                            Icons.Outlined.LockClock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$secondsLeft san.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // Center content card
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.quaddoc_icon_fg,
                contentDescription = "QuadDoc loqosu",
                placeholder = iconPreview,
                error = iconPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "QuadDoc",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "DOCX, XLSX, PPTX, PDF Editor",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
            )

            Spacer(Modifier.height(26.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        CircularProgressIndicator(
                            progress = { progress },
                            strokeWidth = 5.dp,
                            color = if (canClose) Color(0xFF34D399) else SapphirePrimary,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(64.dp),
                        )
                        Text(
                            text = if (canClose) "✓" else secondsLeft.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (canClose) "Reklam tamamlandı" else "5 saniyəlik Açılış Reklamı",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isProUser) {
                            "Pro istifadəçi olaraq tətbiqə dəstək məqsədilə bu reklamı aktiv etmisiniz. İstənilən vaxt Ayarlar bölməsindən bağlaya bilərsiniz."
                        } else {
                            "Pulsuz istifadənin davam etməsi üçün reklam 5 saniyə göstərilir. Müddət bitdikdə aşağıdakı böyük Bağla düyməsi aktivləşəcək."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.74f),
                        textAlign = TextAlign.Center,
                    )
                    if (!isProUser) {
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            onClick = {
                                if (canClose) {
                                    onDismiss()
                                    onUpgradeClick()
                                }
                            },
                            enabled = canClose,
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Pro haqqında məlumat",
                                color = if (canClose) GoldAccent else GoldAccent.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }

        // Bottom large prominent Close button (active ONLY after 5 seconds)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onDismiss,
                enabled = canClose,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = SapphireDark,
                    disabledContainerColor = Color.White.copy(alpha = 0.16f),
                    disabledContentColor = Color.White.copy(alpha = 0.65f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("close_splash_ad_btn"),
            ) {
                if (canClose) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Reklamı bağla və davam et",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text(
                        text = "Zəhmət olmasa gözləyin ($secondsLeft san.)",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Login yoxdur • Su nişanı pulsuz • Fayllar cihazda qalır",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
    }
}
