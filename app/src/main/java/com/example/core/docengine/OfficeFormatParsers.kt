package com.example.core.docengine

import android.app.ActivityManager
import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.nio.charset.Charset
import java.util.zip.ZipFile

/**
 * Memory guard helper so low-end / low-RAM Android devices never hit OutOfMemoryError.
 */
object LowRamHelper {
    @Volatile
    private var cachedIsLowRam: Boolean? = null

    fun isLowRam(context: Context? = null): Boolean {
        cachedIsLowRam?.let { return it }
        val result = if (context != null) {
            runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                am?.isLowRamDevice == true || (Runtime.getRuntime().maxMemory() <= 192L * 1024L * 1024L)
            }.getOrDefault(false)
        } else {
            Runtime.getRuntime().maxMemory() <= 192L * 1024L * 1024L
        }
        if (context != null) cachedIsLowRam = result
        return result
    }

    fun pdfPreviewWidth(context: Context? = null): Int =
        if (isLowRam(context)) 720 else 960

    fun pdfExportMaxDim(context: Context? = null): Int =
        if (isLowRam(context)) 1024 else 1400

    fun imageImportMaxDim(context: Context? = null): Int =
        if (isLowRam(context)) 1100 else 1500
}

/**
 * Lightweight, crash-proof pure-Kotlin parsers for extended Microsoft Office & OpenDocument formats:
 * RTF, ODT, ODS, ODP, TSV, MD, and safe text extraction fallback for legacy binary DOC/XLS/PPT.
 */
object OfficeFormatParsers {

