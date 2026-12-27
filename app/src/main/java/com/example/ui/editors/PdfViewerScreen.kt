package com.example.ui.editors

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.LowRamHelper
import com.example.core.docengine.PdfRenderHelper
import com.example.core.docengine.PdfTextBlock
import com.example.core.docengine.PdfTextEdit
import com.example.core.docengine.PdfTextEditEngine
import com.example.data.local.DocumentEntity
import com.example.ui.screens.PremiumFeature
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val PDF_EDIT_COLORS = listOf(
    Triple(15, 43, 70) to Color(0xFF0F2B46),
    Triple(0, 0, 0) to Color.Black,
    Triple(220, 38, 38) to Color(0xFFDC2626),
    Triple(29, 78, 216) to Color(0xFF1D4ED8),
    Triple(0, 164, 123) to Color(0xFF00A47B),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    doc: DocumentEntity,
    effectiveFilePath: String,
    isEncrypted: Boolean,
    isProActive: Boolean = false,
    onRequestPremiumAction: (PremiumFeature, () -> Unit) -> Unit = { _, action -> action() },
    onApplyTextEdits: (List<PdfTextEdit>) -> Unit = {},
    onRotatePage: (Int, Int) -> Unit = { _, _ -> },
    onDeletePage: (Int) -> Unit = {},
    onSaveNotes: (String) -> Unit,
    onOpenSignStamp: (totalPages: Int) -> Unit,
    onOpenWatermark: () -> Unit,
    onLockPdf: () -> Unit,
    onUnlockPermanent: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewWidth = remember(context) { LowRamHelper.pdfPreviewWidth(context) }

    var totalPages by remember(effectiveFilePath, doc.sizeBytes) { mutableIntStateOf(doc.pageOrItemCount.coerceAtLeast(1)) }
    var currentPage by remember(effectiveFilePath) { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    // Search state
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    var searchHits by remember { mutableIntStateOf(0) }

    // Direct PDF Text Edit Mode state
    var textEditMode by remember { mutableStateOf(false) }
    var extractingText by remember { mutableStateOf(false) }
    var pageBlocks by remember { mutableStateOf<List<PdfTextBlock>>(emptyList()) }
    val pendingEdits = remember { mutableStateListOf<PdfTextEdit>() }
    var editingBlock by remember { mutableStateOf<PdfTextBlock?>(null) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var noTextNotice by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveFilePath, doc.sizeBytes) {
        val count = withContext(Dispatchers.IO) { PdfRenderHelper.pageCount(File(effectiveFilePath)) }
        totalPages = count.coerceAtLeast(1)
        if (currentPage >= totalPages) currentPage = (totalPages - 1).coerceAtLeast(0)
    }

    LaunchedEffect(effectiveFilePath, currentPage, doc.sizeBytes) {
        loading = true
        val oldBmp = bitmap
        val bmp = withContext(Dispatchers.IO) {
            PdfRenderHelper.renderPage(File(effectiveFilePath), currentPage, targetWidth = previewWidth)
        }
        bitmap = bmp
        loading = false
        if (oldBmp != null && oldBmp !== bmp && !oldBmp.isRecycled) {
            runCatching { oldBmp.recycle() }
        }
    }

    // Extract editable text blocks whenever entering edit mode or changing page in edit mode
    LaunchedEffect(textEditMode, effectiveFilePath, currentPage, doc.sizeBytes) {
        if (textEditMode) {
            extractingText = true
            val extracted = withContext(Dispatchers.IO) {
                PdfTextEditEngine.extractTextBlocks(context, File(effectiveFilePath), currentPage)
            }
            pageBlocks = extracted
            noTextNotice = extracted.isEmpty()
            extractingText = false
        } else {
            pageBlocks = emptyList()
            noTextNotice = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            bitmap?.let { if (!it.isRecycled) runCatching { it.recycle() } }
        }
    }

    val displayName = if (doc.title.endsWith(".pdf", true)) doc.title else "${doc.title}.pdf"
    val deskBg = Color(0xFFDCE3EC)

    Scaffold(
        containerColor = deskBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBrand,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (textEditMode) {
                                textEditMode = false
                                pendingEdits.clear()
                            } else onBack()
                        },
                        modifier = Modifier.testTag("editor_back_btn"),
                    ) {
                        Icon(
                            if (textEditMode) Icons.Outlined.Close else Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White,
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (textEditMode) "PDF Mətn Redaktəsi" else displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (textEditMode) {
                                "${pendingEdits.size} dəyişiklik • Səh. ${currentPage + 1}/$totalPages"
                            } else {
                                "Səhifə ${currentPage + 1}/$totalPages" + if (isEncrypted) " • Parollu" else ""
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (textEditMode) TealMint else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    if (textEditMode) {
                        IconButton(onClick = { showAddTextDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Mətn əlavə et", tint = Color.White)
                        }
                        Surface(
                            color = if (pendingEdits.isNotEmpty()) TealMint else TealMint.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = pendingEdits.isNotEmpty()) {
                                    val copy = pendingEdits.toList()
                                    pendingEdits.clear()
                                    textEditMode = false
                                    onApplyTextEdits(copy)
                                }
                                .testTag("pdf_save_text_edits_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = "Saxla", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Saxla", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        IconButton(onClick = { showSearchBar = !showSearchBar }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Axtar", tint = if (showSearchBar) TealMint else Color.White)
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Outlined.Share, contentDescription = "Paylaş", tint = Color.White)
                        }
                        Surface(
                            color = TealMint,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onRequestPremiumAction(PremiumFeature.PDF_TEXT_EDIT) {
                                        pendingEdits.clear()
                                        textEditMode = true
                                    }
                                }
                                .testTag("pdf_text_edit_btn"),
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.TextFields, contentDescription = "Mətni redaktə et", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Menyu", tint = Color.White)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Mətni birbaşa redaktə et") },
                                    leadingIcon = { Icon(Icons.Outlined.TextFields, null) },
                                    onClick = {
                                        menuOpen = false
                                        onRequestPremiumAction(PremiumFeature.PDF_TEXT_EDIT) {
                                            pendingEdits.clear()
                                            textEditMode = true
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("İmza & Möhür əlavə et") },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                    onClick = { menuOpen = false; onOpenSignStamp(totalPages) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Səhifəni 90° çevir") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.RotateRight, null) },
                                    onClick = {
                                        menuOpen = false
                                        onRequestPremiumAction(PremiumFeature.PAGE_ROTATE_DELETE) {
                                            onRotatePage(currentPage, 90)
                                        }
                                    },
                                )
                                if (totalPages > 1) {
                                    DropdownMenuItem(
                                        text = { Text("Cari səhifəni sil") },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                                        onClick = {
                                            menuOpen = false
                                            onRequestPremiumAction(PremiumFeature.PAGE_ROTATE_DELETE) {
                                                onDeletePage(currentPage)
                                            }
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Su nişanı (Pulsuz)") },
                                    leadingIcon = { Icon(Icons.Outlined.BrandingWatermark, null) },
                                    onClick = { menuOpen = false; onOpenWatermark() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Qeydlər") },
                                    leadingIcon = { Icon(Icons.Outlined.EditNote, null) },
                                    onClick = { menuOpen = false; showNotesSheet = true },
                                )
                                if (isEncrypted) {
                                    DropdownMenuItem(
                                        text = { Text("Parolu daimi aç") },
                                        leadingIcon = { Icon(Icons.Outlined.LockOpen, null) },
                                        onClick = { menuOpen = false; onUnlockPermanent() },
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("AES-256 parol qoy") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                        onClick = { menuOpen = false; onLockPdf() },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Çap et") },
                                    leadingIcon = { Icon(Icons.Outlined.Print, null) },
                                    onClick = { menuOpen = false; onPrint() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Cihaza ixrac et") },
                                    leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                    onClick = { menuOpen = false; onExport() },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Optional PDF Search Bar
                if (showSearchBar && !textEditMode) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("PDF-də axtar…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val (pages, hits) = withContext(Dispatchers.IO) {
                                            PdfTextEditEngine.searchText(context, File(effectiveFilePath), searchQuery)
                                        }
                                        searchMatches = pages
                                        searchHits = hits
                                        if (pages.isNotEmpty()) currentPage = pages.first()
                                    }
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text("Tap", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (searchQuery.isNotBlank()) {
                        Surface(color = TealMint.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (searchHits > 0) "$searchHits nəticə • Səhifələr: ${searchMatches.joinToString { (it + 1).toString() }}"
                                else "Nəticə tapılmadı",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyBrand,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Helper banner in direct text edit mode
                if (textEditMode) {
                    Surface(color = TealMint.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = when {
                                    extractingText -> "Mətn blokları oxunur…"
                                    noTextNotice -> "Skan olunmuş PDF — '+ ' düyməsi ilə yeni mətn əlavə edin"
                                    else -> "Dəyişmək üçün çərçivəyə alınmış sətrə toxunun (${pageBlocks.size} sətir)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyBrand,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { showAddTextDialog = true }) {
                                Text("+ Mətn", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyBrand)
                            }
                        }
                    }
                }

                // Compact Page & Zoom Bar
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                                Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Əvvəlki")
                            }
                            Text(
                                text = "${currentPage + 1} / $totalPages",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(onClick = { if (currentPage < totalPages - 1) currentPage++ }, enabled = currentPage < totalPages - 1) {
                                Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Növbəti")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }, enabled = zoom > 1f) {
                                Icon(Icons.Outlined.ZoomOut, contentDescription = "Kiçilt", modifier = Modifier.size(19.dp))
                            }
                            Text(
                                text = "${(zoom * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = NavyBrand,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { zoom = if (zoom < 1.5f) 1.5f else 1f }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                            IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.25f) }, enabled = zoom < 2.25f) {
                                Icon(Icons.Outlined.ZoomIn, contentDescription = "Böyüt", modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Distinct Elevated White PDF Page on Cool Gray Desk Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(deskBg),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        loading -> CircularProgressIndicator(color = TealMint)
                        bitmap == null || bitmap?.isRecycled == true -> Text(
                            "PDF səhifəsi açıla bilmədi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        else -> {
                            val vScroll = rememberScrollState()
                            val hScroll = rememberScrollState()
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(vScroll)
                                    .horizontalScroll(hScroll)
                                    .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFC5CED9)),
                                    modifier = Modifier
                                        .shadow(6.dp, RoundedCornerShape(4.dp))
                                        .then(
                                            if (zoom > 1f) Modifier.width((340 * zoom).dp)
                                            else Modifier.fillMaxWidth(),
                                        ),
                                ) {
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val renderedBmp = bitmap!!
                                        val aspect = renderedBmp.height.toFloat() / renderedBmp.width.coerceAtLeast(1)
                                        val boxW = maxWidth
                                        val boxH = boxW * aspect

                                        Image(
                                            bitmap = renderedBmp.asImageBitmap(),
                                            contentDescription = "PDF səhifə ${currentPage + 1}",
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier.fillMaxWidth(),
                                        )

                                        // Direct Editable PDF Text Overlay Boxes
                                        if (textEditMode) {
                                            pageBlocks.forEach { blk ->
                                                val editForBlock = pendingEdits.findLast {
                                                    it.pageIndex == currentPage && it.originalBlock?.id == blk.id
                                                }
                                                val leftPx = (blk.xFrac * boxW.value).dp
                                                val topPx = (blk.yFrac * boxH.value).dp
                                                val wDp = (blk.widthFrac * boxW.value).coerceAtLeast(24f).dp
                                                val hDp = (blk.heightFrac * boxH.value).coerceAtLeast(16f).dp

                                                Box(
                                                    modifier = Modifier
                                                        .offset {
                                                            IntOffset(
                                                                leftPx.roundToPx(),
                                                                topPx.roundToPx(),
                                                            )
                                                        }
                                                        .width(wDp)
                                                        .height(hDp)
                                                        .background(
                                                            when {
                                                                editForBlock?.deleteOnly == true -> Color(0xFFFEE2E2).copy(alpha = 0.85f)
                                                                editForBlock != null -> Color.White.copy(alpha = 0.94f)
                                                                else -> TealMint.copy(alpha = 0.14f)
                                                            }
                                                        )
                                                        .border(
                                                            1.dp,
                                                            when {
                                                                editForBlock?.deleteOnly == true -> Color(0xFFDC2626)
                                                                editForBlock != null -> Color(0xFF1D4ED8)
                                                                else -> TealMint
                                                            },
                                                        )
                                                        .clickable { editingBlock = blk },
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    if (editForBlock != null && !editForBlock.deleteOnly) {
                                                        val (r, g, b) = editForBlock.colorRgb
                                                        Text(
                                                            text = editForBlock.newText,
                                                            color = Color(r, g, b),
                                                            fontSize = (editForBlock.fontSizePt * 0.62f).coerceIn(7f, 18f).sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }

                                            // Newly added free-floating text boxes preview
                                            pendingEdits.filter { it.pageIndex == currentPage && it.originalBlock == null && !it.deleteOnly }
                                                .forEach { added ->
                                                    val lx = (added.xFrac * boxW.value).dp
                                                    val ty = (added.yFrac * boxH.value).dp
                                                    val (r, g, b) = added.colorRgb
                                                    Box(
                                                        modifier = Modifier
                                                            .offset { IntOffset(lx.roundToPx(), ty.roundToPx()) }
                                                            .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                                                            .border(1.dp, Color(0xFF1D4ED8), RoundedCornerShape(3.dp))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                                    ) {
                                                        Text(
                                                            text = added.newText,
                                                            color = Color(r, g, b),
                                                            fontSize = (added.fontSizePt * 0.72f).coerceIn(8f, 20f).sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                    }
                                                }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating White Rounded Bottom Action Pill
            if (!textEditMode) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 5.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FloatingPillAction(Icons.Outlined.TextFields, "Mətn") {
                            onRequestPremiumAction(PremiumFeature.PDF_TEXT_EDIT) {
                                pendingEdits.clear()
                                textEditMode = true
                            }
                        }
                        FloatingPillAction(Icons.Outlined.BrandingWatermark, "Su nişanı") { onOpenWatermark() }
                        FloatingPillAction(Icons.Outlined.EditNote, "Qeyd") { showNotesSheet = true }
                        FloatingPillAction(Icons.Outlined.Draw, "İmza") { onOpenSignStamp(totalPages) }
                        FloatingPillAction(
                            if (isEncrypted) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                            if (isEncrypted) "Aç" else "Parol",
                        ) { if (isEncrypted) onUnlockPermanent() else onLockPdf() }
                    }
                }
            }
        }
    }

    // Edit existing PDF text block dialog
    editingBlock?.let { blk ->
        val existingEdit = pendingEdits.findLast { it.originalBlock?.id == blk.id && it.pageIndex == currentPage }
        var textVal by remember(blk.id) { mutableStateOf(existingEdit?.newText ?: blk.text) }
        var fontSize by remember(blk.id) { mutableFloatStateOf(existingEdit?.fontSizePt ?: blk.fontSizePt.coerceIn(7f, 28f)) }
        var colorChoice by remember(blk.id) { mutableStateOf(existingEdit?.colorRgb ?: Triple(15, 43, 70)) }

        AlertDialog(
            onDismissRequest = { editingBlock = null },
            title = { Text("PDF mətnini dəyiş") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = { textVal = it },
                        label = { Text("Yeni mətn") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Şrift ölçüsü: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 7f..28f,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PDF_EDIT_COLORS.forEach { (rgb, col) ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (colorChoice == rgb) 2.5.dp else 1.dp,
                                        color = if (colorChoice == rgb) TealMint else Color.LightGray,
                                        shape = CircleShape,
                                    )
                                    .clickable { colorChoice = rgb },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingEdits.removeAll { it.originalBlock?.id == blk.id && it.pageIndex == currentPage }
                        pendingEdits.add(
                            PdfTextEdit(
                                originalBlock = blk,
                                pageIndex = currentPage,
                                newText = textVal,
                                xFrac = blk.xFrac,
                                yFrac = blk.yFrac,
                                widthFrac = blk.widthFrac,
                                heightFrac = blk.heightFrac,
                                fontSizePt = fontSize,
                                colorRgb = colorChoice,
                            )
                        )
                        editingBlock = null
                    },
                ) { Text("Tətbiq et") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            pendingEdits.removeAll { it.originalBlock?.id == blk.id && it.pageIndex == currentPage }
                            pendingEdits.add(
                                PdfTextEdit(
                                    originalBlock = blk,
                                    pageIndex = currentPage,
                                    newText = "",
                                    xFrac = blk.xFrac,
                                    yFrac = blk.yFrac,
                                    widthFrac = blk.widthFrac,
                                    heightFrac = blk.heightFrac,
                                    deleteOnly = true,
                                )
                            )
                            editingBlock = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626)),
                    ) { Text("Sil") }
                    TextButton(onClick = { editingBlock = null }) { Text("Ləğv et") }
                }
            },
        )
    }

    // Add brand-new text box anywhere on PDF page
    if (showAddTextDialog) {
        var newText by remember { mutableStateOf("") }
        var posX by remember { mutableFloatStateOf(0.12f) }
        var posY by remember { mutableFloatStateOf(0.18f) }
        var fontSize by remember { mutableFloatStateOf(13f) }
        var colorChoice by remember { mutableStateOf(Triple(15, 43, 70)) }

        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Yeni mətn bloku əlavə et") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        label = { Text("Əlavə ediləcək mətn") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Üfüqi mövqe (X): ${(posX * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = posX, onValueChange = { posX = it }, valueRange = 0.04f..0.75f)
                    Text("Şaquli mövqe (Y): ${(posY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = posY, onValueChange = { posY = it }, valueRange = 0.04f..0.90f)
                    Text("Ölçü: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelSmall)
                    Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 8f..28f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PDF_EDIT_COLORS.forEach { (rgb, col) ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (colorChoice == rgb) 2.5.dp else 1.dp,
                                        color = if (colorChoice == rgb) TealMint else Color.LightGray,
                                        shape = CircleShape,
                                    )
                                    .clickable { colorChoice = rgb },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newText.isNotBlank(),
                    onClick = {
                        pendingEdits.add(
                            PdfTextEdit(
                                originalBlock = null,
                                pageIndex = currentPage,
                                newText = newText.trim(),
                                xFrac = posX,
                                yFrac = posY,
                                widthFrac = 0.4f,
                                heightFrac = 0.05f,
                                fontSizePt = fontSize,
                                colorRgb = colorChoice,
                            )
                        )
                        showAddTextDialog = false
                    },
                ) { Text("Əlavə et") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddTextDialog = false }) { Text("Ləğv et") } },
        )
    }

    if (showNotesSheet) {
        var noteText by remember(doc.pdfNotes) { mutableStateOf(doc.pdfNotes) }
        ModalBottomSheet(onDismissRequest = { showNotesSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Sənəd qeydləri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Qeyd və ya şərhlər") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSaveNotes(noteText)
                        showNotesSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Qeydləri yadda saxla")
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun FloatingPillAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}
