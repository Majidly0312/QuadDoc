package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.DocFormat
import com.example.core.model.formatFileSize
import com.example.data.local.DocumentEntity
import com.example.data.local.RecentSearchEntity
import com.example.ui.FormatFilter
import com.example.ui.components.EmptyDocumentsState
import com.example.ui.components.FormatTileIcon
import com.example.ui.components.QuadDocLogoMark
import com.example.ui.components.QuadDocWordmark
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMintDeep
import com.example.ui.theme.TealMintSoft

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
    onOpenFolder: (String) -> Unit = {},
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
    val totalBytes = remember(allDocs) { allDocs.sumOf { it.sizeBytes } }
    val internalCount = allDocs.size
    val personalCount = remember(allDocs) { allDocs.count { it.folderName == "Şəxsi" } }
    val workCount = remember(allDocs) { allDocs.count { it.folderName == "İş" } }
    val scannedCount = remember(allDocs) { allDocs.count { it.folderName == "Skan Sənədlər" } }
    val recentToShow = remember(documents) { documents.take(6) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Minimal brand header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    QuadDocLogoMark(size = 28.dp)
                    QuadDocWordmark(fontSize = 18.sp)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "BETA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onOpenPro)
                        .testTag("home_pro_chip"),
                    color = if (isProActive) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isProActive) GoldAccent else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Outlined.WorkspacePremium, null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (isProActive) "PRO" else "Pro",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Crisp pill search bar matching Image 1 (Left Phone)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            "Sənədləri axtar…",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Axtar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Təmizlə", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(
                                onClick = onImportClick,
                                modifier = Modifier.testTag("home_open_file_btn"),
                            ) {
                                Icon(
                                    Icons.Outlined.FolderOpen,
                                    contentDescription = "Cihazdan fayl aç",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onCommitSearch(searchQuery) }),
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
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

                if (recentSearches.isNotEmpty() && searchQuery.isNotBlank()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(recentSearches, key = { it.query }) { item ->
                            SuggestionChip(
                                onClick = { onSearchChange(item.query) },
                                icon = { Icon(Icons.Outlined.History, null, modifier = Modifier.size(14.dp)) },
                                label = { Text(item.query, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            )
                        }
                        item {
                            TextButton(onClick = onClearRecentSearches) {
                                Text("Təmizlə", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Recent Files Grouped White Card (exact Image 1 left-phone layout!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Son Fayllar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${allDocs.size} fayl • ${formatFileSize(totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                // Compact filter chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FormatFilter.entries) { filter ->
                        val selected = formatFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    filter.labelAz,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                if (recentToShow.isEmpty()) {
                    EmptyDocumentsState(
                        title = if (searchQuery.isNotBlank()) "Nəticə tapılmadı" else "Hələ sənəd yoxdur",
                        subtitle = "Aşağıdakı + düyməsi ilə yaradın və ya cihazdan fayl açın.",
                        actionLabel = "Fayl aç",
                        onAction = onImportClick,
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recentToShow.forEachIndexed { idx, doc ->
                                val fmt = DocFormat.fromExtension(doc.extension)
                                val displayName = if (doc.title.endsWith(".${doc.extension}", true)) doc.title
                                else "${doc.title}.${doc.extension.lowercase()}"
                                val statusLabel = when {
                                    doc.isEncrypted -> "Parollu"
                                    doc.signatureCount > 0 -> "İmzalı"
                                    idx == 0 || doc.tagList().contains("Dəyişdirilib") -> "Dəyişdirilib"
                                    else -> null
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenDoc(doc) }
                                        .testTag("home_recent_doc_${doc.id}")
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FormatTileIcon(format = fmt, size = 34)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${formatFileSize(doc.sizeBytes)} • ${formatRelativeDate(doc.lastOpenedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (statusLabel != null) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = if (doc.isEncrypted) MaterialTheme.colorScheme.errorContainer
                                            else TealMintSoft,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                if (doc.isEncrypted) {
                                                    Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(11.dp))
                                                }
                                                Text(
                                                    text = statusLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (doc.isEncrypted) MaterialTheme.colorScheme.error else TealMintDeep,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (idx < recentToShow.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Folders 2x2 Grid (exact Image 1 left-phone layout!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Qovluqlar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeFolderTile(
                        title = "Daxili Yaddaş",
                        subtitle = "$internalCount sənəd",
                        tint = Color(0xFF64748B),
                        onClick = { onOpenFolder("Hamısı") },
                        modifier = Modifier.weight(1f),
                    )
                    HomeFolderTile(
                        title = "Şəxsi",
                        subtitle = "$personalCount sənəd",
                        tint = NavyBrand,
                        onClick = { onOpenFolder("Şəxsi") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeFolderTile(
                        title = "İş Sənədləri",
                        subtitle = "$workCount sənəd",
                        tint = TealMintDeep,
                        onClick = { onOpenFolder("İş") },
                        modifier = Modifier.weight(1f),
                    )
                    HomeFolderTile(
                        title = "Skan Sənədlər",
                        subtitle = "$scannedCount sənəd",
                        tint = Color(0xFF475569),
                        onClick = { onOpenFolder("Skan Sənədlər") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Compact Quick Create Row (all major Office formats)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tez Yarat",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quickFormats = listOf(DocFormat.DOCX, DocFormat.XLSX, DocFormat.PPTX, DocFormat.PDF, DocFormat.TXT, DocFormat.MD, DocFormat.CSV)
                    items(quickFormats) { fmt ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCreateFormat(fmt) }
                                .testTag("quick_create_${fmt.ext}"),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FormatTileIcon(format = fmt, size = 26)
                                Text(
                                    text = fmt.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Lightweight quick access strip for Templates & PDF Tools
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenTemplates)
                        .testTag("home_templates_btn"),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("Rəsmi Blanklar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("29 Azərbaycan şablonu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenTools)
                        .testTag("home_tools_btn"),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("PDF Alətləri", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("İmza, Skan, Birləşdir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HomeFolderTile(
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
