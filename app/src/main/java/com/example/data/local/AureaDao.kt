package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AnnotationEntity
import com.example.data.model.BookEntity
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.FolderEntity
import com.example.data.model.OpdsCatalogEntity
import com.example.data.model.ReadingSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY lastOpenedAt DESC, addedAt DESC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeBookById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Delete
    suspend fun deleteBook(book: BookEntity)

    @Query("""
        UPDATE books
        SET currentChapter = :chapter,
            anchorCharOffset = :charOffset,
            currentPage = :page,
            progress = :progress,
            isFinished = :isFinished,
            lastOpenedAt = :timestamp
        WHERE id = :bookId
    """)
    suspend fun updateReadingPosition(
        bookId: Long,
        chapter: Int,
        charOffset: Int,
        page: Int,
        progress: Float,
        isFinished: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("""
        UPDATE books
        SET audioPositionMs = :positionMs,
            audioDurationMs = :durationMs,
            progress = :progress,
            isFinished = :isFinished,
            lastOpenedAt = :timestamp
        WHERE id = :bookId
    """)
    suspend fun updateAudioPosition(
        bookId: Long,
        positionMs: Long,
        durationMs: Long,
        progress: Float,
        isFinished: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("""
        UPDATE books
        SET useCustomSettings = :useCustom,
            overrideThemeId = :themeId,
            overrideFontId = :fontId,
            overrideFontSizeSp = :fontSizeSp,
            overrideLineHeight = :lineHeight,
            overrideMarginDp = :marginDp,
            overrideJustified = :justified,
            overrideSpreadModeId = :spreadModeId
        WHERE id = :bookId
    """)
    suspend fun updateBookStyleOverrides(
        bookId: Long,
        useCustom: Boolean,
        themeId: String?,
        fontId: String?,
        fontSizeSp: Float?,
        lineHeight: Float?,
        marginDp: Float?,
        justified: Boolean?,
        spreadModeId: String?
    )

    @Query("UPDATE books SET folderId = :folderId WHERE id = :bookId")
    suspend fun moveBookToFolder(bookId: Long, folderId: Long?)

    @Query("UPDATE books SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromBooks(folderId: Long)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations ORDER BY createdAt DESC")
    fun observeAllAnnotations(): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations")
    suspend fun getAllAnnotationsOnce(): List<AnnotationEntity>

    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY chapterIndex ASC, charOffset ASC, audioTimestampMs ASC, createdAt DESC")
    fun observeAnnotationsForBook(bookId: Long): Flow<List<AnnotationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnotation(annotation: AnnotationEntity): Long

    @Update
    suspend fun updateAnnotation(annotation: AnnotationEntity)

    @Delete
    suspend fun deleteAnnotation(annotation: AnnotationEntity)
}

@Dao
interface CustomDictionaryDao {
    @Query("SELECT * FROM custom_dictionary ORDER BY displayWord COLLATE NOCASE ASC")
    fun observeAllEntries(): Flow<List<CustomDictEntryEntity>>

    @Query("SELECT * FROM custom_dictionary")
    suspend fun getAllEntriesOnce(): List<CustomDictEntryEntity>

    @Query("SELECT * FROM custom_dictionary WHERE normalizedWord = :word LIMIT 1")
    suspend fun findWord(word: String): CustomDictEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: CustomDictEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: CustomDictEntryEntity)
}

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions ORDER BY dateKey DESC")
    fun observeAllSessions(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions")
    suspend fun getAllSessionsOnce(): List<ReadingSessionEntity>

    @Query("SELECT * FROM reading_sessions WHERE dateKey = :dateKey AND bookId = :bookId LIMIT 1")
    suspend fun getSession(dateKey: String, bookId: Long): ReadingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ReadingSessionEntity): Long
}

@Dao
interface OpdsCatalogDao {
    @Query("SELECT * FROM opds_catalogs ORDER BY addedAt DESC")
    fun observeAllCatalogs(): Flow<List<OpdsCatalogEntity>>

    @Query("SELECT * FROM opds_catalogs")
    suspend fun getAllCatalogsOnce(): List<OpdsCatalogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalog(catalog: OpdsCatalogEntity): Long

    @Delete
    suspend fun deleteCatalog(catalog: OpdsCatalogEntity)
}
