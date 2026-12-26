package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppThemeMode
import com.example.data.local.UserPrefsState
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SuccessGreen

@Composable
fun SettingsScreen(
    prefs: UserPrefsState,
    docCount: Int,
    trashCount: Int,
    onThemeChange: (AppThemeMode) -> Unit,
    onBannerToggle: (Boolean) -> Unit,
    onOpenAdToggle: (Boolean) -> Unit,
    onShowAdEvenIfProToggle: (Boolean) -> Unit,
    onPreviewOpenAd: () -> Unit,
    onOpenWatermarkDesigner: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenPro: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Ayarlar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Su nişanı, görünüş, reklam modeli və məxfilik tənzimləmələri",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Pro Status Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (prefs.isProPreview) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (prefs.isProPreview) "QuadDoc Pro (Sınaq aktiv)" else "QuadDoc Pulsuz",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (prefs.isProPreview) "Su nişanı pulsuz • Reklamlar isteğe bağlıdır"
                                else "Bütün alətlər & su nişanı açıq • Reklam dəstəkli",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = onOpenPro,
                        modifier = Modifier.testTag("settings_pro_btn"),
                    ) {
                        Text(if (prefs.isProPreview) "İdarə et" else "Ətraflı")
                    }
                }
            }
        }

        // FREE PDF Watermark Designer Card
        item {
            SettingsSectionCard(title = "PDF Su Nişanı (Pulsuz)", icon = Icons.Outlined.BrandingWatermark) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.watermark.enabled) "Aktiv • ${prefs.watermark.position.labelAz}"
                            else "Bağlıdır (PDF-lər təmiz ixrac olunur)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = if (prefs.watermark.enabled) "Mətn: “${prefs.watermark.text}” • ${(prefs.watermark.opacity * 100).toInt()}%"
                            else "Mətni, mövqeni, rəngi və şəffaflığı pulsuz tənzimləyin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "PULSUZ",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenWatermarkDesigner,
                    modifier = Modifier.fillMaxWidth().testTag("settings_watermark_btn"),
                ) {
                    Icon(Icons.Outlined.BrandingWatermark, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Su nişanı dizaynerini aç")
                }
            }
        }

        // Appearance
        item {
            SettingsSectionCard(title = "Görünüş", icon = Icons.Outlined.Palette) {
                Text(text = "Tətbiq teması", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.labelAz) },
                        )
                    }
                }
            }
        }

        // Monetization / Ad Settings
        item {
            SettingsSectionCard(title = "Reklam modeli (AdMob)", icon = Icons.Outlined.PlayCircleOutline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("5 san. açılış reklamı", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Keç düyməsi yoxdur; 5 san. sonra böyük Bağla düyməsi açılır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = prefs.showOpenAdOnLaunch, onCheckedChange = onOpenAdToggle)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pro rejimdə də dəstək üçün açılış reklamı", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Pro istifadəçi istəsə girişdə 5 san. dəstək reklamını saxlaya bilər",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = prefs.showAdEvenIfPro, onCheckedChange = onShowAdEvenIfProToggle)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daxili banner reklam", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Yalnız siyahı ekranlarının altında, redaktordan kənar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = prefs.showBannerAds, onCheckedChange = onBannerToggle)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onPreviewOpenAd,
                    modifier = Modifier.fillMaxWidth().testTag("preview_open_ad_btn"),
                ) {
                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Açılış reklamını indi yoxla (5 san.)")
                }
            }
        }

        // Privacy & Storage
        item {
            SettingsSectionCard(title = "Məxfilik və Yaddaş", icon = Icons.Outlined.VerifiedUser) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "100% LOKAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$docCount aktiv sənəd • AES-256 qoruma",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Hesab və giriş (login) yoxdur. Fayllarınız heç bir serverə yüklənmir. Qalereya və kamera icazəsiz sistem seçiciləri (Photo Picker / SAF) ilə açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenTrash,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.RestoreFromTrash, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Zibil ($trashCount)")
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CleaningServices, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Keşi təmizlə")
                    }
                }
            }
        }

        // About / Architecture Note
        item {
            SettingsSectionCard(title = "QuadDoc haqqında", icon = Icons.Outlined.Info) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Versiya ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Surface(
                        color = GoldAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "BETA",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "29 Azərbaycan rəsmi blankı, PDF birləşdirmə/ayırma, şəkil skaneri, barmaqla imza və möhür, pulsuz su nişanı dizayneri, AES-256 parol qoruması, DOCX undo/redo və şrift üslubları, XLSX qrafik və 10 formula, PPTX slayd sxemləri və Zibil qutusu — hamısı yüngül oflayn arxitekturada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
