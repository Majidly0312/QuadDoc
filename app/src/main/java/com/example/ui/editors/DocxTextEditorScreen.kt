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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Title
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocxContent
import com.example.core.docengine.ParagraphAlignment
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.parseHexSafe
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FONT_SIZES = listOf(11, 12, 14, 16, 18, 22)
private val FONT_FAMILIES = listOf("Sans", "Serif", "Mono")
private val TEXT_COLORS = listOf("0F172A", "16A34A", "2563EB", "DC2626", "D97706", "6366F1")
private val HIGHLIGHT_COLORS: List<String?> = listOf(null, "FEF08A", "BBF7D0", "BFDBFE", "FECACA")
private const val MAX_HISTORY = 30

private enum class WordRibbonTab(val labelAz: String) {
    HOME("Əsas"),
    INSERT("Əlavə et"),
    LAYOUT("Səhifə"),
    REVIEW("Baxış"),
}

private enum class PaperTheme(val labelAz: String, val bg: Color, val ink: Color, val muted: Color) {
    WHITE("Ağ A4", Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF64748B)),
    SEPIA("Sepiya", Color(0xFFFAF3E3), Color(0xFF2D2418), Color(0xFF7D6B52)),
    NIGHT("Qaranlıq", Color(0xFF192220), Color(0xFFEBF2EF), Color(0xFF8FA29B)),
}

