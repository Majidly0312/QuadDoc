package com.example.core.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CsvTeal
import com.example.ui.theme.CsvTealDark
import com.example.ui.theme.CsvTintDark
import com.example.ui.theme.CsvTintLight
import com.example.ui.theme.DocxBlue
import com.example.ui.theme.DocxBlueDark
import com.example.ui.theme.DocxTintDark
import com.example.ui.theme.DocxTintLight
import com.example.ui.theme.PdfRed
import com.example.ui.theme.PdfRedDark
import com.example.ui.theme.PdfTintDark
import com.example.ui.theme.PdfTintLight
import com.example.ui.theme.PptxOrange
import com.example.ui.theme.PptxOrangeDark
import com.example.ui.theme.PptxTintDark
import com.example.ui.theme.PptxTintLight
import com.example.ui.theme.TxtIndigo
import com.example.ui.theme.TxtIndigoDark
import com.example.ui.theme.TxtTintDark
import com.example.ui.theme.TxtTintLight
import com.example.ui.theme.XlsxGreen
import com.example.ui.theme.XlsxGreenDark
import com.example.ui.theme.XlsxTintDark
import com.example.ui.theme.XlsxTintLight

enum class DocFormat(
    val ext: String,
    val label: String,
    val shortGlyph: String,
    val descriptionAz: String,
    val mimeType: String,
    val accent: Color,
    val accentDeep: Color,
    val lightTint: Color,
    val darkTint: Color,
) {
    DOCX(
        ext = "docx",
        label = "DOCX",
        shortGlyph = "W",
        descriptionAz = "Word sənədi",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        accent = DocxBlue,
        accentDeep = DocxBlueDark,
        lightTint = DocxTintLight,
        darkTint = DocxTintDark,
    ),
    XLSX(
        ext = "xlsx",
        label = "XLSX",
        shortGlyph = "X",
        descriptionAz = "Excel cədvəli",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        accent = XlsxGreen,
        accentDeep = XlsxGreenDark,
        lightTint = XlsxTintLight,
        darkTint = XlsxTintDark,
    ),
    PPTX(
        ext = "pptx",
        label = "PPTX",
        shortGlyph = "P",
        descriptionAz = "Təqdimat",
        mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        accent = PptxOrange,
        accentDeep = PptxOrangeDark,
        lightTint = PptxTintLight,
        darkTint = PptxTintDark,
    ),
    PDF(
        ext = "pdf",
        label = "PDF",
        shortGlyph = "PDF",
        descriptionAz = "PDF sənədi",
        mimeType = "application/pdf",
        accent = PdfRed,
        accentDeep = PdfRedDark,
        lightTint = PdfTintLight,
        darkTint = PdfTintDark,
    ),
    TXT(
        ext = "txt",
        label = "TXT",
        shortGlyph = "T",
        descriptionAz = "Sadə mətn",
        mimeType = "text/plain",
        accent = TxtIndigo,
        accentDeep = TxtIndigoDark,
        lightTint = TxtTintLight,
        darkTint = TxtTintDark,
    ),
    CSV(
        ext = "csv",
        label = "CSV",
        shortGlyph = "CSV",
        descriptionAz = "CSV cədvəli",
        mimeType = "text/csv",
        accent = CsvTeal,
        accentDeep = CsvTealDark,
        lightTint = CsvTintLight,
        darkTint = CsvTintDark,
    );

    companion object {
        fun fromExtension(ext: String?): DocFormat {
            val clean = ext?.trim()?.lowercase()?.removePrefix(".") ?: return TXT
            return entries.firstOrNull { it.ext == clean } ?: TXT
        }

        fun fromFileName(name: String): DocFormat {
            val ext = name.substringAfterLast('.', "")
            return fromExtension(ext)
        }

        fun fromMimeType(mime: String?): DocFormat? {
            if (mime == null) return null
            return when {
                mime.contains("wordprocessingml") -> DOCX
                mime.contains("spreadsheetml") -> XLSX
                mime.contains("presentationml") -> PPTX
                mime == "application/pdf" -> PDF
                mime.contains("csv") || mime.contains("comma-separated") -> CSV
                mime == "text/plain" -> TXT
                else -> null
            }
        }
    }
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

fun xmlEscape(text: String): String {
    val sb = StringBuilder(text.length + 16)
    for (c in text) {
        when (c) {
            '&' -> sb.append("&amp;")
            '<' -> sb.append("&lt;")
            '>' -> sb.append("&gt;")
            '"' -> sb.append("&quot;")
            '\'' -> sb.append("&apos;")
            else -> sb.append(c)
        }
    }
    return sb.toString()
}
