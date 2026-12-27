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
    DOC(
        ext = "doc",
        label = "DOC",
        shortGlyph = "DOC",
        descriptionAz = "Word (köhnə)",
        mimeType = "application/msword",
        accent = DocxBlue,
        accentDeep = DocxBlueDark,
        lightTint = DocxTintLight,
        darkTint = DocxTintDark,
    ),
    RTF(
        ext = "rtf",
        label = "RTF",
        shortGlyph = "RTF",
        descriptionAz = "Zəngin mətn",
        mimeType = "application/rtf",
        accent = DocxBlue,
        accentDeep = DocxBlueDark,
        lightTint = DocxTintLight,
        darkTint = DocxTintDark,
    ),
    ODT(
        ext = "odt",
        label = "ODT",
        shortGlyph = "ODT",
        descriptionAz = "OpenDoc mətn",
        mimeType = "application/vnd.oasis.opendocument.text",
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
    XLS(
        ext = "xls",
        label = "XLS",
        shortGlyph = "XLS",
        descriptionAz = "Excel (köhnə)",
        mimeType = "application/vnd.ms-excel",
        accent = XlsxGreen,
        accentDeep = XlsxGreenDark,
        lightTint = XlsxTintLight,
        darkTint = XlsxTintDark,
    ),
    ODS(
        ext = "ods",
        label = "ODS",
        shortGlyph = "ODS",
        descriptionAz = "OpenDoc cədvəl",
        mimeType = "application/vnd.oasis.opendocument.spreadsheet",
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
    PPT(
        ext = "ppt",
        label = "PPT",
        shortGlyph = "PPT",
        descriptionAz = "PowerPoint (köhnə)",
        mimeType = "application/vnd.ms-powerpoint",
        accent = PptxOrange,
        accentDeep = PptxOrangeDark,
        lightTint = PptxTintLight,
        darkTint = PptxTintDark,
    ),
    ODP(
        ext = "odp",
        label = "ODP",
        shortGlyph = "ODP",
        descriptionAz = "OpenDoc slayd",
        mimeType = "application/vnd.oasis.opendocument.presentation",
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
        shortGlyph = "TXT",
        descriptionAz = "Sadə mətn",
        mimeType = "text/plain",
        accent = TxtIndigo,
        accentDeep = TxtIndigoDark,
        lightTint = TxtTintLight,
        darkTint = TxtTintDark,
    ),
    MD(
        ext = "md",
        label = "MD",
        shortGlyph = "MD",
        descriptionAz = "Markdown qeyd",
        mimeType = "text/markdown",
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
    ),
    TSV(
        ext = "tsv",
        label = "TSV",
        shortGlyph = "TSV",
        descriptionAz = "TSV cədvəli",
        mimeType = "text/tab-separated-values",
        accent = CsvTeal,
        accentDeep = CsvTealDark,
        lightTint = CsvTintLight,
        darkTint = CsvTintDark,
    );

    val isWordLike: Boolean
        get() = this == DOCX || this == DOC || this == RTF || this == ODT || this == TXT || this == MD

    val isSheetLike: Boolean
        get() = this == XLSX || this == XLS || this == ODS || this == CSV || this == TSV

    val isSlideLike: Boolean
        get() = this == PPTX || this == PPT || this == ODP

    val isLegacyReadConversion: Boolean
        get() = this == DOC || this == XLS || this == PPT || this == ODT || this == ODS || this == ODP || this == RTF

    companion object {
        val supportedExtensions: Set<String> = entries.map { it.ext }.toSet()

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
            val m = mime.lowercase()
            return when {
                m.contains("wordprocessingml") -> DOCX
                m == "application/msword" -> DOC
                m.contains("rtf") -> RTF
                m.contains("opendocument.text") -> ODT
                m.contains("spreadsheetml") -> XLSX
                m.contains("ms-excel") -> XLS
                m.contains("opendocument.spreadsheet") -> ODS
                m.contains("presentationml") -> PPTX
                m.contains("ms-powerpoint") -> PPT
                m.contains("opendocument.presentation") -> ODP
                m == "application/pdf" -> PDF
                m.contains("tab-separated") -> TSV
                m.contains("csv") || m.contains("comma-separated") -> CSV
                m.contains("markdown") -> MD
                m == "text/plain" -> TXT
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
