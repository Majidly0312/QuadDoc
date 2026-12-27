package com.example.ui.editors

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatClear
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.InsertPageBreak
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subscript
import androidx.compose.material.icons.outlined.Superscript
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Toc
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.DocImage
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocRun
import com.example.core.docengine.DocTable
import com.example.core.docengine.DocxContent
import com.example.core.docengine.MathNode
import com.example.core.docengine.PageSizePreset
import com.example.core.docengine.ParagraphAlignment
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.parseHexSafe
import com.example.ui.screens.PremiumFeature
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMint
import com.example.ui.theme.resolveDocFontFamily
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WordRibbonTab(val labelAz: String) {
    HOME("Əsas"),
    INSERT("Əlavə"),
    LAYOUT("Düzən"),
    REVIEW("Baxış"),
}

private enum class PaperTheme(val labelAz: String, val bg: Color, val deskBg: Color, val ink: Color, val muted: Color) {
    WHITE("Ağ", Color(0xFFFFFFFF), Color(0xFFDCE3EC), Color(0xFF182230), Color(0xFF64748B)),
    SEPIA("Sepiya", Color(0xFFFBF3E4), Color(0xFFD9CFC0), Color(0xFF3E2C1E), Color(0xFF7D6B5D)),
    NIGHT("Gecə", Color(0xFF1A2535), Color(0xFF0C131D), Color(0xFFE6EDF5), Color(0xFF8FA3BA)),
}

private enum class PageMargin(val labelAz: String, val dpVal: Int) {
    NARROW("Dar", 14),
    NORMAL("Normal", 22),
    WIDE("Geniş", 32),
}

private val TEXT_COLORS = listOf(
    "182230" to "Tünd",
    "0F2B46" to "Göy",
    "00A47B" to "Yaşıl",
    "1D4ED8" to "Mavi",
    "DC2626" to "Qırmızı",
    "7C3AED" to "Bənövşəyi",
    "64748B" to "Boz",
)

private val HIGHLIGHT_COLORS = listOf(
    null to "Yox",
    "FEF08A" to "Sarı",
    "BBF7D0" to "Yaşıl",
    "BFDBFE" to "Mavi",
    "FECACA" to "Çəhrayı",
)

