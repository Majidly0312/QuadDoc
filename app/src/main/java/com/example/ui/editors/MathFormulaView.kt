package com.example.ui.editors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.docengine.MathNode
import com.example.core.docengine.QuickMathParser
import com.example.core.docengine.SimpleMatrixData
import com.example.ui.theme.NotoMathFontFamily
import com.example.ui.theme.TealMint

/**
 * Pure-Compose native vector math & matrix renderer powered by bundled Noto Sans Math.
 * Zero WebView overhead, instant layout on low-RAM devices, accurate 2D matrices, determinants,
 * stacked fractions, radicals with overbars, n-ary sums/integrals, superscripts & subscripts.
 */
@Composable
fun MathFormulaView(
    node: MathNode,
    inkColor: Color,
    fontSize: TextUnit = 15.sp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .horizontalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        RenderMathNode(node = node, inkColor = inkColor, fontSize = fontSize)
    }
}

@Composable
private fun RenderMathNode(
    node: MathNode,
    inkColor: Color,
    fontSize: TextUnit,
) {
    val smallSize = (fontSize.value * 0.72f).coerceAtLeast(9f).sp
    val textStyle = TextStyle(
        color = inkColor,
        fontSize = fontSize,
        fontFamily = NotoMathFontFamily,
        lineHeight = (fontSize.value * 1.25f).sp,
    )

    when (node) {
        is MathNode.Text -> {
            val isVar = node.value.length == 1 && node.value[0].isLetter()
            Text(
                text = node.value,
                style = textStyle.copy(fontStyle = if (isVar) FontStyle.Italic else FontStyle.Normal),
            )
        }

        is MathNode.Seq -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                node.items.forEach { child ->
                    RenderMathNode(child, inkColor, fontSize)
                }
            }
        }

        is MathNode.Matrix -> {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (node.openDelim.isNotEmpty()) {
                    MathBracketCanvas(
                        delim = node.openDelim,
                        isLeft = true,
                        color = inkColor,
                        modifier = Modifier
                            .width(10.dp)
                            .fillMaxHeight(),
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val colCount = node.rows.maxOfOrNull { it.size } ?: 1
                    node.rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (c in 0 until colCount) {
                                val cell = row.getOrNull(c) ?: MathNode.Text("")
                                Box(
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    RenderMathNode(cell, inkColor, fontSize)
                                }
                            }
                        }
                    }
                }
                if (node.closeDelim.isNotEmpty()) {
                    MathBracketCanvas(
                        delim = node.closeDelim,
                        isLeft = false,
                        color = inkColor,
                        modifier = Modifier
                            .width(10.dp)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        is MathNode.Fraction -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp),
            ) {
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    RenderMathNode(node.numerator, inkColor, (fontSize.value * 0.90f).coerceAtLeast(10f).sp)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.4.dp)
                        .background(inkColor),
                )
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    RenderMathNode(node.denominator, inkColor, (fontSize.value * 0.90f).coerceAtLeast(10f).sp)
                }
            }
        }

        is MathNode.Radical -> {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (node.degree != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Top)
                            .padding(end = 1.dp, top = 1.dp),
                    ) {
                        RenderMathNode(node.degree, inkColor, smallSize)
                    }
                }
                // Crisp vector radical hook
                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight(),
                ) {
                    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.56f)
                        lineTo(size.width * 0.30f, size.height * 0.52f)
                        lineTo(size.width * 0.58f, size.height * 0.92f)
                        lineTo(size.width, 1.dp.toPx())
                    }
                    drawPath(path, color = inkColor, style = stroke)
                }
                Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.4.dp)
                            .background(inkColor),
                    )
                    Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                        RenderMathNode(node.radicand, inkColor, fontSize)
                    }
                }
            }
        }

        is MathNode.Super -> {
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.padding(top = 4.dp)) {
                    RenderMathNode(node.base, inkColor, fontSize)
                }
                RenderMathNode(node.exponent, inkColor, smallSize)
            }
        }

        is MathNode.Sub -> {
            Row(verticalAlignment = Alignment.Bottom) {
                Box(modifier = Modifier.padding(bottom = 3.dp)) {
                    RenderMathNode(node.base, inkColor, fontSize)
                }
                RenderMathNode(node.subscript, inkColor, smallSize)
            }
        }

        is MathNode.SubSuper -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RenderMathNode(node.base, inkColor, fontSize)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    RenderMathNode(node.exponent, inkColor, smallSize)
                    RenderMathNode(node.subscript, inkColor, smallSize)
                }
            }
        }

        is MathNode.Nary -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    if (node.upper != null) {
                        RenderMathNode(node.upper, inkColor, smallSize)
                    }
                    Text(
                        text = node.operator,
                        style = TextStyle(
                            color = inkColor,
                            fontSize = (fontSize.value * 1.65f).sp,
                            fontFamily = NotoMathFontFamily,
                            lineHeight = (fontSize.value * 1.65f).sp,
                        ),
                    )
                    if (node.lower != null) {
                        RenderMathNode(node.lower, inkColor, smallSize)
                    }
                }
                RenderMathNode(node.body, inkColor, fontSize)
            }
        }

        is MathNode.Delimited -> {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (node.open.isNotEmpty()) {
                    MathBracketCanvas(
                        delim = node.open,
                        isLeft = true,
                        color = inkColor,
                        modifier = Modifier
                            .width(9.dp)
                            .fillMaxHeight(),
                    )
                }
                Box(modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)) {
                    RenderMathNode(node.body, inkColor, fontSize)
                }
                if (node.close.isNotEmpty()) {
                    MathBracketCanvas(
                        delim = node.close,
                        isLeft = false,
                        color = inkColor,
                        modifier = Modifier
                            .width(9.dp)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        is MathNode.Accent -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when (node.accentChar) {
                        "⃗" -> "→"
                        "^", "̂" -> "ˆ"
                        "¯", "̅" -> "—"
                        else -> node.accentChar
                    },
                    style = TextStyle(
                        color = inkColor,
                        fontSize = smallSize,
                        fontFamily = NotoMathFontFamily,
                        lineHeight = smallSize,
                    ),
                )
                RenderMathNode(node.base, inkColor, fontSize)
            }
        }
    }
}

