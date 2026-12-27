package com.example.core.docengine

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

enum class ParagraphAlignment { LEFT, CENTER, RIGHT, JUSTIFY }

enum class PageSizePreset(val labelAz: String, val widthPt: Int, val heightPt: Int, val maxWeightLines: Int) {
    A4("A4 (210×297 mm)", 595, 842, 34),
    LETTER("Letter (216×279 mm)", 612, 792, 32),
}

data class DocRun(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isSuperscript: Boolean = false,
    val isSubscript: Boolean = false,
    val textColorHex: String? = null,
    val highlightHex: String? = null,
    val fontSizeSp: Int? = null,
    val fontFamily: String? = null,
)

data class DocTable(
    val rows: List<List<String>>,
    val headerColorHex: String = "0F2B46",
    val hasHeaderRow: Boolean = true,
    val bordersVisible: Boolean = true,
) {
    val colCount: Int get() = rows.maxOfOrNull { it.size } ?: 0
    val rowCount: Int get() = rows.size

    fun withCell(r: Int, c: Int, value: String): DocTable {
        val targetR = maxOf(rows.size, r + 1)
        val targetC = maxOf(colCount, c + 1)
        val updated = MutableList(targetR) { ri ->
            val existing = rows.getOrNull(ri).orEmpty()
            MutableList(targetC) { ci -> existing.getOrNull(ci).orEmpty() }
        }
        updated[r][c] = value
        return copy(rows = updated)
    }

    fun withAddedRow(): DocTable {
        val c = maxOf(colCount, 2)
        return copy(rows = rows + listOf(List(c) { "" }))
    }

    fun withAddedColumn(): DocTable {
        val newCols = maxOf(colCount, 1) + 1
        return copy(rows = rows.map { it + List(newCols - it.size) { "" } })
    }
}

/**
 * An inline picture embedded in a Word document paragraph.
 *
 * The raw encoded bytes (PNG/JPEG/...) travel with the [DocxContent] so that saving writes a real
 * media part under `word/media/` and PDF export / on-screen rendering can decode the exact same image.
 * [widthPx] / [heightPx] are the layout size in CSS pixels (96 DPI); DOCX stores them as EMU.
 */
data class DocImage(
    val bytes: ByteArray,
    val widthPx: Int,
    val heightPx: Int,
    val mimeType: String = "image/jpeg",
    val name: String = "image",
) {
    val safeWidthPx: Int get() = widthPx.coerceIn(16, 4096)
    val safeHeightPx: Int get() = heightPx.coerceIn(16, 4096)
}

data class DocParagraph(
    val id: Long = nextId(),
    val text: String = "",
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrikethrough: Boolean = false,
    val isSuperscript: Boolean = false,
    val isSubscript: Boolean = false,
    val isBullet: Boolean = false,
    val isNumbered: Boolean = false,
    val headingLevel: Int = 0, // 0=body, 1=H1, 2=H2, 3=H3
    val alignment: ParagraphAlignment = ParagraphAlignment.LEFT,
    val textColorHex: String? = null, // e.g. "0F172A", "1D4ED8", "DC2626"
    val highlightHex: String? = null, // e.g. "FEF08A"
    val fontSizeSp: Int? = null, // e.g. 12, 14, 16, 18, 22
    val fontFamily: String? = null, // null/"Sans", "Serif", "Mono", "Math"
    val runs: List<DocRun> = emptyList(),
    val table: DocTable? = null,
    val mathNode: MathNode? = null,
    val mathRaw: String? = null,
    val image: DocImage? = null,
    val isPageBreak: Boolean = false,
    val indentLevel: Int = 0, // 0..4
    val spaceAfterDp: Int = 6,
) {
    val isSpecialBlock: Boolean get() = table != null || mathNode != null || image != null || isPageBreak

    fun effectiveText(): String = when {
        mathNode != null -> mathNode.toReadableText()
        table != null -> table.rows.joinToString("\n") { it.joinToString(" | ") }
        image != null -> "[Şəkil]"
        runs.isNotEmpty() && text.isEmpty() -> runs.joinToString("") { it.text }
        else -> text
    }

    companion object {
        private var counter = 1L
        fun nextId(): Long = counter++
    }
}

data class IndexedParagraph(
    val index: Int,
    val paragraph: DocParagraph,
)

