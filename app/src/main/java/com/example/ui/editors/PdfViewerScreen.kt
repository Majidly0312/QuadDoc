package com.example.ui.editors

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.docengine.PdfRenderHelper
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.FormatPillBadge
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
        val bmp = withContext(Dispatchers.IO) {
            PdfRenderHelper.renderPage(File(effectiveFilePath), currentPage, targetWidth = 1080)
        }
        bitmap = bmp
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FormatPillBadge(format = DocFormat.PDF)
                            if (isEncrypted) {
                                Icon(Icons.Outlined.Lock, contentDescription = "Parollu", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = "Səhifə ${currentPage + 1} / $totalPages",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (!isEncrypted) {
                        IconButton(
                            onClick = { onOpenSignStamp(totalPages) },
                            modifier = Modifier.testTag("pdf_sign_btn"),
                        ) {
                            Icon(Icons.Outlined.Draw, contentDescription = "İmza və möhür")
                        }
                    }
                    IconButton(
                        onClick = { showNotesSheet = true },
                        modifier = Modifier.testTag("pdf_notes_btn"),
                    ) {
                        Icon(Icons.Outlined.EditNote, contentDescription = "Qeydlər")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Daha çox")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (!isEncrypted) {
                                DropdownMenuItem(
                                    text = { Text("Su nişanı əlavə et (Pulsuz)") },
                                    leadingIcon = { Icon(Icons.Outlined.BrandingWatermark, null) },
                                    onClick = { menuOpen = false; onOpenWatermark() },
                                )
                                DropdownMenuItem(
                                    text = { Text("AES-256 parol qoy") },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                    onClick = { menuOpen = false; onLockPdf() },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Parol kilidini birdəfəlik qaldır") },
                                    leadingIcon = { Icon(Icons.Outlined.LockOpen, null) },
                                    onClick = { menuOpen = false; onUnlockPermanent() },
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
                            DropdownMenuItem(
                                text = { Text("Paylaş") },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = { menuOpen = false; onShare() },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (currentPage > 0) currentPage-- },
                            enabled = currentPage > 0,
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Əvvəlki səhifə")
                        }
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        IconButton(
                            onClick = { if (currentPage < totalPages - 1) currentPage++ },
                            enabled = currentPage < totalPages - 1,
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Növbəti səhifə")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) },
                            enabled = zoom > 0.75f,
                        ) {
                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Kiçilt")
                        }
                        Text(
                            text = "${(zoom * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        IconButton(
                            onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) },
                            enabled = zoom < 2.5f,
                        ) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Böyüt")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            when {
                loading -> CircularProgressIndicator()
                bitmap != null -> {
                    val bmp = bitmap!!
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = Color.White,
                            shadowElevation = 6.dp,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF səhifə ${currentPage + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.width((360 * zoom).dp),
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = "PDF səhifəsini göstərmək mümkün olmadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showNotesSheet) {
        PdfNotesSheet(
            initialNotes = doc.pdfNotes,
            onDismiss = { showNotesSheet = false },
            onSave = { notes ->
                showNotesSheet = false
                onSaveNotes(notes)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfNotesSheet(
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var notes by remember(initialNotes) { mutableStateOf(initialNotes) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("PDF Qeydləri", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Bu PDF üçün şəxsi qeydləriniz yalnız cihazınızda saxlanılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Qeydinizi yazın") },
                minLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Ləğv et") }
                Button(
                    onClick = { onSave(notes) },
                    modifier = Modifier.weight(1.2f).height(48.dp),
                ) { Text("Saxla") }
            }
        }
    }
}
