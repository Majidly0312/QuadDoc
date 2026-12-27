package com.example.core.docengine

import android.util.Xml
import com.example.core.model.xmlEscape
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Rich pure-Kotlin OOXML (.docx) reader and writer supporting:
 * - Per-run inline formatting (bold, italic, underline, strike, superscript, subscript, color,
 *   highlight, font family, font size)
 * - Full Office MathML (OMML: m:oMath / m:oMathPara) including matrices, determinants, fractions,
 *   radicals, n-ary sums/integrals, superscripts/subscripts, accents, and delimiters
 * - Real bordered tables (w:tbl / w:tr / w:tc) with header shading
 * - Inline pictures (w:drawing / wp:inline / a:blip) stored as real word/media parts
 * - Explicit page breaks (w:br w:type="page" / w:lastRenderedPageBreak)
 * - Headings H1/H2/H3, alignment, bullet & numbered lists, indentation
 * - Headers, footers, and A4/Letter page sizes
 */
object DocxEngine {

    private fun localName(raw: String?): String = raw?.substringAfter(':').orEmpty()

    private fun attr(parser: XmlPullParser, localKey: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (localName(parser.getAttributeName(i)) == localKey) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun createParser(stream: InputStream): XmlPullParser {
        return try {
            Xml.newPullParser().apply { setInput(stream, "UTF-8") }
        } catch (_: Throwable) {
            XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
                .newPullParser().apply { setInput(stream, "UTF-8") }
        }
    }

    // Bounds that keep tiny but malformed / hostile documents from exhausting RAM or freezing
    // the UI thread. Real 30–40 KB documents stay far below these values.
    const val MAX_PARAGRAPHS = 20_000
    const val MAX_TABLE_ROWS = 2_000
    const val MAX_TABLE_COLS = 64
    private const val MAX_PARAGRAPH_CHARS = 200_000
    private const val MAX_RUNS_PER_PARAGRAPH = 2_000
    private const val MAX_HEADER_FOOTER_CHARS = 100_000
    private const val MAX_IMAGES_PER_DOC = 200

    fun read(file: File, onProgress: ((String) -> Unit)? = null): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))

        try {
            ZipFile(file).use { zip ->
                onProgress?.invoke("DOCX arxivi açılır…")
                val entry = zip.getEntry("word/document.xml")
                    ?: return DocxContent(listOf(DocParagraph(text = "")))

                onProgress?.invoke("Başlıq və alt yazı oxunur…")
                val headerText = readSimplePartText(zip, "word/header1.xml")
                val footerText = readSimplePartText(zip, "word/footer1.xml")
                val imageRels = readImageRels(zip, onProgress)

                onProgress?.invoke("Mətn, cədvəl və düsturlar ayrışdırılır…")
                val parsed = zip.getInputStream(entry).use { stream ->
                    parseDocumentXml(stream, imageRels)
                }
                onProgress?.invoke("Səhifə ölçüsü təyin edilir…")
                return parsed.copy(
                    headerText = headerText.ifBlank { parsed.headerText },
                    footerText = footerText.ifBlank { parsed.footerText },
                )
            }
        } catch (_: Throwable) {
            onProgress?.invoke("Alternativ oxuma rejimi yoxlanılır…")
            val fallback = runCatching {
                if (file.length() <= 1_000_000L) {
                    FileInputStream(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else ""
            }.getOrDefault("")
            if (fallback.isNotBlank()) {
                return DocxContent(fallback.lineSequence().take(500).map { DocParagraph(text = it) }.toList())
            }
        }

        return DocxContent(listOf(DocParagraph(text = "")))
    }

    fun parseDocumentXml(stream: InputStream): DocxContent = parseDocumentXml(stream, emptyMap())

    fun parseDocumentXml(stream: InputStream, imageRels: Map<String, DocImage>): DocxContent {
        val parser = createParser(stream)
        val paragraphs = mutableListOf<DocParagraph>()
        var pageSize = PageSizePreset.A4

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && paragraphs.size < MAX_PARAGRAPHS) {
            if (event == XmlPullParser.START_TAG) {
                when (localName(parser.name)) {
                    "tbl" -> {
                        val tbl = parseTable(parser)
                        if (tbl.rows.isNotEmpty()) {
                            paragraphs.add(DocParagraph(table = tbl))
                        }
                    }
                    "oMathPara" -> {
                        val math = OmmlParser.parseCurrentOmml(parser)
                        if (math.toReadableText().isNotBlank() || math is MathNode.Matrix) {
                            paragraphs.add(
                                DocParagraph(
                                    text = math.toReadableText(),
                                    mathNode = math,
                                    mathRaw = math.toReadableText(),
                                    alignment = ParagraphAlignment.CENTER,
                                    fontFamily = "Math",
                                )
                            )
                        }
                    }
                    "p" -> {
                        val parsedList = parseParagraph(parser, imageRels)
                        val remaining = MAX_PARAGRAPHS - paragraphs.size
                        if (remaining > 0) paragraphs.addAll(parsedList.take(remaining))
                    }
                    "pgSz" -> {
                        val w = attr(parser, "w")?.toIntOrNull()
                        if (w != null && w > 12050) pageSize = PageSizePreset.LETTER
                    }
                }
            }
            event = parser.next()
        }

        return DocxContent(
            paragraphs = if (paragraphs.isEmpty()) listOf(DocParagraph(text = "")) else paragraphs,
            pageSize = pageSize,
        )
    }

    private fun parseParagraph(
        parser: XmlPullParser,
        imageRels: Map<String, DocImage> = emptyMap(),
    ): List<DocParagraph> {
        val emitted = mutableListOf<DocParagraph>()
        val runs = mutableListOf<DocRun>()

        var heading = 0
        var align = ParagraphAlignment.LEFT
        var isBullet = false
        var isNumbered = false
        var indentLevel = 0
        var pBold = false
        var pItalic = false
        var pUnderline = false
        var pStrike = false
        var pColor: String? = null
        var pHighlight: String? = null
        var pSize: Int? = null
        var pFont: String? = null
        var pendingPageBreakBefore = false
        var pendingPageBreakAfter = false
        var standaloneMath: MathNode? = null

        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "pPr" -> {
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            when (ev2) {
                                XmlPullParser.START_TAG -> when (t2) {
                                    "pStyle" -> {
                                        val s = attr(parser, "val").orEmpty().lowercase()
                                        when {
                                            s.contains("heading1") || s == "title" || s == "h1" -> heading = 1
                                            s.contains("heading2") || s == "subtitle" || s == "h2" -> heading = 2
                                            s.contains("heading3") || s == "h3" -> heading = 3
                                        }
                                    }
                                    "jc" -> {
                                        align = when (attr(parser, "val").orEmpty().lowercase()) {
                                            "center" -> ParagraphAlignment.CENTER
                                            "right", "end" -> ParagraphAlignment.RIGHT
                                            "both", "justify" -> ParagraphAlignment.JUSTIFY
                                            else -> ParagraphAlignment.LEFT
                                        }
                                    }
                                    "numId" -> {
                                        val id = attr(parser, "val")
                                        if (id == "2") {
                                            isNumbered = true
                                            isBullet = false
                                        } else if (id != null && id != "0") {
                                            isBullet = true
                                        }
                                    }
                                    "numPr" -> if (!isNumbered) isBullet = true
                                    "ind" -> {
                                        val left = attr(parser, "left")?.toIntOrNull()
                                            ?: attr(parser, "start")?.toIntOrNull()
                                            ?: 0
                                        if (left > 240) indentLevel = (left / 540).coerceIn(1, 4)
                                    }
                                    "pageBreakBefore" -> {
                                        val v = attr(parser, "val")
                                        if (v != "0" && v != "false") pendingPageBreakBefore = true
                                    }
                                    "rPr" -> {
                                        val props = parseRunProps(parser)
                                        pBold = props.isBold
                                        pItalic = props.isItalic
                                        pUnderline = props.isUnderline
                                        pStrike = props.isStrikethrough
                                        pColor = props.textColorHex
                                        pHighlight = props.highlightHex
                                        pSize = props.fontSizeSp
                                        pFont = props.fontFamily
                                    }
                                }
                                XmlPullParser.END_TAG -> if (t2 == "pPr") break
                            }
                            ev2 = parser.next()
                        }
                    }
                    "r" -> {
                        val runResult = parseRun(parser, imageRels)
                        if (runResult.hasPageBreakBefore) pendingPageBreakBefore = true
                        if (runResult.hasPageBreakAfter) pendingPageBreakAfter = true
                        if (runResult.images.isNotEmpty()) {
                            // Flush any text that preceded the picture into its own paragraph, then
                            // emit each picture as a block so the editor / PDF export can size it.
                            if (runs.any { it.text.isNotBlank() }) {
                                emitted.add(
                                    buildParagraphFromRuns(
                                        runs = runs.toList(),
                                        heading = heading,
                                        align = align,
                                        isBullet = isBullet,
                                        isNumbered = isNumbered,
                                        indentLevel = indentLevel,
                                        fallbackBold = pBold,
                                        fallbackItalic = pItalic,
                                        fallbackUnderline = pUnderline,
                                        fallbackStrike = pStrike,
                                        fallbackColor = pColor,
                                        fallbackHighlight = pHighlight,
                                        fallbackSize = pSize,
                                        fallbackFont = pFont,
                                    )
                                )
                                runs.clear()
                            }
                            runResult.images.forEach { img ->
                                emitted.add(
                                    DocParagraph(
                                        image = img,
                                        alignment = if (align == ParagraphAlignment.LEFT) ParagraphAlignment.CENTER else align,
                                    )
                                )
                            }
                        }
                        if (runs.size < MAX_RUNS_PER_PARAGRAPH) {
                            runs.addAll(runResult.runs.take(MAX_RUNS_PER_PARAGRAPH - runs.size))
                        }
                    }
                    "oMathPara", "oMath" -> {
                        val math = OmmlParser.parseCurrentOmml(parser)
                        if (math.toReadableText().isNotBlank() || math is MathNode.Matrix) {
                            if (runs.all { it.text.isBlank() } && standaloneMath == null) {
                                standaloneMath = math
                            } else {
                                // Emit current runs first, then the math node as its own crisp block,
                                // or keep math block so matrix renders in true 2D vector layout!
                                val currentText = runs.joinToString("") { it.text }
                                if (currentText.isNotBlank()) {
                                    emitted.add(
                                        buildParagraphFromRuns(
                                            runs = runs.toList(),
                                            heading = heading,
                                            align = align,
                                            isBullet = isBullet,
                                            isNumbered = isNumbered,
                                            indentLevel = indentLevel,
                                            fallbackBold = pBold,
                                            fallbackItalic = pItalic,
                                            fallbackUnderline = pUnderline,
                                            fallbackStrike = pStrike,
                                            fallbackColor = pColor,
                                            fallbackHighlight = pHighlight,
                                            fallbackSize = pSize,
                                            fallbackFont = pFont,
                                        )
                                    )
                                    runs.clear()
                                }
                                emitted.add(
                                    DocParagraph(
                                        text = math.toReadableText(),
                                        mathNode = math,
                                        mathRaw = math.toReadableText(),
                                        alignment = ParagraphAlignment.CENTER,
                                        fontFamily = "Math",
                                    )
                                )
                            }
                        }
                    }
                    "br" -> {
                        val type = attr(parser, "type")
                        if (type == "page") {
                            if (runs.isEmpty()) pendingPageBreakBefore = true
                            else pendingPageBreakAfter = true
                        } else if (runs.size < MAX_RUNS_PER_PARAGRAPH) {
                            runs.add(DocRun("\n"))
                        }
                    }
                    "lastRenderedPageBreak" -> {
                        if (runs.isEmpty()) pendingPageBreakBefore = true
                    }
                }
                XmlPullParser.END_TAG -> if (tag == "p") break
            }
            event = parser.next()
        }

        if (pendingPageBreakBefore) {
            emitted.add(0, DocParagraph(isPageBreak = true))
        }

        if (standaloneMath != null) {
            val math = standaloneMath!!
            val trailingText = runs.joinToString("") { it.text }
            emitted.add(
                DocParagraph(
                    text = math.toReadableText(),
                    mathNode = math,
                    mathRaw = math.toReadableText(),
                    alignment = align.takeIf { it != ParagraphAlignment.LEFT } ?: ParagraphAlignment.CENTER,
                    fontFamily = "Math",
                )
            )
            if (trailingText.isNotBlank()) {
                emitted.add(
                    buildParagraphFromRuns(
                        runs = runs,
                        heading = heading,
                        align = align,
                        isBullet = isBullet,
                        isNumbered = isNumbered,
                        indentLevel = indentLevel,
                        fallbackBold = pBold,
                        fallbackItalic = pItalic,
                        fallbackUnderline = pUnderline,
                        fallbackStrike = pStrike,
                        fallbackColor = pColor,
                        fallbackHighlight = pHighlight,
                        fallbackSize = pSize,
                        fallbackFont = pFont,
                    )
                )
            }
        } else if (runs.isNotEmpty() || emitted.isEmpty()) {
            emitted.add(
                buildParagraphFromRuns(
                    runs = runs,
                    heading = heading,
                    align = align,
                    isBullet = isBullet,
                    isNumbered = isNumbered,
                    indentLevel = indentLevel,
                    fallbackBold = pBold,
                    fallbackItalic = pItalic,
                    fallbackUnderline = pUnderline,
                    fallbackStrike = pStrike,
                    fallbackColor = pColor,
                    fallbackHighlight = pHighlight,
                    fallbackSize = pSize,
                    fallbackFont = pFont,
                )
            )
        }

        if (pendingPageBreakAfter) {
            emitted.add(DocParagraph(isPageBreak = true))
        }

        return emitted
    }

    private data class RunParseProps(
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

    private data class ParsedRunResult(
        val runs: List<DocRun>,
        val hasPageBreakBefore: Boolean = false,
        val hasPageBreakAfter: Boolean = false,
        val images: List<DocImage> = emptyList(),
    )

    private const val EMU_PER_PX = 9525L
    /** 5.5 inches — the widest a picture can be inside A4/Letter with 2 cm margins. */
    private const val MAX_IMAGE_WIDTH_EMU = 5029200L
    private const val MAX_IMAGE_BYTES = 8L * 1024L * 1024L
    private const val MAX_TOTAL_IMAGE_BYTES = 32L * 1024L * 1024L

    private fun parseRunProps(parser: XmlPullParser): RunParseProps {
        var bold = false
        var italic = false
        var underline = false
        var strike = false
        var sup = false
        var sub = false
        var color: String? = null
        var highlight: String? = null
        var size: Int? = null
        var font: String? = null

        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "b" -> { val v = attr(parser, "val"); if (v != "0" && v != "false") bold = true }
                    "i" -> { val v = attr(parser, "val"); if (v != "0" && v != "false") italic = true }
                    "u" -> { val v = attr(parser, "val"); if (v != "none" && v != "0" && v != "false") underline = true }
                    "strike" -> { val v = attr(parser, "val"); if (v != "0" && v != "false") strike = true }
                    "vertAlign" -> {
                        when (attr(parser, "val")?.lowercase()) {
                            "superscript" -> sup = true
                            "subscript" -> sub = true
                        }
                    }
                    "rFonts" -> {
                        val ascii = (attr(parser, "ascii") ?: attr(parser, "hAnsi") ?: "").lowercase()
                        font = when {
                            ascii.contains("cambria math") || ascii.contains("stix") || ascii.contains("symbol") -> "Math"
                            ascii.contains("times") || ascii.contains("georgia") || ascii.contains("serif") -> "Serif"
                            ascii.contains("courier") || ascii.contains("consolas") || ascii.contains("mono") -> "Mono"
                            else -> null
                        }
                    }
                    "color" -> {
                        val v = attr(parser, "val")
                        if (!v.isNullOrBlank() && v.length == 6 && !v.equals("auto", true)) {
                            color = v.uppercase()
                        }
                    }
                    "highlight" -> {
                        val v = attr(parser, "val")
                        if (!v.isNullOrBlank()) highlight = wordHighlightToHex(v)
                    }
                    "shd" -> {
                        val fill = attr(parser, "fill")
                        if (highlight == null && !fill.isNullOrBlank() && fill.length == 6 &&
                            !fill.equals("auto", true) && !fill.equals("FFFFFF", true)
                        ) {
                            highlight = fill.uppercase()
                        }
                    }
                    "sz" -> {
                        val halfPts = attr(parser, "val")?.toIntOrNull()
                        if (halfPts != null && halfPts in 12..96) size = halfPts / 2
                    }
                }
                XmlPullParser.END_TAG -> if (tag == "rPr") break
            }
            event = parser.next()
        }

        return RunParseProps(
            isBold = bold,
            isItalic = italic,
            isUnderline = underline,
            isStrikethrough = strike,
            isSuperscript = sup,
            isSubscript = sub,
            textColorHex = color,
            highlightHex = highlight,
            fontSizeSp = size,
            fontFamily = font,
        )
    }

    private fun parseRun(
        parser: XmlPullParser,
        imageRels: Map<String, DocImage> = emptyMap(),
    ): ParsedRunResult {
        var props = RunParseProps()
        val sb = StringBuilder()
        var pbBefore = false
        var pbAfter = false
        var inText = false
        var extentCx: Long? = null
        var extentCy: Long? = null
        val embeddedRelIds = mutableListOf<String>()

        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "rPr" -> props = parseRunProps(parser)
                    "t" -> inText = true
                    "tab" -> sb.append("    ")
                    "br" -> {
                        if (attr(parser, "type") == "page") {
                            if (sb.isEmpty()) pbBefore = true else pbAfter = true
                        } else {
                            sb.append('\n')
                        }
                    }
                    "lastRenderedPageBreak" -> if (sb.isEmpty()) pbBefore = true
                    "extent" -> {
                        // DrawingML <wp:extent cx="..." cy="..."/> uses EMU (914400 per inch).
                        attr(parser, "cx")?.toLongOrNull()?.let { if (it > 0) extentCx = it }
                        attr(parser, "cy")?.toLongOrNull()?.let { if (it > 0) extentCy = it }
                    }
                    "blip" -> {
                        // <a:blip r:embed="rIdN"/> points at an image relationship.
                        val embed = attr(parser, "embed") ?: attr(parser, "link")
                        if (!embed.isNullOrBlank() && embed !in embeddedRelIds) {
                            embeddedRelIds.add(embed)
                        }
                    }
                    "sym" -> {
                        val chHex = attr(parser, "char")
                        val code = chHex?.toIntOrNull(16)
                        if (code != null) {
                            // Map common Word Symbol PUA codes safely to Unicode
                            sb.append(mapWordSymbolChar(code))
                        }
                    }
                }
                XmlPullParser.TEXT -> if (inText && sb.length < MAX_PARAGRAPH_CHARS) {
                    sb.append(parser.text.orEmpty().take(MAX_PARAGRAPH_CHARS - sb.length))
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "t" -> inText = false
                    "r" -> break
                }
            }
            event = parser.next()
        }

        val images = if (embeddedRelIds.isEmpty()) emptyList() else embeddedRelIds.mapNotNull { relId ->
            val img = imageRels[relId] ?: return@mapNotNull null
            img.copy(
                widthPx = ((extentCx ?: (img.widthPx * EMU_PER_PX)) / EMU_PER_PX).toInt().coerceAtLeast(16),
                heightPx = ((extentCy ?: (img.heightPx * EMU_PER_PX)) / EMU_PER_PX).toInt().coerceAtLeast(16),
            )
        }

        val text = sb.toString()
        val runList = if (text.isEmpty()) emptyList() else listOf(
            DocRun(
                text = text,
                isBold = props.isBold,
                isItalic = props.isItalic,
                isUnderline = props.isUnderline,
                isStrikethrough = props.isStrikethrough,
                isSuperscript = props.isSuperscript,
                isSubscript = props.isSubscript,
                textColorHex = props.textColorHex,
                highlightHex = props.highlightHex,
                fontSizeSp = props.fontSizeSp,
                fontFamily = props.fontFamily,
            )
        )
        return ParsedRunResult(runList, pbBefore, pbAfter, images)
    }

    private fun buildParagraphFromRuns(
        runs: List<DocRun>,
        heading: Int,
        align: ParagraphAlignment,
        isBullet: Boolean,
        isNumbered: Boolean,
        indentLevel: Int,
        fallbackBold: Boolean,
        fallbackItalic: Boolean,
        fallbackUnderline: Boolean,
        fallbackStrike: Boolean,
        fallbackColor: String?,
        fallbackHighlight: String?,
        fallbackSize: Int?,
        fallbackFont: String?,
    ): DocParagraph {
        val mergedText = runs.joinToString("") { it.text }
        val nonBlankRuns = runs.filter { it.text.isNotEmpty() }
        val hasMixedFormatting = nonBlankRuns.size > 1 && nonBlankRuns.any { r ->
            val f = nonBlankRuns.first()
            r.isBold != f.isBold || r.isItalic != f.isItalic || r.isUnderline != f.isUnderline ||
                r.isStrikethrough != f.isStrikethrough || r.isSuperscript != f.isSuperscript ||
                r.isSubscript != f.isSubscript || r.textColorHex != f.textColorHex ||
                r.highlightHex != f.highlightHex || r.fontSizeSp != f.fontSizeSp
        }
        val primaryRun = nonBlankRuns.firstOrNull()
        val pBold = if (hasMixedFormatting) heading > 0 else (primaryRun?.isBold ?: fallbackBold) || heading > 0
        val pItalic = if (hasMixedFormatting) false else (primaryRun?.isItalic ?: fallbackItalic)
        val pUnderline = if (hasMixedFormatting) false else (primaryRun?.isUnderline ?: fallbackUnderline)
        val pStrike = if (hasMixedFormatting) false else (primaryRun?.isStrikethrough ?: fallbackStrike)
        val pColor = if (hasMixedFormatting) null else (primaryRun?.textColorHex ?: fallbackColor)
        val pHighlight = if (hasMixedFormatting) null else (primaryRun?.highlightHex ?: fallbackHighlight)
        val pSize = if (heading > 0) null else (primaryRun?.fontSizeSp ?: fallbackSize)
        val pFont = primaryRun?.fontFamily ?: fallbackFont

        return DocParagraph(
            text = mergedText,
            isBold = pBold,
            isItalic = pItalic,
            isUnderline = pUnderline,
            isStrikethrough = pStrike,
            isSuperscript = !hasMixedFormatting && (primaryRun?.isSuperscript == true),
            isSubscript = !hasMixedFormatting && (primaryRun?.isSubscript == true),
            isBullet = isBullet && !isNumbered,
            isNumbered = isNumbered,
            headingLevel = heading,
            alignment = align,
            textColorHex = pColor,
            highlightHex = pHighlight,
            fontSizeSp = pSize,
            fontFamily = pFont,
            runs = if (hasMixedFormatting) nonBlankRuns else emptyList(),
            indentLevel = indentLevel,
        )
    }

    private fun parseTable(parser: XmlPullParser): DocTable {
        val rows = mutableListOf<List<String>>()
        var headerColor = "0F2B46"
        var event = parser.next()

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "tr" -> {
                        val cells = mutableListOf<String>()
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            when (ev2) {
                                XmlPullParser.START_TAG -> when (t2) {
                                    "tc" -> {
                                        val cellLines = mutableListOf<String>()
                                        var ev3 = parser.next()
                                        while (ev3 != XmlPullParser.END_DOCUMENT) {
                                            val t3 = localName(parser.name)
                                            when (ev3) {
                                                XmlPullParser.START_TAG -> when (t3) {
                                                    "shd" -> {
                                                        if (rows.isEmpty()) {
                                                            val fill = attr(parser, "fill")
                                                            if (!fill.isNullOrBlank() && fill.length == 6 &&
                                                                !fill.equals("auto", true) && !fill.equals("FFFFFF", true)
                                                            ) {
                                                                headerColor = fill.uppercase()
                                                            }
                                                        }
                                                    }
                                                    "p" -> {
                                                        val paras = parseParagraph(parser)
                                                        val text = paras.joinToString(" ") { it.effectiveText().trim() }
                                                        if (text.isNotEmpty()) cellLines.add(text)
                                                    }
                                                }
                                                XmlPullParser.END_TAG -> if (t3 == "tc") break
                                            }
                                            ev3 = parser.next()
                                        }
                                        if (cells.size < MAX_TABLE_COLS) {
                                            cells.add(cellLines.joinToString("\n").take(32_768))
                                        }
                                    }
                                }
                                XmlPullParser.END_TAG -> if (t2 == "tr") break
                            }
                            ev2 = parser.next()
                        }
                        if (cells.isNotEmpty() && rows.size < MAX_TABLE_ROWS) rows.add(cells)
                    }
                }
                XmlPullParser.END_TAG -> if (tag == "tbl") break
            }
            event = parser.next()
        }
        return DocTable(rows = rows, headerColorHex = headerColor, hasHeaderRow = rows.size > 1)
    }

    private fun mimeFromFileName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    private fun extensionForImage(img: DocImage): String = when (img.mimeType.lowercase()) {
        "image/png" -> "png"
        "image/gif" -> "gif"
        "image/bmp" -> "bmp"
        "image/webp" -> "webp"
        else -> "jpeg"
    }

    private fun contentTypeForExtension(ext: String): String = when (ext) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    /**
     * Reads `word/_rels/document.xml.rels` and loads every embedded image part into memory
     * (capped at 8 MB per picture / 32 MB per document with [MAX_IMAGE_BYTES] and
     * [MAX_TOTAL_IMAGE_BYTES] so a hostile archive cannot exhaust RAM).
     */
    private fun readImageRels(zip: ZipFile, onProgress: ((String) -> Unit)? = null): Map<String, DocImage> {
        val relsEntry = zip.getEntry("word/_rels/document.xml.rels") ?: return emptyMap()
        val result = LinkedHashMap<String, DocImage>()
        var totalBytes = 0L
        var announced = false
        try {
            zip.getInputStream(relsEntry).use { stream ->
                val parser = createParser(stream)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && localName(parser.name) == "Relationship") {
                        val type = attr(parser, "Type").orEmpty()
                        val targetMode = attr(parser, "TargetMode").orEmpty()
                        val target = attr(parser, "Target").orEmpty()
                        val id = attr(parser, "Id").orEmpty()
                        if (id.isNotEmpty() && type.endsWith("/image") &&
                            !targetMode.equals("External", ignoreCase = true) && target.isNotBlank()
                        ) {
                            val normalized = resolveRelsTarget(target)
                            val media = normalized?.let { zip.getEntry(it) }
                            if (media != null && totalBytes < MAX_TOTAL_IMAGE_BYTES && result.size < MAX_IMAGES_PER_DOC) {
                                if (!announced) {
                                    announced = true
                                    onProgress?.invoke("Şəkillər oxunur…")
                                }
                                val bytes = readBounded(zip, media, minOf(MAX_IMAGE_BYTES, MAX_TOTAL_IMAGE_BYTES - totalBytes))
                                if (bytes.isNotEmpty()) {
                                    totalBytes += bytes.size
                                    result[id] = DocImage(
                                        bytes = bytes,
                                        widthPx = 480,
                                        heightPx = 320,
                                        mimeType = mimeFromFileName(normalized.orEmpty()),
                                        name = normalized.orEmpty().substringAfterLast('/'),
                                    )
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        } catch (_: Throwable) {
            // Corrupt relationships must never break opening the text of the document.
        }
        return result
    }

    /**
     * Resolves a relationship target (relative to `word/`) into a ZIP entry name.
     * Handles leading `/word/...`, `media/...`, and `../media/...` forms, and rejects
     * anything that escapes the package root.
     */
    private fun resolveRelsTarget(target: String): String? {
        val cleaned = target.replace('\\', '/').trim()
        if (cleaned.isEmpty() || cleaned.startsWith("http:", true) || cleaned.startsWith("https:", true)) {
            return null
        }
        val raw = if (cleaned.startsWith("/")) cleaned.trimStart('/') else "word/$cleaned"
        val parts = ArrayDeque<String>()
        for (segment in raw.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeLast() else return null
                else -> parts.addLast(segment)
            }
        }
        return parts.joinToString("/").takeIf { it.isNotEmpty() }
    }

    /** Reads at most [limit] bytes from [entry] so a zip bomb cannot exhaust memory. */
    private fun readBounded(zip: ZipFile, entry: ZipEntry, limit: Long): ByteArray {
        if (limit <= 0) return ByteArray(0)
        return zip.getInputStream(entry).use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > limit) return ByteArray(0)
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    private fun readSimplePartText(zip: ZipFile, entryName: String): String {
        val entry = zip.getEntry(entryName) ?: return ""
        return runCatching {
            zip.getInputStream(entry).use { stream ->
                val parser = createParser(stream)
                val sb = StringBuilder()
                var inText = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> if (localName(parser.name) == "t") inText = true
                        XmlPullParser.TEXT -> if (inText && sb.length < MAX_HEADER_FOOTER_CHARS) {
                            sb.append(parser.text.orEmpty().take(MAX_HEADER_FOOTER_CHARS - sb.length))
                        }
                        XmlPullParser.END_TAG -> if (localName(parser.name) == "t") inText = false
                    }
                    event = parser.next()
                }
                sb.toString().trim()
            }
        }.getOrDefault("")
    }

    private fun mapWordSymbolChar(code: Int): Char = when (code and 0xFF) {
        0xB1 -> '±'
        0xD7 -> '×'
        0xB8 -> '÷'
        0xA3 -> '≤'
        0xB3 -> '≥'
        0xB9 -> '≠'
        0xBB -> '≈'
        0xA5 -> '∞'
        0xD6 -> '√'
        0xE5 -> '∑'
        0xF2 -> '∫'
        0x70 -> 'π'
        0x61 -> 'α'
        0x62 -> 'β'
        0x67 -> 'γ'
        0x64 -> 'δ'
        0x44 -> 'Δ'
        0x71 -> 'θ'
        0x6C -> 'λ'
        0x73 -> 'σ'
        0x57 -> 'Ω'
        0xAE -> '→'
        0xAC -> '←'
        0xAB -> '↔'
        0xDE -> '⇒'
        else -> code.toChar()
    }

    fun write(file: File, content: DocxContent) {
        file.parentFile?.mkdirs()

        // Register each distinct picture once. rId1..rId2 are styles/numbering, rId3/rId4 are
        // reserved for header/footer, so image relationships start at rId5.
        val imageRegistry = mutableListOf<DocImage>()
        val imageIds = java.util.IdentityHashMap<DocImage, Int>()
        fun registerImage(img: DocImage): Int {
            imageIds[img]?.let { return it }
            imageRegistry.add(img)
            val idx = imageRegistry.size
            imageIds[img] = idx
            return idx
        }
        var nextDrawingId = 100

        val bodyXml = buildString {
            for (p in content.paragraphs) {
                when {
                    p.isPageBreak -> {
                        append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                    }
                    p.image != null -> {
                        val img = p.image!!
                        val idx = registerImage(img)
                        nextDrawingId++
                        append(serializeImageParagraph(p, img, "rId${4 + idx}", idx, nextDrawingId))
                    }
                    p.table != null -> {
                        append(serializeTable(p.table))
                    }
                    p.mathNode != null -> {
                        append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr>")
                        append("<m:oMathPara><m:oMath>")
                        append(p.mathNode.toOmmlXml())
                        append("</m:oMath></m:oMathPara></w:p>")
                    }
                    else -> {
                        append(serializeParagraph(p))
                    }
                }
            }
        }

        val pgW = if (content.pageSize == PageSizePreset.LETTER) 12240 else 11906
        val pgH = if (content.pageSize == PageSizePreset.LETTER) 15840 else 16838
        val headerRef = if (content.headerText.isNotBlank()) "<w:headerReference w:type=\"default\" r:id=\"rId3\"/>" else ""
        val footerRef = if (content.footerText.isNotBlank()) "<w:footerReference w:type=\"default\" r:id=\"rId4\"/>" else ""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
            xmlns:m="http://schemas.openxmlformats.org/officeDocument/2006/math"
            xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
            xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr>
      $headerRef
      $footerRef
      <w:pgSz w:w="$pgW" w:h="$pgH"/>
      <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val contentTypesXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
  <Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>""")
            if (content.headerText.isNotBlank()) {
                append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
            }
            if (content.footerText.isNotBlank()) {
                append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
            }
            imageRegistry.map { extensionForImage(it) }.distinct().forEach { ext ->
                append("""<Default Extension="$ext" ContentType="${contentTypeForExtension(ext)}"/>""")
            }
            append("</Types>")
        }

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRelsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>""")
            if (content.headerText.isNotBlank()) {
                append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
            }
            if (content.footerText.isNotBlank()) {
                append("""<Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            }
            imageRegistry.forEachIndexed { i, img ->
                val ext = extensionForImage(img)
                append("""<Relationship Id="rId${5 + i}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image${i + 1}.$ext"/>""")
            }
            append("</Relationships>")
        }

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:rPr><w:b/><w:sz w:val="34"/><w:szCs w:val="34"/><w:color w:val="0F2B46"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/>
    <w:rPr><w:b/><w:sz w:val="26"/><w:szCs w:val="26"/><w:color w:val="1E293B"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading3">
    <w:name w:val="heading 3"/>
    <w:rPr><w:b/><w:sz w:val="24"/><w:szCs w:val="24"/><w:color w:val="334155"/></w:rPr>
  </w:style>
</w:styles>"""

        val numberingXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:abstractNum w:abstractNumId="0">
    <w:lvl w:ilvl="0">
      <w:start w:val="1"/>
      <w:numFmt w:val="bullet"/>
      <w:lvlText w:val="•"/>
      <w:lvlJc w:val="left"/>
      <w:pPr><w:ind w:left="540" w:hanging="260"/></w:pPr>
    </w:lvl>
  </w:abstractNum>
  <w:abstractNum w:abstractNumId="1">
    <w:lvl w:ilvl="0">
      <w:start w:val="1"/>
      <w:numFmt w:val="decimal"/>
      <w:lvlText w:val="%1."/>
      <w:lvlJc w:val="left"/>
      <w:pPr><w:ind w:left="540" w:hanging="300"/></w:pPr>
    </w:lvl>
  </w:abstractNum>
  <w:num w:numId="1"><w:abstractNumId w:abstractNumId="0"/></w:num>
  <w:num w:numId="2"><w:abstractNumId w:abstractNumId="1"/></w:num>
</w:numbering>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypesXml)
            put("_rels/.rels", rootRelsXml)
            put("word/_rels/document.xml.rels", docRelsXml)
            put("word/document.xml", documentXml)
            put("word/styles.xml", stylesXml)
            put("word/numbering.xml", numberingXml)
            if (content.headerText.isNotBlank()) {
                put(
                    "word/header1.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:p><w:r><w:t xml:space="preserve">${xmlEscape(content.headerText)}</w:t></w:r></w:p></w:hdr>"""
                )
            }
            if (content.footerText.isNotBlank()) {
                put(
                    "word/footer1.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:p><w:r><w:t xml:space="preserve">${xmlEscape(content.footerText)}</w:t></w:r></w:p></w:ftr>"""
                )
            }
            imageRegistry.forEachIndexed { i, img ->
                val entry = ZipEntry("word/media/image${i + 1}.${extensionForImage(img)}")
                zip.putNextEntry(entry)
                zip.write(img.bytes)
                zip.closeEntry()
            }
        }
    }

    /**
     * Serializes one picture paragraph as DrawingML `<w:drawing><wp:inline>` with the real
     * relationship id of its picture part under `word/media/`. Oversized pictures are scaled down to the
     * printable text width while keeping their aspect ratio.
     */
    private fun serializeImageParagraph(
        p: DocParagraph,
        img: DocImage,
        relId: String,
        imageIdx: Int,
        drawingId: Int,
    ): String {
        var cx = img.safeWidthPx.toLong() * EMU_PER_PX
        var cy = img.safeHeightPx.toLong() * EMU_PER_PX
        if (cx > MAX_IMAGE_WIDTH_EMU) {
            val ratio = MAX_IMAGE_WIDTH_EMU.toDouble() / cx.toDouble()
            cx = MAX_IMAGE_WIDTH_EMU
            cy = (cy * ratio).toLong().coerceAtLeast(EMU_PER_PX)
        }
        val jc = when (p.alignment) {
            ParagraphAlignment.CENTER -> "<w:jc w:val=\"center\"/>"
            ParagraphAlignment.RIGHT -> "<w:jc w:val=\"right\"/>"
            else -> ""
        }
        val pPr = if (jc.isNotEmpty()) "<w:pPr>$jc</w:pPr>" else ""
        val picName = xmlEscape(img.name.ifBlank { "image$imageIdx" })
        return buildString {
            append("<w:p>$pPr<w:r><w:drawing>")
            append("<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">")
            append("<wp:extent cx=\"$cx\" cy=\"$cy\"/>")
            append("<wp:effectExtent l=\"0\" t=\"0\" r=\"0\" b=\"0\"/>")
            append("<wp:docPr id=\"$drawingId\" name=\"Picture $imageIdx\"/>")
            append("<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>")
            append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
            append("<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
            append("<pic:nvPicPr><pic:cNvPr id=\"0\" name=\"$picName\"/><pic:cNvPicPr/></pic:nvPicPr>")
            append("<pic:blipFill><a:blip r:embed=\"$relId\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>")
            append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm>")
            append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>")
            append("</pic:pic></a:graphicData></a:graphic>")
            append("</wp:inline></w:drawing></w:r></w:p>")
        }
    }

    private fun serializeParagraph(p: DocParagraph): String = buildString {
        val styleTag = when (p.headingLevel) {
            1 -> "<w:pStyle w:val=\"Heading1\"/>"
            2 -> "<w:pStyle w:val=\"Heading2\"/>"
            3 -> "<w:pStyle w:val=\"Heading3\"/>"
            else -> ""
        }
        val alignTag = when (p.alignment) {
            ParagraphAlignment.CENTER -> "<w:jc w:val=\"center\"/>"
            ParagraphAlignment.RIGHT -> "<w:jc w:val=\"right\"/>"
            ParagraphAlignment.JUSTIFY -> "<w:jc w:val=\"both\"/>"
            ParagraphAlignment.LEFT -> ""
        }
        val numTag = when {
            p.isNumbered -> "<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"2\"/></w:numPr>"
            p.isBullet -> "<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"1\"/></w:numPr>"
            else -> ""
        }
        val indTag = if (p.indentLevel > 0) "<w:ind w:left=\"${p.indentLevel * 540}\"/>" else ""
        val pPr = if (styleTag.isNotEmpty() || alignTag.isNotEmpty() || numTag.isNotEmpty() || indTag.isNotEmpty()) {
            "<w:pPr>$styleTag$numTag$indTag$alignTag</w:pPr>"
        } else ""

        append("<w:p>$pPr")
        if (p.runs.isNotEmpty()) {
            for (r in p.runs) {
                append(serializeRun(r, p.headingLevel))
            }
        } else {
            append(
                serializeRun(
                    DocRun(
                        text = p.text,
                        isBold = p.isBold || p.headingLevel > 0,
                        isItalic = p.isItalic,
                        isUnderline = p.isUnderline,
                        isStrikethrough = p.isStrikethrough,
                        isSuperscript = p.isSuperscript,
                        isSubscript = p.isSubscript,
                        textColorHex = p.textColorHex,
                        highlightHex = p.highlightHex,
                        fontSizeSp = p.fontSizeSp,
                        fontFamily = p.fontFamily,
                    ),
                    headingLevel = p.headingLevel,
                )
            )
        }
        append("</w:p>")
    }

    private fun serializeRun(r: DocRun, headingLevel: Int = 0): String = buildString {
        val size = when {
            headingLevel == 1 -> 34
            headingLevel == 2 -> 26
            headingLevel == 3 -> 24
            r.fontSizeSp != null -> (r.fontSizeSp * 2).coerceIn(14, 72)
            else -> 22
        }
        val fontName = when (r.fontFamily) {
            "Serif" -> "Times New Roman"
            "Mono" -> "Courier New"
            "Math" -> "Cambria Math"
            else -> "Calibri"
        }
        append("<w:r><w:rPr>")
        append("<w:rFonts w:ascii=\"$fontName\" w:hAnsi=\"$fontName\" w:cs=\"$fontName\"/>")
        if (r.isBold || headingLevel > 0) append("<w:b/>")
        if (r.isItalic) append("<w:i/>")
        if (r.isUnderline) append("<w:u w:val=\"single\"/>")
        if (r.isStrikethrough) append("<w:strike/>")
        if (r.isSuperscript) append("<w:vertAlign w:val=\"superscript\"/>")
        else if (r.isSubscript) append("<w:vertAlign w:val=\"subscript\"/>")
        if (!r.textColorHex.isNullOrBlank()) {
            append("<w:color w:val=\"${r.textColorHex.removePrefix("#")}\"/>")
        }
        if (!r.highlightHex.isNullOrBlank()) {
            append("<w:highlight w:val=\"${hexToWordHighlight(r.highlightHex)}\"/>")
        }
        append("<w:sz w:val=\"$size\"/><w:szCs w:val=\"$size\"/>")
        append("</w:rPr>")
        val lines = r.text.split('\n')
        lines.forEachIndexed { idx, line ->
            if (idx > 0) append("<w:br/>")
            append("<w:t xml:space=\"preserve\">${xmlEscape(line)}</w:t>")
        }
        append("</w:r>")
    }

    private fun serializeTable(table: DocTable): String = buildString {
        append("<w:tbl><w:tblPr><w:tblBorders>")
        val borderColor = if (table.bordersVisible) "CBD5E1" else "FFFFFF"
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { side ->
            append("<w:$side w:val=\"single\" w:sz=\"4\" w:color=\"$borderColor\"/>")
        }
        append("</w:tblBorders></w:tblPr>")
        table.rows.forEachIndexed { rIdx, row ->
            append("<w:tr>")
            val isHdr = rIdx == 0 && table.hasHeaderRow
            row.forEach { cell ->
                val shd = if (isHdr) "<w:tcPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"${table.headerColorHex.removePrefix("#")}\"/></w:tcPr>" else ""
                val rPr = if (isHdr) "<w:rPr><w:b/><w:color w:val=\"FFFFFF\"/></w:rPr>" else ""
                append("<w:tc>$shd<w:p><w:r>$rPr<w:t xml:space=\"preserve\">${xmlEscape(cell)}</w:t></w:r></w:p></w:tc>")
            }
            append("</w:tr>")
        }
        append("</w:tbl>")
    }

    private fun hexToWordHighlight(hex: String): String = when (hex.uppercase().removePrefix("#")) {
        "FEF08A" -> "yellow"
        "BBF7D0" -> "green"
        "BFDBFE" -> "cyan"
        "FECACA" -> "magenta"
        else -> "yellow"
    }

    private fun wordHighlightToHex(name: String): String = when (name.lowercase()) {
        "yellow" -> "FEF08A"
        "green" -> "BBF7D0"
        "cyan" -> "BFDBFE"
        "magenta", "red", "pink" -> "FECACA"
        else -> "FEF08A"
    }
}

object TxtEngine {
    private const val MAX_TXT_BYTES = 2_000_000
    private const val MAX_TXT_LINES = 20_000

    fun read(file: File, onProgress: ((String) -> Unit)? = null): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        onProgress?.invoke("Mətn faylı oxunur…")
        val text = runCatching {
            val length = minOf(file.length().coerceAtLeast(0L), MAX_TXT_BYTES.toLong()).toInt()
            val bytes = ByteArray(length)
            FileInputStream(file).use { input ->
                var offset = 0
                while (offset < length) {
                    val read = input.read(bytes, offset, length - offset)
                    if (read <= 0) break
                    offset += read
                }
                val actual = if (offset == length) bytes else bytes.copyOf(offset)
                String(actual, Charsets.UTF_8).removePrefix("\uFEFF")
            }
        }.getOrDefault("")
        val lines = text.lineSequence().take(MAX_TXT_LINES).map { it.trimEnd('\r') }.toList().ifEmpty { listOf("") }
        return DocxContent(lines.map { DocParagraph(text = it) })
    }

    fun write(file: File, content: DocxContent) {
        file.parentFile?.mkdirs()
        file.writeText(content.toPlainText(), Charsets.UTF_8)
    }
}
