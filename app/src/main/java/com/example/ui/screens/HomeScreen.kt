package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.DocFormat
import com.example.core.model.formatFileSize
import com.example.data.local.DocumentEntity
import com.example.data.local.RecentSearchEntity
import com.example.ui.FormatFilter
import com.example.ui.components.DocumentListCard
import com.example.ui.components.EmptyDocumentsState
import com.example.ui.components.FormatTileIcon
import com.example.ui.components.QuadDocWordmark
import com.example.ui.theme.DocxBlue
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.GoldAccent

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
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotBlank()) }
    val totalBytes = remember(allDocs) { allDocs.sumOf { it.sizeBytes } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Minimal Showcase Header: QuadDoc wordmark + Search toggle + Pro badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuadDocWordmark(fontSize = 26.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { searchExpanded = !searchExpanded },
                        modifier = Modifier.testTag("home_search_toggle"),
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = "Axtarış",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isProActive) "PRO" else "Pro",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isProActive) GoldAccent else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Collapsible Search Bar + Recent Searches
        item {
            AnimatedVisibility(visible = searchExpanded || searchQuery.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Sənəd adı və ya etiket axtar…") },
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
                        keyboardActions = KeyboardActions(onSearch = { onCommitSearch(searchQuery) }),
                        shape = RoundedCornerShape(14.dp),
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

                    if (recentSearches.isNotEmpty() && searchQuery.isBlank()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(recentSearches, key = { it.query }) { item ->
                                SuggestionChip(
                                    onClick = { onSearchChange(item.query) },
                                    icon = { Icon(Icons.Outlined.History, null, modifier = Modifier.size(15.dp)) },
                                    label = { Text(item.query) },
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
        }

        // Showcase 3 Quick-Action Tiles (Open File | Templates | Scan/PDF Tools)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Folder,
                    iconTint = EmeraldBrand,
                    label = "Fayl aç",
                    onClick = onImportClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_file_btn"),
                )
                QuickActionTile(
                    icon = Icons.Filled.Article,
                    iconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    label = "Rəsmi blank",
                    onClick = onOpenTemplates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_templates_btn"),
                )
                QuickActionTile(
                    icon = Icons.Filled.DocumentScanner,
                    iconTint = DocxBlue,
                    label = "Skan / PDF",
                    onClick = onOpenTools,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tools_btn"),
                )
            }
        }

        // Compact Microsoft Office-Style Quick Create Row (W / X / P / T / CSV)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val formats = listOf(DocFormat.DOCX, DocFormat.XLSX, DocFormat.PPTX, DocFormat.TXT, DocFormat.CSV)
                items(formats) { fmt ->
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FormatTileIcon(format = fmt, size = 30)
                            Text(
                                text = "+ ${fmt.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // Recent Files Section Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Son sənədlər",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${allDocs.size} fayl • ${formatFileSize(totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FormatFilter.entries) { filter ->
                        val selected = formatFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.labelAz) },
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
            }
        }

        if (documents.isEmpty()) {
            item {
                EmptyDocumentsState(
                    title = if (searchQuery.isNotBlank()) "Axtarış üzrə nəticə yoxdur" else "Hələ sənəd yoxdur",
                    subtitle = "Yeni sənəd yaradın, rəsmi blank seçin və ya cihazdan fayl açın.",
                    actionLabel = "Fayl aç",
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

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
