package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.formatFileSize
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderEntity
import com.example.data.local.SortOption
import com.example.ui.components.DocumentGridCard
import com.example.ui.components.DocumentListCard
import com.example.ui.components.EmptyDocumentsState
import com.example.ui.components.PRESET_TAGS
import com.example.ui.components.TrashedDocumentCard
import com.example.ui.components.parseHexSafe
import com.example.ui.theme.SuccessGreen

@Composable
fun FilesScreen(
    documents: List<DocumentEntity>,
    trashedDocs: List<DocumentEntity>,
    folders: List<FolderEntity>,
    searchQuery: String,
    selectedFolder: String,
    selectedTag: String?,
    showTrash: Boolean,
    sortOption: SortOption,
    isGridView: Boolean,
    onSearchChange: (String) -> Unit,
    onFolderChange: (String) -> Unit,
    onTagChange: (String?) -> Unit,
    onShowTrashChange: (Boolean) -> Unit,
    onCreateFolderClick: () -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onToggleView: () -> Unit,
    onImportClick: () -> Unit,
    onOpenDoc: (DocumentEntity) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onConvertPdf: (DocumentEntity) -> Unit,
    onPrint: (DocumentEntity) -> Unit,
    onShare: (DocumentEntity) -> Unit,
    onRenameRequest: (DocumentEntity) -> Unit,
    onMoveFolderRequest: (DocumentEntity) -> Unit,
    onEditTagsRequest: (DocumentEntity) -> Unit,
    onDeleteRequest: (DocumentEntity) -> Unit,
    onRestoreDoc: (DocumentEntity) -> Unit,
    onDeleteForeverRequest: (DocumentEntity) -> Unit,
    onEmptyTrashRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val folderDocs = remember(documents, selectedFolder) {
        if (selectedFolder == "Hamısı") documents
        else documents.filter { it.folderName == selectedFolder }
    }
    val totalBytes = remember(documents) { documents.sumOf { it.sizeBytes } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showTrash) "Zibil Qutusu" else "Fayl Menecer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (showTrash) Icons.Outlined.RestoreFromTrash else Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = if (showTrash) MaterialTheme.colorScheme.error else SuccessGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (showTrash) "${trashedDocs.size} silinmiş sənəd"
                        else "${documents.size} fayl • ${formatFileSize(totalBytes)} (Yalnız cihazda)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row {
                if (!showTrash) {
                    IconButton(
                        onClick = onCreateFolderClick,
                        modifier = Modifier.testTag("files_add_folder_btn"),
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Yeni qovluq")
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("files_sort_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sırala")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            SortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(if (opt == sortOption) "✓ ${opt.labelAz}" else opt.labelAz) },
                                    onClick = { sortMenuExpanded = false; onSortChange(opt) },
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleView,
                        modifier = Modifier.testTag("files_toggle_grid_btn"),
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Görünüşü dəyiş",
                        )
                    }
                } else if (trashedDocs.isNotEmpty()) {
                    TextButton(onClick = onEmptyTrashRequest) {
                        Text("Hamısını sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search + Import
        if (!showTrash) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Fayl və ya etiket axtar…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Təmizlə")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp).testTag("files_import_btn"),
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = "İdxal et", modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Colored Folders Row + Trash Chip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = !showTrash && selectedFolder == "Hamısı",
                    onClick = { onFolderChange("Hamısı") },
                    label = { Text("Hamısı (${documents.size})") },
                )
            }
            items(folders, key = { it.id }) { folder ->
                val count = documents.count { it.folderName == folder.name }
                val tint = parseHexSafe(folder.colorHex)
                val selected = !showTrash && selectedFolder == folder.name
                FilterChip(
                    selected = selected,
                    onClick = { onFolderChange(folder.name) },
                    leadingIcon = {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(tint))
                    },
                    trailingIcon = if (folder.name !in setOf("Şəxsi", "İş", "Şablonlar") && selected) {
                        {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Qovluğu sil",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else null,
                    label = { Text("${folder.name} ($count)") },
                )
            }
            item {
                FilterChip(
                    selected = showTrash,
                    onClick = { onShowTrashChange(!showTrash) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.RestoreFromTrash,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (showTrash) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    label = { Text("Zibil (${trashedDocs.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.testTag("files_trash_chip"),
                )
            }
        }

        // Optional delete button for selected custom folder
        val activeCustomFolder = remember(folders, selectedFolder, showTrash) {
            if (showTrash) null else folders.firstOrNull {
                it.name !in setOf("Şəxsi", "İş", "Şablonlar") && it.name == selectedFolder
            }
        }
        if (activeCustomFolder != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { onDeleteFolder(activeCustomFolder) }) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("“${activeCustomFolder.name}” qovluğunu sil", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (!showTrash) {
            Spacer(Modifier.height(6.dp))
            // Tag filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(PRESET_TAGS) { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { onTagChange(tag) },
                        leadingIcon = { Icon(Icons.Outlined.Label, null, modifier = Modifier.size(14.dp)) },
                        label = { Text("#$tag") },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = "Sıralama: ${sortOption.labelAz}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (showTrash) {
            if (trashedDocs.isEmpty()) {
                EmptyDocumentsState(
                    title = "Zibil qutusu boşdur",
                    subtitle = "Silinmiş sənədlər burada saxlanılır və istənilən vaxt bərpa edilə bilər.",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(trashedDocs, key = { it.id }) { doc ->
                        TrashedDocumentCard(
                            doc = doc,
                            onRestore = { onRestoreDoc(doc) },
                            onDeleteForever = { onDeleteForeverRequest(doc) },
                        )
                    }
                }
            }
        } else if (folderDocs.isEmpty()) {
            EmptyDocumentsState(
                title = "Qovluq boşdur",
                subtitle = "Bu qovluğa fayl köçürün və ya cihazınızdan sənəd açın.",
                actionLabel = "Cihazdan aç",
                onAction = onImportClick,
            )
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(folderDocs, key = { it.id }) { doc ->
                    DocumentGridCard(
                        doc = doc,
                        onOpen = { onOpenDoc(doc) },
                        onToggleFavorite = { onToggleFavorite(doc) },
                        onMoreClick = { onMoveFolderRequest(doc) },
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(folderDocs, key = { it.id }) { doc ->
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
        }
    }
}