data class DocumentStats(
    val wordCount: Int,
    val charCount: Int,
    val paragraphCount: Int,
    val pageCount: Int,
    val tableCount: Int,
    val formulaCount: Int,
    val readingMinutes: Int,
)

data class DocxContent(
    val paragraphs: List<DocParagraph>,
    val headerText: String = "",
    val footerText: String = "",
    val pageSize: PageSizePreset = PageSizePreset.A4,
) {
    fun toPlainText(): String {
        var num = 0
        return paragraphs.joinToString("\n") { p ->
            when {
                p.isPageBreak -> {
                    num = 0
                    "\n--- SƏHİFƏ BÖLMƏSİ ---\n"
                }
                p.mathNode != null -> {
                    num = 0
                    p.mathNode.toReadableText()
                }
                p.table != null -> {
                    num = 0
                    p.table.rows.joinToString("\n") { it.joinToString("\t") }
                }
                p.image != null -> {
                    num = 0
                    "[Şəkil]"
                }
                p.isNumbered && p.effectiveText().isNotBlank() -> {
                    num++
                    "$num. ${p.effectiveText()}"
                }
                p.isBullet && p.effectiveText().isNotBlank() -> {
                    num = 0
                    "• ${p.effectiveText()}"
                }
                else -> {
                    num = 0
                    p.effectiveText()
                }
            }
        }
    }

    /**
     * Splits paragraphs into discrete visual pages (A4 or Letter), honoring explicit Word page
     * breaks (<w:br w:type="page"/>) and estimating wrapped line height so multi-page documents
     * match Microsoft Word & Google Docs Print Layout.
     */
    fun paginate(charsPerLine: Int = 56): List<List<IndexedParagraph>> {
        val pages = mutableListOf<MutableList<IndexedParagraph>>()
        var current = mutableListOf<IndexedParagraph>()
        var usedUnits = 0f
        val maxUnits = pageSize.maxWeightLines.toFloat()

        paragraphs.forEachIndexed { idx, p ->
            if (p.isPageBreak) {
                pages.add(current)
                current = mutableListOf()
                usedUnits = 0f
                return@forEachIndexed
            }

            val weight = when {
                p.table != null -> (p.table.rowCount.coerceAtLeast(1) * 2.1f) + 1.2f
                p.image != null -> {
                    // A4 text column is ~700pt tall; an image pixel maps to 0.75pt and a body line
                    // is ~20.6pt, so heightPx / 27.5 estimates how many lines the picture occupies.
                    (p.image.safeHeightPx / 27.5f + 1.2f).coerceIn(2.2f, maxUnits)
                }
                p.mathNode != null -> when (p.mathNode) {
                    is MathNode.Matrix -> (p.mathNode.rows.size.coerceAtLeast(2) * 1.85f) + 1.2f
                    is MathNode.Fraction, is MathNode.Nary -> 3.0f
                    else -> 2.0f
                }
                p.headingLevel == 1 -> 2.4f
                p.headingLevel == 2 -> 1.8f
                p.headingLevel == 3 -> 1.5f
                else -> {
                    val t = p.effectiveText()
                    if (t.isBlank()) 0.7f
                    else {
                        val explicitLines = t.count { it == '\n' } + 1
                        val wrappedLines = (t.length / charsPerLine.coerceAtLeast(32)) + 1
                        maxOf(explicitLines, wrappedLines).toFloat() * 1.12f
                    }
                }
            }

            if (current.isNotEmpty() && usedUnits + weight > maxUnits) {
                pages.add(current)
                current = mutableListOf()
                usedUnits = 0f
            }
            current.add(IndexedParagraph(idx, p))
            usedUnits += weight
        }

        if (current.isNotEmpty() || pages.isEmpty()) {
            pages.add(current)
        }
        return pages
    }

    fun wordCount(): Int = paragraphs
        .sumOf { p ->
            if (p.isPageBreak || p.image != null) 0
            else p.effectiveText().trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }

    fun charCount(): Int = paragraphs.sumOf {
        if (it.isPageBreak || it.image != null) 0 else it.effectiveText().length
    }

    fun stats(): DocumentStats {
        val words = wordCount()
        val pages = paginate().size.coerceAtLeast(1)
        val tables = paragraphs.count { it.table != null }
        val formulas = paragraphs.count { it.mathNode != null }
        return DocumentStats(
            wordCount = words,
            charCount = charCount(),
            paragraphCount = paragraphs.count { !it.isPageBreak },
            pageCount = pages,
            tableCount = tables,
            formulaCount = formulas,
            readingMinutes = maxOf(1, (words + 179) / 180),
        )
    }
}

