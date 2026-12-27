package com.example.core.docengine

import android.content.Context
import com.example.R
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class PdfTextBlock(
    val id: Int,
    val pageIndex: Int,
    val text: String,
    /** Normalized 0..1 coordinates from TOP-LEFT of page (matching Android Compose display). */
    val xFrac: Float,
    val yFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val fontSizePt: Float,
)

data class PdfTextEdit(
    val originalBlock: PdfTextBlock?, // null when adding brand-new text box
    val pageIndex: Int,
    val newText: String,
    val xFrac: Float,
    val yFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val fontSizePt: Float = 12f,
    val colorRgb: Triple<Int, Int, Int> = Triple(15, 43, 70),
    val deleteOnly: Boolean = false,
)

/**
 * Real direct PDF text extraction & vector text editing engine powered by pdfbox-android.
 * Preserves existing page vector content, embeds bundled Noto Sans TTF for full Azerbaijani
 * & Unicode symbol coverage, and supports editing/replacing/deleting text lines, adding
 * new text boxes, rotating pages, and deleting pages.
 */
object PdfTextEditEngine {

    private fun ensureInit(context: Context?) {
        if (context != null) {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
        }
    }

    /**
     * Extracts text lines with exact bounding boxes on a single PDF page.
     * Coordinates are returned normalized (0..1) from top-left for accurate overlay alignment.
     */
    fun extractTextBlocks(
        context: Context?,
        pdfFile: File,
        pageIndex: Int,
    ): List<PdfTextBlock> {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return emptyList()
        ensureInit(context)
        return try {
            PDDocument.load(pdfFile).use { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return emptyList()
                val page = doc.getPage(pageIndex)
                val box: PDRectangle = page.cropBox ?: page.mediaBox ?: PDRectangle.A4
                val pageW = box.width.coerceAtLeast(1f)
                val pageH = box.height.coerceAtLeast(1f)

                val positions = mutableListOf<TextPosition>()
                val stripper = object : PDFTextStripper() {
                    override fun processTextPosition(text: TextPosition) {
                        if (text.unicode.isNotEmpty()) {
                            positions.add(text)
                        }
                        super.processTextPosition(text)
                    }
                }
                stripper.sortByPosition = true
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(doc)

                groupPositionsIntoLines(positions, pageIndex, pageW, pageH)
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun groupPositionsIntoLines(
        positions: List<TextPosition>,
        pageIndex: Int,
        pageW: Float,
        pageH: Float,
    ): List<PdfTextBlock> {
        if (positions.isEmpty()) return emptyList()

        // Sort top-to-bottom then left-to-right
        val sorted = positions.sortedWith(compareBy({ it.yDirAdj }, { it.xDirAdj }))
        val lines = mutableListOf<MutableList<TextPosition>>()

        for (tp in sorted) {
            val existing = lines.lastOrNull()
            if (existing == null) {
                lines.add(mutableListOf(tp))
            } else {
                val refY = existing.first().yDirAdj
                val tol = max(existing.first().heightDir, tp.heightDir).coerceAtLeast(6f) * 0.6f
                if (abs(tp.yDirAdj - refY) <= tol) {
                    existing.add(tp)
                } else {
                    lines.add(mutableListOf(tp))
                }
            }
        }

        val blocks = mutableListOf<PdfTextBlock>()
        var idCounter = 1
        for (line in lines) {
            val ordered = line.sortedBy { it.xDirAdj }
            val sb = StringBuilder()
            var prevEndX = ordered.first().xDirAdj
            for (tp in ordered) {
                val gap = tp.xDirAdj - prevEndX
                val avgCharW = tp.widthDirAdj.coerceAtLeast(3f)
                if (gap > avgCharW * 0.45f && sb.isNotEmpty() && sb.last() != ' ' && tp.unicode != " ") {
                    sb.append(' ')
                }
                sb.append(tp.unicode)
                prevEndX = max(prevEndX, tp.xDirAdj + tp.widthDirAdj)
            }
            val lineText = sb.toString().trim()
            if (lineText.isEmpty()) continue

            val minX = ordered.minOf { it.xDirAdj }
            val maxX = ordered.maxOf { it.xDirAdj + it.widthDirAdj }
            val maxBaseline = ordered.maxOf { it.yDirAdj }
            val maxH = ordered.maxOf { it.heightDir.coerceAtLeast(it.fontSizeInPt * 0.85f) }.coerceAtLeast(8f)
            val fontSize = ordered.map { it.fontSizeInPt.coerceIn(6f, 48f) }.average().toFloat()
            val topY = (maxBaseline - maxH * 1.05f).coerceAtLeast(0f)
            val rectH = (maxH * 1.40f).coerceAtLeast(fontSize * 1.15f)

            blocks.add(
                PdfTextBlock(
                    id = idCounter++,
                    pageIndex = pageIndex,
                    text = lineText,
                    xFrac = (minX / pageW).coerceIn(0f, 0.98f),
                    yFrac = (topY / pageH).coerceIn(0f, 0.98f),
                    widthFrac = ((maxX - minX) / pageW).coerceIn(0.03f, 0.98f),
                    heightFrac = (rectH / pageH).coerceIn(0.014f, 0.35f),
                    fontSizePt = fontSize,
                )
            )
        }
        return blocks
    }

    /**
     * Applies direct edits (replace, delete, or add new text boxes) onto the PDF document
     * preserving existing vector content and writing searchable Unicode vector text.
     */
    fun applyTextEdits(
        context: Context?,
        sourcePdf: File,
        outputPdf: File,
        edits: List<PdfTextEdit>,
    ): Boolean {
        if (!sourcePdf.exists() || sourcePdf.length() == 0L || edits.isEmpty()) return false
        ensureInit(context)
        return try {
            outputPdf.parentFile?.mkdirs()
            PDDocument.load(sourcePdf).use { doc ->
                val unicodeFont: PDFont = loadUnicodeFont(context, doc)
                val byPage = edits.groupBy { it.pageIndex }

                for ((pageIdx, pageEdits) in byPage) {
                    if (pageIdx !in 0 until doc.numberOfPages) continue
                    val page = doc.getPage(pageIdx)
                    val box = page.cropBox ?: page.mediaBox ?: PDRectangle.A4
                    val originX = box.lowerLeftX
                    val originY = box.lowerLeftY
                    val pageW = box.width.coerceAtLeast(1f)
                    val pageH = box.height.coerceAtLeast(1f)

                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true,
                    ).use { cs ->
                        for (edit in pageEdits) {
                            // Step 1: Whiteout original text bounding box with slight padding
                            val orig = edit.originalBlock
                            if (orig != null) {
                                val padX = 2.5f
                                val padY = 2.0f
                                val x = originX + orig.xFrac * pageW - padX
                                val h = orig.heightFrac * pageH + padY * 2f
                                val y = originY + pageH - (orig.yFrac + orig.heightFrac) * pageH - padY
                                val w = orig.widthFrac * pageW + padX * 2f
                                cs.setNonStrokingColor(255, 255, 255)
                                cs.addRect(x, y, w, h)
                                cs.fill()
                            }

                            // Step 2: Draw updated replacement text (or new text box)
                            if (!edit.deleteOnly && edit.newText.isNotEmpty()) {
                                val fontSize = edit.fontSizePt.coerceIn(6f, 44f)
                                val lines = edit.newText.split('\n')
                                val drawX = originX + edit.xFrac * pageW
                                val startTopY = originY + pageH - edit.yFrac * pageH
                                val (r, g, b) = edit.colorRgb

                                cs.setNonStrokingColor(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
                                lines.forEachIndexed { lineIdx, rawLine ->
                                    val safeLine = sanitizeForFont(rawLine, unicodeFont)
                                    val baselineY = startTopY - fontSize * 0.92f - (lineIdx * fontSize * 1.28f)
                                    cs.beginText()
                                    cs.setFont(unicodeFont, fontSize)
                                    cs.newLineAtOffset(drawX, baselineY.coerceAtLeast(originY + 8f))
                                    cs.showText(safeLine)
                                    cs.endText()
                                }
                            }
                        }
                    }
                }
                doc.save(outputPdf)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Rotates a single page by deltaDegrees (90, -90, 180) without rasterizing.
     */
    fun rotatePage(context: Context?, sourcePdf: File, outputPdf: File, pageIndex: Int, deltaDegrees: Int): Boolean {
        if (!sourcePdf.exists() || sourcePdf.length() == 0L) return false
        ensureInit(context)
        return try {
            outputPdf.parentFile?.mkdirs()
            PDDocument.load(sourcePdf).use { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return false
                val page = doc.getPage(pageIndex)
                val next = ((page.rotation + deltaDegrees) % 360 + 360) % 360
                page.rotation = next
                doc.save(outputPdf)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Deletes a single page cleanly (only if the document has 2+ pages).
     */
    fun deletePage(context: Context?, sourcePdf: File, outputPdf: File, pageIndex: Int): Boolean {
        if (!sourcePdf.exists() || sourcePdf.length() == 0L) return false
        ensureInit(context)
        return try {
            outputPdf.parentFile?.mkdirs()
            PDDocument.load(sourcePdf).use { doc ->
                if (doc.numberOfPages <= 1 || pageIndex !in 0 until doc.numberOfPages) return false
                doc.removePage(pageIndex)
                doc.save(outputPdf)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Searches text across all pages and returns 0-based matching page indices + total match count.
     */
    fun searchText(context: Context?, pdfFile: File, query: String): Pair<List<Int>, Int> {
        val q = query.trim()
        if (q.isEmpty() || !pdfFile.exists() || pdfFile.length() == 0L) return emptyList<Int>() to 0
        ensureInit(context)
        return try {
            PDDocument.load(pdfFile).use { doc ->
                val stripper = PDFTextStripper()
                val matchedPages = mutableListOf<Int>()
                var totalHits = 0
                for (i in 0 until doc.numberOfPages) {
                    stripper.startPage = i + 1
                    stripper.endPage = i + 1
                    val pageText = stripper.getText(doc)
                    var idx = pageText.indexOf(q, ignoreCase = true)
                    var count = 0
                    while (idx >= 0) {
                        count++
                        idx = pageText.indexOf(q, idx + q.length, ignoreCase = true)
                    }
                    if (count > 0) {
                        matchedPages.add(i)
                        totalHits += count
                    }
                }
                matchedPages to totalHits
            }
        } catch (_: Throwable) {
            emptyList<Int>() to 0
        }
    }

    private fun loadUnicodeFont(context: Context?, doc: PDDocument): PDFont {
        if (context != null) {
            try {
                context.resources.openRawResource(R.font.noto_sans).use { stream ->
                    return PDType0Font.load(doc, stream, false)
                }
            } catch (_: Throwable) {
                // fallback below
            }
        }
        return PDType1Font.HELVETICA
    }

    private fun sanitizeForFont(text: String, font: PDFont): String {
        if (font is PDType0Font) return text
        // Transliterate Azerbaijani letters cleanly if falling back to Type1 Helvetica
        val map = mapOf(
            'ə' to "e", 'Ə' to "E",
            'ğ' to "g", 'Ğ' to "G",
            'ş' to "s", 'Ş' to "S",
            'ç' to "c", 'Ç' to "C",
            'ı' to "i", 'İ' to "I",
            'ö' to "o", 'Ö' to "O",
            'ü' to "u", 'Ü' to "U",
            '₼' to "AZN",
        )
        val out = StringBuilder()
        for (ch in text) {
            val mapped = map[ch]
            if (mapped != null) out.append(mapped)
            else if (ch.code in 32..126) out.append(ch)
            else {
                try {
                    font.encode(ch.toString())
                    out.append(ch)
                } catch (_: IOException) {
                    out.append('?')
                } catch (_: IllegalArgumentException) {
                    out.append('?')
                }
            }
        }
        return out.toString()
    }
}
