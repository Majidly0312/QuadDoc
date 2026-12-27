package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.QuadDocLogoMark
import com.example.ui.components.QuadDocWordmark
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnEmeraldDark
import kotlinx.coroutines.delay

/**
 * Showcase-styled 5-second App Open Ad overlay — NO instant skip button!
 * Locks Back press during the 5-second countdown, then unlocks a prominent 56dp
 * "Reklamı bağla və davam et" button.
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
            .background(ObsidianBg)
            .testTag("splash_ad_overlay"),
    ) {
        // Subtle architectural diagonal emerald sheen matching QuadDoc showcase screen #1
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.35f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.52f)
                    lineTo(w * 0.1f, h * 0.72f)
                    close()
                },
                color = Color(0xFF153222).copy(alpha = 0.28f),
            )
            drawPath(
                path = Path().apply {
                    moveTo(0f, h * 0.65f)
                    lineTo(w * 0.65f, h)
                    lineTo(0f, h)
                    close()
                },
                color = Color(0xFF11291C).copy(alpha = 0.24f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: honest AdMob label + locked countdown indicator (NO skip button!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = if (isProUser) "DƏSTƏK REKLAMI" else "REKLAM • ADMOB",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5C4BF),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Surface(
                    color = if (canClose) EmeraldBrand.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (canClose) Icons.Outlined.Close else Icons.Outlined.LockClock,
                            contentDescription = null,
                            tint = if (canClose) EmeraldBrand else Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (canClose) "Hazırdır" else "$secondsLeft san.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (canClose) EmeraldBrand else Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Centered QuadDoc Brand Showcase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 380.dp),
            ) {
                QuadDocLogoMark(size = 96.dp)
                Spacer(Modifier.height(18.dp))
                QuadDocWordmark(fontSize = 36.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bax. Redaktə et. Daha çox.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFA9B9B3),
                    letterSpacing = 0.6.sp,
                )

                Spacer(Modifier.height(28.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    color = EmeraldBrand,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .width(148.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (canClose) {
                        "Reklam tamamlandı — davam edə bilərsiniz."
                    } else if (isProUser) {
                        "Pro dəstək reklamı • $secondsLeft saniyə qaldı"
                    } else {
                        "Pulsuz istifadə üçün reklam • $secondsLeft saniyə qaldı"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF93A59E),
                    textAlign = TextAlign.Center,
                )

                if (!isProUser) {
                    Spacer(Modifier.height(8.dp))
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
                            text = "Pro plan haqqında",
                            color = if (canClose) GoldAccent else GoldAccent.copy(alpha = 0.45f),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Prominent 56dp Close button — unlocked ONLY at 0 seconds
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onDismiss,
                    enabled = canClose,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBrand,
                        contentColor = OnEmeraldDark,
                        disabledContainerColor = Color.White.copy(alpha = 0.1f),
                        disabledContentColor = Color.White.copy(alpha = 0.55f),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldBrand,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Login yoxdur • Su nişanı pulsuz • Oflayn",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF8CA099),
                    )
                }
            }
        }
    }
}
