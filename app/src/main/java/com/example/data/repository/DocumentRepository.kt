package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.core.docengine.CsvEngine
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocRun
import com.example.core.docengine.DocTable
import com.example.core.docengine.DocxContent
import com.example.core.docengine.DocxEngine
import com.example.core.docengine.MathNode
import com.example.core.docengine.OfficeFormatParsers
import com.example.core.docengine.ParagraphAlignment
import com.example.core.docengine.PdfCryptoEngine
import com.example.core.docengine.PdfExportEngine
import com.example.core.docengine.PdfRenderHelper
import com.example.core.docengine.PdfTextEdit
import com.example.core.docengine.PdfTextEditEngine
import com.example.core.docengine.PdfToolkitEngine
import com.example.core.docengine.PptxContent
import com.example.core.docengine.PptxEngine
import com.example.core.docengine.ScanFilter
import com.example.core.docengine.SlideItem
import com.example.core.docengine.SlidePalette
import com.example.core.docengine.SpreadsheetData
import com.example.core.docengine.StampOverlay
import com.example.core.docengine.TxtEngine
import com.example.core.docengine.WatermarkConfig
import com.example.core.docengine.XlsxEngine
import com.example.core.model.DocFormat
import com.example.data.local.AppPreferences
import com.example.data.local.DocumentDao
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderEntity
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedStampEntity
import com.example.data.templates.AzerbaijaniTemplates
import com.example.data.templates.DocTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao,
    private val prefs: AppPreferences,
) {
    private val docsDir: File = File(context.filesDir, "documents").apply { mkdirs() }
    private val stampsDir: File = File(context.filesDir, "stamps").apply { mkdirs() }
    private val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

    val allDocuments: Flow<List<DocumentEntity>> = dao.observeAllByRecent()
    val trashedDocuments: Flow<List<DocumentEntity>> = dao.observeTrashed()
    val folders: Flow<List<FolderEntity>> = dao.observeFolders()
    val recentSearches: Flow<List<RecentSearchEntity>> = dao.observeRecentSearches()
    val savedStamps: Flow<List<SavedStampEntity>> = dao.observeSavedStamps()

    suspend fun getById(id: Long): DocumentEntity? = withContext(Dispatchers.IO) { dao.getById(id) }

    suspend fun ensureStarterDocuments() = withContext(Dispatchers.IO) {
        try {
            if (dao.folderCount() == 0) {
                dao.insertFolder(FolderEntity(name = "Şəxsi", colorHex = "0F2B46"))
                dao.insertFolder(FolderEntity(name = "İş", colorHex = "00A47B"))
                dao.insertFolder(FolderEntity(name = "Şablonlar", colorHex = "2563EB"))
                dao.insertFolder(FolderEntity(name = "Skan Sənədlər", colorHex = "475569"))
            }

            if (prefs.isSeeded() || dao.count() > 0) return@withContext
            val now = System.currentTimeMillis()

            // 1. Starter DOCX
            runCatching {
                val docxTpl = AzerbaijaniTemplates.all.firstOrNull { it.id == "az_ise_qebul" }
                val docxContent = docxTpl?.docxBuilder?.invoke(
                    mapOf(
                        "Şirkət və rəhbər" to "AzərTex MMC-nin direktoruna",
                        "Ad, soyad, ata adı" to "Kamran Əliyev",
                        "Vəzifə" to "Android Developer",
                        "Telefon" to "+994 50 555 12 34",
                        "Tarix" to "26.12.2026",
                    )
                ) ?: DocxContent(
                    listOf(
                        DocParagraph(text = "İşə qəbul ərizəsi", headingLevel = 1),
                        DocParagraph(text = "AzərTex MMC-nin direktoruna — Android Developer vəzifəsi üçün müraciət."),
                    )
                )
                val docxFile = uniqueFile("Is_qebul_erizesi", "docx")
                DocxEngine.write(docxFile, docxContent)
                dao.insert(
                    DocumentEntity(
                        title = "İşə qəbul ərizəsi (Nümunə)",
                        fileName = docxFile.name,
                        extension = "docx",
                        localPath = docxFile.absolutePath,
                        sizeBytes = docxFile.length(),
                        folderName = "Şablonlar",
                        tagsCsv = "Rəsmi",
                        isFavorite = true,
                        pageOrItemCount = 1,
                        previewSnippet = "AzərTex MMC-nin direktoruna — Android Developer vəzifəsi üçün",
                        createdAt = now - 3600_000L * 2,
                        updatedAt = now - 3600_000L * 2,
                        lastOpenedAt = now - 600_000L,
                    )
                )
            }

            // 1b. Starter Math & Matrix Showcase DOCX (2 pages, OMML matrices, fractions, integrals, tables, rich runs)
            runCatching {
                val mathContent = DocxContent(
                    headerText = "QuadDoc • Riyazi Sənəd Nümunəsi",
                    footerText = "Xətti Cəbr və Matris Analizi",
                    paragraphs = listOf(
                        DocParagraph(text = "Matrislər və Xətti Cəbr Nümunəsi", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(
                            text = "Bu sənəd QuadDoc-un OMML matris, kəsr, kök, inteqral, cədvəl və çoxsəhifəli A4 dəstəyini yoxlamaq üçündür.",
                            alignment = ParagraphAlignment.CENTER,
                            isItalic = true,
                            textColorHex = "475569",
                        ),
                        DocParagraph(text = "1. 2×2 və 3×3 Matrislər", headingLevel = 2),
                        DocParagraph(
                            text = "Aşağıdakı nümunədə ",
                            runs = listOf(
                                DocRun("Verilmiş ", isBold = false),
                                DocRun("A", isBold = true, isItalic = true, textColorHex = "0F2B46"),
                                DocRun(" matrisi və onun ", isBold = false),
                                DocRun("tərs matrisi A⁻¹", isBold = true, textColorHex = "00A47B"),
                                DocRun(" üçün ", isBold = false),
                                DocRun("det(A) ≠ 0", isBold = true, fontFamily = "Math"),
                                DocRun(" şərti ödənilməlidir.", isBold = false),
                            ),
                        ),
                        DocParagraph(
                            mathNode = MathNode.Seq(
                                listOf(
                                    MathNode.Text("A = "),
                                    MathNode.Matrix(
                                        rows = listOf(
                                            listOf(MathNode.Text("2"), MathNode.Text("-1")),
                                            listOf(MathNode.Text("5"), MathNode.Text("3")),
                                        ),
                                        openDelim = "[",
                                        closeDelim = "]",
                                    ),
                                    MathNode.Text("   ,   det(A) = "),
                                    MathNode.Matrix(
                                        rows = listOf(
                                            listOf(MathNode.Text("2"), MathNode.Text("-1")),
                                            listOf(MathNode.Text("5"), MathNode.Text("3")),
                                        ),
                                        openDelim = "|",
                                        closeDelim = "|",
                                    ),
                                    MathNode.Text(" = 6 − (−5) = 11"),
                                )
                            ),
                            alignment = ParagraphAlignment.CENTER,
                            fontFamily = "Math",
                        ),
                        DocParagraph(
                            mathNode = MathNode.Seq(
                                listOf(
                                    MathNode.Text("B = "),
                                    MathNode.Matrix(
                                        rows = listOf(
                                            listOf(MathNode.Text("1"), MathNode.Text("0"), MathNode.Text("2")),
                                            listOf(MathNode.Text("-1"), MathNode.Text("3"), MathNode.Text("1")),
                                            listOf(MathNode.Text("4"), MathNode.Text("2"), MathNode.Text("5")),
                                        ),
                                        openDelim = "(",
                                        closeDelim = ")",
                                    ),
                                )
                            ),
                            alignment = ParagraphAlignment.CENTER,
                            fontFamily = "Math",
                        ),
                        DocParagraph(text = "2. Kəsrlər, Köklər və İnteqrallar", headingLevel = 2),
                        DocParagraph(
                            mathNode = MathNode.Seq(
                                listOf(
                                    MathNode.Sub(MathNode.Text("x"), MathNode.Text("1,2")),
                                    MathNode.Text(" = "),
                                    MathNode.Fraction(
                                        numerator = MathNode.Seq(
                                            listOf(
                                                MathNode.Text("−b ± "),
                                                MathNode.Radical(
                                                    MathNode.Seq(
                                                        listOf(
                                                            MathNode.Super(MathNode.Text("b"), MathNode.Text("2")),
                                                            MathNode.Text(" − 4ac"),
                                                        )
                                                    )
                                                ),
                                            )
                                        ),
                                        denominator = MathNode.Text("2a"),
                                    ),
                                )
                            ),
                            alignment = ParagraphAlignment.CENTER,
                            fontFamily = "Math",
                        ),
                        DocParagraph(
                            mathNode = MathNode.Seq(
                                listOf(
                                    MathNode.Nary("∑", MathNode.Text("i=1"), MathNode.Text("n"), MathNode.Super(MathNode.Text("i"), MathNode.Text("2"))),
                                    MathNode.Text(" = "),
                                    MathNode.Fraction(MathNode.Text("n(n + 1)(2n + 1)"), MathNode.Text("6")),
                                    MathNode.Text("     ;     "),
                                    MathNode.Nary("∫", MathNode.Text("0"), MathNode.Text("1"), MathNode.Text("x² dx = 1/3")),
                                )
                            ),
                            alignment = ParagraphAlignment.CENTER,
                            fontFamily = "Math",
                        ),
                        DocParagraph(isPageBreak = true),
                        DocParagraph(text = "3. Səhifə 2 — Cədvəl və Simvol Uyğunluğu", headingLevel = 2),
                        DocParagraph(text = "Aşağıdakı cədvəli birbaşa redaktə edə, sətir və sütun əlavə edə bilərsiniz:"),
                        DocParagraph(
                            table = DocTable(
                                rows = listOf(
                                    listOf("Matris", "Ölçü", "Determinant", "Xassə"),
                                    listOf("A", "2×2", "11", "Tərsi var (A⁻¹)"),
                                    listOf("I", "3×3", "1", "Vahid matris"),
                                    listOf("O", "n×n", "0", "Sıfır matris"),
                                ),
                                headerColorHex = "0F2B46",
                            )
                        ),
                        DocParagraph(text = "Azərbaycan hərfləri: Ə ə, Ğ ğ, Ş ş, Ç ç, I ı, İ i, Ö ö, Ü ü • Valyuta: ₼ € $ £"),
                        DocParagraph(text = "Riyazi simvollar: ∀x ∈ ℝ, ∃y ≥ 0 ⇒ x² + y² ≠ ∞ ∧ √(x² + y²) ≈ |x| + |y|"),
                    ),
                )
                val mathFile = uniqueFile("Matrisler_ve_Xetti_Cebr", "docx")
                DocxEngine.write(mathFile, mathContent)
                dao.insert(
                    DocumentEntity(
                        title = "Matrislər və Xətti Cəbr",
                        fileName = mathFile.name,
                        extension = "docx",
                        localPath = mathFile.absolutePath,
                        sizeBytes = mathFile.length(),
                        folderName = "Şəxsi",
                        tagsCsv = "Rəsmi",
                        isFavorite = true,
                        pageOrItemCount = 2,
                        previewSnippet = "2×2, 3×3 matrislər, det(A), kəsr, kök, Σ, ∫ və 2 səhifə",
                        createdAt = now - 1800_000L,
                        updatedAt = now - 1800_000L,
                        lastOpenedAt = now - 120_000L,
                    )
                )
            }

            // 2. Starter XLSX with chart-ready sales data
            runCatching {
                val salesTpl = AzerbaijaniTemplates.all.firstOrNull { it.id == "az_satis_hesabati" }
                val sheet = salesTpl?.sheetBuilder?.invoke(emptyMap()) ?: XlsxEngine.emptySheet()
                val xlsxFile = uniqueFile("Satis_hesabati_2026", "xlsx")
                XlsxEngine.write(xlsxFile, sheet)
                dao.insert(
                    DocumentEntity(
                        title = "Aylıq satış hesabatı 2026",
                        fileName = xlsxFile.name,
                        extension = "xlsx",
                        localPath = xlsxFile.absolutePath,
                        sizeBytes = xlsxFile.length(),
                        folderName = "İş",
                        tagsCsv = "Hesabat",
                        isFavorite = false,
                        pageOrItemCount = sheet.rowCount,
                        previewSnippet = "=SUM, =IF, =MEDIAN formulaları və canlı qrafik hazır",
                        createdAt = now - 3600_000L * 5,
                        updatedAt = now - 3600_000L * 5,
                        lastOpenedAt = now - 1800_000L,
                    )
                )
            }

            // 3. Starter PPTX (fixes renamed template ID crash: az_pitch_deck)
            runCatching {
                val pptxTpl = AzerbaijaniTemplates.all.firstOrNull { it.id == "az_pitch_deck" }
                    ?: AzerbaijaniTemplates.all.firstOrNull { it.pptxBuilder != null }
                val pres = pptxTpl?.pptxBuilder?.invoke(emptyMap()) ?: PptxEngine.defaultPresentation()
                val pptxFile = uniqueFile("Layiha_teqdimati_2026", "pptx")
                PptxEngine.write(pptxFile, pres)
                dao.insert(
                    DocumentEntity(
                        title = "Layihə Təqdimatı 2026",
                        fileName = pptxFile.name,
                        extension = "pptx",
                        localPath = pptxFile.absolutePath,
                        sizeBytes = pptxFile.length(),
                        folderName = "İş",
                        tagsCsv = "Təcili",
                        isFavorite = true,
                        pageOrItemCount = pres.slides.size,
                        previewSnippet = "${pres.slides.size} sxemli slayd • Proses addımları və statistika",
                        createdAt = now - 86_400_000L,
                        updatedAt = now - 86_400_000L,
                        lastOpenedAt = now - 5400_000L,
                    )
                )
            }

            // 4. Starter PDF guide
            runCatching {
                val pdfFile = uniqueFile("QuadDoc_Beledci", "pdf")
                PdfExportEngine.exportDocxToPdf(
                    outputFile = pdfFile,
                    title = "QuadDoc İstifadə Bələdçisi",
                    content = DocxContent(
                        listOf(
                            DocParagraph(text = "QuadDoc — Mobil Ofis Paketi", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                            DocParagraph(text = "Yüngül, sürətli və 100% cihazda saxlanılan sənəd redaktoru.", alignment = ParagraphAlignment.CENTER, isItalic = true),
                            DocParagraph(text = ""),
                            DocParagraph(text = "Dəstəklənən formatlar", headingLevel = 2),
                            DocParagraph(text = "DOCX, DOC, RTF, ODT, TXT, MD mətn sənədləri", isBullet = true),
                            DocParagraph(text = "XLSX, XLS, ODS, CSV, TSV cədvəllər və canlı qrafiklər", isBullet = true),
                            DocParagraph(text = "PPTX, PPT, ODP təqdimatlar və slayd düzülüşləri", isBullet = true),
                            DocParagraph(text = "PDF baxış, imza, möhür, skan, birləşdirmə, ayırma və AES-256 parol", isBullet = true),
                            DocParagraph(text = ""),
                            DocParagraph(text = "Əlavə imkanlar", headingLevel = 2),
                            DocParagraph(text = "Pulsuz xüsusi su nişanı, çap və 29 Azərbaycan rəsmi blankı", isBullet = true),
                            DocParagraph(text = "Qeydiyyat tələb olunmur — bütün fayllar yalnız telefonunuzda qalır.", isBullet = true),
                        )
                    ),
                    watermark = WatermarkConfig(),
                )
                val pdfPages = PdfRenderHelper.pageCount(pdfFile).coerceAtLeast(1)
                dao.insert(
                    DocumentEntity(
                        title = "QuadDoc İstifadə Bələdçisi",
                        fileName = pdfFile.name,
                        extension = "pdf",
                        localPath = pdfFile.absolutePath,
                        sizeBytes = pdfFile.length(),
                        folderName = "Skan Sənədlər",
                        tagsCsv = "Dəyişdirilib",
                        isFavorite = false,
                        pageOrItemCount = pdfPages,
                        previewSnippet = "Bütün PDF alətləri, formatlar və məxfilik məlumatı",
                        createdAt = now - 86_400_000L * 2,
                        updatedAt = now - 86_400_000L * 2,
                        lastOpenedAt = now - 10_800_000L,
                    )
                )
            }

            prefs.markSeeded()
        } catch (_: Throwable) {
            // Never crash on initial seeding
        }
    }

    suspend fun createBlankDocument(format: DocFormat, title: String? = null): DocumentEntity = withContext(Dispatchers.IO) {
        val cleanTitle = title?.trim()?.ifBlank { null } ?: when {
            format == DocFormat.DOCX || format == DocFormat.DOC || format == DocFormat.RTF || format == DocFormat.ODT -> "Yeni sənəd"
            format == DocFormat.XLSX || format == DocFormat.XLS || format == DocFormat.ODS -> "Yeni cədvəl"
            format == DocFormat.PPTX || format == DocFormat.PPT || format == DocFormat.ODP -> "Yeni təqdimat"
            format == DocFormat.MD -> "Yeni Markdown qeyd"
            format == DocFormat.TXT -> "Yeni qeyd"
            format == DocFormat.CSV || format == DocFormat.TSV -> "Yeni ${format.label} cədvəl"
            format == DocFormat.PDF -> "Yeni PDF sənəd"
            else -> "Yeni sənəd"
        }
        val effectiveFormat = if (format.isLegacyReadConversion) {
            when {
                format.isWordLike -> DocFormat.DOCX
                format.isSheetLike -> DocFormat.XLSX
                format.isSlideLike -> DocFormat.PPTX
                else -> format
            }
        } else format

        val file = uniqueFile(cleanTitle, effectiveFormat.ext)
        var pagesOrItems = 1
        var snippet = ""

        when (effectiveFormat) {
            DocFormat.DOCX -> {
                val content = DocxContent(
                    listOf(
                        DocParagraph(text = cleanTitle, headingLevel = 1),
                        DocParagraph(text = "Mətninizi buraya yazmağa başlayın…"),
                    )
                )
                DocxEngine.write(file, content)
                snippet = "Boş DOCX sənədi"
            }
            DocFormat.TXT -> {
                TxtEngine.write(file, DocxContent(listOf(DocParagraph(text = ""))))
                snippet = "Sadə mətn faylı"
            }
            DocFormat.MD -> {
                OfficeFormatParsers.writeMarkdown(file, DocxContent(listOf(DocParagraph(text = cleanTitle, headingLevel = 1), DocParagraph(text = ""))))
                snippet = "Markdown qeyd"
            }
            DocFormat.XLSX -> {
                val sheet = XlsxEngine.emptySheet()
                XlsxEngine.write(file, sheet)
                pagesOrItems = sheet.rowCount
                snippet = "${sheet.rowCount}×${sheet.colCount} boş cədvəl"
            }
            DocFormat.CSV, DocFormat.TSV -> {
                val delim = if (effectiveFormat == DocFormat.TSV) '\t' else ','
                val sheet = SpreadsheetData(
                    sheetName = effectiveFormat.label,
                    rows = listOf(
                        listOf("Ad", "Kateqoriya", "Miqdar", "Qeyd"),
                        listOf("", "", "", ""),
                        listOf("", "", "", ""),
                        listOf("", "", "", ""),
                    ),
                    delimiter = delim,
                )
                CsvEngine.write(file, sheet)
                pagesOrItems = sheet.rowCount
                snippet = "${effectiveFormat.label} cədvəli"
            }
            DocFormat.PPTX -> {
                val pres = PptxContent(
                    listOf(
                        SlideItem(
                            title = cleanTitle,
                            body = "Alt başlıq və ya əsas fikirlər",
                            palette = SlidePalette.SAPPHIRE,
                        )
                    )
                )
                PptxEngine.write(file, pres)
                pagesOrItems = 1
                snippet = "1 slayd"
            }
            DocFormat.PDF -> {
                PdfExportEngine.exportDocxToPdf(
                    outputFile = file,
                    title = cleanTitle,
                    content = DocxContent(
                        listOf(
                            DocParagraph(text = cleanTitle, headingLevel = 1),
                            DocParagraph(text = "Bu PDF sənədi QuadDoc ilə yaradılıb."),
                        )
                    ),
                    watermark = prefs.load().watermark,
                )
                pagesOrItems = 1
                snippet = "PDF sənəd"
            }
            else -> {
                DocxEngine.write(file, DocxContent(listOf(DocParagraph(text = cleanTitle, headingLevel = 1))))
                snippet = "Boş sənəd"
            }
        }

        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            title = cleanTitle,
            fileName = file.name,
            extension = effectiveFormat.ext,
            localPath = file.absolutePath,
            sizeBytes = file.length(),
            folderName = "Şəxsi",
            pageOrItemCount = pagesOrItems,
            previewSnippet = snippet,
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now,
        )
        val id = dao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun createFromTemplate(
        template: DocTemplate,
        fieldValues: Map<String, String>,
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val file = uniqueFile(template.title, template.format.ext)
        var count = 1
        var snippet = template.subtitle

        when {
            template.docxBuilder != null -> {
                val content = template.docxBuilder.invoke(fieldValues)
                DocxEngine.write(file, content)
                count = (content.wordCount() / 220).coerceAtLeast(1)
                snippet = "${content.wordCount()} söz • Azərbaycan blankı"
            }
            template.sheetBuilder != null -> {
                val sheet = template.sheetBuilder.invoke(fieldValues)
                if (template.format == DocFormat.CSV) CsvEngine.write(file, sheet)
                else XlsxEngine.write(file, sheet)
                count = sheet.rowCount
                snippet = "${sheet.rowCount} sətir • ${template.subtitle}"
            }
            template.pptxBuilder != null -> {
                val pres = template.pptxBuilder.invoke(fieldValues)
                PptxEngine.write(file, pres)
                count = pres.slides.size
                snippet = "${pres.slides.size} slayd • Hazır təqdimat"
            }
        }

        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            title = template.title,
            fileName = file.name,
            extension = template.format.ext,
            localPath = file.absolutePath,
            sizeBytes = file.length(),
            folderName = "Şablonlar",
            tagsCsv = "Rəsmi",
            pageOrItemCount = count,
            previewSnippet = snippet,
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now,
        )
        val id = dao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun importFromUri(uri: Uri, onProgress: ((String) -> Unit)? = null): DocumentEntity? = withContext(Dispatchers.IO) {
        try {
            onProgress?.invoke("Fayl məlumatları oxunur…")
            val resolver = context.contentResolver
            var displayName = "Import_edilen_sened"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val n = c.getString(idx)
                        if (!n.isNullOrBlank()) displayName = n
                    }
                }
            }
            val mime = resolver.getType(uri)
            val extFromName = displayName.substringAfterLast('.', "").lowercase()
            val format = if (extFromName in DocFormat.supportedExtensions) {
                DocFormat.fromExtension(extFromName)
            } else {
                DocFormat.fromMimeType(mime) ?: DocFormat.TXT
            }

            val baseTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
            val dest = uniqueFile(baseTitle, format.ext)
            onProgress?.invoke("Fayl cihaza köçürülür…")
            val copied = resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> copyBounded(input, output, MAX_IMPORT_BYTES) }
            } ?: return@withContext null
            if (!copied) {
                runCatching { dest.delete() }
                return@withContext null
            }

            if (dest.length() == 0L) {
                runCatching { dest.delete() }
                return@withContext null
            }

            onProgress?.invoke("Fayl yoxlanılır…")
            val pages = if (format == DocFormat.PDF) PdfRenderHelper.pageCount(dest).coerceAtLeast(1) else 1
            val now = System.currentTimeMillis()
            val entity = DocumentEntity(
                title = baseTitle,
                fileName = dest.name,
                extension = format.ext,
                localPath = dest.absolutePath,
                sizeBytes = dest.length(),
                folderName = "Şəxsi",
                pageOrItemCount = pages,
                previewSnippet = "Cihazdan idxal edilib (${format.label})",
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now,
            )
            val id = dao.insert(entity)
            entity.copy(id = id)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadDocxOrTxt(
        entity: DocumentEntity,
        onProgress: ((String) -> Unit)? = null,
    ): DocxContent = withContext(Dispatchers.IO) {
        try {
            val file = File(entity.localPath)
            if (!file.exists()) return@withContext DocxContent(listOf(DocParagraph(text = "Fayl cihazda tapılmadı.")))
            onProgress?.invoke("Fayl oxunur…")
            when (DocFormat.fromExtension(entity.extension)) {
                DocFormat.TXT -> TxtEngine.read(file, onProgress)
                DocFormat.MD -> OfficeFormatParsers.readMarkdown(file)
                DocFormat.RTF -> OfficeFormatParsers.readRtf(file)
                DocFormat.ODT -> OfficeFormatParsers.readOdt(file)
                DocFormat.DOC -> OfficeFormatParsers.readLegacyBinaryAsDocx(file, "DOC")
                else -> DocxEngine.read(file, onProgress)
            }
        } catch (_: Throwable) {
            DocxContent(listOf(DocParagraph(text = "Sənədi oxumaq mümkün olmadı.")))
        }
    }

    suspend fun saveDocxOrTxt(entity: DocumentEntity, content: DocxContent): DocumentEntity =
        withContext(Dispatchers.IO) {
            val fmt = DocFormat.fromExtension(entity.extension)
            val saveAsDocx = fmt.isLegacyReadConversion
            val file = if (saveAsDocx) uniqueFile(entity.title, "docx") else File(entity.localPath)
            when (if (saveAsDocx) DocFormat.DOCX else fmt) {
                DocFormat.TXT -> TxtEngine.write(file, content)
                DocFormat.MD -> OfficeFormatParsers.writeMarkdown(file, content)
                else -> DocxEngine.write(file, content)
            }
            val now = System.currentTimeMillis()
            val snippet = content.toPlainText().lineSequence().firstOrNull { it.isNotBlank() }?.take(80).orEmpty()
            val updated = entity.copy(
                fileName = file.name,
                extension = if (saveAsDocx) "docx" else entity.extension,
                localPath = file.absolutePath,
                sizeBytes = file.length(),
                pageOrItemCount = content.stats().pageCount,
                previewSnippet = snippet.ifBlank { "${content.wordCount()} söz" },
                updatedAt = now,
                lastOpenedAt = now,
            )
            dao.update(updated)
            updated
        }

    suspend fun loadSpreadsheet(
        entity: DocumentEntity,
        onProgress: ((String) -> Unit)? = null,
    ): SpreadsheetData = withContext(Dispatchers.IO) {
        try {
            val file = File(entity.localPath)
            if (!file.exists()) return@withContext XlsxEngine.emptySheet()
            onProgress?.invoke("Cədvəl oxunur…")
            when (DocFormat.fromExtension(entity.extension)) {
                DocFormat.CSV, DocFormat.TSV -> CsvEngine.read(file, onProgress)
                DocFormat.ODS -> OfficeFormatParsers.readOds(file)
                DocFormat.XLS -> OfficeFormatParsers.readLegacySpreadsheetFallback(file)
                else -> XlsxEngine.read(file, onProgress)
            }
        } catch (_: Throwable) {
            XlsxEngine.emptySheet()
        }
    }

    suspend fun saveSpreadsheet(entity: DocumentEntity, data: SpreadsheetData): DocumentEntity =
        withContext(Dispatchers.IO) {
            val fmt = DocFormat.fromExtension(entity.extension)
            val saveAsXlsx = fmt.isLegacyReadConversion
            val file = if (saveAsXlsx) uniqueFile(entity.title, "xlsx") else File(entity.localPath)
            when (if (saveAsXlsx) DocFormat.XLSX else fmt) {
                DocFormat.CSV, DocFormat.TSV -> CsvEngine.write(file, data)
                else -> XlsxEngine.write(file, data)
            }
            val now = System.currentTimeMillis()
            val updated = entity.copy(
                fileName = file.name,
                extension = if (saveAsXlsx) "xlsx" else entity.extension,
                localPath = file.absolutePath,
                sizeBytes = file.length(),
                pageOrItemCount = data.rowCount,
                previewSnippet = "${data.rowCount} sətir × ${data.colCount} sütun",
                updatedAt = now,
                lastOpenedAt = now,
            )
            dao.update(updated)
            updated
        }

    suspend fun loadPptx(
        entity: DocumentEntity,
        onProgress: ((String) -> Unit)? = null,
    ): PptxContent = withContext(Dispatchers.IO) {
        try {
            val file = File(entity.localPath)
            if (!file.exists()) return@withContext PptxEngine.defaultPresentation()
            onProgress?.invoke("Təqdimat oxunur…")
            when (DocFormat.fromExtension(entity.extension)) {
                DocFormat.ODP -> OfficeFormatParsers.readOdp(file)
                DocFormat.PPT -> OfficeFormatParsers.readLegacyPptFallback(file)
                else -> PptxEngine.read(file, onProgress)
            }
        } catch (_: Throwable) {
            PptxEngine.defaultPresentation()
        }
    }

    suspend fun savePptx(entity: DocumentEntity, content: PptxContent): DocumentEntity =
        withContext(Dispatchers.IO) {
            val fmt = DocFormat.fromExtension(entity.extension)
            val saveAsPptx = fmt.isLegacyReadConversion
            val file = if (saveAsPptx) uniqueFile(entity.title, "pptx") else File(entity.localPath)
            PptxEngine.write(file, content)
            val now = System.currentTimeMillis()
            val updated = entity.copy(
                fileName = file.name,
                extension = if (saveAsPptx) "pptx" else entity.extension,
                localPath = file.absolutePath,
                sizeBytes = file.length(),
                pageOrItemCount = content.slides.size,
                previewSnippet = "${content.slides.size} slayd • ${content.slides.firstOrNull()?.title.orEmpty()}",
                updatedAt = now,
                lastOpenedAt = now,
            )
            dao.update(updated)
            updated
        }

    suspend fun convertToPdf(
        entity: DocumentEntity,
        watermark: WatermarkConfig = prefs.load().watermark,
        addAsDocument: Boolean = true,
        onProgress: ((String) -> Unit)? = null,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val format = DocFormat.fromExtension(entity.extension)
        if (format == DocFormat.PDF) return@withContext entity

        val outFile = if (addAsDocument) uniqueFile("${entity.title}_PDF", "pdf")
        else File(exportsDir, "${sanitizeFileName(entity.title)}.pdf")

        try {
            onProgress?.invoke("PDF çevrilməsi hazırlanır…")
            when {
                format.isWordLike -> PdfExportEngine.exportDocxToPdf(outFile, entity.title, loadDocxOrTxt(entity, onProgress), watermark)
                format.isSheetLike -> PdfExportEngine.exportSpreadsheetToPdf(outFile, entity.title, loadSpreadsheet(entity, onProgress), watermark, includeChart = true)
                format.isSlideLike -> PdfExportEngine.exportPptxToPdf(outFile, entity.title, loadPptx(entity, onProgress), watermark)
                else -> return@withContext entity
            }
            onProgress?.invoke("PDF faylı yazılır…")
            insertPdfEntity(outFile, "${entity.title} (PDF)", entity.folderName, "${format.label} faylından çevrilib", addAsDocument)
        } catch (_: Throwable) {
            null
        }
    }

    // ==================== PDF TOOLKIT ====================

    suspend fun mergePdfs(docs: List<DocumentEntity>, outputTitle: String): DocumentEntity? = withContext(Dispatchers.IO) {
        val files = docs.filter { !it.isEncrypted }.map { File(it.localPath) }.filter { it.exists() }
        if (files.size < 2) return@withContext null
        val outFile = uniqueFile(outputTitle.ifBlank { "Birlesdirilmis_PDF" }, "pdf")
        val ok = PdfToolkitEngine.mergePdfs(files, outFile, prefs.load().watermark)
        if (!ok) return@withContext null
        insertPdfEntity(outFile, outputTitle.ifBlank { "Birləşdirilmiş PDF" }, "Şəxsi", "${files.size} PDF birləşdirilib", true)
    }

    suspend fun splitPdf(sourceDoc: DocumentEntity, pageIndices: List<Int>, outputTitle: String): DocumentEntity? =
        withContext(Dispatchers.IO) {
            val outFile = uniqueFile(outputTitle.ifBlank { "${sourceDoc.title}_ayrilmis" }, "pdf")
            val ok = PdfToolkitEngine.splitPdf(File(sourceDoc.localPath), pageIndices, outFile, prefs.load().watermark)
            if (!ok) return@withContext null
            insertPdfEntity(
                outFile,
                outputTitle.ifBlank { "${sourceDoc.title} (Səhifələr)" },
                sourceDoc.folderName,
                "${pageIndices.size} səhifə ayrılıb",
                true,
            )
        }

    suspend fun imagesToPdf(
        uris: List<Uri>,
        title: String,
        filter: ScanFilter,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val outFile = uniqueFile(title.ifBlank { "Skan_PDF" }, "pdf")
        val ok = PdfToolkitEngine.imagesToPdf(context, uris, outFile, filter, prefs.load().watermark)
        if (!ok) return@withContext null
        insertPdfEntity(
            outFile,
            title.ifBlank { "Skan edilmiş PDF" },
            "Şəxsi",
            "${uris.size} şəkil • ${filter.labelAz}",
            true,
        )
    }

    suspend fun applyStampToPdf(
        sourceDoc: DocumentEntity,
        stampBitmap: Bitmap,
        pageIndex: Int,
        xFraction: Float,
        yFraction: Float,
        widthFraction: Float,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val outFile = uniqueFile("${sourceDoc.title}_imzali", "pdf")
        val ok = PdfToolkitEngine.stampPdf(
            source = File(sourceDoc.localPath),
            outputFile = outFile,
            overlay = StampOverlay(stampBitmap, pageIndex, xFraction, yFraction, widthFraction),
        )
        if (!ok) return@withContext null
        val pages = PdfRenderHelper.pageCount(outFile).coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val existingTags = sourceDoc.tagList().toMutableSet().apply { add("İmzalı") }
        val newEntity = DocumentEntity(
            title = "${sourceDoc.title} (İmzalı)",
            fileName = outFile.name,
            extension = "pdf",
            localPath = outFile.absolutePath,
            sizeBytes = outFile.length(),
            folderName = sourceDoc.folderName,
            tagsCsv = existingTags.joinToString(","),
            signatureCount = sourceDoc.signatureCount + 1,
            pageOrItemCount = pages,
            previewSnippet = "İmza/möhür əlavə edilib • $pages səhifə",
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now,
        )
        val id = dao.insert(newEntity)
        newEntity.copy(id = id)
    }

    suspend fun applyWatermarkToExistingPdf(sourceDoc: DocumentEntity, config: WatermarkConfig): DocumentEntity? =
        withContext(Dispatchers.IO) {
            val outFile = uniqueFile("${sourceDoc.title}_watermark", "pdf")
            val ok = PdfToolkitEngine.applyWatermarkToPdf(File(sourceDoc.localPath), outFile, config)
            if (!ok) return@withContext null
            insertPdfEntity(outFile, "${sourceDoc.title} (Su nişanlı)", sourceDoc.folderName, "Su nişanı: ${config.text}", true)
        }

    suspend fun applyPdfTextEdits(
        sourceDoc: DocumentEntity,
        effectiveSourceFile: File,
        edits: List<PdfTextEdit>,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        if (edits.isEmpty() || !effectiveSourceFile.exists()) return@withContext null
        val outFile = uniqueFile("${sourceDoc.title}_redakte", "pdf")
        val ok = PdfTextEditEngine.applyTextEdits(context, effectiveSourceFile, outFile, edits)
        if (!ok) return@withContext null
        insertPdfEntity(
            outFile,
            "${sourceDoc.title} (Redaktəli)",
            sourceDoc.folderName,
            "${edits.size} mətn dəyişikliyi saxlanıldı",
            true,
        )
    }

    suspend fun rotatePdfPage(
        sourceDoc: DocumentEntity,
        effectiveSourceFile: File,
        pageIndex: Int,
        deltaDegrees: Int,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val outFile = uniqueFile("${sourceDoc.title}_cevrilmis", "pdf")
        val ok = PdfTextEditEngine.rotatePage(context, effectiveSourceFile, outFile, pageIndex, deltaDegrees)
        if (!ok) return@withContext null
        insertPdfEntity(outFile, "${sourceDoc.title} (Çevrilmiş)", sourceDoc.folderName, "Səhifə ${pageIndex + 1} çevrildi", true)
    }

    suspend fun deletePdfPage(
        sourceDoc: DocumentEntity,
        effectiveSourceFile: File,
        pageIndex: Int,
    ): DocumentEntity? = withContext(Dispatchers.IO) {
        val outFile = uniqueFile("${sourceDoc.title}_yenis", "pdf")
        val ok = PdfTextEditEngine.deletePage(context, effectiveSourceFile, outFile, pageIndex)
        if (!ok) return@withContext null
        insertPdfEntity(outFile, "${sourceDoc.title} (Yenilənmiş)", sourceDoc.folderName, "Səhifə ${pageIndex + 1} silindi", true)
    }

    // ==================== AES-256 LOCAL ENCRYPTION ====================

    suspend fun encryptPdfDocument(doc: DocumentEntity, password: String): DocumentEntity? = withContext(Dispatchers.IO) {
        val src = File(doc.localPath)
        if (!src.exists() || doc.isEncrypted) return@withContext null
        return@withContext try {
            val encFile = File(docsDir, "${src.nameWithoutExtension}.qenc")
            PdfCryptoEngine.encryptFile(src, encFile, password)
            src.delete()
            val updated = doc.copy(
                fileName = encFile.name,
                localPath = encFile.absolutePath,
                sizeBytes = encFile.length(),
                isEncrypted = true,
                previewSnippet = "AES-256 parol ilə qorunur",
                updatedAt = System.currentTimeMillis(),
            )
            dao.update(updated)
            updated
        } catch (_: Exception) {
            null
        }
    }

    suspend fun decryptPdfToTemp(doc: DocumentEntity, password: String): File? = withContext(Dispatchers.IO) {
        val encFile = File(doc.localPath)
        if (!encFile.exists()) return@withContext null
        val tempPdf = File(exportsDir, "unlocked_${doc.id}_${System.currentTimeMillis()}.pdf")
        val ok = PdfCryptoEngine.decryptToFile(encFile, tempPdf, password)
        if (ok) tempPdf else null
    }

    suspend fun removeEncryption(doc: DocumentEntity, password: String): DocumentEntity? = withContext(Dispatchers.IO) {
        val encFile = File(doc.localPath)
        val plainFile = uniqueFile(doc.title, "pdf")
        val ok = PdfCryptoEngine.decryptToFile(encFile, plainFile, password)
        if (!ok) return@withContext null
        encFile.delete()
        val updated = doc.copy(
            fileName = plainFile.name,
            localPath = plainFile.absolutePath,
            sizeBytes = plainFile.length(),
            isEncrypted = false,
            previewSnippet = "Parol kilidi açıldı",
            updatedAt = System.currentTimeMillis(),
        )
        dao.update(updated)
        updated
    }

    // ==================== STAMPS & SIGNATURES ====================

    suspend fun saveStampBitmap(name: String, kind: String, bitmap: Bitmap): SavedStampEntity = withContext(Dispatchers.IO) {
        val file = File(stampsDir, "${kind.lowercase()}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val entity = SavedStampEntity(
            name = name.ifBlank { if (kind == "SIGNATURE") "İmza" else "Möhür" },
            kind = kind,
            filePath = file.absolutePath,
        )
        val id = dao.insertSavedStamp(entity)
        entity.copy(id = id)
    }

    suspend fun deleteSavedStamp(stamp: SavedStampEntity) = withContext(Dispatchers.IO) {
        runCatching { File(stamp.filePath).delete() }
        dao.deleteSavedStamp(stamp)
    }

    // ==================== SHARE, PRINT & EXPORT ====================

    fun shareDocument(entity: DocumentEntity, overrideFile: File? = null) {
        try {
            val file = overrideFile ?: File(entity.localPath)
            if (!file.exists()) return
            val format = DocFormat.fromExtension(entity.extension)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (entity.isEncrypted && overrideFile == null) "application/octet-stream" else format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, entity.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Sənədi paylaş").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        } catch (_: Throwable) {
            // Ignored safely — caller shows Snackbar if needed
        }
    }

    suspend fun printDocument(entity: DocumentEntity, decryptedFile: File? = null): Boolean {
        val pdfFile: File = when {
            decryptedFile != null && decryptedFile.exists() -> decryptedFile
            DocFormat.fromExtension(entity.extension) == DocFormat.PDF -> File(entity.localPath)
            else -> {
                val tempPdf = convertToPdf(entity, prefs.load().watermark, addAsDocument = false) ?: return false
                File(tempPdf.localPath)
            }
        }
        withContext(Dispatchers.Main) {
            PdfToolkitEngine.printPdfFile(context, pdfFile, entity.title)
        }
        return true
    }

    suspend fun exportToUri(entity: DocumentEntity, targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(entity.localPath)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                file.inputStream().use { input -> copyBounded(input, out, Long.MAX_VALUE) }
            } ?: return@withContext false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createCameraTempUri(): Uri {
        val photo = File(exportsDir, "scan_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
    }

    // ==================== FOLDERS, TAGS, TRASH & SEARCH ====================

    suspend fun createFolder(name: String, colorHex: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        dao.insertFolder(FolderEntity(name = clean, colorHex = colorHex))
    }

    suspend fun deleteFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        dao.deleteFolder(folder)
    }

    suspend fun updateTags(docId: Long, tags: List<String>) = withContext(Dispatchers.IO) {
        dao.updateTags(docId, tags.distinct().joinToString(","), System.currentTimeMillis())
    }

    suspend fun recordSearch(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length >= 2) dao.insertSearch(RecentSearchEntity(clean, System.currentTimeMillis()))
    }

    suspend fun clearRecentSearches() = withContext(Dispatchers.IO) { dao.clearRecentSearches() }

    suspend fun markOpened(id: Long) = withContext(Dispatchers.IO) { dao.markOpened(id, System.currentTimeMillis()) }

    suspend fun toggleFavorite(entity: DocumentEntity) = withContext(Dispatchers.IO) { dao.setFavorite(entity.id, !entity.isFavorite) }

    suspend fun rename(entity: DocumentEntity, newTitle: String) = withContext(Dispatchers.IO) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return@withContext
        dao.update(entity.copy(title = clean, updatedAt = System.currentTimeMillis()))
    }

    suspend fun moveToFolder(entity: DocumentEntity, folderName: String) = withContext(Dispatchers.IO) {
        dao.moveToFolder(entity.id, folderName, System.currentTimeMillis())
    }

    suspend fun updatePdfNotes(id: Long, notes: String) = withContext(Dispatchers.IO) {
        dao.updatePdfNotes(id, notes, System.currentTimeMillis())
    }

    suspend fun moveToTrash(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        dao.moveToTrash(entity.id, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        dao.restoreFromTrash(entity.id)
    }

    suspend fun permanentlyDelete(entity: DocumentEntity) = withContext(Dispatchers.IO) {
        runCatching { File(entity.localPath).delete() }
        dao.deleteById(entity.id)
    }

    suspend fun emptyTrash(): Int = withContext(Dispatchers.IO) {
        val trashed = dao.getTrashedOnce()
        trashed.forEach { runCatching { File(it.localPath).delete() } }
        dao.clearTrashRecords()
        trashed.size
    }

    suspend fun clearExportCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        exportsDir.listFiles()?.forEach { f ->
            freed += f.length()
            f.delete()
        }
        freed
    }

    private suspend fun insertPdfEntity(
        outFile: File,
        title: String,
        folderName: String,
        snippetPrefix: String,
        persist: Boolean,
    ): DocumentEntity {
        val pages = PdfRenderHelper.pageCount(outFile).coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val pdfEntity = DocumentEntity(
            title = title,
            fileName = outFile.name,
            extension = "pdf",
            localPath = outFile.absolutePath,
            sizeBytes = outFile.length(),
            folderName = folderName,
            pageOrItemCount = pages,
            previewSnippet = "$snippetPrefix • $pages səhifə",
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now,
        )
        return if (persist) {
            val id = dao.insert(pdfEntity)
            pdfEntity.copy(id = id)
        } else pdfEntity
    }

    /** Copies streams in small chunks and refuses files larger than [maxBytes] (returns false). */
    private fun copyBounded(input: java.io.InputStream, output: java.io.OutputStream, maxBytes: Long): Boolean {
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return false
            output.write(buffer, 0, read)
        }
        output.flush()
        return true
    }

    private fun uniqueFile(baseTitle: String, ext: String): File {
        val safe = sanitizeFileName(baseTitle)
        var candidate = File(docsDir, "$safe.$ext")
        var counter = 1
        while (candidate.exists()) {
            candidate = File(docsDir, "${safe}_$counter.$ext")
            counter++
        }
        return candidate
    }

    private fun sanitizeFileName(raw: String): String {
        val replaced = raw
            .replace("ə", "e").replace("Ə", "E")
            .replace("ğ", "g").replace("Ğ", "G")
            .replace("ş", "s").replace("Ş", "S")
            .replace("ç", "c").replace("Ç", "C")
            .replace("ö", "o").replace("Ö", "O")
            .replace("ü", "u").replace("Ü", "U")
            .replace("ı", "i").replace("İ", "I")
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
        return replaced.ifBlank { "sened" }.take(40)
    }

    companion object {
        /** Largest file accepted from the system picker; parsers apply their own tighter limits. */
        const val MAX_IMPORT_BYTES: Long = 128L * 1024 * 1024
    }
}
