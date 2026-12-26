package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.DocFormat
import com.example.core.model.formatFileSize
import com.example.data.local.DocumentEntity
import com.example.data.local.RecentSearchEntity
import com.example.ui.FormatFilter
import com.example.ui.components.DocumentListCard
import com.example.ui.components.EmptyDocumentsState
import com.example.ui.components.FormatTileIcon
import com.example.ui.theme.FormatDocx
import com.example.ui.theme.FormatPdf
import com.example.ui.theme.FormatPptx
import com.example.ui.theme.FormatTxt
import com.example.ui.theme.FormatXlsx
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SapphireDark
import com.example.ui.theme.SapphirePrimary

@Composable
fun HomeScreen(
    allDocs: List<DocumentEntity>,
    documents: List<DocumentEntity>,
    recentSearches: List<RecentSearchEntity>,
    searchQuery: String,
    formatFilter: FormatFilter,
    isProActive: Boolean,
    onSearchChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onFilterChange: (FormatFilter) -> Unit,
    onCreateFormat: (DocFormat) -> Unit,
    onImportClick: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenDoc: (DocumentEntity) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onConvertPdf: (DocumentEntity) -> Unit,
    onPrint: (DocumentEntity) -> Unit,
    onShare: (DocumentEntity) -> Unit,
    onRenameRequest: (DocumentEntity) -> Unit,
    onMoveFolderRequest: (DocumentEntity) -> Unit,
    onEditTagsRequest: (DocumentEntity) -> Unit,
    onDeleteRequest: (DocumentEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.quaddoc_icon_fg) else null
    val totalDocCount = allDocs.size
    val totalBytes = remember(allDocs) { allDocs.sumOf { it.sizeBytes } }
    val favCount = remember(allDocs) { allDocs.count { it.isFavorite } }
    val signedCount = remember(allDocs) { allDocs.count { it.signatureCount > 0 } }
    val docxCount = remember(allDocs) { allDocs.count { it.extension.equals("docx", true) } }
    val xlsxCount = remember(allDocs) { allDocs.count { it.extension.equals("xlsx", true) } }
    val pptxCount = remember(allDocs) { allDocs.count { it.extension.equals("pptx", true) } }
    val pdfCount = remember(allDocs) { allDocs.count { it.extension.equals("pdf", true) } }
    val otherCount = remember(allDocs) { (allDocs.size - docxCount - xlsxCount - pptxCount - pdfCount).coerceAtLeast(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = R.drawable.quaddoc_icon_fg,
                        contentDescription = "QuadDoc",
                        placeholder = iconPreview,
                        error = iconPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "QuadDoc",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "DOCX, XLSX, PPTX, PDF Editor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(onClick = onOpenPro)
                            .testTag("home_pro_badge"),
                        color = if (isProActive) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.WorkspacePremium,
                                contentDescription = "QuadDoc Pro",
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isProActive) "PRO" else "Pro",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(
                        onClick = onImportClick,
                        modifier = Modifier.testTag("home_import_btn"),
                    ) {
                        Icon(
                            Icons.Outlined.FileOpen,
                            contentDescription = "Cihazdan fayl aç",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Search Bar + Recent Searches
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Sənəd, format, etiket və ya qovluq axtar…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Təmizlə")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (searchQuery.isNotBlank()) onCommitSearch(searchQuery.trim())
                    }),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                )
                if (recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(recentSearches, key = { it.query }) { rec ->
                                SuggestionChip(
                                    onClick = { onSearchChange(rec.query) },
                                    icon = { Icon(Icons.Outlined.History, null, modifier = Modifier.size(14.dp)) },
                                    label = { Text(rec.query, maxLines = 1) },
                                )
                            }
                        }
                        TextButton(onClick = onClearRecentSearches) {
                            Text("Sil", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Compact Document Analytics Card
        if (allDocs.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AnalyticsStat("Sənəd", totalDocCount.toString(), Modifier.weight(1f))
                            AnalyticsStat("Həcm", formatFileSize(totalBytes), Modifier.weight(1f))
                            AnalyticsStat("Seçilmiş", favCount.toString(), Modifier.weight(1f))
                            AnalyticsStat("İmzalı", signedCount.toString(), Modifier.weight(1f))
                        }
                        // Stacked horizontal format distribution bar
                        val sum = allDocs.size.toFloat().coerceAtLeast(1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            if (docxCount > 0) Box(Modifier.weight(docxCount / sum).fillMaxHeight().background(FormatDocx))
                            if (xlsxCount > 0) Box(Modifier.weight(xlsxCount / sum).fillMaxHeight().background(FormatXlsx))
                            if (pptxCount > 0) Box(Modifier.weight(pptxCount / sum).fillMaxHeight().background(FormatPptx))
                            if (pdfCount > 0) Box(Modifier.weight(pdfCount / sum).fillMaxHeight().background(FormatPdf))
                            if (otherCount > 0) Box(Modifier.weight(otherCount / sum).fillMaxHeight().background(FormatTxt))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FormatLegendDot("DOCX $docxCount", FormatDocx)
                            FormatLegendDot("XLSX $xlsxCount", FormatXlsx)
                            FormatLegendDot("PPTX $pptxCount", FormatPptx)
                            FormatLegendDot("PDF $pdfCount", FormatPdf)
                        }
                    }
                }
            }
        }

        // Quick Create 2x2 Quad Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sürətli əməliyyatlar",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickFormatTile(
                        format = DocFormat.DOCX,
                        subtitle = "Yeni mətn",
                        onClick = { onCreateFormat(DocFormat.DOCX) },
                        modifier = Modifier.weight(1f).testTag("quick_docx"),
                    )
                    QuickFormatTile(
                        format = DocFormat.XLSX,
                        subtitle = "Yeni cədvəl",
                        onClick = { onCreateFormat(DocFormat.XLSX) },
                        modifier = Modifier.weight(1f).testTag("quick_xlsx"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickFormatTile(
                        format = DocFormat.PPTX,
                        subtitle = "Yeni slayd",
                        onClick = { onCreateFormat(DocFormat.PPTX) },
                        modifier = Modifier.weight(1f).testTag("quick_pptx"),
                    )
                    // 4th tile navigates straight to PDF Scanner / Toolkit
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenTools)
                            .testTag("quick_scan_pdf"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSystemInDarkTheme()) DocFormat.PDF.darkTint else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSystemInDarkTheme()) DocFormat.PDF.darkTint else DocFormat.PDF.lightTint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.DocumentScanner,
                                    contentDescription = "Skan / PDF",
                                    tint = FormatPdf,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Skan / PDF", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    "Alətlər və imza",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Differentiator Banner: 29 Azerbaijani Official Templates
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(colors = listOf(SapphirePrimary, SapphireDark)))
                    .clickable(onClick = onOpenTemplates)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("az_templates_banner"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "29 Azərbaycan rəsmi blankı",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ərizə, etibarnamə, akt, müqavilə, CV, qaimə və hesabatlar — doldur və PDF et.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(color = Color.White, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "Bax",
                            style = MaterialTheme.typography.labelLarge,
                            color = SapphireDark,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Filter Chips + Recents Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Son açılanlar ($totalDocCount)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (formatFilter != FormatFilter.ALL || searchQuery.isNotEmpty()) {
                        TextButton(onClick = {
                            onFilterChange(FormatFilter.ALL)
                            onSearchChange("")
                        }) { Text("Sıfırla") }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FormatFilter.entries) { filter ->
                        val selected = filter == formatFilter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.labelAz) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Document List or Empty State
        if (documents.isEmpty()) {
            item {
                EmptyDocumentsState(
                    title = if (searchQuery.isNotBlank()) "Nəticə tapılmadı" else "Bu bölmədə sənəd yoxdur",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Fərqli açar söz yoxlayın və ya yeni sənəd yaradın."
                    } else {
                        "Yuxarıdakı düymələrdən yeni sənəd yaradın və ya cihazdan fayl idxal edin."
                    },
                    actionLabel = "Cihazdan aç",
                    onAction = onImportClick,
                )
            }
        } else {
            items(documents, key = { it.id }) { doc ->
                DocumentListCard(
                    doc = doc,
                    onOpen = { onOpenDoc(doc) },
                    onToggleFavorite = { onToggleFavorite(doc) },
                    onConvertPdf = { onConvertPdf(doc) },
                    onPrint = { onPrint(doc) },
                    onShare = { onShare(doc) },
                    onRename = { onRenameRequest(doc) },
                    onMoveFolder = { onMoveFolderRequest(doc) },
                    onEditTags = { onEditTagsRequest(doc) },
                    onDelete = { onDeleteRequest(doc) },
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AnalyticsStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FormatLegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickFormatTile(
    format: DocFormat,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) format.darkTint else MaterialTheme.colorScheme.outlineVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatTileIcon(format = format, size = 40)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = format.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
