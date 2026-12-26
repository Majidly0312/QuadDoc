package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val extension: String, // docx, xlsx, pptx, pdf, txt, csv
    val localPath: String,
    val sizeBytes: Long,
    val folderName: String = "Şəxsi",
    val tagsCsv: String = "", // comma-separated e.g. "Təcili,İmzalı"
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val deletedAt: Long? = null,
    val isEncrypted: Boolean = false,
    val signatureCount: Int = 0,
    val pageOrItemCount: Int = 1,
    val previewSnippet: String = "",
    val pdfNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis(),
) {
    fun tagList(): List<String> = tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "1D4ED8",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_stamps")
data class SavedStampEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String, // "SIGNATURE" or "STAMP"
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis(),
)
