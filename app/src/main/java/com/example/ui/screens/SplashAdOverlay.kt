package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.QuadDocLogoMark
import com.example.ui.components.QuadDocWordmark
import com.example.ui.theme.CanvasLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InkMutedLight
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMint
import com.example.ui.theme.TealMintDeep
import com.example.ui.theme.TealMintSoft
import kotlinx.coroutines.delay

/**
 * Lightweight, crisp brand-matched 5-second App Open Ad overlay.
 * NO instant skip button — locks Back press for 5 seconds, then unlocks a prominent 56dp close button.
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

    BackHandler(enabled = true) {
        if (canClose) onDismiss()
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasLight)
            .testTag("splash_ad_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color(0xFFE6EEF6),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = if (isProUser) "DƏSTƏK REKLAMI" else "REKLAM • ADMOB",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyBrand,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Surface(
                    color = if (canClose) TealMintSoft else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (canClose) Icons.Outlined.Close else Icons.Outlined.LockClock,
                            contentDescription = null,
                            tint = if (canClose) TealMintDeep else NavyBrand,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (canClose) "Hazırdır" else "$secondsLeft san.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (canClose) TealMintDeep else NavyBrand,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 360.dp),
            ) {
                QuadDocLogoMark(size = 84.dp)
                Spacer(Modifier.height(14.dp))
                QuadDocWordmark(fontSize = 30.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Mobil Ofis Paketi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyBrand.copy(alpha = 0.78f),
                )

                Spacer(Modifier.height(24.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    color = TealMint,
                    trackColor = Color(0xFFDDE5EE),
                    modifier = Modifier
                        .width(156.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (canClose) {
                        "Reklam tamamlandı — davam edə bilərsiniz."
                    } else if (isProUser) {
                        "Pro dəstək reklamı • $secondsLeft san. qaldı"
                    } else {
                        "Pulsuz istifadə üçün reklam • $secondsLeft san. qaldı"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMutedLight,
                    textAlign = TextAlign.Center,
                )

                if (!isProUser) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            if (canClose) {
                                onDismiss()
                                onUpgradeClick()
                            }
                        },
                        enabled = canClose,
                    ) {
                        Icon(Icons.Outlined.WorkspacePremium, null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Pro plan haqqında",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (canClose) NavyBrand else InkMutedLight.copy(alpha = 0.55f),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onDismiss,
                    enabled = canClose,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyBrand,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFCBD5E1),
                        disabledContentColor = NavyBrand.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("close_splash_ad_btn"),
                ) {
                    if (canClose) {
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(20.dp))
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
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.VerifiedUser, null, tint = TealMintDeep, modifier = Modifier.size(13.dp))
                    Text(
                        text = "Login yoxdur • Su nişanı pulsuz • Oflayn",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMutedLight,
                    )
                }
            }
        }
    }
}