private enum class PageMargin(val labelAz: String, val dpVal: Int) {
    NARROW("Dar", 12),
    NORMAL("Normal", 22),
    WIDE("Geniş", 34),
}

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
    val keyboard = LocalSoftwareKeyboardController.current

    var activeTab by remember { mutableStateOf(WordRibbonTab.HOME) }
    var readOnly by remember { mutableStateOf(false) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var paperTheme by remember { mutableStateOf(PaperTheme.WHITE) }
    var pageMargin by remember { mutableStateOf(PageMargin.NORMAL) }
    var lineSpacing by remember { mutableStateOf(1.38f) }

    var showExitConfirm by remember { mutableStateOf(false) }
    var showFindDialog by remember { mutableStateOf(false) }
    var showFontMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    var showHighlightMenu by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val undoStack = remember(doc.id) { mutableStateListOf<DocxContent>() }
    val redoStack = remember(doc.id) { mutableStateListOf<DocxContent>() }

    fun pushChange(newContent: DocxContent) {
        undoStack.add(content)
        if (undoStack.size > MAX_HISTORY) undoStack.removeAt(0)
        redoStack.clear()
        onContentChange(newContent)
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeAt(undoStack.lastIndex)
            redoStack.add(content)
            onContentChange(prev)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.lastIndex)
            undoStack.add(content)
            onContentChange(next)
        }
    }

    val safeIndex = activeIndex.coerceIn(0, (content.paragraphs.size - 1).coerceAtLeast(0))
    val activeParagraph = content.paragraphs.getOrNull(safeIndex)

    fun updateParagraph(index: Int, transform: (DocParagraph) -> DocParagraph) {
        val updated = content.paragraphs.toMutableList()
        if (index in updated.indices) {
            updated[index] = transform(updated[index])
            pushChange(DocxContent(updated))
        }
    }

    fun insertParagraphAfter(text: String, heading: Int = 0, isBold: Boolean = false, isBullet: Boolean = false, isNumbered: Boolean = false) {
        val updated = content.paragraphs.toMutableList()
        val insertAt = (safeIndex + 1).coerceIn(0, updated.size)
        updated.add(
            insertAt,
            DocParagraph(text = text, headingLevel = heading, isBold = isBold, isBullet = isBullet, isNumbered = isNumbered),
        )
        pushChange(DocxContent(updated))
        activeIndex = insertAt
    }

    val handleBack = { if (isDirty) showExitConfirm = true else onBack() }
    BackHandler(onBack = handleBack)

    val displayName = if (doc.title.endsWith(".${doc.extension}", true)) doc.title
    else "${doc.title}.${doc.extension.lowercase()}"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = com.example.ui.theme.NavyBrand,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("editor_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Geri", tint = Color.White)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isDirty) {
                            Text(
                                text = "Yadda saxlanmayıb",
                                style = MaterialTheme.typography.labelSmall,
                                color = com.example.ui.theme.TealMint,
                                maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onSave, modifier = Modifier.testTag("editor_save_btn")) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = "Saxla",
                            tint = if (isDirty) com.example.ui.theme.TealMint else Color.White,
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Menyu", tint = Color.White)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (readOnly) "Redaktə rejimi" else "Oxuma rejimi") },
                                leadingIcon = { Icon(if (readOnly) Icons.Outlined.Edit else Icons.Outlined.Visibility, null) },
                                onClick = { menuOpen = false; readOnly = !readOnly },
                            )
                            DropdownMenuItem(
                                text = { Text("Axtar və əvəzlə") },
                                leadingIcon = { Icon(Icons.Outlined.FindReplace, null) },
                                onClick = { menuOpen = false; showFindDialog = true },
                            )
                            DropdownMenuItem(
                                text = { Text("PDF-ə çevir") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = { menuOpen = false; onConvertPdf() },
                            )
                            DropdownMenuItem(
                                text = { Text("Çap et") },
                                leadingIcon = { Icon(Icons.Outlined.Print, null) },
                                onClick = { menuOpen = false; onPrint() },
                            )
                            DropdownMenuItem(
                                text = { Text("Paylaş") },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = { menuOpen = false; onShare() },
                            )
                            DropdownMenuItem(
                                text = { Text("Cihaza ixrac et") },
                                leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                onClick = { menuOpen = false; onExport() },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            // Showcase-matched bottom utility bar (Undo, Redo, +Paragraph, word count, Hide Keyboard)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty()) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = "Geri al",
                                    tint = if (undoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                )
                            }
                            IconButton(onClick = ::redo, enabled = redoStack.isNotEmpty()) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Redo,
                                    contentDescription = "İrəli al",
                                    tint = if (redoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${content.wordCount()} söz",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!readOnly) {
                                TextButton(onClick = { insertParagraphAfter("") }) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Abzas")
                                }
                            }
                            IconButton(onClick = { keyboard?.hide() }) {
                                Icon(Icons.Outlined.KeyboardHide, contentDescription = "Klaviaturanı gizlət")
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            // Microsoft Word Mobile Tabbed Ribbon (Home | Insert | Layout | Review)
            if (isDocx && !readOnly) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        ) {
                            WordRibbonTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable { activeTab = tab },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tab.labelAz,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth(0.75f)
                                                .height(2.5.dp)
                                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Ribbon Controls Body
                        when (activeTab) {
                            WordRibbonTab.HOME -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Row 1: Font family + Font size + H1/H2/P
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box {
                                        RibbonSelectChip(
                                            label = activeParagraph?.fontFamily ?: "Sans",
                                            onClick = { showFontMenu = true },
                                            minWidth = 86.dp,
                                        )
                                        DropdownMenu(expanded = showFontMenu, onDismissRequest = { showFontMenu = false }) {
                                            FONT_FAMILIES.forEach { fam ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            fam,
                                                            fontFamily = when (fam) {
                                                                "Serif" -> FontFamily.Serif
                                                                "Mono" -> FontFamily.Monospace
                                                                else -> FontFamily.SansSerif
                                                            },
                                                        )
                                                    },
                                                    onClick = {
                                                        showFontMenu = false
                                                        updateParagraph(safeIndex) { it.copy(fontFamily = if (fam == "Sans") null else fam) }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    Box {
                                        RibbonSelectChip(
                                            label = "${activeParagraph?.fontSizeSp ?: 12} pt",
                                            onClick = { showSizeMenu = true },
                                            minWidth = 66.dp,
                                        )
                                        DropdownMenu(expanded = showSizeMenu, onDismissRequest = { showSizeMenu = false }) {
                                            FONT_SIZES.forEach { sz ->
                                                DropdownMenuItem(
                                                    text = { Text("$sz pt") },
                                                    onClick = {
                                                        showSizeMenu = false
                                                        updateParagraph(safeIndex) { it.copy(fontSizeSp = sz, headingLevel = 0) }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    RibbonStylePill(
                                        label = "H1",
                                        active = activeParagraph?.headingLevel == 1,
                                        onClick = { updateParagraph(safeIndex) { it.copy(headingLevel = if (it.headingLevel == 1) 0 else 1) } },
                                    )
                                    RibbonStylePill(
                                        label = "H2",
                                        active = activeParagraph?.headingLevel == 2,
                                        onClick = { updateParagraph(safeIndex) { it.copy(headingLevel = if (it.headingLevel == 2) 0 else 2) } },
                                    )
                                }

                                // Row 2: B / I / U / S + Highlight + Text Color + Align + Lists
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatBold,
                                        label = "Qalın",
                                        active = activeParagraph?.isBold == true,
                                        onClick = { updateParagraph(safeIndex) { it.copy(isBold = !it.isBold) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatItalic,
                                        label = "Kursiv",
                                        active = activeParagraph?.isItalic == true,
                                        onClick = { updateParagraph(safeIndex) { it.copy(isItalic = !it.isItalic) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatUnderlined,
                                        label = "Altı xətli",
                                        active = activeParagraph?.isUnderline == true,
                                        onClick = { updateParagraph(safeIndex) { it.copy(isUnderline = !it.isUnderline) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatStrikethrough,
                                        label = "Üstü xətli",
                                        active = activeParagraph?.isStrikethrough == true,
                                        onClick = { updateParagraph(safeIndex) { it.copy(isStrikethrough = !it.isStrikethrough) } },
                                    )
                                    VerticalRibbonDivider()

                                    // Highlight swatch dropdown
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showHighlightMenu = true },
                                            color = Color.Transparent,
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text("ab", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height(4.dp)
                                                        .background(
                                                            activeParagraph?.highlightHex?.let { parseHexSafe(it) } ?: Color(0xFFFEF08A),
                                                            RoundedCornerShape(2.dp),
                                                        ),
                                                )
                                            }
                                        }
                                        DropdownMenu(expanded = showHighlightMenu, onDismissRequest = { showHighlightMenu = false }) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                HIGHLIGHT_COLORS.forEach { hex ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(hex?.let { parseHexSafe(it) } ?: Color.Transparent)
                                                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                            .clickable {
                                                                showHighlightMenu = false
                                                                updateParagraph(safeIndex) { it.copy(highlightHex = hex) }
                                                            },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (hex == null) Text("×", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Text color swatch dropdown
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showColorMenu = true },
                                            color = Color.Transparent,
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text("A", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height(4.dp)
                                                        .background(
                                                            activeParagraph?.textColorHex?.let { parseHexSafe(it) } ?: MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(2.dp),
                                                        ),
                                                )
                                            }
                                        }
                                        DropdownMenu(expanded = showColorMenu, onDismissRequest = { showColorMenu = false }) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                TEXT_COLORS.forEach { hex ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexSafe(hex))
                                                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                            .clickable {
                                                                showColorMenu = false
                                                                updateParagraph(safeIndex) { it.copy(textColorHex = hex) }
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    VerticalRibbonDivider()

                                    RibbonToggleIcon(
                                        icon = Icons.AutoMirrored.Outlined.FormatAlignLeft,
                                        label = "Sola",
                                        active = activeParagraph?.alignment == ParagraphAlignment.LEFT,
                                        onClick = { updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.LEFT) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatAlignCenter,
                                        label = "Mərkəzə",
                                        active = activeParagraph?.alignment == ParagraphAlignment.CENTER,
                                        onClick = { updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.CENTER) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.AutoMirrored.Outlined.FormatAlignRight,
                                        label = "Sağa",
                                        active = activeParagraph?.alignment == ParagraphAlignment.RIGHT,
                                        onClick = { updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.RIGHT) } },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatAlignJustify,
                                        label = "İki tərəfə",
                                        active = activeParagraph?.alignment == ParagraphAlignment.JUSTIFY,
                                        onClick = { updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.JUSTIFY) } },
                                    )
                                    VerticalRibbonDivider()

                                    RibbonToggleIcon(
                                        icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                        label = "Maddəli",
                                        active = activeParagraph?.isBullet == true,
                                        onClick = {
                                            updateParagraph(safeIndex) {
                                                it.copy(isBullet = !it.isBullet, isNumbered = false)
                                            }
                                        },
                                    )
                                    RibbonToggleIcon(
                                        icon = Icons.Outlined.FormatListNumbered,
                                        label = "Sıralı",
                                        active = activeParagraph?.isNumbered == true,
                                        onClick = {
                                            updateParagraph(safeIndex) {
                                                it.copy(isNumbered = !it.isNumbered, isBullet = false)
                                            }
                                        },
                                    )
                                }
                            }

                            WordRibbonTab.INSERT -> Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                                RibbonActionPill(Icons.Outlined.Title, "Başlıq") {
                                    insertParagraphAfter("Yeni bölmə başlığı", heading = 2, isBold = true)
                                }
                                RibbonActionPill(Icons.Outlined.CalendarToday, "Tarix") {
                                    insertParagraphAfter("Tarix: $today")
                                }
                                RibbonActionPill(Icons.Outlined.Draw, "İmza & M.Y.") {
                                    insertParagraphAfter("İmza: ___________________      M.Y.", isBold = true)
                                }
                                RibbonActionPill(Icons.Outlined.HorizontalRule, "Xətt") {
                                    insertParagraphAfter("────────────────────────────────────────")
                                }
                                RibbonActionPill(Icons.Outlined.CheckBox, "Tapşırıq") {
                                    insertParagraphAfter("☐ Tapşırıq bəndi")
                                }
                            }

                            WordRibbonTab.LAYOUT -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Kənarlar:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    PageMargin.entries.forEach { m ->
                                        RibbonStylePill(m.labelAz, pageMargin == m) { pageMargin = m }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text("İnterval:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    listOf(1.15f to "1.15", 1.38f to "1.4", 1.7f to "1.7").forEach { (valF, lbl) ->
                                        RibbonStylePill(lbl, kotlin.math.abs(lineSpacing - valF) < 0.05f) { lineSpacing = valF }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Vərəq:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    PaperTheme.entries.forEach { theme ->
                                        RibbonStylePill(theme.labelAz, paperTheme == theme) { paperTheme = theme }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    RibbonStylePill("BÖYÜK", false) {
                                        updateParagraph(safeIndex) { it.copy(text = it.text.uppercase()) }
                                    }
                                    RibbonStylePill("kiçik", false) {
                                        updateParagraph(safeIndex) { it.copy(text = it.text.lowercase()) }
                                    }
                                }
                            }

                            WordRibbonTab.REVIEW -> Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val words = content.wordCount()
                                val readMin = maxOf(1, (words + 180) / 180)
                                StatMiniPill("$words söz")
                                StatMiniPill("${content.charCount()} simvol")
                                StatMiniPill("~$readMin dəq oxu")
                                RibbonActionPill(Icons.Outlined.FindReplace, "Axtar/Əvəzlə") { showFindDialog = true }
                                RibbonActionPill(Icons.Outlined.Visibility, "Oxu") { readOnly = true }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // Elevated A4 Paper Canvas floating on Obsidian studio background
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                var numCounter = 0
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(6.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp),
                            color = paperTheme.bg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = pageMargin.dpVal.dp, vertical = 26.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Subtle emerald document top rule like corporate letterhead
                                Box(
                                    modifier = Modifier
                                        .width(54.dp)
                                        .height(3.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                                )
                                Spacer(Modifier.height(6.dp))

                                content.paragraphs.forEachIndexed { idx, para ->
                                    val isFocused = idx == safeIndex && !readOnly
                                    val prefix = when {
                                        para.isNumbered && para.text.isNotBlank() -> {
                                            numCounter++
                                            "$numCounter. "
                                        }
                                        para.isBullet && para.text.isNotBlank() -> {
                                            numCounter = 0
                                            "•  "
                                        }
                                        else -> {
                                            numCounter = 0
                                            ""
                                        }
                                    }
                                    val baseFontSize = when {
                                        para.headingLevel == 1 -> 22.sp
                                        para.headingLevel == 2 -> 17.sp
                                        para.fontSizeSp != null -> para.fontSizeSp.sp
                                        else -> 14.sp
                                    }
                                    val fontFam = when (para.fontFamily) {
                                        "Serif" -> FontFamily.Serif
                                        "Mono" -> FontFamily.Monospace
                                        else -> FontFamily.SansSerif
                                    }
                                    val textDec = when {
                                        para.isUnderline && para.isStrikethrough -> TextDecoration.combine(
                                            listOf(TextDecoration.Underline, TextDecoration.LineThrough),
                                        )
                                        para.isUnderline -> TextDecoration.Underline
                                        para.isStrikethrough -> TextDecoration.LineThrough
                                        else -> TextDecoration.None
                                    }
                                    val pColor = if (!para.textColorHex.isNullOrBlank() && paperTheme != PaperTheme.NIGHT) {
                                        parseHexSafe(para.textColorHex, paperTheme.ink)
                                    } else paperTheme.ink
                                    val bgHl = para.highlightHex?.let {
                                        parseHexSafe(it).copy(alpha = if (paperTheme == PaperTheme.NIGHT) 0.35f else 0.85f)
                                    } ?: Color.Transparent
                                    val align = when (para.alignment) {
                                        ParagraphAlignment.CENTER -> TextAlign.Center
                                        ParagraphAlignment.RIGHT -> TextAlign.End
                                        ParagraphAlignment.JUSTIFY -> TextAlign.Justify
                                        ParagraphAlignment.LEFT -> TextAlign.Start
                                    }
                                    val style = TextStyle(
                                        color = pColor,
                                        fontSize = baseFontSize,
                                        lineHeight = baseFontSize * lineSpacing,
                                        fontWeight = if (para.isBold || para.headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
                                        fontStyle = if (para.isItalic) FontStyle.Italic else FontStyle.Normal,
                                        fontFamily = fontFam,
                                        textDecoration = textDec,
                                        textAlign = align,
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bgHl)
                                            .then(
                                                if (isFocused) Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    RoundedCornerShape(6.dp),
                                                ) else Modifier,
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        if (prefix.isNotEmpty()) {
                                            Text(
                                                text = prefix,
                                                style = style,
                                                color = if (para.isNumbered) MaterialTheme.colorScheme.primary else pColor,
                                            )
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (readOnly) {
                                                Text(
                                                    text = para.text.ifEmpty { " " },
                                                    style = style,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            } else {
                                                BasicTextField(
                                                    value = para.text,
                                                    onValueChange = { newText ->
                                                        updateParagraph(idx) { it.copy(text = newText) }
                                                    },
                                                    textStyle = style,
                                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .onFocusChanged { if (it.isFocused) activeIndex = idx },
                                                    decorationBox = { inner ->
                                                        if (para.text.isEmpty() && idx == 0) {
                                                            Text(
                                                                "Sənəd mətnini yazmağa başlayın…",
                                                                style = style.copy(color = paperTheme.muted.copy(alpha = 0.6f)),
                                                            )
                                                        }
                                                        inner()
                                                    },
                                                )
                                            }
                                        }
                                        if (isFocused && content.paragraphs.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    val updated = content.paragraphs.toMutableList()
                                                    updated.removeAt(idx)
                                                    pushChange(DocxContent(updated))
                                                    activeIndex = (idx - 1).coerceAtLeast(0)
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Abzası sil",
                                                    tint = paperTheme.muted,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(120.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFindDialog) {
        FindReplaceDialog(
            onDismiss = { showFindDialog = false },
            onReplaceAll = { find, replace ->
                if (find.isNotEmpty()) {
                    val updated = content.paragraphs.map { it.copy(text = it.text.replace(find, replace)) }
                    pushChange(DocxContent(updated))
                }
                showFindDialog = false
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Yadda saxlanılmamış dəyişiklik") },
            text = { Text("Çıxmazdan əvvəl sənədi yadda saxlamaq istəyirsiniz?") },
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
private fun RibbonSelectChip(label: String, onClick: () -> Unit, minWidth: androidx.compose.ui.unit.Dp) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = minWidth)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Text("▾", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RibbonStylePill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun RibbonToggleIcon(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(
            modifier = Modifier.padding(9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RibbonActionPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatMiniPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun VerticalRibbonDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun FindReplaceDialog(
    onDismiss: () -> Unit,
    onReplaceAll: (String, String) -> Unit,
) {
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Axtar və əvəzlə") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Axtarılan söz") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Əvəz ediləcək mətn") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onReplaceAll(find, replace) }, enabled = find.isNotEmpty()) { Text("Hamısını əvəzlə") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}
