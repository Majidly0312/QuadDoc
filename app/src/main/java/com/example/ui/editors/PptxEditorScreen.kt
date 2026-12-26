package com.example.ui.editors

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.core.docengine.PptxContent
import com.example.core.docengine.SlideItem
import com.example.core.docengine.SlideLayout
import com.example.core.docengine.SlidePalette
import com.example.core.docengine.SlideTransition
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.FormatPillBadge
import kotlinx.coroutines.delay

private fun hexColor(hex: String): Color = Color("#$hex".toColorInt())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PptxEditorScreen(
    doc: DocumentEntity,
    content: PptxContent,
    isDirty: Boolean,
    onContentChange: (PptxContent) -> Unit,
    onSave: () -> Unit,
    onConvertPdf: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    var slideshowMode by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val safeIdx = selectedIdx.coerceIn(0, (content.slides.size - 1).coerceAtLeast(0))
    val currentSlide = content.slides.getOrElse(safeIdx) {
        SlideItem(title = "Slayd", body = "")
    }

    val handleBack = {
        when {
            slideshowMode -> slideshowMode = false
            isDirty -> showExitConfirm = true
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    fun updateSlide(index: Int, transform: (SlideItem) -> SlideItem) {
        val list = content.slides.toMutableList()
        if (index in list.indices) {
            list[index] = transform(list[index])
            onContentChange(content.copy(slides = list))
        }
    }

    if (slideshowMode) {
        SlideshowOverlay(
            slides = content.slides,
            startIndex = safeIdx,
            onClose = { slideshowMode = false },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = handleBack) {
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
                            FormatPillBadge(format = DocFormat.PPTX)
                            Text(
                                text = "Slayd ${safeIdx + 1} / ${content.slides.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { slideshowMode = true }, modifier = Modifier.testTag("start_slideshow_btn")) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Təqdimat rejimi")
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("pptx_save_btn")) {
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
                                text = { Text("PDF-ə çevir (Slaydlar)") },
                                leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = { menuOpen = false; onConvertPdf() },
                            )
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
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) {
                        itemsIndexed(content.slides) { idx, slide ->
                            val selected = idx == safeIdx
                            val bg = hexColor(slide.palette.bgHex)
                            val fg = if (slide.palette.textDark) Color(0xFF0F172A) else Color.White
                            Box(
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) DocFormat.PPTX.accent else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { selectedIdx = idx }
                                    .padding(6.dp),
                            ) {
                                Text(
                                    text = "${idx + 1}. ${slide.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            val nextSlide = SlideItem(
                                title = "Slayd ${content.slides.size + 1}",
                                body = "Əsas fikir 1\nƏsas fikir 2",
                                palette = SlidePalette.entries[content.slides.size % SlidePalette.entries.size],
                            )
                            val updated = content.slides + nextSlide
                            onContentChange(content.copy(slides = updated))
                            selectedIdx = updated.lastIndex
                        },
                        modifier = Modifier.testTag("add_slide_btn"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Slayd əlavə et", tint = DocFormat.PPTX.accent)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live 16:9 Slide Preview Card supporting rich layouts
            SlideCanvasCard(
                slide = currentSlide,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                isFullscreen = false,
            )

            // Reorder + Palette + Duplicate/Delete Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()).weight(1f),
                ) {
                    SlidePalette.entries.forEach { pal ->
                        val active = pal == currentSlide.palette
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(hexColor(pal.bgHex))
                                .border(
                                    width = if (active) 3.dp else 1.dp,
                                    color = if (active) DocFormat.PPTX.accent else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable { updateSlide(safeIdx) { it.copy(palette = pal) } }
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            if (safeIdx > 0) {
                                onContentChange(content.moveSlide(safeIdx, safeIdx - 1))
                                selectedIdx = safeIdx - 1
                            }
                        },
                        enabled = safeIdx > 0,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Sola sürüşdür", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (safeIdx < content.slides.lastIndex) {
                                onContentChange(content.moveSlide(safeIdx, safeIdx + 1))
                                selectedIdx = safeIdx + 1
                            }
                        },
                        enabled = safeIdx < content.slides.lastIndex,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Sağa sürüşdür", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        val copy = currentSlide.copy(id = SlideItem.nextId())
                        val list = content.slides.toMutableList()
                        list.add(safeIdx + 1, copy)
                        onContentChange(content.copy(slides = list))
                        selectedIdx = safeIdx + 1
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Slaydı kopyala", modifier = Modifier.size(18.dp))
                    }
                    if (content.slides.size > 1) {
                        IconButton(onClick = {
                            val list = content.slides.toMutableList()
                            list.removeAt(safeIdx)
                            onContentChange(content.copy(slides = list))
                            selectedIdx = (safeIdx - 1).coerceAtLeast(0)
                        }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Slaydı sil",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Layout selector
            Text("Slayd sxemi (Layout)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SlideLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = currentSlide.layout == layout,
                        onClick = { updateSlide(safeIdx) { it.copy(layout = layout) } },
                        label = { Text(layout.labelAz) },
                    )
                }
            }

            // Transition selector
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Keçid:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlideTransition.entries.forEach { tr ->
                    FilterChip(
                        selected = currentSlide.transition == tr,
                        onClick = { updateSlide(safeIdx) { it.copy(transition = tr) } },
                        label = { Text(tr.labelAz) },
                    )
                }
            }

            OutlinedTextField(
                value = currentSlide.title,
                onValueChange = { v -> updateSlide(safeIdx) { it.copy(title = v) } },
                label = { Text("Slayd başlığı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            val bodyLabel = when (currentSlide.layout) {
                SlideLayout.TWO_COLUMN -> "Sol sütun mətni"
                SlideLayout.PROCESS_STEPS -> "Addımlar (hər sətir 1 addım)"
                SlideLayout.STAT_CARDS -> "Göstəricilər (məs: Satış: 120K₼)"
                SlideLayout.STANDARD -> "Slayd məzmunu"
            }
            OutlinedTextField(
                value = currentSlide.body,
                onValueChange = { v -> updateSlide(safeIdx) { it.copy(body = v) } },
                label = { Text(bodyLabel) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            if (currentSlide.layout == SlideLayout.TWO_COLUMN) {
                OutlinedTextField(
                    value = currentSlide.secondaryBody,
                    onValueChange = { v -> updateSlide(safeIdx) { it.copy(secondaryBody = v) } },
                    label = { Text("Sağ sütun mətni") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = currentSlide.notes,
                onValueChange = { v -> updateSlide(safeIdx) { it.copy(notes = v) } },
                label = { Text("Çıxışçı qeydləri (Speaker notes)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Dəyişikliklər saxlanılsın?") },
            text = { Text("Təqdimatda yadda saxlanılmamış dəyişikliklər var.") },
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
private fun SlideCanvasCard(
    slide: SlideItem,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean,
) {
    val bg = hexColor(slide.palette.bgHex)
    val accent = hexColor(slide.palette.accentHex)
    val fg = if (slide.palette.textDark) Color(0xFF0F172A) else Color.White
    val sub = if (slide.palette.textDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val cardBg = if (slide.palette.textDark) Color(0xFFF1F5F9) else Color.White.copy(alpha = 0.11f)

    Surface(
        shape = RoundedCornerShape(if (isFullscreen) 0.dp else 16.dp),
        shadowElevation = if (isFullscreen) 0.dp else 4.dp,
        color = bg,
        modifier = modifier,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(if (isFullscreen) 10.dp else 8.dp)
                    .fillMaxSize()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isFullscreen) 28.dp else 18.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = slide.title.ifBlank { "Slayd başlığı" },
                    style = if (isFullscreen) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(if (isFullscreen) 72.dp else 48.dp)
                        .height(3.dp)
                        .background(accent, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.height(if (isFullscreen) 18.dp else 10.dp))

                when (slide.layout) {
                    SlideLayout.STANDARD -> {
                        Text(
                            text = slide.body.ifBlank { "Məzmun əlavə edin…" },
                            style = if (isFullscreen) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            color = sub,
                            maxLines = if (isFullscreen) 12 else 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SlideLayout.TWO_COLUMN -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slide.body.ifBlank { "Sol sütun" },
                                    style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                                    color = sub,
                                    modifier = Modifier.padding(10.dp),
                                    maxLines = if (isFullscreen) 10 else 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slide.secondaryBody.ifBlank { "Sağ sütun" },
                                    style = if (isFullscreen) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                                    color = sub,
                                    modifier = Modifier.padding(10.dp),
                                    maxLines = if (isFullscreen) 10 else 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    SlideLayout.PROCESS_STEPS -> {
                        val steps = slide.body.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }.take(4)
                        val displaySteps = steps.ifEmpty { listOf("Addım 1", "Addım 2", "Addım 3") }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            displaySteps.forEachIndexed { idx, step ->
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Surface(color = accent, shape = CircleShape) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = step,
                                            style = if (isFullscreen) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
                                            color = sub,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SlideLayout.STAT_CARDS -> {
                        val items = slide.body.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }.take(3)
                        val displayItems = items.ifEmpty { listOf("Satış: +24%", "Müştəri: 1.2K", "Hədəf: 92%") }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            displayItems.forEach { raw ->
                                val parts = raw.split(":", limit = 2)
                                val lbl = parts.firstOrNull().orEmpty().trim()
                                val valTxt = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "100%" }
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = valTxt,
                                            style = if (isFullscreen) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

@Composable
private fun SlideshowOverlay(
    slides: List<SlideItem>,
    startIndex: Int,
    onClose: () -> Unit,
) {
    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))) }
    var autoPlay by remember { mutableStateOf(false) }

    LaunchedEffect(autoPlay, index) {
        if (autoPlay && slides.size > 1) {
            delay(5000L)
            index = (index + 1) % slides.size
        }
    }

    val slide = slides[index]
    val bg = hexColor(slide.palette.bgHex)
    val fg = if (slide.palette.textDark) Color(0xFF0F172A) else Color.White
    val sub = if (slide.palette.textDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .safeDrawingPadding(),
    ) {
        AnimatedContent(
            targetState = slide,
            transitionSpec = {
                when (targetState.transition) {
                    SlideTransition.NONE -> fadeIn() togetherWith fadeOut()
                    SlideTransition.FADE -> fadeIn() togetherWith fadeOut()
                    SlideTransition.SLIDE -> slideInHorizontally { it / 2 } + fadeIn() togetherWith slideOutHorizontally { -it / 2 } + fadeOut()
                }
            },
            label = "slideshow_transition",
            modifier = Modifier.fillMaxSize(),
        ) { target ->
            SlideCanvasCard(
                slide = target,
                modifier = Modifier.fillMaxSize(),
                isFullscreen = true,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { autoPlay = !autoPlay }) {
                Icon(
                    if (autoPlay) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = "Avto-keçid",
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (autoPlay) "Dayandır" else "Avto 5s", color = fg)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Bağla", tint = fg)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (index > 0) index-- }, enabled = index > 0) {
                Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Əvvəlki", tint = fg)
            }
            Text(
                text = "${index + 1} / ${slides.size}",
                style = MaterialTheme.typography.labelLarge,
                color = sub,
            )
            IconButton(onClick = { if (index < slides.lastIndex) index++ }, enabled = index < slides.lastIndex) {
                Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Növbəti", tint = fg)
            }
        }
    }
}
