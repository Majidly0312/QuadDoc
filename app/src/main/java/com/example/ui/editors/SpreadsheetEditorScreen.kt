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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.ChartSeries
import com.example.core.docengine.SpreadsheetData
import com.example.core.model.DocFormat
import com.example.data.local.DocumentEntity
import com.example.ui.components.FormatPillBadge
import com.example.ui.components.parseHexSafe

private val HEADER_COLORS = listOf("059669", "1D4ED8", "D97706", "DC2626", "4F46E5", "0F172A")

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
    var selRow by remember { mutableIntStateOf(0) }
    var selCol by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showChartSheet by remember { mutableStateOf(false) }
    var showHeaderColorRow by remember { mutableStateOf(false) }
    var sortAsc by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }

    val handleBack = {
        if (isDirty) showExitConfirm = true else onBack()
    }
    BackHandler(onBack = handleBack)

    val safeRow = selRow.coerceIn(0, (data.rowCount - 1).coerceAtLeast(0))
    val safeCol = selCol.coerceIn(0, (data.colCount - 1).coerceAtLeast(0))
    val cellRef = "${SpreadsheetData.columnLabel(safeCol)}${safeRow + 1}"
    val rawValue = data.cellAt(safeRow, safeCol)
    val colLetter = SpreadsheetData.columnLabel(safeCol)
    val endRow = safeRow.coerceAtLeast(2)

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val chartSeries = remember(data) { data.extractChartSeries(preferredValueCol = safeCol.takeIf { it > 0 }) }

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
                            FormatPillBadge(format = format)
                            Text(
                                text = "${data.rowCount}×${data.colCount} xana" + if (data.currencySuffix.isNotEmpty()) " • ${data.currencySuffix}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showChartSheet = true },
                        modifier = Modifier.testTag("sheet_chart_btn"),
                    ) {
                        Icon(Icons.Outlined.BarChart, contentDescription = "Avtomatik qrafik", tint = headerAccent)
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("sheet_save_btn")) {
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
                                text = { Text("Başlıq rəngini dəyiş") },
                                onClick = { menuOpen = false; showHeaderColorRow = !showHeaderColorRow },
                            )
                            DropdownMenuItem(
                                text = { Text(if (data.currencySuffix.isEmpty()) "Valyuta əlavə et (₼)" else "Valyutanı gizlə") },
                                onClick = {
                                    menuOpen = false
                                    onDataChange(data.copy(currencySuffix = if (data.currencySuffix.isEmpty()) "₼" else ""))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Sütunu sırala (${if (sortAsc) "A→Z" else "Z→A"})") },
                                leadingIcon = { Icon(Icons.Outlined.SortByAlpha, null) },
                                onClick = {
                                    menuOpen = false
                                    onDataChange(data.sortedByColumn(safeCol, ascending = sortAsc))
                                    sortAsc = !sortAsc
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("PDF-ə çevir (Cədvəl + Qrafik)") },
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(onClick = { onDataChange(data.withAddedRow()) }) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Sətir")
                    }
                    TextButton(onClick = { onDataChange(data.withAddedColumn()) }) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Sütun")
                    }
                    if (data.rowCount > 1) {
                        TextButton(onClick = {
                            onDataChange(data.withRemovedRow(safeRow))
                            selRow = (safeRow - 1).coerceAtLeast(0)
                        }) {
                            Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Sətir sil")
                        }
                    }
                    if (data.colCount > 1) {
                        TextButton(onClick = {
                            onDataChange(data.withRemovedColumn(safeCol))
                            selCol = (safeCol - 1).coerceAtLeast(0)
                        }) {
                            Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Sütun sil")
                        }
                    }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=SUM(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=SUM") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=AVG(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=AVG") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=MEDIAN(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=MEDIAN") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=MIN(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=MIN") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=MAX(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=MAX") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=COUNT(${colLetter}2:${colLetter}$endRow)"))
                    }) { Text("=COUNT") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=ROUND(${colLetter}2,2)"))
                    }) { Text("=ROUND") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=IF(${colLetter}2>100,\"Yüksək\",\"Normal\")"))
                    }) { Text("=IF") }
                    TextButton(onClick = {
                        onDataChange(data.withCell(safeRow, safeCol, "=PERCENT(${colLetter}2,${colLetter}$endRow)"))
                    }) { Text("=PERCENT") }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (showHeaderColorRow) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Başlıq rəngi:", style = MaterialTheme.typography.labelMedium)
                        HEADER_COLORS.forEach { hex ->
                            val c = parseHexSafe(hex)
                            val active = data.headerColorHex.equals(hex, true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (active) 3.dp else 0.dp,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        onDataChange(data.copy(headerColorHex = hex))
                                    },
                            )
                        }
                    }
                }
            }

            // Formula bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = headerAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = cellRef,
                            style = MaterialTheme.typography.labelLarge,
                            color = headerAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Icons.Outlined.Functions,
                        contentDescription = "Formula",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = rawValue,
                        onValueChange = { newVal ->
                            onDataChange(data.withCell(safeRow, safeCol, newVal))
                        },
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(headerAccent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("formula_bar_input"),
                        decorationBox = { inner ->
                            Box {
                                if (rawValue.isEmpty()) {
                                    Text(
                                        text = "Dəyər və ya formula (=SUM, =AVG, =MEDIAN, =IF)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    TextButton(
                        onClick = {
                            onDataChange(data.copy(currencySuffix = if (data.currencySuffix.isEmpty()) "₼" else ""))
                        },
                    ) {
                        Text(
                            text = "₼",
                            fontWeight = FontWeight.Bold,
                            color = if (data.currencySuffix.isNotEmpty()) headerAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 2D Scrollable Spreadsheet Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(vScroll)
                    .horizontalScroll(hScroll)
                    .padding(bottom = 16.dp),
            ) {
                Column {
                    // Column headers
                    Row {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        )
                        for (c in 0 until data.colCount) {
                            val isSelectedCol = c == safeCol
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(36.dp)
                                    .background(
                                        if (isSelectedCol) headerAccent.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { selCol = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = SpreadsheetData.columnLabel(c),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelectedCol) headerAccent
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Data rows
                    for (r in 0 until data.rowCount) {
                        Row {
                            val isSelectedRow = r == safeRow
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(44.dp)
                                    .background(
                                        if (isSelectedRow) headerAccent.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { selRow = r },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${r + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelectedRow) headerAccent
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            for (c in 0 until data.colCount) {
                                val selected = r == safeRow && c == safeCol
                                val isHeaderRow = r == 0
                                val isFormula = data.cellAt(r, c).startsWith("=")
                                val display = data.displayValue(r, c)
                                Box(
                                    modifier = Modifier
                                        .width(116.dp)
                                        .height(44.dp)
                                        .background(
                                            when {
                                                selected -> headerAccent.copy(alpha = 0.12f)
                                                isHeaderRow -> headerAccent.copy(alpha = 0.85f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 0.5.dp,
                                            color = if (selected) headerAccent else MaterialTheme.colorScheme.outlineVariant,
                                        )
                                        .clickable {
                                            selRow = r
                                            selCol = c
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = display,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isHeaderRow || isFormula) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = when {
                                            isHeaderRow && !selected -> Color.White
                                            isFormula -> headerAccent
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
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

    if (showChartSheet) {
        SpreadsheetChartSheet(
            series = chartSeries,
            accent = headerAccent,
            currencySuffix = data.currencySuffix,
            onDismiss = { showChartSheet = false },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Dəyişikliklər saxlanılsın?") },
            text = { Text("Cədvəldə yadda saxlanılmamış dəyişikliklər var.") },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpreadsheetChartSheet(
    series: ChartSeries?,
    accent: Color,
    currencySuffix: String,
    onDismiss: () -> Unit,
) {
    var isBarChart by remember { mutableStateOf(true) }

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
            Text("Avtomatik Qrafik", style = MaterialTheme.typography.titleLarge)
            if (series == null || series.values.isEmpty()) {
                Text(
                    "Qrafik qurmaq üçün A sütununda adlar, digər sütunlarda isə ən azı 2 ədədi dəyər olmalıdır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(series.title, style = MaterialTheme.typography.titleSmall, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isBarChart,
                            onClick = { isBarChart = true },
                            label = { Text("Sütun") },
                        )
                        FilterChip(
                            selected = !isBarChart,
                            onClick = { isBarChart = false },
                            label = { Text("Xətti") },
                        )
                    }
                }

                val maxVal = series.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
                val totalVal = series.values.sum()
                val avgVal = series.values.average()
                val gridLineColor = MaterialTheme.colorScheme.outlineVariant

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            val n = series.values.size
                            val chartH = size.height - 8f
                            val chartW = size.width

                            // Subtle horizontal grid lines
                            for (step in 0..3) {
                                val y = chartH * (step / 3f)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(chartW, y),
                                    strokeWidth = 1f,
                                )
                            }

                            if (isBarChart) {
                                val slotW = chartW / n
                                val barW = (slotW * 0.56f).coerceIn(10f, 52f)
                                series.values.forEachIndexed { idx, v ->
                                    val barH = ((v.coerceAtLeast(0.0) / maxVal) * chartH).toFloat()
                                    val x = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.88f),
                                        topLeft = Offset(x, chartH - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6f, 6f),
                                    )
                                }
                            } else {
                                val path = Path()
                                val stepX = if (n > 1) chartW / (n - 1) else chartW / 2f
                                series.values.forEachIndexed { idx, v ->
                                    val x = if (n > 1) idx * stepX else chartW / 2f
                                    val y = chartH - ((v.coerceAtLeast(0.0) / maxVal) * chartH).toFloat()
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = accent,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                                series.values.forEachIndexed { idx, v ->
                                    val x = if (n > 1) idx * stepX else chartW / 2f
                                    val y = chartH - ((v.coerceAtLeast(0.0) / maxVal) * chartH).toFloat()
                                    drawCircle(color = accent, radius = 7f, center = Offset(x, y))
                                    drawCircle(color = Color.White, radius = 3.5f, center = Offset(x, y))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            series.labels.take(6).forEach { lbl ->
                                Text(
                                    text = lbl.take(8),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Summary metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChartStatPill("Cəmi", String.format("%.1f %s", totalVal, currencySuffix).trim(), Modifier.weight(1f))
                    ChartStatPill("Orta", String.format("%.1f %s", avgVal, currencySuffix).trim(), Modifier.weight(1f))
                    ChartStatPill("Maks", String.format("%.1f %s", maxVal, currencySuffix).trim(), Modifier.weight(1f))
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Bağla") }
        }
    }
}

@Composable
private fun ChartStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
