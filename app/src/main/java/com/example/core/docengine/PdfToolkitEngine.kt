package com.example.core.docengine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class ScanFilter(val labelAz: String) {
    ORIGINAL("Orijinal"),
    DOCUMENT_BW("Ağ-Qara Skan"),
    CRISP_COLOR("Parlaq Sənəd"),
    GRAYSCALE("Boz Ton"),
}

data class StampOverlay(
    val bitmap: Bitmap,
    val pageIndex: Int,
    val xFraction: Float = 0.65f, // 0..1 relative to page width
    val yFraction: Float = 0.78f, // 0..1 relative to page height
    val widthFraction: Float = 0.28f,
)

/**
 * Pure-Android lightweight PDF toolkit:
 * Merge, Split, Images/Scanner -> PDF, Signature & Stamp compositing, Watermark stamping, and PrintManager.
 */
object PdfToolkitEngine {

    private const val A4_W = 595
    private const val A4_H = 842

    private fun renderPageSafe(page: PdfRenderer.Page, context: Context? = null): Bitmap {
        val maxDim = LowRamHelper.pdfExportMaxDim(context)
        val pw = page.width.coerceAtLeast(100)
        val ph = page.height.coerceAtLeast(100)
        val desiredScale = if (LowRamHelper.isLowRam(context)) 1.1f else 1.4f
        val maxSide = maxOf(pw, ph) * desiredScale
        val finalScale = if (maxSide > maxDim) maxDim.toFloat() / maxOf(pw, ph) else desiredScale
        val bw = (pw * finalScale).toInt().coerceAtLeast(100)
        val bh = (ph * finalScale).toInt().coerceAtLeast(100)
        val bmp = try {
            Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        } catch (_: OutOfMemoryError) {
            Bitmap.createBitmap((bw / 2).coerceAtLeast(80), (bh / 2).coerceAtLeast(80), Bitmap.Config.RGB_565)
        }
        bmp.eraseColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
    }

