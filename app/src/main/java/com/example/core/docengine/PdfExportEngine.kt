package com.example.core.docengine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

/**
 * Native Android PDF export engine with FREE customizable watermarks, DOCX colors/highlights/sizes,
 * optional XLSX embedded bar chart, and rich PPTX layout rendering.
 */
object PdfExportEngine {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val SLIDE_WIDTH = 842
    private const val SLIDE_HEIGHT = 474

    fun exportDocxToPdf(
        outputFile: File,
        title: String,
        content: DocxContent,
        watermark: WatermarkConfig = WatermarkConfig(),
    ): File {
        outputFile.parentFile?.mkdirs()
        val pdf = PdfDocument()
        val pageW = content.pageSize.widthPt
        val pageH = content.pageSize.heightPt
        val marginX = 48f
        val marginTop = if (content.headerText.isNotBlank()) 62f else 50f
        val marginBottom = 52f
        val usableWidth = (pageW - marginX * 2).toInt()
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas
        var y = marginTop

        fun drawHeaderAndRule() {
            canvas.drawRect(0f, 0f, pageW.toFloat(), 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00C897")
            })
            if (content.headerText.isNotBlank()) {
                canvas.drawText(content.headerText, marginX, 34f, footerPaint)
                canvas.drawLine(marginX, 42f, pageW - marginX, 42f, Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    strokeWidth = 0.7f
                })
            }
        }

        fun finishPage() {
            drawWatermark(canvas, pageW, pageH, watermark)
            if (content.footerText.isNotBlank()) {
                canvas.drawText(content.footerText, marginX, pageH - 22f, footerPaint)
            }
            drawPageNumber(canvas, pageW, pageH, pageNum, footerPaint)
            pdf.finishPage(page)
        }

        fun nextPage() {
            finishPage()
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            y = marginTop
            drawHeaderAndRule()
        }

        drawHeaderAndRule()

        var numberedCounter = 0
        for (p in content.paragraphs) {
            if (p.isPageBreak) {
                numberedCounter = 0
                nextPage()
                continue
            }

            // Real Table Block rendering
            if (p.table != null) {
                numberedCounter = 0
                val tbl = p.table
                val cols = tbl.colCount.coerceAtLeast(1)
                val colW = usableWidth.toFloat() / cols
                val rowH = 24f
                val hdrPaint = Paint().apply {
                    color = runCatching { Color.parseColor("#${tbl.headerColorHex.removePrefix("#")}") }
                        .getOrDefault(Color.parseColor("#0F2B46"))
                }
                val zebraPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
                val borderPaint = Paint().apply {
                    color = Color.parseColor("#CBD5E1")
                    style = Paint.Style.STROKE
                    strokeWidth = 0.7f
                }
                val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 9.5f
                }
                val hdrTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }

                if (y + rowH * 2 > pageH - marginBottom && y > marginTop) nextPage()
                y += 4f
                tbl.rows.forEachIndexed { rIdx, row ->
                    if (y + rowH > pageH - marginBottom) nextPage()
                    val isHdr = rIdx == 0 && tbl.hasHeaderRow
                    if (isHdr) canvas.drawRect(marginX, y, marginX + usableWidth, y + rowH, hdrPaint)
                    else if (rIdx % 2 == 0) canvas.drawRect(marginX, y, marginX + usableWidth, y + rowH, zebraPaint)
                    for (cIdx in 0 until cols) {
                        val cx = marginX + cIdx * colW
                        if (tbl.bordersVisible) canvas.drawRect(cx, y, cx + colW, y + rowH, borderPaint)
                        val txt = row.getOrNull(cIdx).orEmpty().replace('\n', ' ')
                        val tp = if (isHdr) hdrTextPaint else cellPaint
                        canvas.drawText(clipToWidth(txt, colW - 8f, tp), cx + 4f, y + rowH / 2f + 3.5f, tp)
                    }
                    y += rowH
                }
                y += 10f
                continue
            }

            // Real 2D Math / Matrix Block rendering
            if (p.mathNode != null) {
                numberedCounter = 0
                val estH = when (val mn = p.mathNode) {
                    is MathNode.Matrix -> (mn.rows.size.coerceAtLeast(1) * 20f) + 20f
                    is MathNode.Fraction, is MathNode.Nary -> 46f
                    else -> 32f
                }
                if (y + estH > pageH - marginBottom && y > marginTop) nextPage()
                drawMathBlockOnPdf(canvas, p.mathNode, pageW / 2f, y + 6f, usableWidth.toFloat())
                y += estH + 8f
                continue
            }

            // Real embedded picture rendering (keeps aspect ratio, fits printable area)
            if (p.image != null) {
                numberedCounter = 0
                val img = p.image
                val bmp = runCatching {
                    BitmapFactory.decodeByteArray(img.bytes, 0, img.bytes.size)
                }.getOrNull()
                if (bmp != null) {
                    val maxW = usableWidth.toFloat()
                    val maxH = (pageH - marginTop - marginBottom - 12f).coerceAtLeast(80f)
                    val scale = minOf(maxW / bmp.width.toFloat(), maxH / bmp.height.toFloat())
                    val drawW = bmp.width * scale
                    val drawH = bmp.height * scale
                    if (y + drawH > pageH - marginBottom && y > marginTop) nextPage()
                    val left = when (p.alignment) {
                        ParagraphAlignment.CENTER -> marginX + (usableWidth - drawW) / 2f
                        ParagraphAlignment.RIGHT -> marginX + usableWidth - drawW
                        else -> marginX
                    }
                    canvas.drawBitmap(
                        bmp,
                        null,
                        RectF(left, y, left + drawW, y + drawH),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                    y += drawH + 10f
                    bmp.recycle()
                } else {
                    y += 10f
                }
                continue
            }

            val rawBody = p.effectiveText()
            val text = when {
                p.isNumbered && rawBody.isNotBlank() -> {
                    numberedCounter++
                    "$numberedCounter.  $rawBody"
                }
                p.isBullet && rawBody.isNotBlank() -> {
                    numberedCounter = 0
                    "•  $rawBody"
                }
                else -> {
                    numberedCounter = 0
                    rawBody
                }
            }
            if (text.isBlank()) {
                y += 10f
                if (y > pageH - marginBottom) nextPage()
                continue
            }

            val size = when {
                p.headingLevel == 1 -> 18f
                p.headingLevel == 2 -> 14f
                p.headingLevel == 3 -> 12.5f
                p.fontSizeSp != null -> p.fontSizeSp.toFloat().coerceIn(8f, 28f) * 0.80f
                else -> 11f
            }
            val style = when {
                (p.isBold || p.headingLevel > 0) && p.isItalic -> Typeface.BOLD_ITALIC
                p.isBold || p.headingLevel > 0 -> Typeface.BOLD
                p.isItalic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            val baseFamily = when (p.fontFamily) {
                "Serif" -> Typeface.SERIF
                "Mono" -> Typeface.MONOSPACE
                else -> Typeface.SANS_SERIF
            }
            val textColor = runCatching {
                if (!p.textColorHex.isNullOrBlank()) Color.parseColor("#${p.textColorHex.removePrefix("#")}")
                else if (p.headingLevel == 1) Color.parseColor("#0F2B46")
                else Color.parseColor("#1E293B")
            }.getOrDefault(Color.parseColor("#1E293B"))

            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = size
                typeface = Typeface.create(baseFamily, style)
                isUnderlineText = p.isUnderline
                isStrikeThruText = p.isStrikethrough
            }
            val layoutAlign = when (p.alignment) {
                ParagraphAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
                ParagraphAlignment.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                ParagraphAlignment.LEFT, ParagraphAlignment.JUSTIFY -> Layout.Alignment.ALIGN_NORMAL
            }
            val indentPx = (p.indentLevel * 18f).coerceAtMost(72f)
            val lineW = (usableWidth - indentPx.toInt()).coerceAtLeast(100)

            val layout = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                StaticLayout.Builder.obtain(text, 0, text.length, textPaint, lineW)
                    .setAlignment(layoutAlign)
                    .setLineSpacing(0f, 1.32f)
                    .setIncludePad(false)
                    .apply {
                        if (p.alignment == ParagraphAlignment.JUSTIFY) {
                            setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
                        }
                    }
                    .build()
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(text, textPaint, lineW, layoutAlign, 1.32f, 0f, false)
            }

            if (y + layout.height > pageH - marginBottom && y > marginTop) {
                nextPage()
            }

            if (!p.highlightHex.isNullOrBlank()) {
                val hlPaint = Paint().apply {
                    color = runCatching {
                        Color.parseColor("#${p.highlightHex.removePrefix("#")}")
                    }.getOrDefault(Color.parseColor("#FEF08A"))
                }
                canvas.drawRoundRect(
                    RectF(marginX + indentPx - 3f, y - 1f, pageW - marginX + 3f, y + layout.height + 2f),
                    4f,
                    4f,
                    hlPaint,
                )
            }

            canvas.save()
            canvas.translate(marginX + indentPx, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + when (p.headingLevel) {
                1 -> 12f
                2 -> 8f
                else -> 6f
            }
        }

        finishPage()
        FileOutputStream(outputFile).use { pdf.writeTo(it) }
        pdf.close()
        return outputFile
    }

    private fun drawMathBlockOnPdf(
        canvas: Canvas,
        node: MathNode,
        centerX: Float,
        topY: Float,
        maxWidth: Float,
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2B46")
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2B46")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        when (node) {
            is MathNode.Matrix -> {
                val rows = node.rows.size.coerceAtLeast(1)
                val cols = node.rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                val cellW = (maxWidth * 0.8f / cols).coerceIn(28f, 64f)
                val rowH = 19f
                val matW = cellW * cols
                val matH = rowH * rows
                val startX = centerX - matW / 2f
                val startY = topY + 6f
                // Draw brackets
                if (node.openDelim.isNotEmpty()) {
                    val bx = startX - 6f
                    when (node.openDelim) {
                        "|" -> canvas.drawLine(bx, startY, bx, startY + matH, strokePaint)
                        else -> {
                            canvas.drawLine(bx, startY, bx, startY + matH, strokePaint)
                            canvas.drawLine(bx, startY, bx + 5f, startY, strokePaint)
                            canvas.drawLine(bx, startY + matH, bx + 5f, startY + matH, strokePaint)
                        }
                    }
                }
                if (node.closeDelim.isNotEmpty()) {
                    val rx = startX + matW + 6f
                    when (node.closeDelim) {
                        "|" -> canvas.drawLine(rx, startY, rx, startY + matH, strokePaint)
                        else -> {
                            canvas.drawLine(rx, startY, rx, startY + matH, strokePaint)
                            canvas.drawLine(rx, startY, rx - 5f, startY, strokePaint)
                            canvas.drawLine(rx, startY + matH, rx - 5f, startY + matH, strokePaint)
                        }
                    }
                }
                node.rows.forEachIndexed { r, row ->
                    row.forEachIndexed { c, cell ->
                        canvas.drawText(
                            cell.toReadableText(),
                            startX + c * cellW + cellW / 2f,
                            startY + r * rowH + rowH * 0.7f,
                            textPaint,
                        )
                    }
                }
            }
            is MathNode.Fraction -> {
                val numTxt = node.numerator.toReadableText()
                val denTxt = node.denominator.toReadableText()
                val barW = maxOf(textPaint.measureText(numTxt), textPaint.measureText(denTxt), 30f) + 12f
                canvas.drawText(numTxt, centerX, topY + 14f, textPaint)
                canvas.drawLine(centerX - barW / 2f, topY + 19f, centerX + barW / 2f, topY + 19f, strokePaint)
                canvas.drawText(denTxt, centerX, topY + 34f, textPaint)
            }
            else -> {
                canvas.drawText(clipToWidth(node.toReadableText(), maxWidth, textPaint), centerX, topY + 18f, textPaint)
            }
        }
    }

    fun exportSpreadsheetToPdf(
        outputFile: File,
        title: String,
        data: SpreadsheetData,
        watermark: WatermarkConfig = WatermarkConfig(),
        includeChart: Boolean = true,
    ): File {
        outputFile.parentFile?.mkdirs()
        val pdf = PdfDocument()
        val width = A4_HEIGHT // Landscape A4
        val height = A4_WIDTH
        val margin = 36f
        val nonEmptyRows = data.rows.filter { r -> r.any { it.isNotBlank() } }.ifEmpty { data.rows.take(1) }
        val cols = maxOf(nonEmptyRows.maxOfOrNull { row -> row.indexOfLast { it.isNotBlank() } + 1 } ?: 1, 1)
        val colWidth = (width - margin * 2) / cols
        val rowHeight = 25f

        val headerBg = Paint().apply {
            color = runCatching { Color.parseColor("#${data.headerColorHex.removePrefix("#")}") }
                .getOrDefault(Color.parseColor("#059669"))
        }
        val zebraBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 9f
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun drawTitle() {
            canvas.drawText(title, margin, y + 12f, titlePaint)
            y += 28f
        }

        drawTitle()

        nonEmptyRows.forEachIndexed { rIdx, _ ->
            if (y + rowHeight > height - 42f) {
                drawWatermark(canvas, width, height, watermark)
                drawPageNumber(canvas, width, height, pageNum, footerPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
                canvas = page.canvas
                y = margin
                drawTitle()
            }

            if (rIdx == 0) canvas.drawRect(margin, y, width - margin, y + rowHeight, headerBg)
            else if (rIdx % 2 == 0) canvas.drawRect(margin, y, width - margin, y + rowHeight, zebraBg)

            for (cIdx in 0 until cols) {
                val x = margin + cIdx * colWidth
                val rect = RectF(x, y, x + colWidth, y + rowHeight)
                canvas.drawRect(rect, borderPaint)
                val raw = data.displayValue(rIdx, cIdx)
                val clipped = clipToWidth(raw, colWidth - 10f, if (rIdx == 0) headerTextPaint else cellTextPaint)
                canvas.drawText(
                    clipped,
                    x + 5f,
                    y + rowHeight / 2f + 3.5f,
                    if (rIdx == 0) headerTextPaint else cellTextPaint,
                )
            }
            y += rowHeight
        }

        // Optional automatic Bar Chart right below table or on a clean new page
        val series = if (includeChart) data.extractChartSeries() else null
        if (series != null && series.values.isNotEmpty()) {
            val chartH = 190f
            if (y + chartH + 40f > height - 38f) {
                drawWatermark(canvas, width, height, watermark)
                drawPageNumber(canvas, width, height, pageNum, footerPaint)
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageNum).create())
                canvas = page.canvas
                y = margin + 12f
            } else {
                y += 22f
            }
            drawPdfBarChart(canvas, margin, y, width - margin * 2, chartH, series, headerBg.color)
        }

        drawWatermark(canvas, width, height, watermark)
        drawPageNumber(canvas, width, height, pageNum, footerPaint)
        pdf.finishPage(page)
        FileOutputStream(outputFile).use { pdf.writeTo(it) }
        pdf.close()
        return outputFile
    }

    private fun drawPdfBarChart(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        series: ChartSeries,
        accentColor: Int,
    ) {
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
        }
        val strokePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, boxPaint)
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, strokePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Qrafik: ${series.title}", x + 14f, y + 22f, titlePaint)

        val maxVal = series.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val plotTop = y + 40f
        val plotBottom = y + h - 34f
        val plotH = plotBottom - plotTop
        val slotW = (w - 36f) / series.values.size
        val barW = (slotW * 0.56f).coerceAtMost(46f)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }

        series.values.forEachIndexed { idx, value ->
            val ratio = (value.coerceAtLeast(0.0) / maxVal).toFloat()
            val bh = (plotH * ratio).coerceAtLeast(2f)
            val cx = x + 18f + slotW * idx + slotW / 2f
            val rect = RectF(cx - barW / 2f, plotBottom - bh, cx + barW / 2f, plotBottom)
            canvas.drawRoundRect(rect, 4f, 4f, barPaint)
            canvas.drawText(String.format("%.0f", value), cx, plotBottom - bh - 5f, valPaint)
            val shortLbl = if (series.labels[idx].length > 10) series.labels[idx].take(9) + "…" else series.labels[idx]
            canvas.drawText(shortLbl, cx, plotBottom + 14f, lblPaint)
        }
    }

    fun exportPptxToPdf(
        outputFile: File,
        title: String,
        content: PptxContent,
        watermark: WatermarkConfig = WatermarkConfig(),
    ): File {
        outputFile.parentFile?.mkdirs()
        val pdf = PdfDocument()
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f }

        content.slides.forEachIndexed { idx, slide ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(SLIDE_WIDTH, SLIDE_HEIGHT, idx + 1).create())
            val canvas = page.canvas
            val bgColor = Color.parseColor("#${slide.palette.bgHex}")
            val accentColor = Color.parseColor("#${slide.palette.accentHex}")
            val fgColor = if (slide.palette.textDark) Color.parseColor("#0F172A") else Color.WHITE
            val bodyColor = if (slide.palette.textDark) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")

            canvas.drawColor(bgColor)
            val accentPaint = Paint().apply { color = accentColor }
            canvas.drawRect(0f, 0f, 12f, SLIDE_HEIGHT.toFloat(), accentPaint)
            canvas.drawRect(56f, 118f, 150f, 123f, accentPaint)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                textSize = 16f
            }

            @Suppress("DEPRECATION")
            val tLayout = StaticLayout(slide.title, titlePaint, SLIDE_WIDTH - 112, Layout.Alignment.ALIGN_NORMAL, 1.15f, 0f, false)
            canvas.save()
            canvas.translate(56f, 52f)
            tLayout.draw(canvas)
            canvas.restore()

            when (slide.layout) {
                SlideLayout.TWO_COLUMN -> {
                    val colW = (SLIDE_WIDTH - 140) / 2
                    @Suppress("DEPRECATION")
                    val l1 = StaticLayout(slide.body, bodyPaint, colW, Layout.Alignment.ALIGN_NORMAL, 1.38f, 0f, false)
                    canvas.save()
                    canvas.translate(56f, 148f)
                    l1.draw(canvas)
                    canvas.restore()
                    @Suppress("DEPRECATION")
                    val l2 = StaticLayout(slide.secondaryBody, bodyPaint, colW, Layout.Alignment.ALIGN_NORMAL, 1.38f, 0f, false)
                    canvas.save()
                    canvas.translate(56f + colW + 28f, 148f)
                    l2.draw(canvas)
                    canvas.restore()
                }
                SlideLayout.PROCESS_STEPS, SlideLayout.STAT_CARDS -> {
                    val items = slide.body.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }.take(4)
                    val gap = 16f
                    val cardW = if (items.isNotEmpty()) ((SLIDE_WIDTH - 112f - gap * (items.size - 1)) / items.size) else 200f
                    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (slide.palette.textDark) Color.parseColor("#F1F5F9") else Color.argb(40, 255, 255, 255)
                    }
                    items.forEachIndexed { cIdx, text ->
                        val cx = 56f + cIdx * (cardW + gap)
                        canvas.drawRoundRect(RectF(cx, 165f, cx + cardW, 340f), 14f, 14f, cardPaint)
                        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = accentColor
                            textSize = 24f
                            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        }
                        canvas.drawText(if (slide.layout == SlideLayout.PROCESS_STEPS) "0${cIdx + 1}" else "★", cx + 16f, 205f, numPaint)
                        @Suppress("DEPRECATION")
                        val cLayout = StaticLayout(text, bodyPaint, (cardW - 32f).toInt().coerceAtLeast(40), Layout.Alignment.ALIGN_NORMAL, 1.25f, 0f, false)
                        canvas.save()
                        canvas.translate(cx + 16f, 224f)
                        cLayout.draw(canvas)
                        canvas.restore()
                    }
                }
                SlideLayout.STANDARD -> {
                    @Suppress("DEPRECATION")
                    val bLayout = StaticLayout(slide.body, bodyPaint, SLIDE_WIDTH - 112, Layout.Alignment.ALIGN_NORMAL, 1.4f, 0f, false)
                    canvas.save()
                    canvas.translate(56f, 152f)
                    bLayout.draw(canvas)
                    canvas.restore()
                }
            }

            footerPaint.color = if (slide.palette.textDark) Color.parseColor("#64748B") else Color.parseColor("#94A3B8")
            drawWatermark(canvas, SLIDE_WIDTH, SLIDE_HEIGHT, watermark)
            drawPageNumber(canvas, SLIDE_WIDTH, SLIDE_HEIGHT, idx + 1, footerPaint)
            pdf.finishPage(page)
        }

        FileOutputStream(outputFile).use { pdf.writeTo(it) }
        pdf.close()
        return outputFile
    }

    fun drawWatermark(canvas: Canvas, width: Int, height: Int, config: WatermarkConfig) {
        if (!config.enabled || config.text.isBlank()) return
        val alpha = (config.opacity.coerceIn(0.05f, 0.9f) * 255).toInt()
        val baseColor = runCatching { Color.parseColor("#${config.colorHex.removePrefix("#")}") }
            .getOrDefault(Color.parseColor("#64748B"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        when (config.position) {
            WatermarkPosition.BOTTOM -> {
                paint.textSize = (config.fontSizeSp * 0.65f).coerceIn(9f, 20f)
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(config.text, 40f, height - 22f, paint)
            }
            WatermarkPosition.TOP -> {
                paint.textSize = (config.fontSizeSp * 0.65f).coerceIn(9f, 20f)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(config.text, width - 40f, 30f, paint)
            }
            WatermarkPosition.DIAGONAL -> {
                paint.textSize = (config.fontSizeSp * 1.9f).coerceIn(22f, 64f)
                paint.textAlign = Paint.Align.CENTER
                canvas.save()
                canvas.translate(width / 2f, height / 2f)
                canvas.rotate(-32f)
                canvas.drawText(config.text, 0f, 0f, paint)
                canvas.restore()
            }
        }
    }

    private fun drawPageNumber(canvas: Canvas, width: Int, height: Int, pageNum: Int, paint: Paint) {
        val rightText = "Səhifə $pageNum"
        val tw = paint.measureText(rightText)
        canvas.drawText(rightText, width - tw - 40f, height - 22f, paint)
    }

    private fun clipToWidth(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}

object PdfRenderHelper {
    fun pageCount(file: File): Int {
        if (!file.exists() || file.length() == 0L) return 0
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } catch (_: Throwable) {
            0
        }
    }

    fun renderPage(file: File, pageIndex: Int, targetWidth: Int = 920): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        var bitmap: Bitmap? = null
        return try {
            val safeTargetW = targetWidth.coerceIn(240, LowRamHelper.pdfPreviewWidth(null))
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val pw = page.width.coerceAtLeast(1)
                        val ph = page.height.coerceAtLeast(1)
                        val scale = safeTargetW.toFloat() / pw
                        var outW = safeTargetW.coerceAtLeast(120)
                        var outH = (ph * scale).toInt().coerceAtLeast(120)
                        // Prevent excessive tall bitmaps from causing OOM on low-RAM phones
                        val maxH = if (LowRamHelper.isLowRam(null)) 1150 else 1500
                        if (outH > maxH) {
                            val ratio = maxH.toFloat() / outH
                            outW = (outW * ratio).toInt().coerceAtLeast(100)
                            outH = maxH
                        }
                        bitmap = try {
                            Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        } catch (_: OutOfMemoryError) {
                            val halfW = (outW / 2).coerceAtLeast(100)
                            val halfH = (outH / 2).coerceAtLeast(100)
                            Bitmap.createBitmap(halfW, halfH, Bitmap.Config.RGB_565)
                        }
                        bitmap!!.eraseColor(Color.WHITE)
                        page.render(bitmap!!, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Throwable) {
            runCatching { bitmap?.recycle() }
            null
        }
    }
}

