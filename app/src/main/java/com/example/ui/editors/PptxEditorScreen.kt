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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.data.local.DocumentEntity
import kotlinx.coroutines.delay

private fun hexColor(hex: String): Color = Color("#$hex".toColorInt())

private enum class PptRibbonTab(val labelAz: String) {
    DESIGN("Dizayn"),
    LAYOUT("Sxem"),
    SLIDE("Slayd"),
    PRESENT("Təqdimat"),
}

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
    var activeTab by remember { mutableStateOf(PptRibbonTab.DESIGN) }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var slideshowMode by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val safeIdx = selectedIdx.coerceIn(0, (content.slides.size - 1).coerceAtLeast(0))
    val currentSlide = content.slides.getOrElse(safeIdx) {
        SlideItem(title = "Slayd 1", body = "")
    }

    fun updateSlide(transform: (SlideItem) -> SlideItem) {
        val updated = content.slides.toMutableList()
        if (safeIdx in updated.indices) {
            updated[safeIdx] = transform(updated[safeIdx])
            onContentChange(PptxContent(updated))
        }
    }

    val handleBack = {
        when {
            slideshowMode -> slideshowMode = false
            isDirty -> showExitConfirm = true
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    if (slideshowMode) {
        SlideshowFullscreen(
            slides = content.slides,
            initialIndex = safeIdx,
            onClose = { slideshowMode = false },
        )
        return
    }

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
                        Text(
                            text = if (isDirty) "Slayd ${safeIdx + 1}/${content.slides.size} • Saxlanmayıb"
                            else "Slayd ${safeIdx + 1} / ${content.slides.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDirty) com.example.ui.theme.TealMint else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { slideshowMode = true }, modifier = Modifier.testTag("pptx_play_btn")) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Təqdimata başla", tint = com.example.ui.theme.TealMint)
                    }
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
            // Slide Filmstrip Bar with Emerald Active Border
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(content.slides) { idx, slide ->
                            val selected = idx == safeIdx
                            Surface(
                                modifier = Modifier
                                    .width(86.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { selectedIdx = idx },
                                shape = RoundedCornerShape(8.dp),
                                color = hexColor(slide.palette.bgHex),
                            ) {
                                Box(modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = slide.title.ifBlank { "Slayd ${idx + 1}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (slide.palette.textDark) Color(0xFF0F172A) else Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = hexColor(slide.palette.accentHex),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                    )
                                }
                            }
                        }
                        item {
                            Surface(
                                modifier = Modifier
                                    .width(56.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        val next = SlideItem(
                                            title = "Slayd ${content.slides.size + 1}",
                                            body = "Yeni məzmun əlavə edin",
                                            palette = currentSlide.palette,
                                        )
                                        onContentChange(PptxContent(content.slides + next))
                                        selectedIdx = content.slides.size
                                    },
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Yeni slayd", tint = MaterialTheme.colorScheme.primary)
                                }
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
            // PowerPoint Tabbed Ribbon (Design | Layout | Slide | Present)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                    ) {
                        PptRibbonTab.entries.forEach { tab ->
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

                    when (activeTab) {
                        PptRibbonTab.DESIGN -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SlidePalette.entries.forEach { palette ->
                                val active = currentSlide.palette == palette
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable { updateSlide { it.copy(palette = palette) } },
                                    color = hexColor(palette.bgHex),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(hexColor(palette.accentHex)))
                                        Text(
                                            text = palette.labelAz,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (palette.textDark) Color(0xFF0F172A) else Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        PptRibbonTab.LAYOUT -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SlideLayout.entries.forEach { layout ->
                                FilterChip(
                                    selected = currentSlide.layout == layout,
                                    onClick = { updateSlide { it.copy(layout = layout) } },
                                    label = { Text(layout.labelAz) },
                                )
                            }
                        }

                        PptRibbonTab.SLIDE -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (safeIdx > 0) {
                                        onContentChange(content.moveSlide(safeIdx, safeIdx - 1))
                                        selectedIdx = safeIdx - 1
                                    }
                                },
                                enabled = safeIdx > 0,
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Sola köçür")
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
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Sağa köçür")
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val copy = currentSlide.copy(id = SlideItem.nextId(), title = "${currentSlide.title} (surət)")
                                    val updated = content.slides.toMutableList().apply { add(safeIdx + 1, copy) }
                                    onContentChange(PptxContent(updated))
                                    selectedIdx = safeIdx + 1
                                },
                                label = { Text("Kopyala") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp)) },
                            )
                            if (content.slides.size > 1) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val updated = content.slides.toMutableList().apply { removeAt(safeIdx) }
                                        onContentChange(PptxContent(updated))
                                        selectedIdx = (safeIdx - 1).coerceAtLeast(0)
                                    },
                                    label = { Text("Sil", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)) },
                                )
                            }
                        }

                        PptRibbonTab.PRESENT -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Keçid:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SlideTransition.entries.forEach { tr ->
                                FilterChip(
                                    selected = currentSlide.transition == tr,
                                    onClick = { updateSlide { it.copy(transition = tr) } },
                                    label = { Text(tr.labelAz) },
                                )
                            }
                            Button(onClick = { slideshowMode = true }) {
                                Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Göstər")
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Stage + Edit Fields
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SlidePreviewCard(
                    slide = currentSlide,
                    pageLabel = "${safeIdx + 1} / ${content.slides.size}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(14.dp)),
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = currentSlide.title,
                            onValueChange = { v -> updateSlide { it.copy(title = v) } },
                            label = { Text("Slayd başlığı") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = currentSlide.body,
                            onValueChange = { v -> updateSlide { it.copy(body = v) } },
                            label = {
                                Text(
                                    when (currentSlide.layout) {
                                        SlideLayout.TWO_COLUMN -> "Sol sütun məzmunu"
                                        SlideLayout.PROCESS_STEPS -> "Addımlar (hər sətir bir addım)"
                                        SlideLayout.STAT_CARDS -> "Göstəricilər (hər sətir bir kart)"
                                        SlideLayout.STANDARD -> "Slayd mətni"
                                    },
                                )
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (currentSlide.layout == SlideLayout.TWO_COLUMN) {
                            OutlinedTextField(
                                value = currentSlide.secondaryBody,
                                onValueChange = { v -> updateSlide { it.copy(secondaryBody = v) } },
                                label = { Text("Sağ sütun məzmunu") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        OutlinedTextField(
                            value = currentSlide.notes,
                            onValueChange = { v -> updateSlide { it.copy(notes = v) } },
                            label = { Text("Çıxışçı qeydləri (gizli)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Yadda saxlanılmamış dəyişiklik") },
            text = { Text("Çıxmazdan əvvəl təqdimatı yadda saxlamaq istəyirsiniz?") },
            confirmButton = {
                Button(onClick = { showExitConfirm = false; onSave(); onBack() }) { Text("Saxla və çıx") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showExitConfirm = false; onBack() }) { Text("Saxlamadan çıx") }
            },
        )
    }
}

@Composable
private fun SlidePreviewCard(
    slide: SlideItem,
    pageLabel: String,
    modifier: Modifier = Modifier,
) {
    val bg = hexColor(slide.palette.bgHex)
    val accent = hexColor(slide.palette.accentHex)
    val fg = if (slide.palette.textDark) Color(0xFF0F172A) else Color.White
    val bodyFg = if (slide.palette.textDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val cardBg = if (slide.palette.textDark) Color(0xFFF1F5F9) else Color.White.copy(alpha = 0.1f)

    Surface(
        modifier = modifier.aspectRatio(16f / 9f),
        shape = RoundedCornerShape(14.dp),
        color = bg,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.width(6.dp).fillMaxSize().background(accent))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = slide.title.ifBlank { "Başlıqsız slayd" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.width(42.dp).height(3.dp).background(accent, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.height(10.dp))

                    when (slide.layout) {
                        SlideLayout.TWO_COLUMN -> Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = slide.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = bodyFg,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = slide.secondaryBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = bodyFg,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        SlideLayout.PROCESS_STEPS, SlideLayout.STAT_CARDS -> {
                            val items = slide.body.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }.take(3)
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items.forEachIndexed { idx, txt ->
                                    Surface(
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                        color = cardBg,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = if (slide.layout == SlideLayout.PROCESS_STEPS) "0${idx + 1}" else "★",
                                                color = accent,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = txt,
                                                color = bodyFg,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SlideLayout.STANDARD -> Text(
                            text = slide.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = bodyFg,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = pageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = bodyFg.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }
}

@Composable
private fun SlideshowFullscreen(
    slides: List<SlideItem>,
    initialIndex: Int,
    onClose: () -> Unit,
) {
    var index by remember { mutableIntStateOf(initialIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))) }
    var autoPlay by remember { mutableStateOf(false) }

    LaunchedEffect(autoPlay, index) {
        if (autoPlay && slides.size > 1) {
            delay(5000L)
            index = (index + 1) % slides.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060908))
            .safeDrawingPadding(),
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                when (slides.getOrNull(targetState)?.transition ?: SlideTransition.FADE) {
                    SlideTransition.SLIDE -> slideInHorizontally { it / 2 } + fadeIn() togetherWith slideOutHorizontally { -it / 2 } + fadeOut()
                    SlideTransition.NONE -> fadeIn() togetherWith fadeOut()
                    SlideTransition.FADE -> fadeIn() togetherWith fadeOut()
                }
            },
            modifier = Modifier.align(Alignment.Center).padding(16.dp),
            label = "slideshow_transition",
        ) { target ->
            SlidePreviewCard(
                slide = slides[target],
                pageLabel = "${target + 1} / ${slides.size}",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (index > 0) index-- }, enabled = index > 0) {
                Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "Əvvəlki", tint = Color.White)
            }
            TextButton(onClick = { autoPlay = !autoPlay }) {
                Icon(if (autoPlay) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, tint = Color(0xFF22C55E))
                Spacer(Modifier.width(4.dp))
                Text(if (autoPlay) "Pauza" else "Avto (5 san)", color = Color.White)
            }
            IconButton(onClick = { if (index < slides.lastIndex) index++ }, enabled = index < slides.lastIndex) {
                Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "Növbəti", tint = Color.White)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Bağla", tint = Color.White)
            }
        }
    }
}
