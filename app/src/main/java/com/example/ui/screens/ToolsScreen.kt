package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.docengine.ScanFilter
import com.example.core.docengine.WatermarkConfig
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.data.local.SavedStampEntity
import com.example.ui.components.FormatTileIcon
import com.example.ui.components.PasswordDialog
import com.example.ui.theme.FormatDocx
import com.example.ui.theme.FormatPdf
import com.example.ui.theme.FormatPptx
import com.example.ui.theme.FormatTxt
import com.example.ui.theme.FormatXlsx
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SuccessGreen

@Composable
fun ToolsScreen(
    allDocs: List<DocumentEntity>,
    savedStamps: List<SavedStampEntity>,
    watermarkConfig: WatermarkConfig,
    createCameraUri: () -> Uri,
    onMergePdfs: (List<DocumentEntity>, String) -> Unit,
    onSplitPdf: (DocumentEntity, List<Int>, String) -> Unit,
    onImagesToPdf: (List<Uri>, String, ScanFilter) -> Unit,
    onSaveStampOnly: (String, String, Bitmap) -> Unit,
    onStampPdf: (DocumentEntity, Bitmap, String, String, Boolean, Int, Float, Float, Float) -> Unit,
    onDeleteStamp: (SavedStampEntity) -> Unit,
    onOpenWatermarkDesigner: () -> Unit,
    onApplyWatermarkToPdf: (DocumentEntity, WatermarkConfig) -> Unit,
    onEncryptPdf: (DocumentEntity, String) -> Unit,
    onPrintDoc: (DocumentEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pdfDocs = remember(allDocs) {
        allDocs.filter { it.extension.equals("pdf", true) && !it.isEncrypted }
    }
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tools_hero) else null

    var showMergeSheet by remember { mutableStateOf(false) }
    var showSplitSheet by remember { mutableStateOf(false) }
    var showScanSheet by remember { mutableStateOf(false) }
    var showSignPickPdf by remember { mutableStateOf(false) }
    var signTargetPdf by remember { mutableStateOf<DocumentEntity?>(null) }
    var showStampCreatorOnly by remember { mutableStateOf(false) }
    var showEncryptPickPdf by remember { mutableStateOf(false) }
    var encryptTargetPdf by remember { mutableStateOf<DocumentEntity?>(null) }
    var showWatermarkPickPdf by remember { mutableStateOf(false) }
    var showPrintPickDoc by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "PDF və Sənəd Alətləri",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Hamısı oflayn işləyir — əlavə proqram tələb etmir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_tools_hero,
                    contentDescription = "PDF alətləri",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A162C).copy(alpha = 0.88f), Color.Transparent)
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .align(Alignment.CenterStart),
                    ) {
                        Surface(
                            color = SuccessGreen.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                "TAM OFLAYN • PULSUZ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6EE7B7),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Birləşdir, Skan et, İmzala, Qoru",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${pdfDocs.size} açıq PDF hazırdır • AES-256 qorunma və çap dəstəyi",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.84f),
                        )
                    }
                }
            }
        }

        // Tool Grid Rows
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ToolCard(
                    icon = Icons.Outlined.MergeType,
                    tint = FormatPdf,
                    title = "PDF Birləşdir",
                    subtitle = "2+ PDF-i tək fayla",
                    onClick = { showMergeSheet = true },
                    modifier = Modifier.weight(1f).testTag("tool_merge_pdf"),
                )
                ToolCard(
                    icon = Icons.Outlined.CallSplit,
                    tint = FormatPptx,
                    title = "PDF Ayır",
                    subtitle = "Seçilmiş səhifələr",
                    onClick = { showSplitSheet = true },
                    modifier = Modifier.weight(1f).testTag("tool_split_pdf"),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ToolCard(
                    icon = Icons.Outlined.DocumentScanner,
                    tint = FormatDocx,
                    title = "Skan & Şəkil→PDF",
                    subtitle = "Kamera / Qalereya",
                    onClick = { showScanSheet = true },
                    modifier = Modifier.weight(1f).testTag("tool_scan_pdf"),
                )
                ToolCard(
                    icon = Icons.Outlined.Draw,
                    tint = FormatXlsx,
                    title = "İmza & Möhür",
                    subtitle = "PDF üzərinə vur",
                    onClick = { showSignPickPdf = true },
                    modifier = Modifier.weight(1f).testTag("tool_sign_pdf"),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ToolCard(
                    icon = Icons.Outlined.BrandingWatermark,
                    tint = FormatTxt,
                    title = "Su Nişanı",
                    subtitle = if (watermarkConfig.enabled) "Aktiv • Pulsuz" else "Pulsuz tənzimlə",
                    onClick = onOpenWatermarkDesigner,
                    modifier = Modifier.weight(1f).testTag("tool_watermark"),
                )
                ToolCard(
                    icon = Icons.Outlined.Lock,
                    tint = GoldAccent,
                    title = "Parolla Qoru",
                    subtitle = "AES-256 şifrələmə",
                    onClick = { showEncryptPickPdf = true },
                    modifier = Modifier.weight(1f).testTag("tool_encrypt_pdf"),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ToolCard(
                    icon = Icons.Outlined.Print,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "Sənəd Çap Et",
                    subtitle = "PrintManager",
                    onClick = { showPrintPickDoc = true },
                    modifier = Modifier.weight(1f).testTag("tool_print"),
                )
                ToolCard(
                    icon = Icons.Outlined.BrandingWatermark,
                    tint = SuccessGreen,
                    title = "PDF-ə Su Nişanı",
                    subtitle = "Mövcud PDF-ə vur",
                    onClick = { showWatermarkPickPdf = true },
                    modifier = Modifier.weight(1f).testTag("tool_apply_watermark_pdf"),
                )
            }
        }

        // Saved Signatures & Stamps Library
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Saxlanılmış imza və möhürlər (${savedStamps.size})", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { showStampCreatorOnly = true }) { Text("+ Yarat") }
                    }
                    if (savedStamps.isEmpty()) {
                        Text(
                            "Hələ imza və ya möhür yaratmamısınız. Yaradın və istənilən PDF-ə 1 toxunuşla vurun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        savedStamps.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (st.kind == "SIGNATURE") FormatDocx.copy(alpha = 0.14f) else FormatXlsx.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            if (st.kind == "SIGNATURE") "İMZA" else "MÖHÜR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (st.kind == "SIGNATURE") FormatDocx else FormatXlsx,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(st.name, style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { onDeleteStamp(st) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Sil", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // ---- Sheets & Dialogs ----
    if (showMergeSheet) {
        MergePdfsSheet(
            pdfs = pdfDocs,
            onDismiss = { showMergeSheet = false },
            onMerge = { list, title ->
                showMergeSheet = false
                onMergePdfs(list, title)
            },
        )
    }

    if (showSplitSheet) {
        SplitPdfSheet(
            pdfs = pdfDocs,
            onDismiss = { showSplitSheet = false },
            onSplit = { doc, indices, title ->
                showSplitSheet = false
                onSplitPdf(doc, indices, title)
            },
        )
    }

    if (showScanSheet) {
        ImageScannerToPdfSheet(
            createCameraUri = createCameraUri,
            onDismiss = { showScanSheet = false },
            onCreatePdf = { uris, title, filter ->
                showScanSheet = false
                onImagesToPdf(uris, title, filter)
            },
        )
    }

    if (showSignPickPdf) {
        PickDocumentDialog(
            title = "İmzalanacaq PDF seçin",
            docs = pdfDocs,
            emptyText = "Açıq PDF faylı tapılmadı. Əvvəlcə PDF yaradın və ya çevirin.",
            onDismiss = { showSignPickPdf = false },
            onPick = { doc ->
                showSignPickPdf = false
                signTargetPdf = doc
            },
        )
    }

    signTargetPdf?.let { target ->
        SignatureAndStampSheet(
            totalPages = target.pageOrItemCount.coerceAtLeast(1),
            showPlacementOptions = true,
            onDismiss = { signTargetPdf = null },
            onConfirm = { bmp, name, kind, saveLib, pageIdx, x, y, w ->
                signTargetPdf = null
                onStampPdf(target, bmp, name, kind, saveLib, pageIdx, x, y, w)
            },
        )
    }

    if (showStampCreatorOnly) {
        SignatureAndStampSheet(
            showPlacementOptions = false,
            onDismiss = { showStampCreatorOnly = false },
            onConfirm = { bmp, name, kind, _, _, _, _, _ ->
                showStampCreatorOnly = false
                onSaveStampOnly(name, kind, bmp)
            },
        )
    }

    if (showEncryptPickPdf) {
        PickDocumentDialog(
            title = "Qorunacaq PDF seçin",
            docs = pdfDocs,
            emptyText = "Şifrələnməmiş PDF faylı yoxdur.",
            onDismiss = { showEncryptPickPdf = false },
            onPick = { doc ->
                showEncryptPickPdf = false
                encryptTargetPdf = doc
            },
        )
    }

    encryptTargetPdf?.let { target ->
        PasswordDialog(
            title = "AES-256 Parol təyin et",
            subtitle = "“${target.title}” faylı parolla şifrələnəcək. Parolu unutmayın!",
            confirmLabel = "Şifrələ",
            onDismiss = { encryptTargetPdf = null },
            onConfirm = { pwd ->
                encryptTargetPdf = null
                onEncryptPdf(target, pwd)
            },
        )
    }

    if (showWatermarkPickPdf) {
        PickDocumentDialog(
            title = "Su nişanı vurulacaq PDF",
            docs = pdfDocs,
            emptyText = "Açıq PDF faylı yoxdur.",
            onDismiss = { showWatermarkPickPdf = false },
            onPick = { doc ->
                showWatermarkPickPdf = false
                onApplyWatermarkToPdf(doc, watermarkConfig.copy(enabled = true))
            },
        )
    }

    if (showPrintPickDoc) {
        PickDocumentDialog(
            title = "Çap ediləcək sənəd seçin",
            docs = allDocs.filter { !it.isEncrypted },
            emptyText = "Çap üçün açıq sənəd yoxdur.",
            onDismiss = { showPrintPickDoc = false },
            onPick = { doc ->
                showPrintPickDoc = false
                onPrintDoc(doc)
            },
        )
    }
}

@Composable
private fun ToolCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MergePdfsSheet(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onMerge: (List<DocumentEntity>, String) -> Unit,
) {
    val selected = remember { mutableStateListOf<DocumentEntity>() }
    var outTitle by remember { mutableStateOf("Birləşdirilmiş PDF") }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("PDF Birləşdir (Merge)", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = outTitle,
                onValueChange = { outTitle = it },
                label = { Text("Nəticə fayl adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (pdfs.size < 2) {
                Text(
                    "Birləşdirmək üçün ən azı 2 açıq PDF faylı lazımdır. Hazırda ${pdfs.size} PDF var.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                pdfs.forEach { doc ->
                    val idx = selected.indexOfFirst { it.id == doc.id }
                    val isSel = idx >= 0
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { if (isSel) selected.removeAt(idx) else selected.add(doc) },
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = isSel, onCheckedChange = { if (isSel) selected.removeAt(idx) else selected.add(doc) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${doc.pageOrItemCount} səhifə", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSel) {
                                Text("#${idx + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val item = selected.removeAt(idx)
                                            selected.add(idx - 1, item)
                                        }
                                    },
                                    enabled = idx > 0,
                                ) { Icon(Icons.Outlined.ArrowUpward, "Yuxarı", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < selected.lastIndex) {
                                            val item = selected.removeAt(idx)
                                            selected.add(idx + 1, item)
                                        }
                                    },
                                    enabled = idx < selected.lastIndex,
                                ) { Icon(Icons.Outlined.ArrowDownward, "Aşağı", modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { onMerge(selected.toList(), outTitle) },
                enabled = selected.size >= 2,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Birləşdir (${selected.size} PDF)") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SplitPdfSheet(
    pdfs: List<DocumentEntity>,
    onDismiss: () -> Unit,
    onSplit: (DocumentEntity, List<Int>, String) -> Unit,
) {
    var chosen by remember { mutableStateOf(pdfs.firstOrNull()) }
    val selectedPages = remember(chosen?.id) { mutableStateListOf(0) }
    var outTitle by remember(chosen?.id) { mutableStateOf("${chosen?.title.orEmpty()} (Seçilmiş)") }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("PDF Səhifə Ayır (Split)", style = MaterialTheme.typography.titleLarge)
            if (pdfs.isEmpty()) {
                Text("Açıq PDF faylı yoxdur.", style = MaterialTheme.typography.bodyMedium)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pdfs.forEach { doc ->
                        FilterChip(
                            selected = chosen?.id == doc.id,
                            onClick = { chosen = doc },
                            label = { Text(doc.title.take(18)) },
                        )
                    }
                }
                chosen?.let { doc ->
                    val pageCount = doc.pageOrItemCount.coerceAtLeast(1)
                    Text("Ayrılacaq səhifələri seçin ($pageCount səhifə):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0 until pageCount) {
                            val isSel = selectedPages.contains(i)
                            FilterChip(
                                selected = isSel,
                                onClick = { if (isSel) selectedPages.remove(i) else selectedPages.add(i) },
                                label = { Text("Səh. ${i + 1}") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = outTitle,
                        onValueChange = { outTitle = it },
                        label = { Text("Yeni PDF adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSplit(doc, selectedPages.toList(), outTitle) },
                        enabled = selectedPages.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("${selectedPages.size} səhifəni yeni PDF et") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ImageScannerToPdfSheet(
    createCameraUri: () -> Uri,
    onDismiss: () -> Unit,
    onCreatePdf: (List<Uri>, String, ScanFilter) -> Unit,
) {
    val uris = remember { mutableStateListOf<Uri>() }
    var filter by remember { mutableStateOf(ScanFilter.DOCUMENT_BW) }
    var title by remember { mutableStateOf("Skan edilmiş sənəd") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { picked -> uris.addAll(picked) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) pendingCameraUri?.let(uris::add)
        pendingCameraUri = null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Şəkildən PDF & Sənəd Skaneri", style = MaterialTheme.typography.titleLarge)
            Text(
                "Qalereyadan çoxlu şəkil seçin (icazəsiz Photo Picker) və ya kamera ilə sənəd çəkin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Qalereya")
                }
                OutlinedButton(
                    onClick = {
                        val u = createCameraUri()
                        pendingCameraUri = u
                        cameraLauncher.launch(u)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kamera")
                }
            }
            Text("Seçilmiş səhifə sayı: ${uris.size}", style = MaterialTheme.typography.labelLarge)
            if (uris.isNotEmpty()) {
                TextButton(onClick = { uris.clear() }) { Text("Seçimi təmizlə") }
            }
            Text("Skan filtri", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScanFilter.entries.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.labelAz) })
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("PDF fayl adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onCreatePdf(uris.toList(), title, filter) },
                enabled = uris.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("PDF yarat (${uris.size} səhifə)") }
        }
    }
}

@Composable
private fun PickDocumentDialog(
    title: String,
    docs: List<DocumentEntity>,
    emptyText: String,
    onDismiss: () -> Unit,
    onPick: (DocumentEntity) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (docs.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    docs.forEach { doc ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPick(doc) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FormatTileIcon(format = DocFormat.fromExtension(doc.extension), size = 34)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(doc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${doc.pageOrItemCount} səhifə/hissə", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bağla") } },
    )
}