@Composable
private fun MathBracketCanvas(
    delim: String,
    isLeft: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height.coerceAtLeast(18.dp.toPx())
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pad = 1.5.dp.toPx()

        when (delim) {
            "|" -> {
                val x = w / 2f
                drawLine(color, Offset(x, pad), Offset(x, h - pad), strokeWidth = 1.5.dp.toPx())
            }
            "‖" -> {
                val dx = 2.dp.toPx()
                drawLine(color, Offset(w / 2f - dx, pad), Offset(w / 2f - dx, h - pad), strokeWidth = 1.3.dp.toPx())
                drawLine(color, Offset(w / 2f + dx, pad), Offset(w / 2f + dx, h - pad), strokeWidth = 1.3.dp.toPx())
            }
            "(", ")" -> {
                val path = Path().apply {
                    if (isLeft) {
                        moveTo(w - pad, pad)
                        quadraticTo(pad, h / 2f, w - pad, h - pad)
                    } else {
                        moveTo(pad, pad)
                        quadraticTo(w - pad, h / 2f, pad, h - pad)
                    }
                }
                drawPath(path, color = color, style = stroke)
            }
            "{", "}" -> {
                val path = Path().apply {
                    if (isLeft) {
                        moveTo(w - pad, pad)
                        quadraticTo(w * 0.45f, pad, w * 0.45f, h * 0.35f)
                        lineTo(w * 0.45f, h * 0.42f)
                        quadraticTo(w * 0.45f, h * 0.50f, pad, h * 0.50f)
                        quadraticTo(w * 0.45f, h * 0.50f, w * 0.45f, h * 0.58f)
                        lineTo(w * 0.45f, h * 0.65f)
                        quadraticTo(w * 0.45f, h - pad, w - pad, h - pad)
                    } else {
                        moveTo(pad, pad)
                        quadraticTo(w * 0.55f, pad, w * 0.55f, h * 0.35f)
                        lineTo(w * 0.55f, h * 0.42f)
                        quadraticTo(w * 0.55f, h * 0.50f, w - pad, h * 0.50f)
                        quadraticTo(w * 0.55f, h * 0.50f, w * 0.55f, h * 0.58f)
                        lineTo(w * 0.55f, h * 0.65f)
                        quadraticTo(w * 0.55f, h - pad, pad, h - pad)
                    }
                }
                drawPath(path, color = color, style = stroke)
            }
            else -> {
                // Default crisp square bracket [ ]
                val path = Path().apply {
                    if (isLeft) {
                        moveTo(w - pad, pad)
                        lineTo(pad + 1.dp.toPx(), pad)
                        lineTo(pad + 1.dp.toPx(), h - pad)
                        lineTo(w - pad, h - pad)
                    } else {
                        moveTo(pad, pad)
                        lineTo(w - pad - 1.dp.toPx(), pad)
                        lineTo(w - pad - 1.dp.toPx(), h - pad)
                        lineTo(pad, h - pad)
                    }
                }
                drawPath(path, color = color, style = stroke)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathFormulaBuilderSheet(
    initialNode: MathNode? = null,
    onDismiss: () -> Unit,
    onInsert: (MathNode, String) -> Unit,
) {
    val initialMatrix = initialNode?.toSimpleMatrixOrNull()
    var mode by remember { mutableStateOf(if (initialNode != null && initialMatrix == null) "formula" else "matrix") }
    var rowsCount by remember { mutableIntStateOf(initialMatrix?.rows?.size ?: 2) }
    var colsCount by remember { mutableIntStateOf(initialMatrix?.rows?.maxOfOrNull { it.size } ?: 2) }
    var delimPair by remember {
        mutableStateOf(
            when (initialMatrix?.openDelim) {
                "(" -> "(" to ")"
                "|" -> "|" to "|"
                "{" -> "{" to "}"
                else -> "[" to "]"
            }
        )
    }

    val gridCells = remember {
        mutableStateListOf<MutableList<String>>().apply {
            val base = initialMatrix?.rows ?: listOf(listOf("1", "2"), listOf("3", "4"))
            for (r in 0 until 4) {
                val list = MutableList(4) { c -> base.getOrNull(r)?.getOrNull(c) ?: if (r == c) "1" else "0" }
                add(list)
            }
        }
    }
    var cellVersion by remember { mutableIntStateOf(0) }
    var formulaText by remember { mutableStateOf(initialNode?.toReadableText() ?: "frac(-b ± √(b² - 4ac), 2a)") }

    val previewNode = remember(mode, rowsCount, colsCount, delimPair, cellVersion, formulaText) {
        if (mode == "matrix") {
            val rows = List(rowsCount) { r -> List(colsCount) { c -> gridCells[r][c] } }
            SimpleMatrixData(rows, delimPair.first, delimPair.second).toMathNode()
        } else {
            QuickMathParser.parse(formulaText)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialNode != null) "Matris / Düsturu redaktə et" else "Matris və Riyazi Düstur",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == "matrix", onClick = { mode = "matrix" }, label = { Text("Matris / Det") })
                FilterChip(selected = mode == "formula", onClick = { mode = "formula" }, label = { Text("Düstur yaz") })
            }

            // Live Rendered Preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MathFormulaView(node = previewNode, inkColor = Color(0xFF0F2B46), fontSize = 18.sp)
                }
            }

            if (mode == "matrix") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sətir:", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { if (rowsCount > 1) rowsCount-- }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Sətir azalt")
                        }
                        Text("$rowsCount", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (rowsCount < 4) rowsCount++ }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Sətir artır")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sütun:", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { if (colsCount > 1) colsCount-- }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Sütun azalt")
                        }
                        Text("$colsCount", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (colsCount < 4) colsCount++ }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Sütun artır")
                        }
                    }
                }

                // Bracket presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ("[ ]" to ("[" to "]")),
                        ("( )" to ("(" to ")")),
                        ("Det | |" to ("|" to "|")),
                        ("{ }" to ("{" to "}")),
                    ).forEach { (lbl, pair) ->
                        FilterChip(
                            selected = delimPair == pair,
                            onClick = { delimPair = pair },
                            label = { Text(lbl) },
                        )
                    }
                }

                // Editable matrix cells grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rowsCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (c in 0 until colsCount) {
                                val cellVal = gridCells[r][c]
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    color = MaterialTheme.colorScheme.surface,
                                ) {
                                    BasicTextField(
                                        value = cellVal,
                                        onValueChange = { nv ->
                                            gridCells[r][c] = nv
                                            cellVersion++
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            textAlign = TextAlign.Center,
                                            fontFamily = NotoMathFontFamily,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = formulaText,
                    onValueChange = { formulaText = it },
                    label = { Text("Düstur (məs: frac(a,b), sqrt(x), sum(i=1,n,i²))") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Hazır şablonlar:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "Kəsr" to "frac(a + b, c - d)",
                        "Kvadrat kök" to "sqrt(x² + y²)",
                        "Cəm Σ" to "sum(i=1, n, i²)",
                        "İnteqral ∫" to "int(0, 1, x² dx)",
                        "Hasil ∏" to "prod(k=1, n, k)",
                        "Det |A|" to "det|a, b; c, d|",
                        "Tərs A⁻¹" to "A^(-1)",
                    ).forEach { (label, expr) ->
                        OutlinedButton(onClick = { formulaText = expr }) {
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Ləğv et")
                }
                Button(
                    onClick = {
                        onInsert(previewNode, previewNode.toReadableText())
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (initialNode != null) "Yenilə" else "Əlavə et")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymbolPickerSheet(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val categories = remember {
        linkedMapOf(
            "Riyazi" to listOf("±", "×", "÷", "·", "√", "∛", "∑", "∏", "∫", "∬", "∂", "∇", "∞", "°", "′", "″", "‰", "¹", "²", "³", "⁰", "₁", "₂", "₃", "₀"),
            "Müqayisə" to listOf("=", "≠", "≈", "≡", "≤", "≥", "<", ">", "≪", "≫", "∝", "∼", "∈", "∉", "⊂", "⊃", "⊆", "⊇", "∪", "∩", "∅", "∀", "∃", "¬", "∧", "∨"),
            "Yunan" to listOf("α", "β", "γ", "δ", "ε", "ζ", "η", "θ", "λ", "μ", "ν", "ξ", "π", "ρ", "σ", "τ", "φ", "χ", "ψ", "ω", "Γ", "Δ", "Θ", "Λ", "Σ", "Φ", "Ψ", "Ω"),
            "Oxlar" to listOf("→", "←", "↑", "↓", "↔", "⇒", "⇐", "⇔", "↦", "↗", "↘", "⟶", "⟹", "⟺", "•", "▪", "★", "✓", "✗", "§", "¶", "№", "©", "®", "™"),
            "Valyuta" to listOf("₼", "€", "$", "£", "₺", "₽", "¥", "CHF", "—", "–", "«", "»", "„", "“", "…", "[", "]", "{", "}", "|", "‖", "⟨", "⟩"),
        )
    }
    var selectedCat by remember { mutableStateOf("Riyazi") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Simvol əlavə et", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.keys.forEach { cat ->
                    FilterChip(
                        selected = cat == selectedCat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat) },
                    )
                }
            }
            val glyphs = categories[selectedCat].orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                glyphs.chunked(6).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowItems.forEach { glyph ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onPick(glyph)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = glyph,
                                        style = TextStyle(
                                            fontSize = 18.sp,
                                            fontFamily = NotoMathFontFamily,
                                            color = TealMint.takeIf { glyph == "₼" } ?: MaterialTheme.colorScheme.onSurface,
                                        ),
                                    )
                                }
                            }
                        }
                        repeat(6 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