data class ChartSeries(
    val labels: List<String>,
    val values: List<Double>,
    val title: String,
)

data class SpreadsheetData(
    val sheetName: String = "Səhifə 1",
    val rows: List<List<String>>,
    val delimiter: Char = ',',
    val headerColorHex: String = "059669",
    val currencySuffix: String = "",
) {
    val rowCount: Int get() = rows.size
    val colCount: Int get() = rows.maxOfOrNull { it.size } ?: 0

    fun cellAt(row: Int, col: Int): String =
        rows.getOrNull(row)?.getOrNull(col).orEmpty()

    fun displayValue(row: Int, col: Int): String {
        val raw = cellAt(row, col)
        val evaluated = if (raw.startsWith("=")) FormulaEvaluator.evaluate(raw, this) else raw
        if (currencySuffix.isNotEmpty() && row > 0 && evaluated.isNotBlank() &&
            !evaluated.startsWith("#") && evaluated.toDoubleOrNull() != null
        ) {
            return "$evaluated $currencySuffix"
        }
        return evaluated
    }

    fun withCell(row: Int, col: Int, value: String): SpreadsheetData {
        if (row < 0 || col < 0) return this
        val targetRows = maxOf(rows.size, row + 1)
        val targetCols = maxOf(colCount, col + 1)
        // Only the edited row is re-allocated; untouched rows keep sharing their existing lists.
        // This keeps typing responsive even in sheets with thousands of rows.
        val updated = ArrayList<List<String>>(targetRows)
        for (r in 0 until targetRows) {
            val existing = rows.getOrNull(r) ?: emptyList()
            if (r == row) {
                val edited = ArrayList<String>(targetCols)
                for (c in 0 until targetCols) {
                    edited.add(if (c == col) value else existing.getOrNull(c).orEmpty())
                }
                updated.add(edited)
            } else {
                updated.add(
                    if (existing.size == targetCols) existing
                    else List(targetCols) { c -> existing.getOrNull(c).orEmpty() }
                )
            }
        }
        return copy(rows = updated)
    }

    fun withAddedRow(): SpreadsheetData {
        val cols = maxOf(colCount, 4)
        return copy(rows = rows + listOf(List(cols) { "" }))
    }

    fun withAddedColumn(): SpreadsheetData {
        val newCols = maxOf(colCount, 1) + 1
        val updated = rows.map { r ->
            val list = r.toMutableList()
            while (list.size < newCols) list.add("")
            list
        }
        return copy(rows = updated)
    }

    fun withRemovedRow(index: Int): SpreadsheetData {
        if (rows.size <= 1 || index !in rows.indices) return this
        val updated = rows.toMutableList().apply { removeAt(index) }
        return copy(rows = updated)
    }

    fun withRemovedLastRow(): SpreadsheetData =
        if (rows.size > 1) copy(rows = rows.dropLast(1)) else this

    fun withRemovedColumn(index: Int): SpreadsheetData {
        if (colCount <= 1 || index !in 0 until colCount) return this
        val updated = rows.map { row ->
            row.filterIndexed { c, _ -> c != index }
        }
        return copy(rows = updated)
    }

    fun sortedByColumn(col: Int, ascending: Boolean): SpreadsheetData {
        if (rows.size <= 2) return this
        val header = rows.first()
        val body = rows.drop(1)
        val nonEmpty = body.filter { r -> r.any { it.isNotBlank() } }
        val empty = body.filter { r -> r.all { it.isBlank() } }
        val comparator = Comparator<List<String>> { a, b ->
            val va = a.getOrNull(col).orEmpty().trim()
            val vb = b.getOrNull(col).orEmpty().trim()
            val na = va.replace(",", ".").toDoubleOrNull()
            val nb = vb.replace(",", ".").toDoubleOrNull()
            val cmp = if (na != null && nb != null) na.compareTo(nb) else va.compareTo(vb, ignoreCase = true)
            if (ascending) cmp else -cmp
        }
        return copy(rows = listOf(header) + nonEmpty.sortedWith(comparator) + empty)
    }

    fun extractChartSeries(preferredValueCol: Int? = null): ChartSeries? {
        if (rows.size < 2 || colCount < 2) return null
        val header = rows.first()
        val valueCol = preferredValueCol?.takeIf { it in 1 until colCount }
            ?: (1 until colCount).firstOrNull { c ->
                rows.drop(1).count { r ->
                    val raw = r.getOrNull(c).orEmpty()
                    val v = if (raw.startsWith("=")) FormulaEvaluator.evaluate(raw, this) else raw
                    v.replace(",", ".").toDoubleOrNull() != null
                } >= 2
            } ?: return null

        val labels = mutableListOf<String>()
        val values = mutableListOf<Double>()
        for (r in 1 until rows.size) {
            val lbl = cellAt(r, 0).trim()
            if (lbl.equals("CƏMİ", true) || lbl.equals("YEKUN", true) || lbl.equals("Cəmi", true)) continue
            val raw = cellAt(r, valueCol)
            val evaluated = if (raw.startsWith("=")) FormulaEvaluator.evaluate(raw, this) else raw
            val num = evaluated.replace("₼", "").replace("AZN", "", true).replace(",", ".").trim().toDoubleOrNull()
            if (num != null && (lbl.isNotEmpty() || num != 0.0)) {
                labels.add(lbl.ifBlank { "Sətir ${r + 1}" })
                values.add(num)
            }
        }
        if (values.isEmpty()) return null
        return ChartSeries(
            labels = labels.take(12),
            values = values.take(12),
            title = header.getOrNull(valueCol).orEmpty().ifBlank { "Dəyər" },
        )
    }

    companion object {
        fun columnLabel(index: Int): String {
            var n = index
            val sb = StringBuilder()
            do {
                sb.append(('A' + (n % 26)))
                n = (n / 26) - 1
            } while (n >= 0)
            return sb.reverse().toString()
        }

        fun columnIndex(label: String): Int {
            var result = 0
            for (ch in label.uppercase()) {
                if (ch in 'A'..'Z') {
                    result = result * 26 + (ch - 'A' + 1)
                }
            }
            return result - 1
        }
    }
}