private val FONT_FAMILIES = listOf("Sans", "Serif", "Mono", "Math")
private val FONT_SIZES = listOf(10, 11, 12, 14, 16, 18, 22, 26)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocxTextEditorScreen(
    doc: DocumentEntity,
    content: DocxContent,
    isDirty: Boolean,
    isProActive: Boolean = false,
    onRequestPremiumAction: (PremiumFeature, () -> Unit) -> Unit = { _, action -> action() },
    onContentChange: (DocxContent) -> Unit,
    onSave: () -> Unit,
    onConvertPdf: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isDocx = DocFormat.fromExtension(doc.extension).isWordLike

    var activeTab by remember { mutableStateOf(WordRibbonTab.HOME) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var readOnly by remember { mutableStateOf(false) }
    var pagedView by remember { mutableStateOf(true) } // Distinct A4 pages vs Continuous web view
    var paperTheme by remember { mutableStateOf(PaperTheme.WHITE) }
    var pageMargin by remember { mutableStateOf(PageMargin.NORMAL) }
    var lineSpacing by remember { mutableFloatStateOf(1.38f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var menuOpen by remember { mutableStateOf(false) }
    var showFindDialog by remember { mutableStateOf(false) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showFontMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    var showHighlightMenu by remember { mutableStateOf(false) }
    var showSymbolPicker by remember { mutableStateOf(false) }
    var showHeaderFooterDialog by remember { mutableStateOf(false) }
    var mathBuilderTargetIdx by remember { mutableStateOf<Int?>(null) }
    var showMathBuilder by remember { mutableStateOf(false) }
    var copiedStyle by remember { mutableStateOf<DocParagraph?>(null) }

    val undoStack = remember { mutableStateListOf<DocxContent>() }
    val redoStack = remember { mutableStateListOf<DocxContent>() }

    val safeIndex = activeIndex.coerceIn(0, (content.paragraphs.size - 1).coerceAtLeast(0))
    val activeParagraph = content.paragraphs.getOrNull(safeIndex)
    val stats = remember(content) { content.stats() }
    val pages = remember(content, pagedView) {
        if (pagedView) content.paginate()
        else listOf(content.paragraphs.mapIndexed { idx, p -> com.example.core.docengine.IndexedParagraph(idx, p) })
    }

    fun pushChange(newContent: DocxContent) {
        if (undoStack.size >= 35) undoStack.removeAt(0)
        undoStack.add(content)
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

    fun updateParagraph(idx: Int, transform: (DocParagraph) -> DocParagraph) {
        val list = content.paragraphs.toMutableList()
        if (idx in list.indices) {
            list[idx] = transform(list[idx])
            pushChange(content.copy(paragraphs = list))
        }
    }

    fun insertBlockAfter(block: DocParagraph) {
        val list = content.paragraphs.toMutableList()
        val insertAt = (safeIndex + 1).coerceIn(0, list.size)
        list.add(insertAt, block)
        pushChange(content.copy(paragraphs = list))
        activeIndex = insertAt
    }

    fun insertParagraphAfter(text: String, heading: Int = 0) =
        insertBlockAfter(DocParagraph(text = text, headingLevel = heading, isBold = heading > 0))

    fun insertSymbol(symbol: String) {
        val p = activeParagraph ?: return
        if (p.isSpecialBlock) {
            insertParagraphAfter(symbol)
        } else {
            updateParagraph(safeIndex) { it.copy(text = it.text + symbol, runs = emptyList()) }
        }
    }

    fun toggleCase() {
        val p = activeParagraph ?: return
        if (p.isSpecialBlock || p.text.isEmpty()) return
        val next = when {
            p.text == p.text.uppercase() -> p.text.lowercase()
            p.text == p.text.lowercase() -> p.text.replaceFirstChar { it.titlecase() }
            else -> p.text.uppercase()
        }
        updateParagraph(safeIndex) { it.copy(text = next, runs = emptyList()) }
    }

    // Native photo picker (no storage permissions needed): decodes, downsizes and embeds the
    // picture as a real DOCX image part right after the paragraph that is currently selected.
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val picked = loadDocImage(context, uri)
            if (picked != null) {
                insertBlockAfter(DocParagraph(image = picked, alignment = ParagraphAlignment.CENTER))
            }
        }
    }

    val handleBack = {
        if (isDirty) showExitConfirm = true else onBack()
    }
    BackHandler(onBack = handleBack)

    val displayName = if (doc.title.endsWith(".${doc.extension}", true)) doc.title
    else "${doc.title}.${doc.extension.lowercase()}"

    Scaffold(
        containerColor = paperTheme.deskBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBrand,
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
                        Text(
                            text = if (isDirty) "Saxlanmayıb • ${stats.pageCount} səh." else "${stats.pageCount} səh. • ${stats.wordCount} söz",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDirty) TealMint else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { readOnly = !readOnly }) {
                        Icon(
                            if (readOnly) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (readOnly) "Redaktə" else "Oxuma",
                            tint = if (readOnly) TealMint else Color.White,
                        )
                    }
                    IconButton(onClick = { showOutlineSheet = true }) {
                        Icon(Icons.Outlined.Toc, contentDescription = "Mündəricat", tint = Color.White)
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("editor_save_btn")) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = "Saxla",
                            tint = if (isDirty) TealMint else Color.White,
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Menyu", tint = Color.White)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (pagedView) "Axıcı görünüş (Web)" else "Səhifə görünüşü (A4)") },
                                leadingIcon = { Icon(Icons.Outlined.Article, null) },
                                onClick = { menuOpen = false; pagedView = !pagedView },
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
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(horizontal = 6.dp),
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
                            Text(
                                text = "${stats.pageCount}s • ${stats.wordCount} söz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!readOnly) {
                                TextButton(onClick = { insertParagraphAfter("") }) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Abzas", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                            IconButton(onClick = { keyboard?.hide() }) {
                                Icon(Icons.Outlined.KeyboardHide, contentDescription = "Klaviaturanı gizlət", modifier = Modifier.size(20.dp))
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
            // Microsoft Word / Google Docs Mobile Tabbed Ribbon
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
                                        .height(42.dp)
                                        .clickable { activeTab = tab },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tab.labelAz,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) TealMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth(0.7f)
                                                .height(2.5.dp)
                                                .background(TealMint, RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        when (activeTab) {
                            WordRibbonTab.HOME -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Row 1: Font + Size + Styles (H1/H2/H3/P) + Case + Format Painter
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box {
                                        RibbonSelectChip(activeParagraph?.fontFamily ?: "Sans", { showFontMenu = true }, 78.dp)
                                        DropdownMenu(expanded = showFontMenu, onDismissRequest = { showFontMenu = false }) {
                                            FONT_FAMILIES.forEach { fam ->
                                                DropdownMenuItem(
                                                    text = { Text(fam, fontFamily = resolveDocFontFamily(fam)) },
                                                    onClick = {
                                                        updateParagraph(safeIndex) { it.copy(fontFamily = if (fam == "Sans") null else fam) }
                                                        showFontMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    Box {
                                        RibbonSelectChip("${activeParagraph?.fontSizeSp ?: 14}", { showSizeMenu = true }, 56.dp)
                                        DropdownMenu(expanded = showSizeMenu, onDismissRequest = { showSizeMenu = false }) {
                                            FONT_SIZES.forEach { sz ->
                                                DropdownMenuItem(
                                                    text = { Text("$sz pt") },
                                                    onClick = {
                                                        updateParagraph(safeIndex) { it.copy(headingLevel = 0, fontSizeSp = sz) }
                                                        showSizeMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    VerticalRibbonDivider()
                                    RibbonStylePill("H1", activeParagraph?.headingLevel == 1) {
                                        updateParagraph(safeIndex) { it.copy(headingLevel = if (it.headingLevel == 1) 0 else 1, isBold = it.headingLevel != 1) }
                                    }
                                    RibbonStylePill("H2", activeParagraph?.headingLevel == 2) {
                                        updateParagraph(safeIndex) { it.copy(headingLevel = if (it.headingLevel == 2) 0 else 2, isBold = it.headingLevel != 2) }
                                    }
                                    RibbonStylePill("H3", activeParagraph?.headingLevel == 3) {
                                        updateParagraph(safeIndex) { it.copy(headingLevel = if (it.headingLevel == 3) 0 else 3, isBold = it.headingLevel != 3) }
                                    }
                                    RibbonStylePill("Aa", false) { toggleCase() }
                                    RibbonActionPill(
                                        icon = Icons.Outlined.FormatPaint,
                                        label = if (copiedStyle != null) "Tətbiq et" else "Fırça",
                                        badgePro = !isProActive && copiedStyle == null,
                                    ) {
                                        if (copiedStyle == null) {
                                            onRequestPremiumAction(PremiumFeature.FORMAT_PAINTER) {
                                                copiedStyle = activeParagraph
                                            }
                                        } else {
                                            val st = copiedStyle!!
                                            updateParagraph(safeIndex) {
                                                it.copy(
                                                    isBold = st.isBold,
                                                    isItalic = st.isItalic,
                                                    isUnderline = st.isUnderline,
                                                    isStrikethrough = st.isStrikethrough,
                                                    headingLevel = st.headingLevel,
                                                    alignment = st.alignment,
                                                    textColorHex = st.textColorHex,
                                                    highlightHex = st.highlightHex,
                                                    fontSizeSp = st.fontSizeSp,
                                                    fontFamily = st.fontFamily,
                                                    runs = emptyList(),
                                                )
                                            }
                                            copiedStyle = null
                                        }
                                    }
                                }

                                // Row 2: B I U S x² x₂ + Color + Highlight + Align + Lists + Indent + Clear
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    RibbonToggleIcon(Icons.Outlined.FormatBold, "Qalın", activeParagraph?.isBold == true) {
                                        updateParagraph(safeIndex) { it.copy(isBold = !it.isBold, runs = emptyList()) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatItalic, "Kursiv", activeParagraph?.isItalic == true) {
                                        updateParagraph(safeIndex) { it.copy(isItalic = !it.isItalic, runs = emptyList()) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatUnderlined, "Altı xətli", activeParagraph?.isUnderline == true) {
                                        updateParagraph(safeIndex) { it.copy(isUnderline = !it.isUnderline, runs = emptyList()) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatStrikethrough, "Üstü xətli", activeParagraph?.isStrikethrough == true) {
                                        updateParagraph(safeIndex) { it.copy(isStrikethrough = !it.isStrikethrough, runs = emptyList()) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.Superscript, "Üst indeks", activeParagraph?.isSuperscript == true) {
                                        updateParagraph(safeIndex) { it.copy(isSuperscript = !it.isSuperscript, isSubscript = false, runs = emptyList()) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.Subscript, "Alt indeks", activeParagraph?.isSubscript == true) {
                                        updateParagraph(safeIndex) { it.copy(isSubscript = !it.isSubscript, isSuperscript = false, runs = emptyList()) }
                                    }
                                    VerticalRibbonDivider()
                                    // Text Color dropdown
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showColorMenu = true },
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text("A", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                                                Box(
                                                    modifier = Modifier
                                                        .width(16.dp)
                                                        .height(3.dp)
                                                        .background(activeParagraph?.textColorHex?.let { parseHexSafe(it) } ?: NavyBrand, RoundedCornerShape(2.dp)),
                                                )
                                            }
                                        }
                                        DropdownMenu(expanded = showColorMenu, onDismissRequest = { showColorMenu = false }) {
                                            TEXT_COLORS.forEach { (hex, name) ->
                                                DropdownMenuItem(
                                                    text = { Text(name) },
                                                    leadingIcon = {
                                                        Box(Modifier.size(16.dp).clip(CircleShape).background(parseHexSafe(hex)))
                                                    },
                                                    onClick = {
                                                        updateParagraph(safeIndex) { it.copy(textColorHex = hex, runs = emptyList()) }
                                                        showColorMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    // Highlight dropdown
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showHighlightMenu = true },
                                            color = activeParagraph?.highlightHex?.let { parseHexSafe(it) } ?: Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text("ab", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyBrand, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp))
                                        }
                                        DropdownMenu(expanded = showHighlightMenu, onDismissRequest = { showHighlightMenu = false }) {
                                            HIGHLIGHT_COLORS.forEach { (hex, name) ->
                                                DropdownMenuItem(
                                                    text = { Text(name) },
                                                    leadingIcon = {
                                                        Box(
                                                            Modifier
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(hex?.let { parseHexSafe(it) } ?: Color.Transparent)
                                                                .border(1.dp, Color.Gray, CircleShape)
                                                        )
                                                    },
                                                    onClick = {
                                                        updateParagraph(safeIndex) { it.copy(highlightHex = hex, runs = emptyList()) }
                                                        showHighlightMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    VerticalRibbonDivider()
                                    RibbonToggleIcon(Icons.AutoMirrored.Outlined.FormatAlignLeft, "Sol", activeParagraph?.alignment == ParagraphAlignment.LEFT) {
                                        updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.LEFT) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatAlignCenter, "Mərkəz", activeParagraph?.alignment == ParagraphAlignment.CENTER) {
                                        updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.CENTER) }
                                    }
                                    RibbonToggleIcon(Icons.AutoMirrored.Outlined.FormatAlignRight, "Sağ", activeParagraph?.alignment == ParagraphAlignment.RIGHT) {
                                        updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.RIGHT) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatAlignJustify, "İki tərəfli", activeParagraph?.alignment == ParagraphAlignment.JUSTIFY) {
                                        updateParagraph(safeIndex) { it.copy(alignment = ParagraphAlignment.JUSTIFY) }
                                    }
                                    VerticalRibbonDivider()
                                    RibbonToggleIcon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Siyahı", activeParagraph?.isBullet == true) {
                                        updateParagraph(safeIndex) { it.copy(isBullet = !it.isBullet, isNumbered = false) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatListNumbered, "Nömrəli", activeParagraph?.isNumbered == true) {
                                        updateParagraph(safeIndex) { it.copy(isNumbered = !it.isNumbered, isBullet = false) }
                                    }
                                    RibbonToggleIcon(Icons.AutoMirrored.Outlined.FormatIndentDecrease, "Girinti azalt", false) {
                                        updateParagraph(safeIndex) { it.copy(indentLevel = (it.indentLevel - 1).coerceAtLeast(0)) }
                                    }
                                    RibbonToggleIcon(Icons.AutoMirrored.Outlined.FormatIndentIncrease, "Girinti artır", false) {
                                        updateParagraph(safeIndex) { it.copy(indentLevel = (it.indentLevel + 1).coerceAtMost(4)) }
                                    }
                                    RibbonToggleIcon(Icons.Outlined.FormatClear, "Formatı təmizlə", false) {
                                        updateParagraph(safeIndex) {
                                            it.copy(
                                                isBold = false, isItalic = false, isUnderline = false, isStrikethrough = false,
                                                isSuperscript = false, isSubscript = false, headingLevel = 0,
                                                textColorHex = null, highlightHex = null, fontSizeSp = null,
                                                fontFamily = null, indentLevel = 0, runs = emptyList(),
                                            )
                                        }
                                    }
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
                                RibbonActionPill(Icons.Outlined.AddPhotoAlternate, "Şəkil") {
                                    imagePicker.launch("image/*")
                                }
                                RibbonActionPill(Icons.Outlined.Functions, "Matris / Düstur", badgePro = !isProActive) {
                                    onRequestPremiumAction(PremiumFeature.MATH_BUILDER) {
                                        mathBuilderTargetIdx = null
                                        showMathBuilder = true
                                    }
                                }
                                RibbonActionPill(Icons.Outlined.GridOn, "Cədvəl", badgePro = !isProActive) {
                                    onRequestPremiumAction(PremiumFeature.TABLE_INSERT) {
                                        insertBlockAfter(
                                            DocParagraph(
                                                table = DocTable(
                                                    rows = listOf(
                                                        listOf("Sütun 1", "Sütun 2", "Sütun 3"),
                                                        listOf("Dəyər 1", "Dəyər 2", "Dəyər 3"),
                                                        listOf("Dəyər 4", "Dəyər 5", "Dəyər 6"),
                                                    )
                                                )
                                            )
                                        )
                                    }
                                }
                                RibbonActionPill(Icons.Outlined.Title, "Simvol") { showSymbolPicker = true }
                                RibbonActionPill(Icons.Outlined.InsertPageBreak, "Yeni səhifə") {
                                    insertBlockAfter(DocParagraph(isPageBreak = true))
                                }
                                RibbonActionPill(Icons.Outlined.CalendarToday, "Tarix") {
                                    val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                                    insertParagraphAfter("Tarix: $today")
                                }
                                RibbonActionPill(Icons.Outlined.HorizontalRule, "Ayırıcı xətt") {
                                    insertParagraphAfter("──────────────────────────────────")
                                }
                                RibbonActionPill(Icons.Outlined.Draw, "İmza bloku") {
                                    insertParagraphAfter("İmza: ______________________    Tarix: ___/___/2026")
                                }
                                RibbonActionPill(Icons.Outlined.Article, "Başlıq/Alt yazı") {
                                    showHeaderFooterDialog = true
                                }
                            }

                            WordRibbonTab.LAYOUT -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RibbonStylePill("Səhifəli (A4)", pagedView) { pagedView = true }
                                    RibbonStylePill("Axıcı (Web)", !pagedView) { pagedView = false }
                                    VerticalRibbonDivider()
                                    PageSizePreset.entries.forEach { preset ->
                                        RibbonStylePill(preset.name, content.pageSize == preset) {
                                            pushChange(content.copy(pageSize = preset))
                                        }
                                    }
                                    VerticalRibbonDivider()
                                    IconButton(onClick = { zoom = (zoom - 0.1f).coerceAtLeast(0.8f) }) {
                                        Icon(Icons.Outlined.ZoomOut, contentDescription = "Kiçilt", modifier = Modifier.size(18.dp))
                                    }
                                    Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { zoom = (zoom + 0.1f).coerceAtMost(1.4f) }) {
                                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Böyüt", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PaperTheme.entries.forEach { th ->
                                        RibbonStylePill(th.labelAz, paperTheme == th) { paperTheme = th }
                                    }
                                    VerticalRibbonDivider()
                                    PageMargin.entries.forEach { mg ->
                                        RibbonStylePill(mg.labelAz, pageMargin == mg) { pageMargin = mg }
                                    }
                                    VerticalRibbonDivider()
                                    listOf(1.15f, 1.38f, 1.65f, 2.0f).forEach { sp ->
                                        RibbonStylePill("${sp}×", lineSpacing == sp) { lineSpacing = sp }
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
                                RibbonActionPill(Icons.Outlined.FindReplace, "Axtar/Əvəzlə") { showFindDialog = true }
                                RibbonActionPill(Icons.Outlined.Toc, "Mündəricat") { showOutlineSheet = true }
                                StatMiniPill("${stats.pageCount} səh.")
                                StatMiniPill("${stats.wordCount} söz")
                                StatMiniPill("${stats.charCount} simvol")
                                if (stats.formulaCount > 0) StatMiniPill("${stats.formulaCount} düstur")
                                if (stats.tableCount > 0) StatMiniPill("${stats.tableCount} cədvəl")
                                StatMiniPill("~${stats.readingMinutes} dəq")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // Distinct Multi-Page Document Desk Canvas (MS Word / Google Docs Print Layout!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(paperTheme.deskBg),
                contentAlignment = Alignment.TopCenter,
            ) {
                val hScroll = rememberScrollState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (zoom > 1.02f) Modifier.horizontalScroll(hScroll) else Modifier),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    itemsIndexed(pages) { pageIdx, pageItems ->
                        val pageWidthDp = (360f * zoom).dp
                        var numCounter = 0

                        Column(
                            modifier = Modifier
                                .then(if (zoom > 1.02f) Modifier.width(pageWidthDp) else Modifier.fillMaxWidth().widthIn(max = 720.dp)),
                        ) {
                            // Subtle page badge above each distinct page sheet
                            if (pagedView) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Səhifə ${pageIdx + 1} / ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (paperTheme == PaperTheme.NIGHT) Color(0xFF94A3B8) else Color(0xFF475569),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = content.pageSize.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (paperTheme == PaperTheme.NIGHT) Color(0xFF64748B) else Color(0xFF64748B),
                                    )
                                }
                            }

                            // Crisp Elevated White A4/Letter Sheet with Shadow!
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(4.dp)),
                                shape = RoundedCornerShape(4.dp),
                                color = paperTheme.bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (paperTheme == PaperTheme.NIGHT) Color(0xFF2D3C52) else Color(0xFFC5CED9),
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = pageMargin.dpVal.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    // Top accent strip & Header
                                    Box(
                                        modifier = Modifier
                                            .width(46.dp)
                                            .height(2.5.dp)
                                            .background(TealMint, RoundedCornerShape(2.dp)),
                                    )
                                    if (content.headerText.isNotBlank()) {
                                        Text(
                                            text = content.headerText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = paperTheme.muted,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        HorizontalDivider(color = paperTheme.muted.copy(alpha = 0.22f))
                                    }
                                    Spacer(Modifier.height(4.dp))

                                    if (pageItems.isEmpty()) {
                                        Text(
                                            text = "Boş səhifə",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = paperTheme.muted.copy(alpha = 0.6f),
                                            modifier = Modifier.padding(vertical = 24.dp),
                                        )
                                    }

                                    pageItems.forEach { entry ->
                                        val idx = entry.index
                                        val para = entry.paragraph
                                        val isFocused = idx == safeIndex && !readOnly

                                        // 1) Math / Matrix Block (2D vector rendering!)
                                        if (para.mathNode != null) {
                                            numCounter = 0
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable(enabled = !readOnly) {
                                                        activeIndex = idx
                                                        onRequestPremiumAction(PremiumFeature.MATH_BUILDER) {
                                                            mathBuilderTargetIdx = idx
                                                            showMathBuilder = true
                                                        }
                                                    },
                                                color = if (isFocused) TealMint.copy(alpha = 0.08f)
                                                else paperTheme.muted.copy(alpha = 0.06f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFocused) TealMint else paperTheme.muted.copy(alpha = 0.20f),
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                                ) {
                                                    MathFormulaView(
                                                        node = para.mathNode,
                                                        inkColor = paperTheme.ink,
                                                        fontSize = 16.sp,
                                                        modifier = Modifier.align(Alignment.Center),
                                                    )
                                                    if (isFocused && content.paragraphs.size > 1) {
                                                        IconButton(
                                                            onClick = {
                                                                val updated = content.paragraphs.toMutableList()
                                                                updated.removeAt(idx)
                                                                pushChange(content.copy(paragraphs = updated))
                                                                activeIndex = (idx - 1).coerceAtLeast(0)
                                                            },
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(28.dp),
                                                        ) {
                                                            Icon(Icons.Outlined.DeleteOutline, "Düsturu sil", tint = paperTheme.muted, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            return@forEach
                                        }

                                        // 2) Real Interactive Table Block
                                        if (para.table != null) {
                                            numCounter = 0
                                            EditableDocTableBlock(
                                                table = para.table,
                                                paperTheme = paperTheme,
                                                readOnly = readOnly,
                                                isFocused = isFocused,
                                                onFocus = { activeIndex = idx },
                                                onUpdate = { updatedTbl ->
                                                    updateParagraph(idx) { it.copy(table = updatedTbl) }
                                                },
                                                onDelete = if (content.paragraphs.size > 1) {
                                                    {
                                                        val updated = content.paragraphs.toMutableList()
                                                        updated.removeAt(idx)
                                                        pushChange(content.copy(paragraphs = updated))
                                                        activeIndex = (idx - 1).coerceAtLeast(0)
                                                    }
                                                } else null,
                                            )
                                            return@forEach
                                        }

                                        // 3) Embedded Picture Block (decoded from the DOCX media bytes)
                                        if (para.image != null) {
                                            numCounter = 0
                                            val img = para.image
                                            val bitmap = remember(img) {
                                                runCatching {
                                                    decodeDocImageForDisplay(img.bytes)?.asImageBitmap()
                                                }.getOrNull()
                                            }
                                            val imgAlign = when (para.alignment) {
                                                ParagraphAlignment.CENTER -> Alignment.Center
                                                ParagraphAlignment.RIGHT -> Alignment.CenterEnd
                                                else -> Alignment.CenterStart
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(enabled = !readOnly) { activeIndex = idx },
                                                color = if (isFocused) TealMint.copy(alpha = 0.08f) else Color.Transparent,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFocused) TealMint.copy(alpha = 0.65f)
                                                    else paperTheme.muted.copy(alpha = 0.18f),
                                                ),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(6.dp),
                                                ) {
                                                    if (bitmap != null) {
                                                        Image(
                                                            bitmap = bitmap,
                                                            contentDescription = "Sənəd şəkli",
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 48.dp, max = 340.dp)
                                                                .align(imgAlign),
                                                            contentScale = ContentScale.Fit,
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "[Şəkil açılmadı]",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = paperTheme.muted,
                                                            modifier = Modifier.padding(12.dp),
                                                        )
                                                    }
                                                    if (isFocused && !readOnly && content.paragraphs.size > 1) {
                                                        IconButton(
                                                            onClick = {
                                                                val updated = content.paragraphs.toMutableList()
                                                                updated.removeAt(idx)
                                                                pushChange(content.copy(paragraphs = updated))
                                                                activeIndex = (idx - 1).coerceAtLeast(0)
                                                            },
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(30.dp)
                                                                .background(paperTheme.bg.copy(alpha = 0.88f), CircleShape),
                                                        ) {
                                                            Icon(
                                                                Icons.Outlined.DeleteOutline,
                                                                contentDescription = "Şəkli sil",
                                                                tint = paperTheme.muted,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            return@forEach
                                        }

                                        // 4) Text Paragraph (with real inline DocRun styling + Noto fonts!)
                                        val prefix = when {
                                            para.isNumbered && para.effectiveText().isNotBlank() -> {
                                                numCounter++
                                                "$numCounter. "
                                            }
                                            para.isBullet && para.effectiveText().isNotBlank() -> {
                                                numCounter = 0
                                                "•  "
                                            }
                                            else -> {
                                                numCounter = 0
                                                ""
                                            }
                                        }

                                        val baseFontSize = when {
                                            para.headingLevel == 1 -> 20.sp
                                            para.headingLevel == 2 -> 16.sp
                                            para.headingLevel == 3 -> 14.sp
                                            para.fontSizeSp != null -> para.fontSizeSp.sp
                                            else -> 13.5.sp
                                        }
                                        val fontFam = resolveDocFontFamily(para.fontFamily)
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
                                        val shift = when {
                                            para.isSuperscript -> BaselineShift.Superscript
                                            para.isSubscript -> BaselineShift.Subscript
                                            else -> BaselineShift.None
                                        }
                                        val style = TextStyle(
                                            color = pColor,
                                            fontSize = if (para.isSuperscript || para.isSubscript) baseFontSize * 0.76f else baseFontSize,
                                            lineHeight = baseFontSize * lineSpacing,
                                            fontWeight = if (para.isBold || para.headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
                                            fontStyle = if (para.isItalic) FontStyle.Italic else FontStyle.Normal,
                                            fontFamily = fontFam,
                                            textDecoration = textDec,
                                            textAlign = align,
                                            baselineShift = shift,
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = (para.indentLevel * 16).dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(bgHl)
                                                .then(
                                                    if (isFocused) Modifier.border(
                                                        1.dp,
                                                        TealMint.copy(alpha = 0.55f),
                                                        RoundedCornerShape(4.dp),
                                                    ) else Modifier,
                                                )
                                                .padding(horizontal = 3.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            if (prefix.isNotEmpty()) {
                                                Text(
                                                    text = prefix,
                                                    style = style,
                                                    color = if (para.isNumbered) TealMint else pColor,
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (readOnly || (para.runs.isNotEmpty() && !isFocused)) {
                                                    val annotated = remember(para, paperTheme) {
                                                        buildRichAnnotatedString(para, paperTheme)
                                                    }
                                                    Text(
                                                        text = if (annotated.isEmpty()) AnnotatedString(" ") else annotated,
                                                        style = style,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable(enabled = !readOnly) { activeIndex = idx },
                                                    )
                                                } else {
                                                    BasicTextField(
                                                        value = para.text,
                                                        onValueChange = { newText ->
                                                            updateParagraph(idx) { it.copy(text = newText, runs = emptyList()) }
                                                        },
                                                        textStyle = style,
                                                        cursorBrush = SolidColor(TealMint),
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
                                                        pushChange(content.copy(paragraphs = updated))
                                                        activeIndex = (idx - 1).coerceAtLeast(0)
                                                    },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Abzası sil",
                                                        tint = paperTheme.muted,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(if (pagedView) 48.dp else 96.dp))

                                    // Footer line inside each distinct page
                                    HorizontalDivider(color = paperTheme.muted.copy(alpha = 0.22f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = content.footerText.ifBlank { displayName },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = paperTheme.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "Səhifə ${pageIdx + 1}/${pages.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = paperTheme.muted,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(64.dp)) }
                }
            }
        }
    }

    if (showMathBuilder) {
        val editingIdx = mathBuilderTargetIdx
        MathFormulaBuilderSheet(
            initialNode = editingIdx?.let { content.paragraphs.getOrNull(it)?.mathNode },
            onDismiss = { showMathBuilder = false },
            onInsert = { node, raw ->
                if (editingIdx != null && editingIdx in content.paragraphs.indices) {
                    updateParagraph(editingIdx) {
                        it.copy(text = raw, mathNode = node, mathRaw = raw, fontFamily = "Math")
                    }
                } else {
                    insertBlockAfter(
                        DocParagraph(
                            text = raw,
                            mathNode = node,
                            mathRaw = raw,
                            alignment = ParagraphAlignment.CENTER,
                            fontFamily = "Math",
                        )
                    )
                }
            },
        )
    }

    if (showSymbolPicker) {
        SymbolPickerSheet(
            onDismiss = { showSymbolPicker = false },
            onPick = ::insertSymbol,
        )
    }

    if (showFindDialog) {
        FindReplaceDialog(
            content = content,
            onDismiss = { showFindDialog = false },
            onReplaceAll = { find, replace ->
                if (find.isNotEmpty()) {
                    val updated = content.paragraphs.map { p ->
                        if (p.table != null) {
                            p.copy(table = p.table.copy(rows = p.table.rows.map { r -> r.map { it.replace(find, replace) } }))
                        } else if (!p.isSpecialBlock) {
                            p.copy(text = p.text.replace(find, replace), runs = emptyList())
                        } else p
                    }
                    pushChange(content.copy(paragraphs = updated))
                }
                showFindDialog = false
            },
        )
    }

    if (showOutlineSheet) {
        val headings = content.paragraphs.mapIndexedNotNull { idx, p ->
            if (p.headingLevel > 0 && p.effectiveText().isNotBlank()) idx to p else null
        }
        ModalBottomSheet(onDismissRequest = { showOutlineSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Sənəd mündəricatı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${stats.pageCount} səhifə • ${stats.wordCount} söz • ${stats.formulaCount} düstur • ${stats.tableCount} cədvəl",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                if (headings.isEmpty()) {
                    Text(
                        "Başlıq tapılmadı. Abzası H1/H2/H3 kimi işarələdikdə burada görünəcək.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    headings.forEach { (idx, hp) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    activeIndex = idx
                                    val targetPage = pages.indexOfFirst { pg -> pg.any { it.index == idx } }.coerceAtLeast(0)
                                    scope.launch { listState.animateScrollToItem(targetPage) }
                                    showOutlineSheet = false
                                },
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = hp.effectiveText(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (hp.headingLevel == 1) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    start = (12 + (hp.headingLevel - 1) * 14).dp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showHeaderFooterDialog) {
        var hdr by remember(content.headerText) { mutableStateOf(content.headerText) }
        var ftr by remember(content.footerText) { mutableStateOf(content.footerText) }
        AlertDialog(
            onDismissRequest = { showHeaderFooterDialog = false },
            title = { Text("Səhifə başlığı və alt yazı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = hdr, onValueChange = { hdr = it }, label = { Text("Üst başlıq (Header)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ftr, onValueChange = { ftr = it }, label = { Text("Alt yazı (Footer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    pushChange(content.copy(headerText = hdr.trim(), footerText = ftr.trim()))
                    showHeaderFooterDialog = false
                }) { Text("Tətbiq et") }
            },
            dismissButton = { TextButton(onClick = { showHeaderFooterDialog = false }) { Text("Ləğv et") } },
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

private fun buildRichAnnotatedString(para: DocParagraph, paperTheme: PaperTheme): AnnotatedString {
    if (para.runs.isEmpty()) return AnnotatedString(para.text)
    return buildAnnotatedString {
        para.runs.forEach { run ->
            val start = length
            append(run.text)
            val color = if (!run.textColorHex.isNullOrBlank() && paperTheme != PaperTheme.NIGHT) {
                parseHexSafe(run.textColorHex, paperTheme.ink)
            } else paperTheme.ink
            val bg = run.highlightHex?.let {
                parseHexSafe(it).copy(alpha = if (paperTheme == PaperTheme.NIGHT) 0.35f else 0.85f)
            } ?: Color.Unspecified
            val dec = when {
                run.isUnderline && run.isStrikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                run.isUnderline -> TextDecoration.Underline
                run.isStrikethrough -> TextDecoration.LineThrough
                else -> TextDecoration.None
            }
            val size = when {
                run.isSuperscript || run.isSubscript -> ((run.fontSizeSp ?: 13) * 0.76f).sp
                run.fontSizeSp != null -> run.fontSizeSp.sp
                else -> androidx.compose.ui.unit.TextUnit.Unspecified
            }
            addStyle(
                SpanStyle(
                    color = color,
                    background = bg,
                    fontSize = size,
                    fontWeight = if (run.isBold || para.headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (run.isItalic) FontStyle.Italic else FontStyle.Normal,
                    fontFamily = resolveDocFontFamily(run.fontFamily ?: para.fontFamily),
                    textDecoration = dec,
                    baselineShift = when {
                        run.isSuperscript -> BaselineShift.Superscript
                        run.isSubscript -> BaselineShift.Subscript
                        else -> BaselineShift.None
                    },
                ),
                start,
                length,
            )
        }
    }
}

@Composable
private fun EditableDocTableBlock(
    table: DocTable,
    paperTheme: PaperTheme,
    readOnly: Boolean,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onUpdate: (DocTable) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val hdrBg = parseHexSafe(table.headerColorHex, NavyBrand)
    val borderCol = if (paperTheme == PaperTheme.NIGHT) Color(0xFF334155) else Color(0xFFCBD5E1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .border(if (isFocused) 1.5.dp else 1.dp, if (isFocused) TealMint else borderCol, RoundedCornerShape(6.dp)),
    ) {
        // Huge imported tables would otherwise compose thousands of text fields at once and freeze
        // the UI; only the top-left window is rendered on screen (the full table is kept intact for
        // saving and PDF export).
        val totalRows = table.rows.size
        val totalCols = table.colCount.coerceAtLeast(1)
        val colCount = totalCols.coerceAtMost(MAX_RENDERED_TABLE_COLS)
        val rowsToRender = if (totalRows > MAX_RENDERED_TABLE_ROWS) table.rows.subList(0, MAX_RENDERED_TABLE_ROWS) else table.rows
        rowsToRender.forEachIndexed { rIdx, row ->
            val isHdr = rIdx == 0 && table.hasHeaderRow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isHdr -> hdrBg
                            rIdx % 2 == 0 -> paperTheme.muted.copy(alpha = 0.06f)
                            else -> Color.Transparent
                        }
                    ),
            ) {
                for (cIdx in 0 until colCount) {
                    val cellText = row.getOrNull(cIdx).orEmpty()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(0.5.dp, borderCol.copy(alpha = if (isHdr) 0.35f else 0.9f))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        if (readOnly) {
                            Text(
                                text = cellText.ifEmpty { " " },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isHdr) Color.White else paperTheme.ink,
                                fontWeight = if (isHdr) FontWeight.Bold else FontWeight.Normal,
                            )
                        } else {
                            BasicTextField(
                                value = cellText,
                                onValueChange = { nv -> onUpdate(table.withCell(rIdx, cIdx, nv)) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isHdr) Color.White else paperTheme.ink,
                                    fontWeight = if (isHdr) FontWeight.Bold else FontWeight.Normal,
                                ),
                                cursorBrush = SolidColor(TealMint),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (it.isFocused) onFocus() },
                            )
                        }
                    }
                }
            }
        }
        if (totalRows > MAX_RENDERED_TABLE_ROWS || totalCols > MAX_RENDERED_TABLE_COLS) {
            Text(
                text = "Cədvəlin ${totalRows}×$totalCols ölçüsündən ilk ${rowsToRender.size}×$colCount hissəsi göstərilir. Tam cədvəl saxlanılır və PDF-ə çıxarılır.",
                style = MaterialTheme.typography.labelSmall,
                color = paperTheme.muted,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        if (isFocused && !readOnly) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { onUpdate(table.withAddedRow()) }) {
                    Text("+ Sətir", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { onUpdate(table.withAddedColumn()) }) {
                    Text("+ Sütun", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.weight(1f))
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, "Cədvəli sil", tint = paperTheme.muted, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            Spacer(Modifier.width(4.dp))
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
        color = if (active) TealMint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (active) TealMint else MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active) NavyBrand else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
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
        color = if (active) TealMint.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
    ) {
        Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) TealMint else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun RibbonActionPill(
    icon: ImageVector,
    label: String,
    badgePro: Boolean = false,
    onClick: () -> Unit,
) {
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp), tint = TealMint)
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            if (badgePro) {
                Icon(Icons.Outlined.WorkspacePremium, null, modifier = Modifier.size(13.dp), tint = GoldAccent)
            }
        }
    }
}

@Composable
private fun StatMiniPill(text: String) {
    Surface(
        color = TealMint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = NavyBrand,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun VerticalRibbonDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(20.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun FindReplaceDialog(
    content: DocxContent,
    onDismiss: () -> Unit,
    onReplaceAll: (String, String) -> Unit,
) {
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    val matchCount = remember(find, content) {
        if (find.isEmpty()) 0
        else content.paragraphs.sumOf { p ->
            val t = p.effectiveText()
            var c = 0
            var i = t.indexOf(find)
            while (i >= 0) { c++; i = t.indexOf(find, i + find.length) }
            c
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Axtar və əvəzlə") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Axtarılan söz") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (find.isNotEmpty()) {
                    Text(
                        text = "$matchCount nəticə tapıldı",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (matchCount > 0) TealMint else MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Əvəz ediləcək mətn") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onReplaceAll(find, replace) }, enabled = find.isNotEmpty()) { Text("Hamısını əvəzlə") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

/**
 * Loads a user-picked picture and prepares it for embedding into a DOCX file.
 *
 * The bitmap is decoded with a bounds-only first pass, downscaled so its longest edge is at
 * most [MAX_DOC_IMAGE_EDGE] pixels (keeps documents small and saves memory on low-end phones),
 * and re-encoded as PNG when it has transparency or JPEG otherwise.
 */
private fun loadDocImage(context: Context, uri: Uri): DocImage? {
    return runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (
            (bounds.outWidth / sample) > MAX_DOC_IMAGE_EDGE ||
            (bounds.outHeight / sample) > MAX_DOC_IMAGE_EDGE
        ) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest > MAX_DOC_IMAGE_EDGE) {
            val scale = MAX_DOC_IMAGE_EDGE.toFloat() / largest.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
            if (scaled !== bitmap) bitmap.recycle()
            return encodeDocImage(scaled)
        }
        encodeDocImage(bitmap)
    }.getOrNull()
}

private const val MAX_DOC_IMAGE_EDGE = 1600

/** Max rows/columns of a single table drawn in the editor; the rest is preserved in the model. */
private const val MAX_RENDERED_TABLE_ROWS = 80
private const val MAX_RENDERED_TABLE_COLS = 12

/** Decodes an embedded document picture downsampled to at most this edge for on-screen display. */
private const val MAX_DISPLAY_IMAGE_EDGE = 1280

private fun decodeDocImageForDisplay(bytes: ByteArray): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (
            (bounds.outWidth / sample) > MAX_DISPLAY_IMAGE_EDGE ||
            (bounds.outHeight / sample) > MAX_DISPLAY_IMAGE_EDGE
        ) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }.getOrNull()
}

private fun encodeDocImage(bitmap: Bitmap): DocImage? {
    return runCatching {
        val hasAlpha = bitmap.hasAlpha()
        val format = if (hasAlpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val out = ByteArrayOutputStream()
        bitmap.compress(format, 88, out)
        val bytes = out.toByteArray()
        if (bytes.isEmpty() || bytes.size > 6 * 1024 * 1024) return null
        DocImage(
            bytes = bytes,
            widthPx = bitmap.width,
            heightPx = bitmap.height,
            mimeType = if (hasAlpha) "image/png" else "image/jpeg",
            name = if (hasAlpha) "photo.png" else "photo.jpg",
        )
    }.getOrNull()
}
