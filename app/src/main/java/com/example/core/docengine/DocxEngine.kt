package com.example.core.docengine

import android.util.Xml
import com.example.core.model.xmlEscape
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Lightweight pure-Kotlin OOXML (.docx) reader and writer supporting headings, bold, italic,
 * underline, strikethrough, bullet & numbered lists, justify alignment, text color, highlight,
 * font family, and font size.
 */
object DocxEngine {

    fun read(file: File): DocxContent {
        val paragraphs = mutableListOf<DocParagraph>()
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))

        try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("word/document.xml")
                    ?: return DocxContent(listOf(DocParagraph(text = "")))
                zip.getInputStream(entry).use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, "UTF-8")

                    var eventType = parser.eventType
                    var inParagraph = false
                    var inText = false
                    var inRunProps = false
                    var currentText = StringBuilder()
                    var currentBold = false
                    var currentItalic = false
                    var currentUnderline = false
                    var currentStrike = false
                    var currentBullet = false
                    var currentNumbered = false
                    var currentHeading = 0
                    var currentAlign = ParagraphAlignment.LEFT
                    var currentColor: String? = null
                    var currentHighlight: String? = null
                    var currentFontSize: Int? = null
                    var currentFontFamily: String? = null

                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.substringAfter(':') ?: ""
                        when (eventType) {
                            XmlPullParser.START_TAG -> when (name) {
                                "p" -> {
                                    inParagraph = true
                                    currentText = StringBuilder()
                                    currentBold = false
                                    currentItalic = false
                                    currentUnderline = false
                                    currentStrike = false
                                    currentBullet = false
                                    currentNumbered = false
                                    currentHeading = 0
                                    currentAlign = ParagraphAlignment.LEFT
                                    currentColor = null
                                    currentHighlight = null
                                    currentFontSize = null
                                    currentFontFamily = null
                                }
                                "rPr" -> inRunProps = true
                                "b" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (v != "0" && v != "false") currentBold = true
                                }
                                "i" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (v != "0" && v != "false") currentItalic = true
                                }
                                "u" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (v != "none" && v != "0" && v != "false") currentUnderline = true
                                }
                                "strike" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (v != "0" && v != "false") currentStrike = true
                                }
                                "rFonts" -> if (inRunProps) {
                                    val ascii = parser.getAttributeValue(null, "w:ascii").orEmpty().lowercase()
                                    currentFontFamily = when {
                                        ascii.contains("times") || ascii.contains("georgia") || ascii.contains("serif") -> "Serif"
                                        ascii.contains("courier") || ascii.contains("consolas") || ascii.contains("mono") -> "Mono"
                                        else -> null
                                    }
                                }
                                "color" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (!v.isNullOrBlank() && v.length == 6 && !v.equals("auto", true)) {
                                        currentColor = v.uppercase()
                                    }
                                }
                                "highlight" -> if (inRunProps) {
                                    val v = parser.getAttributeValue(null, "w:val")
                                    if (!v.isNullOrBlank()) {
                                        currentHighlight = wordHighlightToHex(v)
                                    }
                                }
                                "sz" -> if (inRunProps) {
                                    val halfPts = parser.getAttributeValue(null, "w:val")?.toIntOrNull()
                                    if (halfPts != null && halfPts in 16..72) {
                                        currentFontSize = (halfPts / 2)
                                    }
                                }
                                "numId" -> if (inParagraph) {
                                    val id = parser.getAttributeValue(null, "w:val")
                                    if (id == "2") {
                                        currentNumbered = true
                                        currentBullet = false
                                    } else if (id != "0") {
                                        currentBullet = true
                                    }
                                }
                                "numPr" -> if (inParagraph && !currentNumbered) currentBullet = true
                                "pStyle" -> if (inParagraph) {
                                    val style = parser.getAttributeValue(null, "w:val").orEmpty().lowercase()
                                    when {
                                        style.contains("heading1") || style == "title" || style == "h1" -> currentHeading = 1
                                        style.contains("heading2") || style == "subtitle" || style == "h2" -> currentHeading = 2
                                    }
                                }
                                "jc" -> if (inParagraph) {
                                    val v = parser.getAttributeValue(null, "w:val").orEmpty().lowercase()
                                    currentAlign = when (v) {
                                        "center" -> ParagraphAlignment.CENTER
                                        "right", "end" -> ParagraphAlignment.RIGHT
                                        "both", "justify" -> ParagraphAlignment.JUSTIFY
                                        else -> ParagraphAlignment.LEFT
                                    }
                                }
                                "t" -> if (inParagraph) inText = true
                                "br" -> if (inParagraph) currentText.append('\n')
                                "tab" -> if (inParagraph) currentText.append("    ")
                            }

                            XmlPullParser.TEXT -> {
                                if (inText) currentText.append(parser.text.orEmpty())
                            }

                            XmlPullParser.END_TAG -> when (name) {
                                "t" -> inText = false
                                "rPr" -> inRunProps = false
                                "p" -> {
                                    if (inParagraph) {
                                        paragraphs.add(
                                            DocParagraph(
                                                text = currentText.toString(),
                                                isBold = currentBold || currentHeading > 0,
                                                isItalic = currentItalic,
                                                isUnderline = currentUnderline,
                                                isStrikethrough = currentStrike,
                                                isBullet = currentBullet && !currentNumbered,
                                                isNumbered = currentNumbered,
                                                headingLevel = currentHeading,
                                                alignment = currentAlign,
                                                textColorHex = currentColor,
                                                highlightHex = currentHighlight,
                                                fontSizeSp = if (currentHeading == 0) currentFontSize else null,
                                                fontFamily = currentFontFamily,
                                            ),
                                        )
                                        inParagraph = false
                                    }
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                }
            }
        } catch (_: Throwable) {
            val fallback = runCatching {
                if (file.length() <= 1_000_000L) {
                    FileInputStream(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else ""
            }.getOrDefault("")
            if (fallback.isNotBlank()) {
                return DocxContent(fallback.lines().take(500).map { DocParagraph(text = it) })
            }
        }

        return DocxContent(
            if (paragraphs.isEmpty()) listOf(DocParagraph(text = "")) else paragraphs,
        )
    }

    fun write(file: File, content: DocxContent) {
        file.parentFile?.mkdirs()
        val bodyXml = buildString {
            for (p in content.paragraphs) {
                val styleTag = when (p.headingLevel) {
                    1 -> "<w:pStyle w:val=\"Heading1\"/>"
                    2 -> "<w:pStyle w:val=\"Heading2\"/>"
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
                val pPr = if (styleTag.isNotEmpty() || alignTag.isNotEmpty() || numTag.isNotEmpty()) {
                    "<w:pPr>$styleTag$numTag$alignTag</w:pPr>"
                } else ""

                val rPr = buildString {
                    val size = when {
                        p.headingLevel == 1 -> 34
                        p.headingLevel == 2 -> 26
                        p.fontSizeSp != null -> (p.fontSizeSp * 2).coerceIn(18, 56)
                        else -> 22
                    }
                    val fontName = when (p.fontFamily) {
                        "Serif" -> "Times New Roman"
                        "Mono" -> "Courier New"
                        else -> "Calibri"
                    }
                    append("<w:rPr>")
                    append("<w:rFonts w:ascii=\"$fontName\" w:hAnsi=\"$fontName\" w:cs=\"$fontName\"/>")
                    if (p.isBold || p.headingLevel > 0) append("<w:b/>")
                    if (p.isItalic) append("<w:i/>")
                    if (p.isUnderline) append("<w:u w:val=\"single\"/>")
                    if (p.isStrikethrough) append("<w:strike/>")
                    if (!p.textColorHex.isNullOrBlank()) {
                        append("<w:color w:val=\"${p.textColorHex.removePrefix("#")}\"/>")
                    }
                    if (!p.highlightHex.isNullOrBlank()) {
                        append("<w:highlight w:val=\"${hexToWordHighlight(p.highlightHex)}\"/>")
                    }
                    append("<w:sz w:val=\"$size\"/><w:szCs w:val=\"$size\"/>")
                    append("</w:rPr>")
                }

                val lines = p.text.split('\n')
                append("<w:p>$pPr<w:r>$rPr")
                lines.forEachIndexed { idx, line ->
                    if (idx > 0) append("<w:br/>")
                    append("<w:t xml:space=\"preserve\">${xmlEscape(line)}</w:t>")
                }
                append("</w:r></w:p>")
            }
        }

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
  <Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:rPr><w:b/><w:sz w:val="34"/><w:szCs w:val="34"/><w:color w:val="0F172A"/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/>
    <w:rPr><w:b/><w:sz w:val="26"/><w:szCs w:val="26"/><w:color w:val="1E293B"/></w:rPr>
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
        }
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
    fun read(file: File): DocxContent {
        if (!file.exists()) return DocxContent(listOf(DocParagraph(text = "")))
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        val lines = text.split('\n').ifEmpty { listOf("") }
        return DocxContent(lines.map { DocParagraph(text = it) })
    }

    fun write(file: File, content: DocxContent) {
        file.parentFile?.mkdirs()
        file.writeText(content.toPlainText(), Charsets.UTF_8)
    }
}
