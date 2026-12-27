package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocRun
import com.example.core.docengine.DocTable
import com.example.core.docengine.DocxContent
import com.example.core.docengine.DocxEngine
import com.example.core.docengine.MathNode
import com.example.core.docengine.PageSizePreset
import com.example.core.docengine.PdfCryptoEngine
import com.example.core.docengine.PdfTextEdit
import com.example.core.docengine.PdfTextEditEngine
import com.example.data.templates.AzerbaijaniTemplates
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to API 36 for Robolectric 4.16.1 compatibility
class QuadDocRobolectricTest {

    @Test
    fun `app name and 25 plus unique Azerbaijani templates are valid`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("QuadDoc", ctx.getString(R.string.app_name))
        assertTrue("Expected 25+ templates, got ${AzerbaijaniTemplates.all.size}", AzerbaijaniTemplates.all.size >= 25)
        val uniqueIds = AzerbaijaniTemplates.all.map { it.id }.toSet()
        assertEquals(AzerbaijaniTemplates.all.size, uniqueIds.size)
    }

    @Test
    fun `docx full round trip preserves matrices fractions tables mixed runs page breaks and header footer`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val file = File(ctx.cacheDir, "test_math_roundtrip.docx")
        val original = DocxContent(
            headerText = "Üst başlıq test",
            footerText = "Alt yazı test",
            pageSize = PageSizePreset.LETTER,
            paragraphs = listOf(
                DocParagraph(text = "Matris Sınağı", headingLevel = 1),
                DocParagraph(
                    runs = listOf(
                        DocRun("Normal ", isBold = false),
                        DocRun("Qalın", isBold = true, textColorHex = "DC2626"),
                        DocRun(" və ", isBold = false),
                        DocRun("x²", isSuperscript = true),
                    )
                ),
                DocParagraph(
                    mathNode = MathNode.Matrix(
                        rows = listOf(
                            listOf(MathNode.Text("10"), MathNode.Text("-3")),
                            listOf(MathNode.Text("4"), MathNode.Text("7")),
                        ),
                        openDelim = "[",
                        closeDelim = "]",
                    )
                ),
                DocParagraph(
                    mathNode = MathNode.Fraction(MathNode.Text("a+b"), MathNode.Text("c-d"))
                ),
                DocParagraph(isPageBreak = true),
                DocParagraph(
                    table = DocTable(
                        rows = listOf(
                            listOf("Ad", "Qiymət"),
                            listOf("Əhməd", "150 ₼"),
                        ),
                        headerColorHex = "0F2B46",
                    )
                ),
            ),
        )

        DocxEngine.write(file, original)
        assertTrue(file.exists() && file.length() > 0L)

        val readBack = DocxEngine.read(file)
        assertEquals("Üst başlıq test", readBack.headerText)
        assertEquals("Alt yazı test", readBack.footerText)
        assertEquals(PageSizePreset.LETTER, readBack.pageSize)

        val matrixPara = readBack.paragraphs.firstOrNull { it.mathNode is MathNode.Matrix }
        assertNotNull("Expected matrix to round-trip from DOCX", matrixPara)
        val matrix = matrixPara!!.mathNode as MathNode.Matrix
        assertEquals("[", matrix.openDelim)
        assertEquals("]", matrix.closeDelim)
        assertEquals("10", matrix.rows[0][0].toReadableText())
        assertEquals("-3", matrix.rows[0][1].toReadableText())
        assertEquals("7", matrix.rows[1][1].toReadableText())

        val fracPara = readBack.paragraphs.firstOrNull { it.mathNode is MathNode.Fraction }
        assertNotNull("Expected fraction to round-trip from DOCX", fracPara)

        assertTrue("Expected page break to round-trip", readBack.paragraphs.any { it.isPageBreak })

        val tblPara = readBack.paragraphs.firstOrNull { it.table != null }
        assertNotNull("Expected table to round-trip", tblPara)
        assertEquals("Əhməd", tblPara!!.table!!.rows[1][0])
        assertEquals("150 ₼", tblPara.table.rows[1][1])

        val mixedRunsPara = readBack.paragraphs.firstOrNull { it.runs.size >= 3 }
        assertNotNull("Expected mixed inline runs to round-trip", mixedRunsPara)
        assertTrue(mixedRunsPara!!.runs.any { it.isBold && it.textColorHex == "DC2626" })
        assertTrue(mixedRunsPara.runs.any { it.isSuperscript })

        file.delete()
    }

    @Test
    fun `pdfbox text extract edit search rotate and delete work end to end`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val srcPdf = File(ctx.cacheDir, "test_src.pdf")
        val editedPdf = File(ctx.cacheDir, "test_edited.pdf")
        val rotatedPdf = File(ctx.cacheDir, "test_rotated.pdf")
        val trimmedPdf = File(ctx.cacheDir, "test_trimmed.pdf")

        // Create a real 2-page PDF with vector text
        PDDocument().use { doc ->
            val p1 = PDPage()
            val p2 = PDPage()
            doc.addPage(p1)
            doc.addPage(p2)
            PDPageContentStream(doc, p1).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 14f)
                cs.newLineAtOffset(72f, 700f)
                cs.showText("Hello QuadDoc Original")
                cs.endText()
            }
            PDPageContentStream(doc, p2).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 14f)
                cs.newLineAtOffset(72f, 700f)
                cs.showText("Second Page Content")
                cs.endText()
            }
            doc.save(srcPdf)
        }

        // Extract text blocks with coordinates
        val blocks = PdfTextEditEngine.extractTextBlocks(ctx, srcPdf, 0)
        assertTrue("Expected extracted blocks on page 1", blocks.isNotEmpty())
        val firstBlock = blocks.first()
        assertTrue(firstBlock.text.contains("QuadDoc"))

        // Search across pages
        val (hitPages, hitCount) = PdfTextEditEngine.searchText(ctx, srcPdf, "Second Page")
        assertEquals(listOf(1), hitPages)
        assertEquals(1, hitCount)

        // Direct text edit & save
        val okEdit = PdfTextEditEngine.applyTextEdits(
            context = ctx,
            sourcePdf = srcPdf,
            outputPdf = editedPdf,
            edits = listOf(
                PdfTextEdit(
                    originalBlock = firstBlock,
                    pageIndex = 0,
                    newText = "Updated QuadDoc Text",
                    xFrac = firstBlock.xFrac,
                    yFrac = firstBlock.yFrac,
                    widthFrac = firstBlock.widthFrac,
                    heightFrac = firstBlock.heightFrac,
                    fontSizePt = 14f,
                )
            ),
        )
        assertTrue("applyTextEdits should succeed", okEdit)
        val (_, updatedHits) = PdfTextEditEngine.searchText(ctx, editedPdf, "Updated QuadDoc")
        assertTrue("Updated text should be searchable in saved PDF", updatedHits >= 1)

        // Rotate page 0
        assertTrue(PdfTextEditEngine.rotatePage(ctx, editedPdf, rotatedPdf, 0, 90))
        PDDocument.load(rotatedPdf).use { doc ->
            assertEquals(90, doc.getPage(0).rotation)
        }

        // Delete page 1 (2 pages -> 1 page)
        assertTrue(PdfTextEditEngine.deletePage(ctx, rotatedPdf, trimmedPdf, 1))
        PDDocument.load(trimmedPdf).use { doc ->
            assertEquals(1, doc.numberOfPages)
        }

        // Cannot delete last remaining page
        assertFalse(PdfTextEditEngine.deletePage(ctx, trimmedPdf, File(ctx.cacheDir, "nope.pdf"), 0))

        srcPdf.delete(); editedPdf.delete(); rotatedPdf.delete(); trimmedPdf.delete()
    }

    @Test
    fun `pdf AES-256 encryption decrypts with valid password and rejects wrong password`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val plain = File(ctx.cacheDir, "plain.pdf").apply { writeText("QuadDoc AES-256 test payload") }
        val enc = File(ctx.cacheDir, "secret.qenc")
        val decOk = File(ctx.cacheDir, "dec_ok.pdf")
        val decFail = File(ctx.cacheDir, "dec_fail.pdf")

        PdfCryptoEngine.encryptFile(plain, enc, "Baku2026!")
        assertTrue(enc.exists() && enc.length() > plain.length())

        assertFalse(PdfCryptoEngine.decryptToFile(enc, decFail, "WrongPassword"))
        assertTrue(PdfCryptoEngine.decryptToFile(enc, decOk, "Baku2026!"))
        assertEquals("QuadDoc AES-256 test payload", decOk.readText())

        plain.delete(); enc.delete(); decOk.delete(); decFail.delete()
    }

    @Test
    fun `docx embedded images round trip as real word media parts`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val file = File(ctx.cacheDir, "test_image_roundtrip.docx")
        // Valid 1x1 PNG.
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
        )
        val image = com.example.core.docengine.DocImage(
            bytes = png,
            widthPx = 320,
            heightPx = 180,
            mimeType = "image/png",
            name = "diaqram.png",
        )
        val original = DocxContent(
            paragraphs = listOf(
                DocParagraph(text = "Şəkildən əvvəl"),
                DocParagraph(image = image, alignment = com.example.core.docengine.ParagraphAlignment.CENTER),
                DocParagraph(text = "Şəkildən sonra"),
            ),
        )

        DocxEngine.write(file, original)

        java.util.zip.ZipFile(file).use { zip ->
            assertNotNull("Expected word/media/image1.png", zip.getEntry("word/media/image1.png"))
            val rels = zip.getInputStream(zip.getEntry("word/_rels/document.xml.rels"))
                .bufferedReader().use { it.readText() }
            assertTrue("Expected image relationship", rels.contains("relationships/image"))
            assertTrue("Expected media/image1.png target", rels.contains("Target=\"media/image1.png\""))
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml"))
                .bufferedReader().use { it.readText() }
            assertTrue("Expected inline drawing", docXml.contains("<wp:inline"))
            assertTrue("Expected r:embed reference", docXml.contains("r:embed=\"rId5\""))
        }

        val readBack = DocxEngine.read(file)
        val imgPara = readBack.paragraphs.firstOrNull { it.image != null }
        assertNotNull("Expected the picture to be read back", imgPara)
        val img = imgPara!!.image!!
        assertTrue("Image bytes should survive the round trip", img.bytes.contentEquals(png))
        assertEquals(320, img.widthPx)
        assertEquals(180, img.heightPx)
        assertEquals("image/png", img.mimeType)

        // Surrounding text paragraphs must survive alongside the picture.
        assertTrue(readBack.paragraphs.any { it.text.contains("Şəkildən əvvəl") })
        assertTrue(readBack.paragraphs.any { it.text.contains("Şəkildən sonra") })
        // Pictures should not be counted as words/characters in document statistics.
        assertEquals(4, readBack.wordCount())

        file.delete()
    }

    @Test
    fun `docx writer keeps repeated image references valid`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val file = File(ctx.cacheDir, "test_image_dedupe.docx")
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
        )
        val image = com.example.core.docengine.DocImage(bytes = png, widthPx = 100, heightPx = 100, mimeType = "image/png")
        DocxEngine.write(
            file,
            DocxContent(paragraphs = listOf(DocParagraph(image = image), DocParagraph(image = image))),
        )
        val readBack = DocxEngine.read(file)
        assertEquals(2, readBack.paragraphs.count { it.image != null })
        file.delete()
    }
}