object FormulaEvaluator {
    private val cellRefRegex = Regex("""\$?([A-Za-z]+)\$?(\d+)""")
    private val rangeRegex = Regex("""^([A-ZƏÇĞİÖŞÜ]+)\(([A-Za-z]+\d+):([A-Za-z]+\d+)\)$""")
    private val singleFuncRegex = Regex("""^([A-Z]+)\((.+)\)$""")

    fun evaluate(formula: String, sheet: SpreadsheetData, depth: Int = 0): String {
        if (depth > 8) return "#DÖVR!"
        val expr = formula.removePrefix("=").trim().uppercase()
        if (expr.isEmpty()) return ""

        // Range aggregate functions
        val rangeMatch = rangeRegex.matchEntire(expr)
        if (rangeMatch != null) {
            val fn = rangeMatch.groupValues[1]
            val start = parseRef(rangeMatch.groupValues[2]) ?: return "#SƏHV!"
            val end = parseRef(rangeMatch.groupValues[3]) ?: return "#SƏHV!"
            val values = collectRange(sheet, start, end, depth + 1)
            val result = when (fn) {
                "SUM", "CƏM" -> values.sum()
                "AVG", "AVERAGE", "ORTA" -> if (values.isEmpty()) 0.0 else values.average()
                "MIN" -> values.minOrNull() ?: 0.0
                "MAX" -> values.maxOrNull() ?: 0.0
                "COUNT", "SAY" -> values.size.toDouble()
                "MEDIAN" -> computeMedian(values)
                else -> return "#AD?"
            }
            return formatNumber(result)
        }

        // Single / multi-arg functions: ROUND, ABS, PERCENT, IF
        val fnMatch = singleFuncRegex.matchEntire(expr)
        if (fnMatch != null) {
            val fn = fnMatch.groupValues[1]
            val args = splitTopLevelArgs(fnMatch.groupValues[2])
            return when (fn) {
                "ABS" -> {
                    val v = evalExprToDouble(args.firstOrNull().orEmpty(), sheet, depth + 1) ?: return "#SƏHV!"
                    formatNumber(abs(v))
                }
                "ROUND" -> {
                    val v = evalExprToDouble(args.getOrNull(0).orEmpty(), sheet, depth + 1) ?: return "#SƏHV!"
                    val digits = args.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 6) ?: 0
                    val rounded = BigDecimal.valueOf(v).setScale(digits, RoundingMode.HALF_UP).toDouble()
                    formatNumber(rounded)
                }
                "PERCENT" -> {
                    if (args.size < 2) return "#SƏHV!"
                    val part = evalExprToDouble(args[0], sheet, depth + 1) ?: return "#SƏHV!"
                    val total = evalExprToDouble(args[1], sheet, depth + 1) ?: return "#SƏHV!"
                    if (abs(total) < 1e-12) return "0%"
                    String.format(Locale.US, "%.1f%%", (part / total) * 100.0)
                }
                "IF" -> {
                    if (args.size < 3) return "#SƏHV!"
                    val condTrue = evalCondition(args[0], sheet, depth + 1) ?: return "#SƏHV!"
                    val chosen = if (condTrue) args[1].trim() else args[2].trim()
                    if (chosen.startsWith("\"") && chosen.endsWith("\"") && chosen.length >= 2) {
                        chosen.substring(1, chosen.length - 1)
                    } else {
                        evaluate("=$chosen", sheet, depth + 1)
                    }
                }
                else -> {
                    val v = evalExprToDouble(expr, sheet, depth + 1) ?: return "#SƏHV!"
                    formatNumber(v)
                }
            }
        }

