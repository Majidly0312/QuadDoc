package com.example

import com.example.core.docengine.DocTable
import com.example.core.docengine.FormulaEvaluator
import com.example.core.docengine.SpreadsheetData
import com.example.core.model.DocFormat
import com.example.ui.screens.PremiumFeature
import com.example.ui.screens.RewardedUnlockTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardedAndModelTest {

    @Test
    fun `free user requires ad unlock for each single use`() {
        val tracker = RewardedUnlockTracker()
        assertFalse(tracker.canUse(PremiumFeature.PDF_TEXT_EDIT, isPro = false))
        assertFalse(tracker.consumeIfNeeded(PremiumFeature.PDF_TEXT_EDIT, isPro = false))

        tracker.grantOneUse(PremiumFeature.PDF_TEXT_EDIT)
        assertTrue(tracker.canUse(PremiumFeature.PDF_TEXT_EDIT, isPro = false))
        assertEquals(1, tracker.availableUses(PremiumFeature.PDF_TEXT_EDIT))

        // Consume first use succeeds
        assertTrue(tracker.consumeIfNeeded(PremiumFeature.PDF_TEXT_EDIT, isPro = false))
        // Second use re-locks until user watches another ad or goes Pro
        assertFalse(tracker.canUse(PremiumFeature.PDF_TEXT_EDIT, isPro = false))
        assertFalse(tracker.consumeIfNeeded(PremiumFeature.PDF_TEXT_EDIT, isPro = false))
    }

    @Test
    fun `pro user bypasses rewarded ad gate indefinitely`() {
        val tracker = RewardedUnlockTracker()
        repeat(5) {
            assertTrue(tracker.canUse(PremiumFeature.MATH_BUILDER, isPro = true))
            assertTrue(tracker.consumeIfNeeded(PremiumFeature.MATH_BUILDER, isPro = true))
        }
    }

    @Test
    fun `doc table supports cell updates add row and add column`() {
        val t0 = DocTable(rows = listOf(listOf("A", "B"), listOf("1", "2")))
        val t1 = t0.withCell(1, 1, "99").withAddedRow().withAddedColumn()
        assertEquals(3, t1.rowCount)
        assertEquals(3, t1.colCount)
        assertEquals("99", t1.rows[1][1])
    }

    @Test
    fun `spreadsheet formula evaluator computes sum avg median round percent and if`() {
        val sheet = SpreadsheetData(
            rows = listOf(
                listOf("Ad", "Dəyər"),
                listOf("Yanvar", "100"),
                listOf("Fevral", "200"),
                listOf("Mart", "300"),
            )
        )
        assertEquals("600", FormulaEvaluator.evaluate("=SUM(B2:B4)", sheet))
        assertEquals("200", FormulaEvaluator.evaluate("=AVG(B2:B4)", sheet))
        assertEquals("200", FormulaEvaluator.evaluate("=MEDIAN(B2:B4)", sheet))
        assertEquals("16.7%", FormulaEvaluator.evaluate("=PERCENT(B2,SUM(B2:B4))", sheet))
        assertEquals("33.3%", FormulaEvaluator.evaluate("=PERCENT(B3,SUM(B2:B4))", sheet))
        assertEquals("12.35", FormulaEvaluator.evaluate("=ROUND(12.345,2)", sheet))
        assertEquals("BÖYÜK", FormulaEvaluator.evaluate("=IF(B4>150,\"BÖYÜK\",\"KİÇİK\")", sheet))
    }

    @Test
    fun `all 15 supported office and opendocument formats map cleanly`() {
        val wordExts = listOf("docx", "doc", "rtf", "odt", "txt", "md")
        wordExts.forEach { ext ->
            assertTrue("$ext should be word-like", DocFormat.fromExtension(ext).isWordLike)
        }
        val sheetExts = listOf("xlsx", "xls", "ods", "csv", "tsv")
        sheetExts.forEach { ext ->
            assertTrue("$ext should be sheet-like", DocFormat.fromExtension(ext).isSheetLike)
        }
        val slideExts = listOf("pptx", "ppt", "odp")
        slideExts.forEach { ext ->
            assertTrue("$ext should be slide-like", DocFormat.fromExtension(ext).isSlideLike)
        }
        assertEquals(DocFormat.PDF, DocFormat.fromExtension("pdf"))
        assertTrue(DocFormat.fromExtension("doc").isLegacyReadConversion)
        assertFalse(DocFormat.fromExtension("docx").isLegacyReadConversion)
    }
}
