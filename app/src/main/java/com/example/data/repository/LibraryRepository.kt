package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AureaDatabase
import com.example.data.local.BackupManager
import com.example.data.local.BackupSummary
import com.example.data.model.AnnotationEntity
import com.example.data.model.BookChapter
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.FolderEntity
import com.example.data.model.OpdsCatalogEntity
import com.example.data.model.ParsedBook
import com.example.data.model.ReaderPreferences
import com.example.data.model.ReadingSessionEntity
import com.example.data.network.OpdsClient
import com.example.data.network.OpdsEntry
import com.example.data.network.OpdsFeedResult
import com.example.data.parser.EpubConverter
import com.example.data.parser.OcrPageResult
import com.example.data.parser.PdfOcrProcessor
import com.example.data.parser.UnifiedBookParser
import com.example.data.seed.StarterLibrarySeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LibraryRepository(
    private val context: Context,
    private val database: AureaDatabase
) {
    private val bookDao = database.bookDao()
    private val folderDao = database.folderDao()
    private val annotationDao = database.annotationDao()
    private val dictDao = database.customDictionaryDao()
    private val sessionDao = database.readingSessionDao()
    private val opdsDao = database.opdsCatalogDao()

    val allBooks: Flow<List<BookEntity>> = bookDao.observeAllBooks()
    val allFolders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val allAnnotations: Flow<List<AnnotationEntity>> = annotationDao.observeAllAnnotations()
    val allDictEntries: Flow<List<CustomDictEntryEntity>> = dictDao.observeAllEntries()
    val allSessions: Flow<List<ReadingSessionEntity>> = sessionDao.observeAllSessions()
    val allOpdsCatalogs: Flow<List<OpdsCatalogEntity>> = opdsDao.observeAllCatalogs()

    fun observeBook(bookId: Long): Flow<BookEntity?> = bookDao.observeBookById(bookId)
    fun observeAnnotationsForBook(bookId: Long): Flow<List<AnnotationEntity>> =
        annotationDao.observeAnnotationsForBook(bookId)

    suspend fun ensureStarterLibrary() = withContext(Dispatchers.IO) {
        StarterLibrarySeeder.seedIfEmpty(context, bookDao, folderDao, annotationDao)
    }

    suspend fun importFromUri(uri: Uri, targetFolderId: Long? = null): Result<BookEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = queryDisplayName(uri) ?: "libro_${System.currentTimeMillis()}.epub"
                val format = BookFormat.fromFileName(displayName)
                val cleanBase = displayName.substringBeforeLast('.').ifBlank { "Libro importado" }
                val booksDir = File(context.filesDir, "books").apply { mkdirs() }
                val destFile = File(booksDir, "${UUID.randomUUID()}.${format.name.lowercase()}")

                // Streaming copy (64 KB buffer) handles 500 MB+ files smoothly without OOM
                context.contentResolver.openInputStream(uri)?.buffered(64 * 1024)?.use { input ->
                    FileOutputStream(destFile).buffered(64 * 1024).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: error("No se pudo abrir el archivo seleccionado.")

                val entity = buildEntityFromFile(destFile, format, cleanBase, targetFolderId)
                if (entity.isDrmRejected) {
                    destFile.delete()
                    error("Este archivo contiene protección DRM. Áurea solo admite libros propios libres de DRM.")
                }
                val id = bookDao.insertBook(entity)
                entity.copy(id = id)
            }
        }

    private fun buildEntityFromFile(
        destFile: File,
        format: BookFormat,
        cleanBase: String,
        targetFolderId: Long?
    ): BookEntity {
        var title = cleanBase
        var author = if (format.isAudio) "Audiolibro" else if (format.isComic) "Cómic / Manga" else "Autor desconocido"
        var totalUnits = 1
        var audioDurationMs = 0L
        var coverPath: String? = null
        var isDrm = false

        when {
            format.isAudio -> {
                val meta = UnifiedBookParser.extractAudioMetadata(destFile, cleanBase)
                title = meta.title
                author = meta.author
                audioDurationMs = meta.durationMs
                totalUnits = (meta.durationMs / 1000L).toInt().coerceAtLeast(1)
                meta.coverBytes?.let { coverPath = saveCoverBytes(it) }
            }
            format.isComic -> {
                val info = UnifiedBookParser.inspectComic(destFile)
                totalUnits = info.pageNames.size.coerceAtLeast(1)
                if (info.pageNames.isNotEmpty()) {
                    UnifiedBookParser.extractComicPage(destFile, info.pageNames.first())
                        ?.let { coverPath = saveCoverBytes(it) }
                }
            }
            format == BookFormat.PDF -> {
                author = "Documento PDF"
                totalUnits = try {
                    android.os.ParcelFileDescriptor.open(destFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        android.graphics.pdf.PdfRenderer(pfd).use { r -> r.pageCount.coerceAtLeast(1) }
                    }
                } catch (_: Exception) { 1 }
            }
            else -> {
                val parsed = UnifiedBookParser.parse(destFile, format, cleanBase)
                title = parsed.title
                author = parsed.author
                isDrm = parsed.isDrmProtected
                totalUnits = parsed.chapters.size.coerceAtLeast(1)
                parsed.extractedCoverBytes?.let { coverPath = saveCoverBytes(it) }
            }
        }

        return BookEntity(
            title = title,
            author = author,
            format = format.name,
            filePath = destFile.absolutePath,
            coverPath = coverPath,
            folderId = targetFolderId,
            fileSizeBytes = destFile.length(),
            totalUnits = totalUnits,
            audioDurationMs = audioDurationMs,
            isDrmRejected = isDrm,
            lastOpenedAt = System.currentTimeMillis()
        )
    }

    suspend fun loadParsedBook(book: BookEntity): ParsedBook = withContext(Dispatchers.IO) {
        UnifiedBookParser.parse(File(book.filePath), book.bookFormat, book.title)
    }

    suspend fun convertFileToEpub(
        sourceFile: File,
        sourceFormat: BookFormat,
        customTitle: String,
        customAuthor: String,
        saveToLibrary: Boolean = true,
        customChapters: List<BookChapter>? = null
    ): Result<Pair<File, BookEntity?>> = withContext(Dispatchers.IO) {
        runCatching {
            val chapters = customChapters ?: run {
                val parsed = UnifiedBookParser.parse(sourceFile, sourceFormat, customTitle)
                if (parsed.isDrmProtected) {
                    error("El archivo tiene DRM y no se puede convertir.")
                }
                parsed.chapters
            }
            val safeTitle = customTitle.ifBlank { sourceFile.nameWithoutExtension }
            val safeAuthor = customAuthor.ifBlank { "Convertido con Áurea" }
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val outFile = File(booksDir, "${UUID.randomUUID()}.epub")
            EpubConverter.writeEpub(outFile, safeTitle, safeAuthor, chapters)

            val savedBook = if (saveToLibrary) {
                val entity = BookEntity(
                    title = safeTitle,
                    author = safeAuthor,
                    format = BookFormat.EPUB.name,
                    filePath = outFile.absolutePath,
                    fileSizeBytes = outFile.length(),
                    totalUnits = chapters.size.coerceAtLeast(1),
                    lastOpenedAt = System.currentTimeMillis()
                )
                val id = bookDao.insertBook(entity)
                entity.copy(id = id)
            } else null

            outFile to savedBook
        }
    }

    suspend fun convertUriToEpub(
        uri: Uri,
        customTitle: String,
        customAuthor: String
    ): Result<Pair<File, BookEntity?>> = withContext(Dispatchers.IO) {
        runCatching {
            val name = queryDisplayName(uri) ?: "documento.txt"
            val format = BookFormat.fromFileName(name)
            val tempFile = File(context.cacheDir, "conv_${UUID.randomUUID()}.${format.name.lowercase()}")
            context.contentResolver.openInputStream(uri)?.buffered(64 * 1024)?.use { input ->
                FileOutputStream(tempFile).buffered(64 * 1024).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: error("No se pudo leer el archivo origen.")
            try {
                val title = customTitle.ifBlank { name.substringBeforeLast('.') }
                val author = customAuthor.ifBlank { "Convertido con Áurea" }
                convertFileToEpub(tempFile, format, title, author, saveToLibrary = true).getOrThrow()
            } finally {
                tempFile.delete()
            }
        }
    }

    suspend fun exportFileToUri(sourceFile: File, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    sourceFile.inputStream().buffered(64 * 1024).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: error("No se pudo abrir el destino seleccionado.")
                Unit
            }
        }

    // ────────────────────────── OCR (ML Kit) ──────────────────────────

    suspend fun loadCachedOcr(bookId: Long): List<OcrPageResult> =
        PdfOcrProcessor.loadCachedOcr(context, bookId)

    suspend fun runPdfOcr(
        book: BookEntity,
        startPage: Int = 0,
        maxPages: Int = 20,
        onProgress: (Int, Int) -> Unit
    ): Result<List<OcrPageResult>> = runCatching {
        PdfOcrProcessor.runOcrOnPdf(context, File(book.filePath), book.id, startPage, maxPages, onProgress)
    }

    suspend fun convertOcrToEpub(book: BookEntity, results: List<OcrPageResult>): Result<BookEntity> =
        convertFileToEpub(
            sourceFile = File(book.filePath),
            sourceFormat = BookFormat.EPUB,
            customTitle = "${book.title} (OCR)",
            customAuthor = book.author,
            saveToLibrary = true,
            customChapters = PdfOcrProcessor.toChapters(results)
        ).map { it.second!! }

    // ────────────────────────── OPDS / Calibre ──────────────────────────

    suspend fun addOpdsCatalog(name: String, url: String, user: String, pass: String, isCalibre: Boolean) {
        opdsDao.insertCatalog(
            OpdsCatalogEntity(
                name = name.trim().ifBlank { if (isCalibre) "Calibre Wi-Fi" else "Catálogo OPDS" },
                url = url.trim(),
                username = user.trim(),
                password = pass,
                isCalibre = isCalibre
            )
        )
    }

    suspend fun deleteOpdsCatalog(catalog: OpdsCatalogEntity) = opdsDao.deleteCatalog(catalog)

    suspend fun browseOpds(catalog: OpdsCatalogEntity, overrideUrl: String? = null): OpdsFeedResult =
        OpdsClient.fetchFeed(catalog, overrideUrl)

    suspend fun downloadOpdsBook(
        catalog: OpdsCatalogEntity,
        entry: OpdsEntry,
        onProgress: (Float) -> Unit
    ): Result<BookEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val url = entry.downloadUrl ?: error("Esta entrada no tiene enlace de descarga.")
            val format = BookFormat.fromFileName("libro.${entry.formatLabel.lowercase()}")
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val dest = File(booksDir, "${UUID.randomUUID()}.${format.name.lowercase()}")
            val ok = OpdsClient.downloadBook(catalog, url, dest, onProgress)
            if (!ok) error("Error al descargar el libro desde el servidor OPDS.")
            val entity = buildEntityFromFile(dest, format, entry.title, null).copy(
                title = entry.title,
                author = entry.author
            )
            if (entity.isDrmRejected) {
                dest.delete()
                error("El libro descargado contiene DRM y fue rechazado.")
            }
            val id = bookDao.insertBook(entity)
            entity.copy(id = id)
        }
    }

    // ────────────────────────── Backup / Restore ──────────────────────────

    suspend fun exportBackup(uri: Uri): Result<BackupSummary> = runCatching {
        BackupManager.exportBackup(context, uri, database)
    }

    suspend fun restoreBackup(uri: Uri): Result<BackupSummary> = runCatching {
        BackupManager.restoreBackup(context, uri, database)
    }

    // ────────────────────────── Positions, Per-Book Styles, Folders, Stats ──────────────────────────

    suspend fun saveReadingPosition(
        bookId: Long,
        chapter: Int,
        charOffset: Int,
        page: Int,
        progress: Float
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        bookDao.updateReadingPosition(
            bookId = bookId,
            chapter = chapter,
            charOffset = charOffset,
            page = page,
            progress = clamped,
            isFinished = clamped >= 0.98f
        )
    }

    suspend fun saveAudioPosition(bookId: Long, positionMs: Long, durationMs: Long) {
        val prog = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        bookDao.updateAudioPosition(
            bookId = bookId,
            positionMs = positionMs,
            durationMs = durationMs,
            progress = prog,
            isFinished = prog >= 0.98f
        )
    }

    suspend fun saveBookStyleOverrides(bookId: Long, useCustom: Boolean, prefs: ReaderPreferences) {
        bookDao.updateBookStyleOverrides(
            bookId = bookId,
            useCustom = useCustom,
            themeId = if (useCustom) prefs.theme.id else null,
            fontId = if (useCustom) prefs.font.id else null,
            fontSizeSp = if (useCustom) prefs.fontSizeSp else null,
            lineHeight = if (useCustom) prefs.lineHeightMultiplier else null,
            marginDp = if (useCustom) prefs.horizontalMarginDp else null,
            justified = if (useCustom) prefs.justified else null,
            spreadModeId = if (useCustom) prefs.spreadMode.id else null
        )
    }

    suspend fun recordReadingStats(bookId: Long, addPages: Int, addSeconds: Long) {
        if (addPages <= 0 && addSeconds <= 0L) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val existing = sessionDao.getSession(today, bookId)
        val updated = if (existing != null) {
            existing.copy(
                pagesRead = existing.pagesRead + addPages,
                durationSeconds = existing.durationSeconds + addSeconds,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            ReadingSessionEntity(
                dateKey = today,
                bookId = bookId,
                pagesRead = addPages.coerceAtLeast(0),
                durationSeconds = addSeconds.coerceAtLeast(0L)
            )
        }
        sessionDao.upsertSession(updated)
    }

    suspend fun createFolder(name: String): Long = folderDao.insertFolder(FolderEntity(name = name.trim()))

    suspend fun deleteFolder(folder: FolderEntity) {
        bookDao.clearFolderFromBooks(folder.id)
        folderDao.deleteFolder(folder)
    }

    suspend fun moveBookToFolder(bookId: Long, folderId: Long?) = bookDao.moveBookToFolder(bookId, folderId)

    suspend fun deleteBook(book: BookEntity) = withContext(Dispatchers.IO) {
        bookDao.deleteBook(book)
        try { File(book.filePath).delete() } catch (_: Exception) { }
        book.coverPath?.let { try { File(it).delete() } catch (_: Exception) { } }
    }

    suspend fun addAnnotation(annotation: AnnotationEntity): Long = annotationDao.insertAnnotation(annotation)
    suspend fun deleteAnnotation(annotation: AnnotationEntity) = annotationDao.deleteAnnotation(annotation)

    suspend fun findCustomWord(normalized: String): CustomDictEntryEntity? = dictDao.findWord(normalized)
    suspend fun upsertCustomWord(entry: CustomDictEntryEntity) = dictDao.upsertEntry(entry)
    suspend fun deleteCustomWord(entry: CustomDictEntryEntity) = dictDao.deleteEntry(entry)

    private fun saveCoverBytes(bytes: ByteArray): String? = try {
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        val file = File(coversDir, "${UUID.randomUUID()}.jpg")
        file.writeBytes(bytes)
        file.absolutePath
    } catch (_: Exception) { null }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) { null }
    }
}
