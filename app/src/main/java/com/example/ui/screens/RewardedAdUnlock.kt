package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMint
import kotlinx.coroutines.delay

/**
 * Non-intrusive Pro features that can ALSO be unlocked once per action by watching 1 rewarded ad.
 * Note: Basic editing, saving, reading math/matrices, printing, sharing, and Watermarks stay 100% FREE.
 */
enum class PremiumFeature(
    val titleAz: String,
    val descriptionAz: String,
) {
    PDF_TEXT_EDIT(
        titleAz = "PDF mətninin birbaşa redaktəsi",
        descriptionAz = "PDF daxilindəki yazıları birbaşa dəyişin, yeni mətn bloku əlavə edin və vektor olaraq saxlayın.",
    ),
    MATH_BUILDER(
        titleAz = "Matris və Düstur Konstruktoru",
        descriptionAz = "İnteraktiv cədvəllə 2×2–4×4 matris, determinant, kəsr, kök və inteqral qurun.",
    ),
    FORMAT_PAINTER(
        titleAz = "Format Kopyalama (Fırça)",
        descriptionAz = "Bir abzasın şrift, rəng və stilini bir toxunuşla digər abzasa köçürün.",
    ),
    TABLE_INSERT(
        titleAz = "Word Cədvəl Əlavə Etmə",
        descriptionAz = "Sənəd daxilinə başlıqlı və çərçivəli redaktə edilə bilən cədvəllər əlavə edin.",
    ),
    PAGE_ROTATE_DELETE(
        titleAz = "PDF Səhifə Çevirmə və Silmə",
        descriptionAz = "PDF səhifələrini 90° çevirin və ya lazımsız səhifələri təmiz silin.",
    ),
}

/**
 * Pure Kotlin single-use rewarded-ad unlock tracker (1 ad = 1 action unlock).
 * Unit-testable without Android dependencies.
 */
class RewardedUnlockTracker {
    private val oneTimeGrants = mutableMapOf<PremiumFeature, Int>()

    fun grantOneUse(feature: PremiumFeature) {
        oneTimeGrants[feature] = (oneTimeGrants[feature] ?: 0) + 1
    }

    fun availableUses(feature: PremiumFeature): Int = oneTimeGrants[feature] ?: 0

    fun canUse(feature: PremiumFeature, isPro: Boolean): Boolean =
        isPro || availableUses(feature) > 0

    fun consumeIfNeeded(feature: PremiumFeature, isPro: Boolean): Boolean {
        if (isPro) return true
        val left = oneTimeGrants[feature] ?: 0
        if (left <= 0) return false
        if (left == 1) oneTimeGrants.remove(feature) else oneTimeGrants[feature] = left - 1
        return true
    }
}

@Composable
fun RewardedAdUnlockDialog(
    feature: PremiumFeature,
    onWatchAdComplete: () -> Unit,
    onUpgradePro: () -> Unit,
    onDismiss: () -> Unit,
) {
    var watchingAd by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(5) }
    var adFinished by remember { mutableStateOf(false) }

    LaunchedEffect(watchingAd) {
        if (watchingAd) {
            secondsLeft = 5
            adFinished = false
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
            }
            adFinished = true
            delay(350L)
            onWatchAdComplete()
        }
    }

    Dialog(
        onDismissRequest = { if (!watchingAd) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !watchingAd, dismissOnClickOutside = !watchingAd),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!watchingAd) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(50.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, null, tint = GoldAccent, modifier = Modifier.size(28.dp))
                        }
                    }

                    Text(
                        text = feature.titleAz,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = feature.descriptionAz,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        color = TealMint.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Hər dəfə 1 qısa reklam izləyərək bu funksiyanı pulsuz istifadə edə bilərsiniz.",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyBrand,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }

                    Button(
                        onClick = { watchingAd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TealMint, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rewarded_watch_btn"),
                    ) {
                        Icon(Icons.Outlined.PlayCircle, null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("1 reklam izlə — pulsuz aç", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onUpgradePro,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                    ) {
                        Icon(Icons.Outlined.WorkspacePremium, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("QuadDoc Pro-ya keç (limitsiz)")
                    }

                    TextButton(onClick = onDismiss) {
                        Text("İndi yox")
                    }
                } else {
                    Surface(
                        color = NavyBrand,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (adFinished) {
                                Icon(Icons.Outlined.CheckCircle, null, tint = TealMint, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("Funksiya açıldı!", color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Text("REKLAM", color = TealMint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "QuadDoc Pro — Sürətli, reklamsız ofis",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Açılmasına $secondsLeft san. qaldı…",
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { ((5 - secondsLeft) / 5f).coerceIn(0f, 1f) },
                        color = TealMint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                }
            }
        }
    }
}
