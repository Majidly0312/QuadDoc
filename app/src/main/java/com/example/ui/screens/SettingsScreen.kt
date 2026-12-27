package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppThemeMode
import com.example.data.local.UserPrefsState
import com.example.ui.components.QuadDocLogoMark
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.GoldAccent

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
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header matching Showcase screen #4
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = "Ayarlar",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Section: General (Ümumi)
        item {
            SectionCaption("Ümumi")
            Spacer(Modifier.height(8.dp))
            SettingsGroupCard {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Görünüş (Tema)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(10.dp))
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.BrandingWatermark,
                    title = "Su nişanı dizayneri",
                    subtitle = "100% Pulsuz • Mətn, rəng, ölçü və mövqe",
                    onClick = onOpenWatermarkDesigner,
                    modifier = Modifier.testTag("settings_watermark_row"),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.WorkspacePremium,
                    title = if (prefs.isProPreview) "QuadDoc Pro (Aktiv)" else "QuadDoc Pro planı",
                    subtitle = if (prefs.isProPreview) "Bütün alətlər aktivdir" else "İmza, əlavə blanklar və reklamsız seçim",
                    iconTint = GoldAccent,
                    onClick = onOpenPro,
                )
            }
        }

        // Section: Ads & Support
        item {
            SectionCaption("Reklam və Dəstək")
            Spacer(Modifier.height(8.dp))
            SettingsGroupCard {
                SettingsSwitchRow(
                    title = "Banner reklamları",
                    subtitle = "Yalnız ekranın aşağısında, maneəsiz",
                    checked = prefs.showBannerAds,
                    onCheckedChange = onBannerToggle,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Açılış reklamı (5 san.)",
                    subtitle = "Keç düyməsiz • Sayğac bitdikdə bağlanır",
                    checked = prefs.showOpenAdOnLaunch,
                    onCheckedChange = onOpenAdToggle,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Pro olduqda da reklam göstər",
                    subtitle = "İstəyə bağlı tətbiqə dəstək rejimi",
                    checked = prefs.showAdEvenIfPro,
                    onCheckedChange = onShowAdEvenIfProToggle,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.PlayCircleOutline,
                    title = "Açılış reklamını sınaqdan keçir",
                    subtitle = "5 saniyəlik sayğacı dərhal önizlə",
                    onClick = onPreviewOpenAd,
                )
            }
        }

        // Section: About (Haqqında) matching Showcase screen #4 logo card
        item {
            SectionCaption("Haqqında")
            Spacer(Modifier.height(8.dp))
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuadDocLogoMark(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("QuadDoc", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "BETA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldBrand,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "Sürüm ${BuildConfig.VERSION_NAME} • $docCount sənəd cihazdadır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Zibil qutusu",
                    subtitle = if (trashCount > 0) "$trashCount silinmiş sənəd bərpa edilə bilər" else "Boşdur",
                    onClick = onOpenTrash,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.CleaningServices,
                    title = "Müvəqqəti keşi təmizlə",
                    subtitle = "Şəxsi fayllarınız toxunulmaz qalır",
                    onClick = onClearCache,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsChevronRow(
                    icon = Icons.Outlined.VerifiedUser,
                    title = "Məxfilik və Təhlükəsizlik",
                    subtitle = "Login yoxdur • 100% cihazda saxlanılır",
                    onClick = {},
                    showChevron = false,
                )
            }
        }

        // Showcase emerald-outlined Share App button
        item {
            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "QuadDoc — Mobil ofis tətbiqi (DOCX, XLSX, PPTX, PDF redaktor və Azərbaycan rəsmi blankları).",
                        )
                    }
                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "QuadDoc-u paylaş")) }
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_app_btn"),
            ) {
                Icon(Icons.Outlined.Share, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tətbiqi paylaş",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showChevron: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = showChevron, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