        val value = evalExprToDouble(expr, sheet, depth + 1) ?: return "#SƏHV!"
        return formatNumber(value)
    }

    private fun computeMedian(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
    }

    private fun evalCondition(cond: String, sheet: SpreadsheetData, depth: Int): Boolean? {
        val ops = listOf(">=", "<=", "!=", "<>", ">", "<", "=")
        for (op in ops) {
            val idx = cond.indexOf(op)
            if (idx > 0) {
                val left = evalExprToDouble(cond.substring(0, idx), sheet, depth) ?: return null
                val right = evalExprToDouble(cond.substring(idx + op.length), sheet, depth) ?: return null
                return when (op) {
                    ">=" -> left >= right
                    "<=" -> left <= right
                    "!=", "<>" -> abs(left - right) > 1e-9
                    ">" -> left > right
                    "<" -> left < right
                    "=" -> abs(left - right) < 1e-9
                    else -> false
                }
            }
        }
        return null
    }

    private fun splitTopLevelArgs(raw: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var depth = 0
        var inQuotes = false
        for (ch in raw) {
            when {
                ch == '"' -> {
                    inQuotes = !inQuotes
                    sb.append(ch)
                }
                ch == '(' && !inQuotes -> {
                    depth++
                    sb.append(ch)
                }
                ch == ')' && !inQuotes -> {
                    depth--
                    sb.append(ch)
                }
                (ch == ',' || ch == ';') && depth == 0 && !inQuotes -> {
                    out.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString().trim())
        return out
    }

    private fun evalExprToDouble(expr: String, sheet: SpreadsheetData, depth: Int): Double? {
        if (depth > 10) return null
        return try {
            val clean = expr.trim()
            if (rangeRegex.matches(clean) || singleFuncRegex.matches(clean)) {
                return evaluate("=$clean", sheet, depth + 1)
                    .replace("%", "")
                    .replace(",", ".")
                    .trim()
                    .toDoubleOrNull()
            }
            val replaced = cellRefRegex.replace(clean) { match ->
                val ref = parseRef(match.value)
                if (ref == null) "0" else {
                    val v = numericValue(sheet, ref.first, ref.second, depth + 1)
                    v?.toString() ?: "0"
                }
            }
            evalSimpleArithmetic(replaced)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseRef(ref: String): Pair<Int, Int>? {
        val m = cellRefRegex.matchEntire(ref.trim()) ?: return null
        val col = SpreadsheetData.columnIndex(m.groupValues[1])
        val row = (m.groupValues[2].toIntOrNull() ?: return null) - 1
        if (row < 0 || col < 0) return null
        return row to col
    }

    private fun collectRange(
        sheet: SpreadsheetData,
        start: Pair<Int, Int>,
        end: Pair<Int, Int>,
        depth: Int,
    ): List<Double> {
        val r1 = minOf(start.first, end.first)
        val r2 = maxOf(start.first, end.first)
        val c1 = minOf(start.second, end.second)
        val c2 = maxOf(start.second, end.second)
        val out = mutableListOf<Double>()
        for (r in r1..r2) {
            for (c in c1..c2) {
                numericValue(sheet, r, c, depth)?.let(out::add)
            }
        }
        return out
    }

    private fun numericValue(sheet: SpreadsheetData, r: Int, c: Int, depth: Int): Double? {
        val raw = sheet.cellAt(r, c).trim()
        if (raw.isEmpty()) return null
        val text = if (raw.startsWith("=")) evaluate(raw, sheet, depth) else raw
        val normalized = text
            .replace("₼", "")
            .replace("%", "")
            .replace("AZN", "", ignoreCase = true)
            .replace(" ", "")
            .replace(",", ".")
            .trim()
        return normalized.toDoubleOrNull()
    }

    private fun formatNumber(value: Double): String {
        return if (abs(value - value.toLong().toDouble()) < 1e-9) {
            value.toLong().toString()
        } else {
            String.format("%.2f", value)
        }
    }

    private fun evalSimpleArithmetic(input: String): Double {
        var pos = -1
        var ch = -1

        fun nextChar() {
            pos++
            ch = if (pos < input.length) input[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        lateinit var parseExpression: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parseFactor: () -> Double

        parseExpression = {
            var x = parseTerm()
            var cont = true
            while (cont) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> cont = false
                }
            }
            x
        }

        parseTerm = {
            var x = parseFactor()
            var cont = true
            while (cont) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Divide by zero")
                        x /= d
                    }
                    else -> cont = false
                }
            }
            x
        }

        parseFactor = {
            when {
                eat('+'.code) -> parseFactor()
                eat('-'.code) -> -parseFactor()
                eat('('.code) -> {
                    val x = parseExpression()
                    eat(')'.code)
                    x
                }
                else -> {
                    val startPos = pos
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    if (pos == startPos) throw IllegalArgumentException("Unexpected char")
                    input.substring(startPos, pos).toDouble()
                }
            }
        }

        nextChar()
        return parseExpression()
    }
}

