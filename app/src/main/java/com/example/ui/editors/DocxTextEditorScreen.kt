package com.example.ui.editors

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocxContent
import com.example.core.docengine.ParagraphAlignment
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.FormatPillBadge
import com.example.ui.components.parseHexSafe
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FONT_SIZES = listOf(12, 15, 18, 22)
private val TEXT_COLORS = listOf("0F172A", "1D4ED8", "059669", "DC2626", "D97706", "4F46E5")
private val HIGHLIGHT_COLORS: List<String?> = listOf(null, "FEF08A", "BBF7D0", "BFDBFE", "FECACA")
private const val MAX_HISTORY = 30

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocxTextEditorScreen(
    doc: DocumentEntity,
    content: DocxContent,
    isDirty: Boolean,
    onContentChange: (DocxContent) -> Unit,
    onSave: () -> Unit,
    onConvertPdf: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    val format = DocFormat.fromExtension(doc.extension)
    val isDocx = format == DocFormat.DOCX
    var readOnly by remember { mutableStateOf(false) }
    var focusedIndex by remember { mutableIntStateOf(0) }
    var showFindDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showStyleRow by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var insertMenuOpen by remember { mutableStateOf(false) }

    val undoStack = remember(doc.id) { mutableStateListOf<DocxContent>() }
    val redoStack = remember(doc.id) { mutableStateListOf<DocxContent>() }

    fun pushChange(next: DocxContent) {
        if (next == content) return
        undoStack.add(content)
        if (undoStack.size > MAX_HISTORY) undoStack.removeAt(0)
        redoStack.clear()
        onContentChange(next)
    }

    fun performUndo() {
        if (undoStack.isNotEmpty()) {
            redoStack.add(content)
            val prev = undoStack.removeAt(undoStack.lastIndex)
            onContentChange(prev)
        }
    }

    fun performRedo() {
        if (redoStack.isNotEmpty()) {
            undoStack.add(content)
            val next = redoStack.removeAt(redoStack.lastIndex)
            onContentChange(next)
        }
    }

    val handleBack = {
        if (isDirty) showExitConfirm = true else onBack()
    }
    BackHandler(onBack = handleBack)

    val activeIdx = focusedIndex.coerceIn(0, (content.paragraphs.size - 1).coerceAtLeast(0))
    val activePara = content.paragraphs.getOrNull(activeIdx)

    fun updateParagraph(index: Int, recordUndo: Boolean = true, transform: (DocParagraph) -> DocParagraph) {
        val list = content.paragraphs.toMutableList()
        if (index in list.indices) {
            list[index] = transform(list[index])
            val updated = content.copy(paragraphs = list)
            if (recordUndo) pushChange(updated) else onContentChange(updated)
        }
    }

    fun insertQuickBlock(blockText: String, isBold: Boolean = false) {
        val list = content.paragraphs.toMutableList()
        val insertAt = (activeIdx + 1).coerceAtMost(list.size)
        list.add(insertAt, DocParagraph(text = blockText, isBold = isBold))
        pushChange(content.copy(paragraphs = list))
        focusedIndex = insertAt
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("editor_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = doc.title + if (isDirty) " •" else "",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FormatPillBadge(format = format)
                            Text(
                                text = "${content.wordCount()} söz • ${content.charCount()} simvol",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (!readOnly) {
                        IconButton(
                            onClick = ::performUndo,
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.testTag("editor_undo_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Geri qaytar")
                        }
                        IconButton(
                            onClick = ::performRedo,
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.testTag("editor_redo_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "İrəli qaytar")
                        }
                    }
                    IconButton(onClick = { readOnly = !readOnly }) {
                        Icon(
                            if (readOnly) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (readOnly) "Redaktə rejimi" else "Oxuma rejimi",
                        )
                    }
                    IconButton(
                        onClick = onSave,
                        modifier = Modifier.testTag("editor_save_btn"),
                    ) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = "Yadda saxla",
                            tint = if (isDirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Əməliyyatlar")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Tap və əvəz et") },
                                leadingIcon = { Icon(Icons.Outlined.FindReplace, null) },
                                onClick = {
                                    menuOpen = false
                                    showFindDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("PDF-ə çevir") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = {
                                    menuOpen = false
                                    onConvertPdf()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Çap et") },
                                leadingIcon = { Icon(Icons.Outlined.Print, null) },
                                onClick = {
                                    menuOpen = false
                                    onPrint()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Cihaza ixrac et") },
                                leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                onClick = {
                                    menuOpen = false
                                    onExport()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Paylaş") },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = {
                                    menuOpen = false
                                    onShare()
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!readOnly && isDocx && activePara != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Column {
                        if (showStyleRow) {
                            // Font size, text color, highlight & case transform row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FONT_SIZES.forEach { sz ->
                                    val selected = (activePara.fontSizeSp ?: when (activePara.headingLevel) {
                                        1 -> 22; 2 -> 18; else -> 15
                                    }) == sz
                                    ToolbarToggleChip(
                                        label = "${sz}pt",
                                        selected = selected,
                                        onClick = { updateParagraph(activeIdx) { it.copy(fontSizeSp = sz) } },
                                    )
                                }
                                ToolbarToggleChip(
                                    label = "ABC",
                                    selected = false,
                                    onClick = { updateParagraph(activeIdx) { it.copy(text = it.text.uppercase()) } },
                                )
                                ToolbarToggleChip(
                                    label = "abc",
                                    selected = false,
                                    onClick = { updateParagraph(activeIdx) { it.copy(text = it.text.lowercase()) } },
                                )
                                TEXT_COLORS.forEach { hex ->
                                    val active = activePara.textColorHex.equals(hex, true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parseHexSafe(hex))
                                            .border(
                                                width = if (active) 3.dp else 1.dp,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                updateParagraph(activeIdx) {
                                                    it.copy(textColorHex = if (active) null else hex)
                                                }
                                            },
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("Fon:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HIGHLIGHT_COLORS.forEach { hex ->
                                    val active = activePara.highlightHex == hex
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(hex?.let { parseHexSafe(it) } ?: MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                width = if (active) 2.5.dp else 1.dp,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(6.dp),
                                            )
                                            .clickable {
                                                updateParagraph(activeIdx) { it.copy(highlightHex = hex) }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (hex == null) {
                                            Text("×", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                        }

                        // Primary formatting toolbar row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ToolbarIconToggle(
                                icon = Icons.Outlined.FormatColorText,
                                desc = "Şrift ölçüsü və rəng",
                                selected = showStyleRow,
                                onClick = { showStyleRow = !showStyleRow },
                            )
                            ToolbarToggleChip(
                                label = "H1",
                                selected = activePara.headingLevel == 1,
                                onClick = {
                                    updateParagraph(activeIdx) {
                                        it.copy(headingLevel = if (it.headingLevel == 1) 0 else 1)
                                    }
                                },
                            )
                            ToolbarToggleChip(
                                label = "H2",
                                selected = activePara.headingLevel == 2,
                                onClick = {
                                    updateParagraph(activeIdx) {
                                        it.copy(headingLevel = if (it.headingLevel == 2) 0 else 2)
                                    }
                                },
                            )
                            ToolbarIconToggle(
                                icon = Icons.Outlined.FormatBold,
                                desc = "Qalın",
                                selected = activePara.isBold,
                                onClick = { updateParagraph(activeIdx) { it.copy(isBold = !it.isBold) } },
                            )
                            ToolbarIconToggle(
                                icon = Icons.Outlined.FormatItalic,
                                desc = "Kursiv",
                                selected = activePara.isItalic,
                                onClick = { updateParagraph(activeIdx) { it.copy(isItalic = !it.isItalic) } },
                            )
                            ToolbarIconToggle(
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                desc = "Siyahı",
                                selected = activePara.isBullet,
                                onClick = { updateParagraph(activeIdx) { it.copy(isBullet = !it.isBullet) } },
                            )
                            ToolbarIconToggle(
                                icon = Icons.AutoMirrored.Outlined.FormatAlignLeft,
                                desc = "Sola",
                                selected = activePara.alignment == ParagraphAlignment.LEFT,
                                onClick = { updateParagraph(activeIdx) { it.copy(alignment = ParagraphAlignment.LEFT) } },
                            )
                            ToolbarIconToggle(
                                icon = Icons.Outlined.FormatAlignCenter,
                                desc = "Mərkəzə",
                                selected = activePara.alignment == ParagraphAlignment.CENTER,
                                onClick = { updateParagraph(activeIdx) { it.copy(alignment = ParagraphAlignment.CENTER) } },
                            )
                            ToolbarIconToggle(
                                icon = Icons.AutoMirrored.Outlined.FormatAlignRight,
                                desc = "Sağa",
                                selected = activePara.alignment == ParagraphAlignment.RIGHT,
                                onClick = { updateParagraph(activeIdx) { it.copy(alignment = ParagraphAlignment.RIGHT) } },
                            )
                            Box {
                                ToolbarToggleChip(
                                    label = "+Əlavə",
                                    selected = insertMenuOpen,
                                    onClick = { insertMenuOpen = true },
                                )
                                DropdownMenu(expanded = insertMenuOpen, onDismissRequest = { insertMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Tarix əlavə et") },
                                        onClick = {
                                            insertMenuOpen = false
                                            val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                                            insertQuickBlock("Tarix: $today")
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("İmza xətti") },
                                        onClick = {
                                            insertMenuOpen = false
                                            insertQuickBlock("İmza: ______________________     Tarix: ___.___.20__")
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bölmə xətti") },
                                        onClick = {
                                            insertMenuOpen = false
                                            insertQuickBlock("────────────────────────────────────────")
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sadə cədvəl şablonu") },
                                        onClick = {
                                            insertMenuOpen = false
                                            insertQuickBlock("№ | Adı / Xidmət | Miqdar | Məbləğ (AZN)\n1 | Nümunə bənd | 1 | 0.00")
                                        },
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val list = content.paragraphs.toMutableList()
                                    list.add((activeIdx + 1).coerceAtMost(list.size), DocParagraph(text = ""))
                                    pushChange(content.copy(paragraphs = list))
                                    focusedIndex = activeIdx + 1
                                },
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Yeni abzas", tint = MaterialTheme.colorScheme.primary)
                            }
                            if (content.paragraphs.size > 1) {
                                IconButton(
                                    onClick = {
                                        val list = content.paragraphs.toMutableList()
                                        list.removeAt(activeIdx)
                                        pushChange(content.copy(paragraphs = list))
                                        focusedIndex = (activeIdx - 1).coerceAtLeast(0)
                                    },
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Abzası sil", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            } else if (!readOnly && !isDocx) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "UTF-8 mətn redaktoru",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = {
                            pushChange(content.copy(paragraphs = content.paragraphs + DocParagraph(text = "")))
                        }) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sətir əlavə et")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            content.paragraphs.forEachIndexed { idx, para ->
                                val fontSize = (para.fontSizeSp ?: when (para.headingLevel) {
                                    1 -> 22
                                    2 -> 18
                                    else -> 15
                                }).sp
                                val align = when (para.alignment) {
                                    ParagraphAlignment.CENTER -> TextAlign.Center
                                    ParagraphAlignment.RIGHT -> TextAlign.End
                                    ParagraphAlignment.LEFT -> TextAlign.Start
                                }
                                val textColor = when {
                                    para.textColorHex != null -> parseHexSafe(para.textColorHex, MaterialTheme.colorScheme.onSurface)
                                    para.headingLevel == 1 -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val highlightBg = para.highlightHex?.let { parseHexSafe(it, Color.Transparent) } ?: Color.Transparent
                                val style = TextStyle(
                                    color = textColor,
                                    fontSize = fontSize,
                                    lineHeight = fontSize * 1.4f,
                                    fontWeight = if (para.isBold || para.headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (para.isItalic) FontStyle.Italic else FontStyle.Normal,
                                    textAlign = align,
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (highlightBg != Color.Transparent) {
                                                Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(highlightBg.copy(alpha = 0.72f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            } else Modifier
                                        ),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    if (para.isBullet) {
                                        Text(
                                            text = "•  ",
                                            style = style,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (readOnly) {
                                        Text(
                                            text = para.text.ifEmpty { " " },
                                            style = style,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        BasicTextField(
                                            value = para.text,
                                            onValueChange = { newText ->
                                                updateParagraph(idx, recordUndo = true) { it.copy(text = newText) }
                                            },
                                            textStyle = style,
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .weight(1f)
                                                .onFocusChanged { if (it.isFocused) focusedIndex = idx }
                                                .padding(vertical = 2.dp),
                                            decorationBox = { inner ->
                                                Box {
                                                    if (para.text.isEmpty() && idx == 0) {
                                                        Text(
                                                            text = "Mətninizi buraya yazın…",
                                                            style = style.copy(
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                            ),
                                                        )
                                                    }
                                                    inner()
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            if (!readOnly) {
                                HorizontalDivider(modifier = Modifier.padding(top = 12.dp))
                                TextButton(
                                    onClick = {
                                        val next = content.paragraphs + DocParagraph(text = "")
                                        pushChange(content.copy(paragraphs = next))
                                        focusedIndex = next.lastIndex
                                    },
                                    modifier = Modifier.align(Alignment.Start),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Yeni abzas əlavə et")
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showFindDialog) {
        FindReplaceDialog(
            onDismiss = { showFindDialog = false },
            onReplace = { find, replace ->
                if (find.isNotEmpty()) {
                    val updated = content.paragraphs.map {
                        it.copy(text = it.text.replace(find, replace, ignoreCase = false))
                    }
                    pushChange(content.copy(paragraphs = updated))
                }
                showFindDialog = false
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Dəyişikliklər saxlanılsın?") },
            text = { Text("Yadda saxlanılmamış dəyişikliklər var.") },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    onSave()
                    onBack()
                }) { Text("Saxla və çıx") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    showExitConfirm = false
                    onBack()
                }) { Text("Saxlamadan çıx") }
            },
        )
    }
}

@Composable
private fun ToolbarToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .height(40.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ToolbarIconToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .size(48.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FindReplaceDialog(
    onDismiss: () -> Unit,
    onReplace: (String, String) -> Unit,
) {
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tap və əvəz et") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = find,
                    onValueChange = { find = it },
                    label = { Text("Axtarılan mətn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = replace,
                    onValueChange = { replace = it },
                    label = { Text("Əvəz ediləcək mətn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onReplace(find, replace) }, enabled = find.isNotEmpty()) {
                Text("Hamısını əvəz et")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ləğv et") }
        },
    )
}
