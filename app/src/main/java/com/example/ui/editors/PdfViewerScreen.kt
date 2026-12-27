package com.example.ui.editors

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.docengine.LowRamHelper
import com.example.core.docengine.PdfRenderHelper
import com.example.data.local.DocumentEntity
import com.example.ui.theme.NavyBrand
import com.example.ui.theme.TealMint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    doc: DocumentEntity,
    effectiveFilePath: String,
    isEncrypted: Boolean,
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
    val previewWidth = remember(context) { LowRamHelper.pdfPreviewWidth(context) }

    var totalPages by remember(effectiveFilePath) { mutableIntStateOf(doc.pageOrItemCount.coerceAtLeast(1)) }
    var currentPage by remember(effectiveFilePath) { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveFilePath) {
        val count = withContext(Dispatchers.IO) { PdfRenderHelper.pageCount(File(effectiveFilePath)) }
        totalPages = count.coerceAtLeast(1)
    }

    LaunchedEffect(effectiveFilePath, currentPage) {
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

    DisposableEffect(Unit) {
        onDispose {
            bitmap?.let { if (!it.isRecycled) runCatching { it.recycle() } }
        }
    }

    val displayName = if (doc.title.endsWith(".pdf", true)) doc.title else "${doc.title}.pdf"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Deep Navy top bar with vibrant Mint-Teal Edit/Sign button matching Image 1 (Right Phone)
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBrand,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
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
                            text = "Səhifə ${currentPage + 1}/$totalPages" + if (isEncrypted) " • Parollu" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Outlined.Share, contentDescription = "Paylaş", tint = Color.White)
                    }
                    Surface(
                        color = TealMint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenSignStamp(totalPages) }
                            .testTag("pdf_sign_btn"),
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "İmza & Möhür", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Menyu", tint = Color.White)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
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
                                color = MaterialTheme.colorScheme.primary,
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

                // Crisp White PDF Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background),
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
                                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 92.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth(zoom.coerceAtMost(1f))
                                        .then(
                                            if (zoom > 1f) Modifier.width((340 * zoom).dp) else Modifier,
                                        ),
                                ) {
                                    Image(
                                        bitmap = bitmap!!.asImageBitmap(),
                                        contentDescription = "PDF səhifə ${currentPage + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating White Rounded Bottom Action Pill matching Image 1 (Right Phone)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FloatingPillAction(Icons.Outlined.BrandingWatermark, "Su nişanı") { onOpenWatermark() }
                    FloatingPillAction(Icons.Outlined.EditNote, "Qeyd") { showNotesSheet = true }
                    FloatingPillAction(Icons.Outlined.Draw, "İmza") { onOpenSignStamp(totalPages) }
                    FloatingPillAction(
                        if (isEncrypted) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        if (isEncrypted) "Aç" else "Parol",
                    ) { if (isEncrypted) onUnlockPermanent() else onLockPdf() }
                    FloatingPillAction(Icons.Outlined.Print, "Çap") { onPrint() }
                }
            }
        }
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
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
