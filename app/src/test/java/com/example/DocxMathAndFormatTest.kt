package com.example

import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocRun
import com.example.core.docengine.DocTable
import com.example.core.docengine.DocxContent
import com.example.core.docengine.MathNode
import com.example.core.docengine.PageSizePreset
import com.example.core.docengine.QuickMathParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocxMathAndFormatTest {

    @Test
    fun `quick math parser parses bracket matrix with rows and columns`() {
        val node = QuickMathParser.parse("matrix[1, 2; 3, 4]")
        assertTrue(node is MathNode.Matrix)
        val matrix = node as MathNode.Matrix
        assertEquals("[", matrix.openDelim)
        assertEquals("]", matrix.closeDelim)
        assertEquals(2, matrix.rows.size)
        assertEquals("1", matrix.rows[0][0].toReadableText())
        assertEquals("4", matrix.rows[1][1].toReadableText())
    }

    @Test
    fun `quick math parser parses determinant with vertical bars`() {
        val node = QuickMathParser.parse("det|a, b; c, d|")
        assertTrue(node is MathNode.Matrix)
        val det = node as MathNode.Matrix
        assertEquals("|", det.openDelim)
        assertEquals("|", det.closeDelim)
        assertEquals("b", det.rows[0][1].toReadableText())
        assertEquals("c", det.rows[1][0].toReadableText())
    }

    @Test
    fun `quick math parser parses fraction radical sum and integral`() {
        val frac = QuickMathParser.parse("frac(a + b, c)")
        assertTrue(frac is MathNode.Fraction)
        assertEquals("a + b", (frac as MathNode.Fraction).numerator.toReadableText())
        assertEquals("c", frac.denominator.toReadableText())

        val rad = QuickMathParser.parse("sqrt(x^2)")
        assertTrue(rad is MathNode.Radical)

        val sum = QuickMathParser.parse("sum(i=1, n, i^2)")
        assertTrue(sum is MathNode.Nary)
        assertEquals("∑", (sum as MathNode.Nary).operator)
        assertEquals("i=1", sum.lower?.toReadableText())
        assertEquals("n", sum.upper?.toReadableText())

        val integral = QuickMathParser.parse("int(0, 1, x dx)")
        assertTrue(integral is MathNode.Nary)
        assertEquals("∫", (integral as MathNode.Nary).operator)
    }

    @Test
    fun `matrix serializes to valid OMML XML`() {
        val matrix = MathNode.Matrix(
            rows = listOf(
                listOf(MathNode.Text("2"), MathNode.Text("-1")),
                listOf(MathNode.Text("5"), MathNode.Text("3")),
            ),
            openDelim = "[",
            closeDelim = "]",
        )
        val xml = matrix.toOmmlXml()
        assertTrue(xml.contains("<m:d>"))
        assertTrue(xml.contains("<m:begChr m:val=\"[\"/>"))
        assertTrue(xml.contains("<m:m>"))
        assertTrue(xml.contains("<m:mr>"))
        assertTrue(xml.contains("-1"))
        assertNotNull(matrix.toSimpleMatrixOrNull())
    }

    @Test
    fun `explicit page breaks split document into discrete pages`() {
        val content = DocxContent(
            headerText = "QuadDoc Başlıq",
            footerText = "Alt Yazı",
            pageSize = PageSizePreset.A4,
            paragraphs = listOf(
                DocParagraph(text = "Səhifə 1 başlığı", headingLevel = 1),
                DocParagraph(text = "Birinci səhifənin mətni."),
                DocParagraph(isPageBreak = true),
                DocParagraph(text = "Səhifə 2 başlığı", headingLevel = 1),
                DocParagraph(
                    table = DocTable(
                        rows = listOf(listOf("A", "B"), listOf("1", "2"))
                    )
                ),
            ),
        )
        val pages = content.paginate()
        assertEquals(2, pages.size)
        assertEquals(2, pages[0].size)
        assertEquals(2, pages[1].size)
        val stats = content.stats()
        assertEquals(2, stats.pageCount)
        assertEquals(1, stats.tableCount)
        assertFalse(stats.wordCount == 0)
    }

    @Test
    fun `auto pagination splits long document into multiple A4 pages`() {
        val many = (1..90).map { DocParagraph(text = "Abzas nömrə $it: Azərbaycan dilində test mətni — ə ğ ş ç ı İ ö ü ₼.") }
        val content = DocxContent(paragraphs = many)
        val pages = content.paginate()
        assertTrue("Expected at least 3 pages, got ${pages.size}", pages.size >= 3)
    }

    @Test
    fun `mixed inline runs compute effectiveText properly`() {
        val p = DocParagraph(
            runs = listOf(
                DocRun("A", isBold = true, isItalic = true),
                DocRun("⁻¹", isSuperscript = true),
                DocRun(" · A = I", textColorHex = "00A47B"),
            )
        )
        assertEquals("A⁻¹ · A = I", p.effectiveText())
    }
}
