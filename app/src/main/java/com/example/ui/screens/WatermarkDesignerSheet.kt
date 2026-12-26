package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.WatermarkConfig
import com.example.core.docengine.WatermarkPosition
import com.example.ui.components.parseHexSafe

private val WM_COLORS = listOf("64748B", "1D4ED8", "DC2626", "059669", "0F172A")

/**
 * 100% FREE customizable PDF Watermark Designer with live A4 preview!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkDesignerSheet(
    initialConfig: WatermarkConfig,
    onDismiss: () -> Unit,
    onSave: (WatermarkConfig) -> Unit,
    onApplyToExistingPdf: ((WatermarkConfig) -> Unit)? = null,
) {
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    val previewColor = parseHexSafe(config.colorHex).copy(alpha = config.opacity.coerceIn(0.1f, 0.85f))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Su Nişanı Dizayneri", style = MaterialTheme.typography.titleLarge)
                        Surface(color = Color(0xFF059669).copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "PULSUZ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF059669),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        "PDF ixracında su nişanını istədiyiniz kimi açıb-bağlayın",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { config = config.copy(enabled = it) },
                )
            }

            // Live mini A4 Preview
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth(0.55f).height(8.dp).background(Color(0xFFE2E8F0), RoundedCornerShape(4.dp)))
                        Box(Modifier.fillMaxWidth(0.92f).height(6.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp)))
                        Box(Modifier.fillMaxWidth(0.84f).height(6.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp)))
                        Box(Modifier.fillMaxWidth(0.75f).height(6.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp)))
                        Box(Modifier.fillMaxWidth(0.88f).height(6.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp)))
                    }
                    if (config.enabled && config.text.isNotBlank()) {
                        val align = when (config.position) {
                            WatermarkPosition.BOTTOM -> Alignment.BottomStart
                            WatermarkPosition.TOP -> Alignment.TopEnd
                            WatermarkPosition.DIAGONAL -> Alignment.Center
                        }
                        Text(
                            text = config.text,
                            color = previewColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = when (config.position) {
                                WatermarkPosition.DIAGONAL -> (config.fontSizeSp * 1.1f).coerceIn(14f, 28f).sp
                                else -> 11.sp
                            },
                            modifier = Modifier
                                .align(align)
                                .then(if (config.position == WatermarkPosition.DIAGONAL) Modifier.rotate(-22f) else Modifier),
                        )
                    } else {
                        Text(
                            text = "Su nişanı bağlıdır",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = config.text,
                onValueChange = { config = config.copy(text = it) },
                label = { Text("Su nişanı mətni (məs: Məxfi, Qaralama)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Mövqe", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WatermarkPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = config.position == pos,
                        onClick = { config = config.copy(position = pos) },
                        label = { Text(pos.labelAz) },
                    )
                }
            }

            Text("Rəng", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WM_COLORS.forEach { hex ->
                    val c = parseHexSafe(hex)
                    val active = config.colorHex.equals(hex, true)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (active) 3.dp else 0.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { config = config.copy(colorHex = hex) },
                    )
                }
            }

            Column {
                Text("Şəffaflıq: ${(config.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = config.opacity,
                    onValueChange = { config = config.copy(opacity = it) },
                    valueRange = 0.1f..0.8f,
                )
            }

            Column {
                Text("Ölçü: ${config.fontSizeSp} pt", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = config.fontSizeSp.toFloat(),
                    onValueChange = { config = config.copy(fontSizeSp = it.toInt()) },
                    valueRange = 12f..36f,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Ləğv et") }
                Button(
                    onClick = { onSave(config) },
                    modifier = Modifier.weight(1.3f).height(48.dp),
                ) { Text("Standart saxla") }
            }

            if (onApplyToExistingPdf != null && config.enabled && config.text.isNotBlank()) {
                OutlinedButton(
                    onClick = { onApplyToExistingPdf(config) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Bu PDF-ə indi tətbiq et") }
            }
        }
    }
}
