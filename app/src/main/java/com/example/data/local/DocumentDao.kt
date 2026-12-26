package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    // Active Documents
    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY lastOpenedAt DESC")
    fun observeAllByRecent(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 1 ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DocumentEntity?

    @Query("SELECT COUNT(*) FROM documents")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: DocumentEntity): Long

    @Update
    suspend fun update(doc: DocumentEntity)

    @Delete
    suspend fun delete(doc: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE documents SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE documents SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun markOpened(id: Long, timestamp: Long)

    @Query("UPDATE documents SET folderName = :folderName, updatedAt = :timestamp WHERE id = :id")
    suspend fun moveToFolder(id: Long, folderName: String, timestamp: Long)

    @Query("UPDATE documents SET tagsCsv = :tagsCsv, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateTags(id: Long, tagsCsv: String, timestamp: Long)

    @Query("UPDATE documents SET isTrashed = 1, deletedAt = :timestamp WHERE id = :id")
    suspend fun moveToTrash(id: Long, timestamp: Long)

    @Query("UPDATE documents SET isTrashed = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreFromTrash(id: Long)

    @Query("DELETE FROM documents WHERE isTrashed = 1")
    suspend fun clearTrashRecords()

    @Query("SELECT * FROM documents WHERE isTrashed = 1")
    suspend fun getTrashedOnce(): List<DocumentEntity>

    @Query("UPDATE documents SET pdfNotes = :notes, updatedAt = :timestamp WHERE id = :id")
    suspend fun updatePdfNotes(id: Long, notes: String, timestamp: Long)

    // Custom Colored Folders
    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT COUNT(*) FROM folders")
    suspend fun folderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    // Recent Searches
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 10")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(entry: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    // Saved Signatures & Stamps
    @Query("SELECT * FROM saved_stamps ORDER BY createdAt DESC")
    fun observeSavedStamps(): Flow<List<SavedStampEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedStamp(stamp: SavedStampEntity): Long

    @Delete
    suspend fun deleteSavedStamp(stamp: SavedStampEntity)
}
