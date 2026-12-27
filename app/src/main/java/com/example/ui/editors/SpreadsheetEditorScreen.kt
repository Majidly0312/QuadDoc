package com.example.ui.editors

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SortByAlpha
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.ChartSeries
import com.example.core.docengine.FormulaEvaluator
import com.example.core.docengine.SpreadsheetData
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.parseHexSafe

private val HEADER_COLORS = listOf("1FA34F", "116A32", "2563EB", "E05334", "E03A3A", "1B2321")

private enum class ExcelRibbonTab(val labelAz: String) {
    HOME("Əsas"),
    FORMULA("Formula"),
    DATA("Verilən"),
    VIEW("Görünüş"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpreadsheetEditorScreen(
    doc: DocumentEntity,
    data: SpreadsheetData,
    isDirty: Boolean,
    onDataChange: (SpreadsheetData) -> Unit,
    onSave: () -> Unit,
    onConvertPdf: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
) {
    val format = DocFormat.fromExtension(doc.extension)
    val headerAccent = parseHexSafe(data.headerColorHex, format.accent)
    var activeTab by remember { mutableStateOf(ExcelRibbonTab.HOME) }
    var selRow by remember { mutableIntStateOf(0) }
    var selCol by remember { mutableIntStateOf(0) }
    var compactCols by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showChartSheet by remember { mutableStateOf(false) }
    var sortAsc by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }

    val handleBack = { if (isDirty) showExitConfirm = true else onBack() }
    BackHandler(onBack = handleBack)

    val rowCount = data.rowCount.coerceAtLeast(1)
    val colCount = data.colCount.coerceAtLeast(1)
    val safeRow = selRow.coerceIn(0, rowCount - 1)
    val safeCol = selCol.coerceIn(0, colCount - 1)
    val cellRef = "${SpreadsheetData.columnLabel(safeCol)}${safeRow + 1}"
    val cellValue = data.cellAt(safeRow, safeCol)
    val evaluatedPreview = if (cellValue.startsWith("=")) FormulaEvaluator.evaluate(cellValue, data) else ""

    // Live Excel Status Bar stats for the currently selected column
    val colNumericValues = remember(data, safeCol) {
        (1 until minOf(rowCount, 1000)).mapNotNull { r ->
            val lbl = data.cellAt(r, 0).trim()
            if (lbl.equals("CƏMİ", true) || lbl.equals("YEKUN", true)) return@mapNotNull null
            val raw = data.cellAt(r, safeCol)
            val v = if (raw.startsWith("=")) FormulaEvaluator.evaluate(raw, data) else raw
            v.replace("₼", "").replace("AZN", "", true).replace(",", ".").trim().toDoubleOrNull()
        }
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
                            text = if (isDirty) "${data.sheetName} • Saxlanmayıb" else "${data.sheetName} • $rowCount×$colCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDirty) com.example.ui.theme.TealMint else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showChartSheet = true }, modifier = Modifier.testTag("xlsx_chart_btn")) {
                        Icon(Icons.Outlined.BarChart, contentDescription = "Qrafik", tint = com.example.ui.theme.TealMint)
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
                                text = { Text("PDF-ə çevir (qrafiklə)") },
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
            // Microsoft Excel Mobile Live Status Bar
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Sütun ${SpreadsheetData.columnLabel(safeCol)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (colNumericValues.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Cəm: ${String.format("%.1f", colNumericValues.sum())}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "Orta: ${String.format("%.1f", colNumericValues.average())}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Say: ${colNumericValues.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                "Xana sayı: ${rowCount * colCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
            // Tabbed Ribbon (Home | Formula | Data | View)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                    ) {
                        ExcelRibbonTab.entries.forEach { tab ->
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
                        ExcelRibbonTab.HOME -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HEADER_COLORS.forEach { hex ->
                                val active = data.headerColorHex.equals(hex, true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parseHexSafe(hex))
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape,
                                        )
                                        .clickable { onDataChange(data.copy(headerColorHex = hex)) },
                                )
                            }
                            FilterChip(
                                selected = data.currencySuffix == "₼",
                                onClick = {
                                    onDataChange(data.copy(currencySuffix = if (data.currencySuffix == "₼") "" else "₼"))
                                },
                                label = { Text("₼ Valyuta") },
                            )
                            SheetMiniBtn(Icons.Outlined.Add, "Sətir") { onDataChange(data.withAddedRow()) }
                            SheetMiniBtn(Icons.Outlined.Add, "Sütun") { onDataChange(data.withAddedColumn()) }
                            if (rowCount > 1) {
                                SheetMiniBtn(Icons.Outlined.Remove, "Sətir") { onDataChange(data.withRemovedRow(safeRow)) }
                            }
                            if (colCount > 1) {
                                SheetMiniBtn(Icons.Outlined.Remove, "Sütun") { onDataChange(data.withRemovedColumn(safeCol)) }
                            }
                        }

                        ExcelRibbonTab.FORMULA -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val colL = SpreadsheetData.columnLabel(safeCol)
                            val endR = (safeRow).coerceAtLeast(2)
                            listOf(
                                "SUM" to "=SUM(${colL}2:${colL}$endR)",
                                "AVG" to "=AVG(${colL}2:${colL}$endR)",
                                "MIN" to "=MIN(${colL}2:${colL}$endR)",
                                "MAX" to "=MAX(${colL}2:${colL}$endR)",
                                "COUNT" to "=COUNT(${colL}2:${colL}$endR)",
                                "MEDIAN" to "=MEDIAN(${colL}2:${colL}$endR)",
                                "ROUND" to (if (cellValue.startsWith("=")) "=ROUND(${cellValue.removePrefix("=")},2)" else "=ROUND(A2,2)"),
                                "IF" to "=IF(${colL}2>0,\"OK\",\"Yox\")",
                            ).forEach { (label, formula) ->
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDataChange(data.withCell(safeRow, safeCol, formula)) },
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }

                        ExcelRibbonTab.DATA -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SheetMiniBtn(Icons.Outlined.SortByAlpha, if (sortAsc) "Sırala A→Z" else "Sırala Z→A") {
                                onDataChange(data.sortedByColumn(safeCol, sortAsc))
                                sortAsc = !sortAsc
                            }
                            SheetMiniBtn(Icons.Outlined.BarChart, "Qrafik yarat") { showChartSheet = true }
                            SheetMiniBtn(Icons.Outlined.PictureAsPdf, "PDF + Qrafik") { onConvertPdf() }
                        }

                        ExcelRibbonTab.VIEW -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = compactCols,
                                onClick = { compactCols = !compactCols },
                                label = { Text("Yığcam sütunlar") },
                            )
                            SheetMiniBtn(Icons.Outlined.Remove, "Xananı təmizlə") {
                                onDataChange(data.withCell(safeRow, safeCol, ""))
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Sleek Excel fx Formula Bar
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = cellRef,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Icon(Icons.Outlined.Functions, contentDescription = "Formula", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        BasicTextField(
                            value = cellValue,
                            onValueChange = { newVal -> onDataChange(data.withCell(safeRow, safeCol, newVal)) },
                            singleLine = true,
                            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("formula_input"),
                            decorationBox = { inner ->
                                if (cellValue.isEmpty()) {
                                    Text("Dəyər və ya =SUM(...) yazın", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                inner()
                            },
                        )
                    }
                    if (evaluatedPreview.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "= $evaluatedPreview",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Virtualized Spreadsheet Grid: only the visible rows and columns are composed,
            // so a 3000-row workbook stays as light and smooth as a small one.
            val hScroll = rememberScrollState()
            val listState = rememberLazyListState()
            val colWidth = if (compactCols) 94.dp else 124.dp
            val rowNumWidth = 40.dp
            val cellHeight = 44.dp

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val viewportWidthPx = constraints.maxWidth
                val colWidthPx = with(LocalDensity.current) { colWidth.toPx() }.coerceAtLeast(1f)
                val colWindow by remember(colWidthPx, viewportWidthPx, colCount) {
                    derivedStateOf {
                        val first = (hScroll.value / colWidthPx).toInt().coerceAtLeast(0)
                        val visibleCount = (viewportWidthPx / colWidthPx).toInt() + 2
                        val start = (first - 1).coerceIn(0, (colCount - 1).coerceAtLeast(0))
                        val end = (first + visibleCount + 1).coerceIn(start + 1, colCount.coerceAtLeast(1))
                        start to end
                    }
                }
                val startCol = colWindow.first
                val endCol = colWindow.second

                Column(modifier = Modifier.fillMaxSize()) {
                    // Column letter header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(rowNumWidth)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        )
                        if (startCol > 0) Spacer(Modifier.width(colWidth * startCol))
                        for (c in startCol until endCol) {
                            val activeCol = c == safeCol
                            Box(
                                modifier = Modifier
                                    .width(colWidth)
                                    .height(32.dp)
                                    .background(if (activeCol) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { selCol = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = SpreadsheetData.columnLabel(c),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (activeCol) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (activeCol) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (endCol < colCount) Spacer(Modifier.width(colWidth * (colCount - endCol)))
                    }

                    // Data rows (lazy: off-screen rows are never composed)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        items(count = rowCount, key = { it }) { r ->
                            val activeRow = r == safeRow
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(cellHeight)
                                    .horizontalScroll(hScroll),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(rowNumWidth)
                                        .height(cellHeight)
                                        .background(if (activeRow) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        .clickable { selRow = r },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${r + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (activeRow) FontWeight.Bold else FontWeight.Normal,
                                        color = if (activeRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (startCol > 0) Spacer(Modifier.width(colWidth * startCol))
                                for (c in startCol until endCol) {
                                    SheetGridCell(
                                        data = data,
                                        row = r,
                                        col = c,
                                        selected = r == safeRow && c == safeCol,
                                        headerAccent = headerAccent,
                                        colWidth = colWidth,
                                        cellHeight = cellHeight,
                                        onClick = {
                                            selRow = r
                                            selCol = c
                                        },
                                    )
                                }
                                if (endCol < colCount) Spacer(Modifier.width(colWidth * (colCount - endCol)))
                            }
                        }
                        item { Spacer(Modifier.height(90.dp)) }
                    }
                }
            }
        }
    }

    if (showChartSheet) {
        val series = data.extractChartSeries(preferredValueCol = safeCol.takeIf { it > 0 })
        ModalBottomSheet(onDismissRequest = { showChartSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                var isLineChart by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (series != null) "Qrafik: ${series.title}" else "Avtomatik qrafik",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !isLineChart, onClick = { isLineChart = false }, label = { Text("Sütun") })
                        FilterChip(selected = isLineChart, onClick = { isLineChart = true }, label = { Text("Xətt") })
                    }
                }
                if (series == null) {
                    Text(
                        "Qrafik yaratmaq üçün cədvəldə ən azı 1 ədədi sütun və 2 sətir olmalıdır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        SpreadsheetChartCanvas(
                            series = series,
                            accent = headerAccent,
                            isLineChart = isLineChart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .padding(14.dp),
                        )
                    }
                }
                Button(
                    onClick = { showChartSheet = false; onConvertPdf() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Qrafiklə birlikdə PDF-ə çevir")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Yadda saxlanılmamış dəyişiklik") },
            text = { Text("Çıxmazdan əvvəl cədvəli yadda saxlamaq istəyirsiniz?") },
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
private fun SheetGridCell(
    data: SpreadsheetData,
    row: Int,
    col: Int,
    selected: Boolean,
    headerAccent: Color,
    colWidth: Dp,
    cellHeight: Dp,
    onClick: () -> Unit,
) {
    val textVal = remember(data, row, col) { data.displayValue(row, col) }
    val isHeader = row == 0
    val bg = when {
        isHeader -> headerAccent
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        row % 2 == 0 -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.surface
    }
    val isNum = !isHeader && textVal.replace("₼", "").replace(",", ".").trim().toDoubleOrNull() != null
    Box(
        modifier = Modifier
            .width(colWidth)
            .height(cellHeight)
            .background(bg)
            .border(
                width = if (selected) 2.dp else 0.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = if (isNum) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = textVal,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = if (isHeader) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isNum) TextAlign.End else TextAlign.Start,
        )
    }
}

@Composable
private fun SheetMiniBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SpreadsheetChartCanvas(
    series: ChartSeries,
    accent: Color,
    isLineChart: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val maxVal = series.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
            val count = series.values.size
            val slotW = size.width / count
            if (isLineChart) {
                val path = Path()
                series.values.forEachIndexed { idx, v ->
                    val x = slotW * idx + slotW / 2f
                    val y = size.height - ((v.coerceAtLeast(0.0) / maxVal).toFloat() * (size.height - 16f)) - 8f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, accent, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                series.values.forEachIndexed { idx, v ->
                    val x = slotW * idx + slotW / 2f
                    val y = size.height - ((v.coerceAtLeast(0.0) / maxVal).toFloat() * (size.height - 16f)) - 8f
                    drawCircle(accent, radius = 7f, center = Offset(x, y))
                }
            } else {
                val barW = (slotW * 0.56f).coerceAtMost(42f)
                series.values.forEachIndexed { idx, v ->
                    val h = ((v.coerceAtLeast(0.0) / maxVal).toFloat() * (size.height - 12f)).coerceAtLeast(4f)
                    val x = slotW * idx + (slotW - barW) / 2f
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            series.labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