enum class SlidePalette(val labelAz: String, val accentHex: String, val bgHex: String, val textDark: Boolean) {
    SAPPHIRE("Sapfir", "1D4ED8", "0F1E3D", false),
    EMERALD("Zümrüd", "059669", "062E24", false),
    SUNSET("Günəş", "EA580C", "3B1406", false),
    PAPER("Klassik Ağ", "1D4ED8", "FFFFFF", true),
    CRIMSON("Rubin", "DC2626", "3B0A0A", false),
    SLATE("Gecə", "38BDF8", "0F172A", false),
}

enum class SlideLayout(val labelAz: String) {
    STANDARD("Başlıq + Mətn"),
    TWO_COLUMN("2 Sütun"),
    PROCESS_STEPS("Proses Addımları"),
    STAT_CARDS("Statistika Kartları"),
}

enum class SlideTransition(val labelAz: String) {
    NONE("Yoxdur"),
    FADE("Solma"),
    SLIDE("Sürüşmə"),
}

data class SlideItem(
    val id: Long = nextId(),
    val title: String,
    val body: String,
    val secondaryBody: String = "",
    val notes: String = "",
    val palette: SlidePalette = SlidePalette.SAPPHIRE,
    val layout: SlideLayout = SlideLayout.STANDARD,
    val transition: SlideTransition = SlideTransition.FADE,
) {
    companion object {
        private var counter = 1L
        fun nextId(): Long = counter++
    }
}

data class PptxContent(
    val slides: List<SlideItem>,
) {
    fun moveSlide(fromIndex: Int, toIndex: Int): PptxContent {
        if (fromIndex !in slides.indices || toIndex !in slides.indices || fromIndex == toIndex) return this
        val mutable = slides.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return copy(slides = mutable)
    }
}

enum class WatermarkPosition(val labelAz: String) {
    BOTTOM("Aşağı kənar"),
    DIAGONAL("Mərkəz (Diaqonal)"),
    TOP("Yuxarı künc"),
}

data class WatermarkConfig(
    val enabled: Boolean = false,
    val text: String = "QuadDoc • Rəsmi sənəd",
    val position: WatermarkPosition = WatermarkPosition.BOTTOM,
    val opacity: Float = 0.25f, // 0.1f .. 0.8f
    val fontSizeSp: Int = 18, // 10 .. 44
    val colorHex: String = "64748B",
)
