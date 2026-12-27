package com.example.core.docengine

import android.graphics.Bitmap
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
        val marginX = 48f
        val marginTop = 52f
        val marginBottom = 52f
        val usableWidth = (A4_WIDTH - marginX * 2).toInt()
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 9f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = marginTop

        fun finishPage() {
            drawWatermark(canvas, A4_WIDTH, A4_HEIGHT, watermark)
            drawPageNumber(canvas, A4_WIDTH, A4_HEIGHT, pageNum, footerPaint)
            pdf.finishPage(page)
        }

        fun nextPage() {
            finishPage()
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = marginTop
        }

        canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16A34A")
        })

        var numberedCounter = 0
        for (p in content.paragraphs) {
            val text = when {
                p.isNumbered && p.text.isNotBlank() -> {
                    numberedCounter++
                    "$numberedCounter.  ${p.text}"
                }
                p.isBullet && p.text.isNotBlank() -> {
                    numberedCounter = 0
                    "•  ${p.text}"
                }
                else -> {
                    numberedCounter = 0
                    p.text
                }
            }
            if (text.isBlank()) {
                y += 10f
                if (y > A4_HEIGHT - marginBottom) nextPage()
                continue
            }

            val size = when {
                p.headingLevel == 1 -> 18f
                p.headingLevel == 2 -> 14f
                p.fontSizeSp != null -> p.fontSizeSp.toFloat().coerceIn(9f, 26f) * 0.78f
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
                else if (p.headingLevel == 1) Color.parseColor("#0F172A")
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

            val layout = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                StaticLayout.Builder.obtain(text, 0, text.length, textPaint, usableWidth)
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
                StaticLayout(text, textPaint, usableWidth, layoutAlign, 1.32f, 0f, false)
            }

            if (y + layout.height > A4_HEIGHT - marginBottom && y > marginTop) {
                nextPage()
            }

            if (!p.highlightHex.isNullOrBlank()) {
                val hlPaint = Paint().apply {
                    color = runCatching {
                        Color.parseColor("#${p.highlightHex.removePrefix("#")}")
                    }.getOrDefault(Color.parseColor("#FEF08A"))
                }
                canvas.drawRoundRect(
                    RectF(marginX - 3f, y - 1f, A4_WIDTH - marginX + 3f, y + layout.height + 2f),
                    4f,
                    4f,
                    hlPaint,
                )
            }

            canvas.save()
            canvas.translate(marginX, y)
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

