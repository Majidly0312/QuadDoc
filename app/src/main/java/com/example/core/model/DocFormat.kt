package com.example.core.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FormatCsv
import com.example.ui.theme.FormatCsvBg
import com.example.ui.theme.FormatCsvBgDark
import com.example.ui.theme.FormatDocx
import com.example.ui.theme.FormatDocxBg
import com.example.ui.theme.FormatDocxBgDark
import com.example.ui.theme.FormatPdf
import com.example.ui.theme.FormatPdfBg
import com.example.ui.theme.FormatPdfBgDark
import com.example.ui.theme.FormatPptx
import com.example.ui.theme.FormatPptxBg
import com.example.ui.theme.FormatPptxBgDark
import com.example.ui.theme.FormatTxt
import com.example.ui.theme.FormatTxtBg
import com.example.ui.theme.FormatTxtBgDark
import com.example.ui.theme.FormatXlsx
import com.example.ui.theme.FormatXlsxBg
import com.example.ui.theme.FormatXlsxBgDark

enum class DocFormat(
    val ext: String,
    val label: String,
    val descriptionAz: String,
    val mimeType: String,
    val accent: Color,
    val lightTint: Color,
    val darkTint: Color,
) {
    DOCX(
        ext = "docx",
        label = "DOCX",
        descriptionAz = "Mətn sənədi",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        accent = FormatDocx,
        lightTint = FormatDocxBg,
        darkTint = FormatDocxBgDark,
    ),
    XLSX(
        ext = "xlsx",
        label = "XLSX",
        descriptionAz = "Cədvəl",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        accent = FormatXlsx,
        lightTint = FormatXlsxBg,
        darkTint = FormatXlsxBgDark,
    ),
    PPTX(
        ext = "pptx",
        label = "PPTX",
        descriptionAz = "Təqdimat",
        mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        accent = FormatPptx,
        lightTint = FormatPptxBg,
        darkTint = FormatPptxBgDark,
    ),
    PDF(
        ext = "pdf",
        label = "PDF",
        descriptionAz = "PDF sənəd",
        mimeType = "application/pdf",
        accent = FormatPdf,
        lightTint = FormatPdfBg,
        darkTint = FormatPdfBgDark,
    ),
    TXT(
        ext = "txt",
        label = "TXT",
        descriptionAz = "Sadə mətn",
        mimeType = "text/plain",
        accent = FormatTxt,
        lightTint = FormatTxtBg,
        darkTint = FormatTxtBgDark,
    ),
    CSV(
        ext = "csv",
        label = "CSV",
        descriptionAz = "CSV cədvəl",
        mimeType = "text/csv",
        accent = FormatCsv,
        lightTint = FormatCsvBg,
        darkTint = FormatCsvBgDark,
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