    fun mergePdfs(sources: List<File>, outputFile: File, watermark: WatermarkConfig? = null): Boolean {
        if (sources.isEmpty()) return false
        var outPdf: PdfDocument? = null
        return try {
            outputFile.parentFile?.mkdirs()
            outPdf = PdfDocument()
            var outPageNum = 1

            for (src in sources) {
                if (!src.exists() || src.length() == 0L) continue
                ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val w = page.width.coerceAtLeast(100)
                                val h = page.height.coerceAtLeast(100)
                                val bmp = renderPageSafe(page)
                                try {
                                    val outPage = outPdf.startPage(PdfDocument.PageInfo.Builder(w, h, outPageNum++).create())
                                    outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                                    watermark?.let { PdfExportEngine.drawWatermark(outPage.canvas, w, h, it) }
                                    outPdf.finishPage(outPage)
                                } finally {
                                    bmp.recycle()
                                }
                            }
                        }
                    }
                }
            }

            if (outPageNum == 1) {
                outPdf.close()
                return false
            }
            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
            outPdf.close()
            true
        } catch (_: Throwable) {
            runCatching { outPdf?.close() }
            false
        }
    }

    fun splitPdf(
        source: File,
        pageIndices: List<Int>,
        outputFile: File,
        watermark: WatermarkConfig? = null,
    ): Boolean {
        if (!source.exists() || source.length() == 0L || pageIndices.isEmpty()) return false
        var outPdf: PdfDocument? = null
        return try {
            outputFile.parentFile?.mkdirs()
            outPdf = PdfDocument()
            var outNum = 1

            ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val valid = pageIndices.filter { it in 0 until renderer.pageCount }.distinct().sorted()
                    if (valid.isEmpty()) {
                        outPdf.close()
                        return false
                    }
                    for (idx in valid) {
                        renderer.openPage(idx).use { page ->
                            val w = page.width.coerceAtLeast(100)
                            val h = page.height.coerceAtLeast(100)
                            val bmp = renderPageSafe(page)
                            try {
                                val outPage = outPdf.startPage(PdfDocument.PageInfo.Builder(w, h, outNum++).create())
                                outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                                watermark?.let { PdfExportEngine.drawWatermark(outPage.canvas, w, h, it) }
                                outPdf.finishPage(outPage)
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
            outPdf.close()
            true
        } catch (_: Throwable) {
            runCatching { outPdf?.close() }
            false
        }
    }

    fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputFile: File,
        filter: ScanFilter,
        watermark: WatermarkConfig? = null,
    ): Boolean {
        if (imageUris.isEmpty()) return false
        var pdf: PdfDocument? = null
        return try {
            outputFile.parentFile?.mkdirs()
            pdf = PdfDocument()
            var num = 1
            val maxDim = LowRamHelper.imageImportMaxDim(context)
            for (uri in imageUris) {
                val decoded = decodeSampledBitmap(context, uri, maxDim) ?: continue
                val filtered = try { applyScanFilter(decoded, filter) } catch (_: Throwable) { decoded }
                try {
                    val isLandscape = filtered.width > filtered.height
                    val pw = if (isLandscape) A4_H else A4_W
                    val ph = if (isLandscape) A4_W else A4_H
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(pw, ph, num++).create())
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val margin = 20f
                    val availW = pw - margin * 2
                    val availH = ph - margin * 2
                    val scale = minOf(availW / filtered.width.coerceAtLeast(1), availH / filtered.height.coerceAtLeast(1))
                    val drawW = filtered.width * scale
                    val drawH = filtered.height * scale
                    val left = (pw - drawW) / 2f
                    val top = (ph - drawH) / 2f
                    canvas.drawBitmap(filtered, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))

                    watermark?.let { PdfExportEngine.drawWatermark(canvas, pw, ph, it) }
                    pdf.finishPage(page)
                } finally {
                    if (filtered !== decoded) filtered.recycle()
                    decoded.recycle()
                }
            }
            if (num == 1) {
                pdf.close()
                return false
            }
            FileOutputStream(outputFile).use { pdf.writeTo(it) }
            pdf.close()
            true
        } catch (_: Throwable) {
            runCatching { pdf?.close() }
            false
        }
    }

    fun stampPdf(
        source: File,
        outputFile: File,
        overlay: StampOverlay,
    ): Boolean {
        if (!source.exists() || source.length() == 0L) return false
        var outPdf: PdfDocument? = null
        return try {
            outputFile.parentFile?.mkdirs()
            outPdf = PdfDocument()
            ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val w = page.width.coerceAtLeast(100)
                            val h = page.height.coerceAtLeast(100)
                            val bmp = renderPageSafe(page)
                            try {
                                val outPage = outPdf.startPage(PdfDocument.PageInfo.Builder(w, h, i + 1).create())
                                val canvas = outPage.canvas
                                canvas.drawBitmap(bmp, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))

                                if (i == overlay.pageIndex && !overlay.bitmap.isRecycled) {
                                    val targetW = (w * overlay.widthFraction.coerceIn(0.1f, 0.7f))
                                    val aspect = overlay.bitmap.height.toFloat() / overlay.bitmap.width.coerceAtLeast(1)
                                    val targetH = targetW * aspect
                                    val cx = w * overlay.xFraction.coerceIn(0.08f, 0.92f)
                                    val cy = h * overlay.yFraction.coerceIn(0.08f, 0.92f)
                                    val rect = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
                                    canvas.drawBitmap(overlay.bitmap, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                                }
                                outPdf.finishPage(outPage)
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
            outPdf.close()
            true
        } catch (_: Throwable) {
            runCatching { outPdf?.close() }
            false
        }
    }

    fun applyWatermarkToPdf(
        source: File,
        outputFile: File,
        watermark: WatermarkConfig,
    ): Boolean {
        return splitPdf(
            source = source,
            pageIndices = (0 until PdfRenderHelper.pageCount(source)).toList(),
            outputFile = outputFile,
            watermark = watermark.copy(enabled = true),
        )
    }

    fun applyScanFilter(src: Bitmap, filter: ScanFilter): Bitmap {
        if (filter == ScanFilter.ORIGINAL) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val matrix = ColorMatrix()

        when (filter) {
            ScanFilter.GRAYSCALE -> matrix.setSaturation(0f)
            ScanFilter.DOCUMENT_BW -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 1.9f
                val translate = -110f
                val highContrast = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                matrix.postConcat(gray)
                matrix.postConcat(highContrast)
            }
            ScanFilter.CRISP_COLOR -> {
                val c = 1.25f
                val t = -18f
                matrix.set(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            }
            ScanFilter.ORIGINAL -> Unit
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (LowRamHelper.isLowRam(context)) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Throwable) {
            null
        }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PdfRenderHelper.pageCount(pdfFile).coerceAtLeast(1))
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
