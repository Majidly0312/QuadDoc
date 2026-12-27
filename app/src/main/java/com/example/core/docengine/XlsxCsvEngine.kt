package com.example.core.docengine

import android.util.Xml
import com.example.core.model.xmlEscape
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Lightweight pure-Kotlin OOXML (.xlsx) and RFC-4180 (.csv) reader/writer.
 */
object XlsxEngine {

    // Hard caps protect low-RAM phones from tiny but malicious / badly formatted workbooks
    // (for example a single formatted cell at XFD1048576 would otherwise allocate millions of rows).
    const val MAX_ROWS = 3000
    const val MAX_COLS = 100
    private const val MAX_CELL_CHARS = 32_768
    private const val MAX_SHARED_STRINGS = 100_000
    private const val MAX_SHARED_STRING_CHARS = 32_768
    private val CELL_COORD_REGEX = Regex("""([A-Za-z]+)(\d+)""")

    fun read(file: File, onProgress: ((String) -> Unit)? = null): SpreadsheetData {
        if (!file.exists()) return emptySheet()
        return try {
            ZipFile(file).use { zip ->
                onProgress?.invoke("Ortaq mətnlər oxunur…")
                val sharedStrings = readSharedStrings(zip)
                val sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml")
                    ?: zip.entries().asSequence().firstOrNull {
                        it.name.startsWith("xl/worksheets/sheet") && it.name.endsWith(".xml")
                    }
                    ?: return emptySheet()

                onProgress?.invoke("Cədvəl vərəqi ayrışdırılır…")
                val cellMap = mutableMapOf<Pair<Int, Int>, String>()
                var maxRow = 0
                var maxCol = 0

                zip.getInputStream(sheetEntry).use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    var eventType = parser.eventType
                    var currentRef = ""
                    var currentType = ""
                    var inValue = false
                    var inInlineText = false
                    var inFormula = false
                    var valueBuf = StringBuilder()
                    var formulaBuf = StringBuilder()

                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.substringAfter(':') ?: ""
                        when (eventType) {
                            XmlPullParser.START_TAG -> when (name) {
                                "c" -> {
                                    currentRef = parser.getAttributeValue(null, "r").orEmpty()
                                    currentType = parser.getAttributeValue(null, "t").orEmpty()
                                    valueBuf = StringBuilder()
                                    formulaBuf = StringBuilder()
                                }
                                "v" -> inValue = true
                                "t" -> inInlineText = true
                                "f" -> inFormula = true
                            }
                            XmlPullParser.TEXT -> {
                                val t = parser.text.orEmpty()
                                when {
                                    inFormula -> if (formulaBuf.length < MAX_CELL_CHARS) formulaBuf.append(t.take(MAX_CELL_CHARS - formulaBuf.length))
                                    inValue || inInlineText -> if (valueBuf.length < MAX_CELL_CHARS) valueBuf.append(t.take(MAX_CELL_CHARS - valueBuf.length))
                                }
                            }
                            XmlPullParser.END_TAG -> when (name) {
                                "v" -> inValue = false
                                "t" -> inInlineText = false
                                "f" -> inFormula = false
                                "c" -> {
                                    val coords = parseCellCoords(currentRef)
                                    if (coords != null) {
                                        val (r, c) = coords
                                        if (r in 0 until MAX_ROWS && c in 0 until MAX_COLS) {
                                            val raw = when {
                                                formulaBuf.isNotEmpty() -> "=${formulaBuf}"
                                                currentType == "s" -> {
                                                    val idx = valueBuf.toString().toIntOrNull()
                                                    if (idx != null) sharedStrings.getOrElse(idx) { "" } else ""
                                                }
                                                else -> valueBuf.toString()
                                            }
                                            cellMap[r to c] = raw
                                            if (r > maxRow) maxRow = r
                                            if (c > maxCol) maxCol = c
                                        }
                                    }
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                }

                val rowsCount = maxOf(maxRow + 1, 8).coerceAtMost(MAX_ROWS)
                val colsCount = maxOf(maxCol + 1, 5).coerceAtMost(MAX_COLS)
                onProgress?.invoke("Cədvəl sətirləri hazırlanır…")
                val rows = List(rowsCount) { r ->
                    List(colsCount) { c -> cellMap[r to c].orEmpty() }
                }
                SpreadsheetData(sheetName = "Səhifə 1", rows = rows)
            }
        } catch (_: Throwable) {
            emptySheet()
        }
    }

    private fun readSharedStrings(zip: ZipFile): List<String> {
        val entry = zip.getEntry("xl/sharedStrings.xml") ?: return emptyList()
        val list = mutableListOf<String>()
        zip.getInputStream(entry).use { stream ->
            val parser = Xml.newPullParser()
            parser.setInput(stream, "UTF-8")
            var eventType = parser.eventType
            var inSi = false
            var inT = false
            var buf = StringBuilder()
            while (eventType != XmlPullParser.END_DOCUMENT) {
                val name = parser.name?.substringAfter(':') ?: ""
                when (eventType) {
                    XmlPullParser.START_TAG -> when (name) {
                        "si" -> {
                            inSi = true
                            buf = StringBuilder()
                        }
                        "t" -> if (inSi) inT = true
                    }
                    XmlPullParser.TEXT -> if (inT && buf.length < MAX_SHARED_STRING_CHARS) {
                        buf.append(parser.text.orEmpty().take(MAX_SHARED_STRING_CHARS - buf.length))
                    }
                    XmlPullParser.END_TAG -> when (name) {
                        "t" -> inT = false
                        "si" -> {
                            if (list.size < MAX_SHARED_STRINGS) list.add(buf.toString())
                            inSi = false
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return list
    }

    private fun parseCellCoords(ref: String): Pair<Int, Int>? {
        val match = CELL_COORD_REGEX.matchEntire(ref.trim()) ?: return null
        val col = SpreadsheetData.columnIndex(match.groupValues[1])
        val row = (match.groupValues[2].toIntOrNull() ?: return null) - 1
        return if (row >= 0 && col >= 0) row to col else null
    }

    fun write(file: File, data: SpreadsheetData) {
        file.parentFile?.mkdirs()
        val sharedMap = LinkedHashMap<String, Int>()
        fun intern(text: String): Int = sharedMap.getOrPut(text) { sharedMap.size }

        val sheetRowsXml = buildString {
            data.rows.forEachIndexed { rIdx, row ->
                val rNum = rIdx + 1
                val cells = buildString {
                    row.forEachIndexed { cIdx, raw ->
                        if (raw.isEmpty()) return@forEachIndexed
                        val ref = "${SpreadsheetData.columnLabel(cIdx)}$rNum"
                        when {
                            raw.startsWith("=") -> {
                                val cached = FormulaEvaluator.evaluate(raw, data)
                                val num = cached.toDoubleOrNull()
                                append("<c r=\"$ref\"><f>${xmlEscape(raw.removePrefix("="))}</f>")
                                if (num != null) append("<v>$num</v>") else append("<v>0</v>")
                                append("</c>")
                            }
                            raw.toDoubleOrNull() != null -> {
                                append("<c r=\"$ref\"><v>${raw.trim()}</v></c>")
                            }
                            else -> {
                                val idx = intern(raw)
                                append("<c r=\"$ref\" t=\"s\"><v>$idx</v></c>")
                            }
                        }
                    }
                }
                if (cells.isNotEmpty()) {
                    append("<row r=\"$rNum\">$cells</row>")
                }
            }
        }

        val sharedStringsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${sharedMap.size}" uniqueCount="${sharedMap.size}">""")
            for (s in sharedMap.keys) {
                append("<si><t xml:space=\"preserve\">${xmlEscape(s)}</t></si>")
            }
            append("</sst>")
        }

        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>$sheetRowsXml</sheetData>
</worksheet>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="${xmlEscape(data.sheetName.ifBlank { "Səhifə 1" })}" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>
  <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/></cellXfs>
</styleSheet>"""

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypesXml)
            put("_rels/.rels", rootRelsXml)
            put("xl/workbook.xml", workbookXml)
            put("xl/_rels/workbook.xml.rels", workbookRelsXml)
            put("xl/worksheets/sheet1.xml", sheetXml)
            put("xl/sharedStrings.xml", sharedStringsXml)
            put("xl/styles.xml", stylesXml)
        }
    }

    fun emptySheet(): SpreadsheetData = SpreadsheetData(
        sheetName = "Səhifə 1",
        rows = List(10) { List(5) { "" } }
    )
}

object CsvEngine {
    private const val MAX_CSV_BYTES = 2_000_000
    private const val MAX_CSV_LINES = 400
    private const val MAX_CSV_COLS = 100
    private const val MAX_CSV_CELL_CHARS = 32_768

    fun read(file: File, onProgress: ((String) -> Unit)? = null): SpreadsheetData {
        if (!file.exists()) return XlsxEngine.emptySheet()
        onProgress?.invoke("Mətn faylı oxunur…")
        val text = runCatching { readCappedText(file, MAX_CSV_BYTES) }.getOrDefault("")
        if (text.isBlank()) return XlsxEngine.emptySheet()

        val firstLine = text.lineSequence().firstOrNull().orEmpty()
        val tabCount = firstLine.count { it == '\t' }
        val semiCount = firstLine.count { it == ';' }
        val commaCount = firstLine.count { it == ',' }
        val isTsv = file.extension.equals("tsv", ignoreCase = true) || (tabCount > semiCount && tabCount > commaCount)
        val delimiter = when {
            isTsv -> '\t'
            semiCount > commaCount -> ';'
            else -> ','
        }

        onProgress?.invoke("Sətirlər və sütunlar ayrılır…")
        val parsedRows = mutableListOf<List<String>>()
        for (line in text.lineSequence().take(MAX_CSV_LINES)) {
            val clean = line.trimEnd('\r')
            if (clean.isBlank() && parsedRows.isNotEmpty()) continue
            parsedRows.add(parseCsvLine(clean, delimiter))
        }
        val cols = maxOf(parsedRows.maxOfOrNull { it.size } ?: 4, 4).coerceAtMost(MAX_CSV_COLS)
        val normalized = parsedRows.map { r ->
            if (r.size >= cols) r.take(cols) else r + List(cols - r.size) { "" }
        }.ifEmpty { List(8) { List(cols) { "" } } }
        return SpreadsheetData(sheetName = if (isTsv) "TSV" else "CSV", rows = normalized, delimiter = delimiter)
    }

    private fun readCappedText(file: File, maxBytes: Int): String {
        val length = minOf(file.length().coerceAtLeast(0L), maxBytes.toLong()).toInt()
        val bytes = ByteArray(length)
        java.io.FileInputStream(file).use { input ->
            var offset = 0
            while (offset < length) {
                val read = input.read(bytes, offset, length - offset)
                if (read <= 0) break
                offset += read
            }
            val actual = if (offset == length) bytes else bytes.copyOf(offset)
            return String(actual, Charsets.UTF_8).removePrefix("\uFEFF")
        }
    }

    fun write(file: File, data: SpreadsheetData) {
        file.parentFile?.mkdirs()
        val d = data.delimiter
        val text = data.rows.joinToString("\n") { row ->
            row.joinToString(d.toString()) { cell ->
                if (cell.contains(d) || cell.contains('"') || cell.contains('\n')) {
                    "\"${cell.replace("\"", "\"\"")}\""
                } else cell
            }
        }
        file.writeText(text, Charsets.UTF_8)
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    if (result.size < MAX_CSV_COLS) result.add(cur.toString())
                    cur.clear()
                }
                else -> if (cur.length < MAX_CSV_CELL_CHARS) cur.append(ch)
            }
            i++
        }
        if (result.size < MAX_CSV_COLS) result.add(cur.toString())
        return result
    }
}