    private const val MAX_TEXT_BYTES = 1_500_000 // ~1.5 MB cap for low-RAM stability
    private const val MAX_LINES = 20_000
    private const val MAX_RTF_OUTPUT_CHARS = 1_000_000
    private const val MAX_ODT_PARAGRAPHS = 20_000
    private const val MAX_ODP_SLIDES = 500
    private const val MAX_TOKENS = 300
    private val NUMBERED_LINE_REGEX = Regex("""^\d+\.\s+.*""")
    private val NUMBERED_PREFIX_REGEX = Regex("""^\d+\.\s+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun readMarkdown(file: File): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        return try {
            val raw = readCappedText(file)
            val paragraphs = raw.lineSequence().take(MAX_LINES).map { line ->
                val trimmed = line.trimEnd('\r')
                when {
                    trimmed.startsWith("## ") -> DocParagraph(text = trimmed.removePrefix("## ").trim(), headingLevel = 2, isBold = true)
                    trimmed.startsWith("# ") -> DocParagraph(text = trimmed.removePrefix("# ").trim(), headingLevel = 1, isBold = true)
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> DocParagraph(text = trimmed.drop(2).trim(), isBullet = true)
                    NUMBERED_LINE_REGEX.matches(trimmed) -> DocParagraph(
                        text = NUMBERED_PREFIX_REGEX.replaceFirst(trimmed, ""),
                        isNumbered = true,
                    )
                    else -> DocParagraph(text = trimmed)
                }
            }.toList().ifEmpty { listOf(DocParagraph(text = "")) }
            DocxContent(paragraphs)
        } catch (_: Throwable) {
            DocxContent(listOf(DocParagraph(text = "")))
        }
    }

    fun writeMarkdown(file: File, content: DocxContent) {
        file.parentFile?.mkdirs()
        var num = 0
        val md = content.paragraphs.joinToString("\n") { p ->
            when {
                p.headingLevel == 1 -> {
                    num = 0
                    "# ${p.text}"
                }
                p.headingLevel == 2 -> {
                    num = 0
                    "## ${p.text}"
                }
                p.isNumbered -> {
                    num++
                    "$num. ${p.text}"
                }
                p.isBullet -> {
                    num = 0
                    "- ${p.text}"
                }
                else -> {
                    num = 0
                    p.text
                }
            }
        }
        file.writeText(md, Charsets.UTF_8)
    }

    fun readRtf(file: File): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        return try {
            val rtf = readCappedText(file, Charsets.ISO_8859_1)
            val plain = stripRtf(rtf)
            val lines = plain.lineSequence().take(MAX_LINES).map { DocParagraph(text = it.trimEnd('\r')) }.toList()
            DocxContent(lines.ifEmpty { listOf(DocParagraph(text = "")) })
        } catch (_: Throwable) {
            DocxContent(listOf(DocParagraph(text = "RTF faylı oxuna bilmədi.")))
        }
    }

    private fun stripRtf(input: String): String {
        val out = StringBuilder(minOf(input.length / 2, 256 * 1024))
        val skipDestinations = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "header", "footer", "xmlnstbl", "theme")
        var i = 0
        var depth = 0
        var skipDepth = Int.MAX_VALUE
        val n = input.length

        while (i < n) {
            if (out.length >= MAX_RTF_OUTPUT_CHARS) break
            val ch = input[i]
            when (ch) {
                '{' -> {
                    depth++
                    i++
                }
                '}' -> {
                    if (depth <= skipDepth) skipDepth = Int.MAX_VALUE
                    depth = (depth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    i++
                    if (i >= n) break
                    val next = input[i]
                    when (next) {
                        '\\', '{', '}' -> {
                            if (depth < skipDepth) out.append(next)
                            i++
                        }
                        '\'' -> {
                            if (i + 2 < n && depth < skipDepth) {
                                val hex = input.substring(i + 1, i + 3)
                                val byteVal = hex.toIntOrNull(16)
                                if (byteVal != null) out.append(byteVal.toChar())
                                i += 3
                            } else i++
                        }
                        '\n', '\r' -> {
                            if (depth < skipDepth) out.append('\n')
                            i++
                        }
                        '*' -> {
                            skipDepth = minOf(skipDepth, depth)
                            i++
                        }
                        else -> {
                            val wordStart = i
                            while (i < n && input[i].isLetter()) i++
                            val word = input.substring(wordStart, i)
                            var neg = false
                            if (i < n && input[i] == '-') {
                                neg = true
                                i++
                            }
                            val numStart = i
                            while (i < n && input[i].isDigit()) i++
                            val num = if (i > numStart) input.substring(numStart, i).toIntOrNull() else null
                            if (i < n && input[i] == ' ') i++

                            if (word in skipDestinations) {
                                skipDepth = minOf(skipDepth, depth)
                            } else if (depth < skipDepth) {
                                when (word) {
                                    "par", "line", "row" -> out.append('\n')
                                    "tab", "cell" -> out.append('\t')
                                    "u" -> if (num != null) {
                                        val code = if (neg) -num else num
                                        val adjusted = if (code < 0) code + 65536 else code
                                        if (adjusted in 32..65535) out.append(adjusted.toChar())
                                        if (i < n && input[i] == '?') i++
                                    }
                                    "emdash" -> out.append('—')
                                    "endash" -> out.append('–')
                                    "bullet" -> out.append('•')
                                    "lquote", "rquote" -> out.append('\'')
                                    "ldblquote", "rdblquote" -> out.append('"')
                                }
                            }
                        }
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (depth < skipDepth) out.append(ch)
                    i++
                }
            }
        }
        return out.toString()
    }

    fun readOdt(file: File): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("content.xml") ?: return DocxContent(listOf(DocParagraph(text = "")))
                val paragraphs = mutableListOf<DocParagraph>()
                zip.getInputStream(entry).use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    var event = parser.eventType
                    var inTextBlock = false
                    var headingLevel = 0
                    var buf = StringBuilder()

                    while (event != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.substringAfter(':') ?: ""
                        when (event) {
                            XmlPullParser.START_TAG -> when (name) {
                                "p" -> {
                                    inTextBlock = true
                                    headingLevel = 0
                                    buf = StringBuilder()
                                }
                                "h" -> {
                                    inTextBlock = true
                                    val lvl = parser.getAttributeValue(null, "text:outline-level")?.toIntOrNull() ?: 1
                                    headingLevel = lvl.coerceIn(1, 2)
                                    buf = StringBuilder()
                                }
                                "line-break" -> if (inTextBlock) buf.append('\n')
                                "tab" -> if (inTextBlock) buf.append("    ")
                                "s" -> if (inTextBlock) buf.append(' ')
                            }
                            XmlPullParser.TEXT -> if (inTextBlock) buf.append(parser.text.orEmpty())
                            XmlPullParser.END_TAG -> if (name == "p" || name == "h") {
                                if (inTextBlock) {
                                    if (paragraphs.size < MAX_ODT_PARAGRAPHS) {
                                        paragraphs.add(
                                            DocParagraph(
                                                text = buf.toString(),
                                                headingLevel = headingLevel,
                                                isBold = headingLevel > 0,
                                            )
                                        )
                                    }
                                    inTextBlock = false
                                }
                            }
                        }
                        event = parser.next()
                    }
                }
                DocxContent(paragraphs.ifEmpty { listOf(DocParagraph(text = "")) })
            }
        } catch (_: Throwable) {
            readLegacyBinaryAsDocx(file, "ODT")
        }
    }

    fun readOds(file: File): SpreadsheetData {
        if (!file.exists()) return XlsxEngine.emptySheet()
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("content.xml") ?: return XlsxEngine.emptySheet()
                val rows = mutableListOf<List<String>>()
                zip.getInputStream(entry).use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    var event = parser.eventType
                    var inTable = false
                    var finishedFirstTable = false
                    var inRow = false
                    var inCell = false
                    var inP = false
                    var currentRow = mutableListOf<String>()
                    var cellBuf = StringBuilder()
                    var cellRepeat = 1

                    while (event != XmlPullParser.END_DOCUMENT && !finishedFirstTable) {
                        val name = parser.name?.substringAfter(':') ?: ""
                        when (event) {
                            XmlPullParser.START_TAG -> when (name) {
                                "table" -> if (!inTable) inTable = true
                                "table-row" -> if (inTable) {
                                    inRow = true
                                    currentRow = mutableListOf()
                                }
                                "table-cell" -> if (inRow) {
                                    inCell = true
                                    cellBuf = StringBuilder()
                                    cellRepeat = (parser.getAttributeValue(null, "table:number-columns-repeated")?.toIntOrNull() ?: 1)
                                        .coerceIn(1, 20)
                                }
                                "p" -> if (inCell) inP = true
                            }
                            XmlPullParser.TEXT -> if (inP) cellBuf.append(parser.text.orEmpty())
                            XmlPullParser.END_TAG -> when (name) {
                                "p" -> inP = false
                                "table-cell" -> if (inCell) {
                                    val txt = cellBuf.toString()
                                    repeat(cellRepeat) {
                                        if (currentRow.size < 26) currentRow.add(txt)
                                    }
                                    inCell = false
                                }
                                "table-row" -> if (inRow) {
                                    if (currentRow.any { it.isNotBlank() } || rows.size < 12) {
                                        rows.add(currentRow.toList())
                                    }
                                    inRow = false
                                    if (rows.size >= 150) finishedFirstTable = true
                                }
                                "table" -> if (inTable) finishedFirstTable = true
                            }
                        }
                        event = parser.next()
                    }
                }
                while (rows.isNotEmpty() && rows.last().all { it.isBlank() } && rows.size > 10) {
                    rows.removeAt(rows.lastIndex)
                }
                val cols = maxOf(rows.maxOfOrNull { it.size } ?: 5, 5)
                val normalized = rows.map { r -> if (r.size >= cols) r.take(cols) else r + List(cols - r.size) { "" } }
                    .ifEmpty { List(8) { List(cols) { "" } } }
                SpreadsheetData(sheetName = "ODS", rows = normalized)
            }
        } catch (_: Throwable) {
            XlsxEngine.emptySheet()
        }
    }

    fun readOdp(file: File): PptxContent {
        if (!file.exists()) return PptxEngine.defaultPresentation()
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("content.xml") ?: return PptxEngine.defaultPresentation()
                val slides = mutableListOf<SlideItem>()
                zip.getInputStream(entry).use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    var event = parser.eventType
                    var inPage = false
                    var inP = false
                    var pageTexts = mutableListOf<String>()
                    var pBuf = StringBuilder()

                    while (event != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.substringAfter(':') ?: ""
                        when (event) {
                            XmlPullParser.START_TAG -> when (name) {
                                "page" -> {
                                    inPage = true
                                    pageTexts = mutableListOf()
                                }
                                "p" -> if (inPage) {
                                    inP = true
                                    pBuf = StringBuilder()
                                }
                            }
                            XmlPullParser.TEXT -> if (inP) pBuf.append(parser.text.orEmpty())
                            XmlPullParser.END_TAG -> when (name) {
                                "p" -> if (inP) {
                                    val t = pBuf.toString().trim()
                                    if (t.isNotEmpty() && pageTexts.size < 200) pageTexts.add(t.take(32_768))
                                    inP = false
                                }
                                "page" -> if (inPage) {
                                    if (slides.size < MAX_ODP_SLIDES) {
                                        val idx = slides.size
                                        slides.add(
                                            SlideItem(
                                                title = pageTexts.firstOrNull() ?: "Slayd ${idx + 1}",
                                                body = pageTexts.drop(1).joinToString("\n").take(32_768),
                                                palette = SlidePalette.entries[idx % SlidePalette.entries.size],
                                            )
                                        )
                                    }
                                    inPage = false
                                }
                            }
                        }
                        event = parser.next()
                    }
                }
                PptxContent(slides.ifEmpty { PptxEngine.defaultPresentation().slides })
            }
        } catch (_: Throwable) {
            PptxEngine.defaultPresentation()
        }
    }

    /**
     * Safe best-effort readable text extractor for legacy binary Microsoft Office files (.doc, .xls, .ppt).
     * Never throws OOM or crashes even on large or encrypted binary files.
     */
    fun readLegacyBinaryAsDocx(file: File, label: String): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        return try {
            val bytes = readCappedBytes(file, 450_000)
            val utf8Attempt = String(bytes, Charsets.UTF_8)
            val extracted = extractReadableRuns(utf8Attempt)
            val finalLines = if (extracted.size >= 2) {
                extracted
            } else {
                val utf16Attempt = String(bytes, Charsets.UTF_16LE)
                extractReadableRuns(utf16Attempt)
            }
            val header = DocParagraph(
                text = "Köhnə $label formatı (Baxış və Mətn Çıxarışı)",
                headingLevel = 2,
                isBold = true,
            )
            val note = DocParagraph(
                text = "Redaktə edib yadda saxladıqda müasir DOCX formatına uyğun saxlamaq üçün PDF və ya DOCX kimi ixrac edə bilərsiniz.",
                isItalic = true,
            )
            val body = if (finalLines.isNotEmpty()) {
                finalLines.take(250).map { DocParagraph(text = it) }
            } else {
                listOf(DocParagraph(text = "Bu köhnə $label faylında oxuna bilən mətn bloku tapılmadı və ya fayl parol ilə qorunur."))
            }
            DocxContent(listOf(header, note, DocParagraph(text = "")) + body)
        } catch (_: Throwable) {
            DocxContent(listOf(DocParagraph(text = "Bu $label faylını açmaq mümkün olmadı.")))
        }
    }

    fun readLegacySpreadsheetFallback(file: File): SpreadsheetData {
        val doc = readLegacyBinaryAsDocx(file, "XLS")
        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Köhnə XLS fayl məzmunu", "", "", ""))
        doc.paragraphs.drop(2).take(60).forEach { p ->
            if (p.text.isNotBlank()) {
                val parts = p.text.split('\t', ';', ',').take(5)
                rows.add(parts + List((5 - parts.size).coerceAtLeast(0)) { "" })
            }
        }
        return SpreadsheetData(
            sheetName = "XLS",
            rows = rows.ifEmpty { List(6) { List(5) { "" } } },
        )
    }

    fun readLegacyPptFallback(file: File): PptxContent {
        val doc = readLegacyBinaryAsDocx(file, "PPT")
        val lines = doc.paragraphs.drop(2).map { it.text }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return PptxEngine.defaultPresentation()
        val chunks = lines.chunked(6).take(20)
        return PptxContent(
            chunks.mapIndexed { idx, chunk ->
                SlideItem(
                    title = chunk.firstOrNull() ?: "Slayd ${idx + 1}",
                    body = chunk.drop(1).joinToString("\n"),
                    palette = SlidePalette.entries[idx % SlidePalette.entries.size],
                )
            }
        )
    }

    private fun extractReadableRuns(raw: String): List<String> {
        val results = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length && results.size < MAX_TOKENS) {
            val c = raw[i]
            val printable = c == ' ' || c == '\t' || c.isLetterOrDigit() ||
                c in ".,;:!?()-–—\"'/%+=@#№€$₼" ||
                c in "əƏğĞşŞçÇöÖüÜıİ"
            if (printable) {
                if (sb.length < 4000) sb.append(c)
            } else {
                val token = WHITESPACE_REGEX.replace(sb.toString(), " ").trim()
                if (token.length >= 6 && token.any { it.isLetter() } && !token.contains("Microsoft") && !token.startsWith("Normal.dot")) {
                    results.add(token)
                }
                sb.clear()
            }
            i++
        }
        val tail = WHITESPACE_REGEX.replace(sb.toString(), " ").trim()
        if (tail.length >= 6 && tail.any { it.isLetter() } && results.size < MAX_TOKENS) results.add(tail)
        return results.distinct()
    }

    private fun readCappedBytes(file: File, maxBytes: Int = MAX_TEXT_BYTES): ByteArray {
        val toRead = minOf(file.length().coerceAtLeast(0L), maxBytes.toLong()).toInt()
        val buffer = ByteArray(toRead)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < toRead) {
                val read = input.read(buffer, offset, toRead - offset)
                if (read <= 0) break
                offset += read
            }
            return if (offset == toRead) buffer else buffer.copyOf(offset)
        }
    }

    private fun readCappedText(file: File, charset: Charset = Charsets.UTF_8): String {
        return String(readCappedBytes(file), charset)
    }
}
