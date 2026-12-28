package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.AnnotationEntity
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.FolderEntity
import com.example.data.model.OpdsCatalogEntity
import com.example.data.model.ReadingSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val booksCount: Int,
    val foldersCount: Int,
    val annotationsCount: Int,
    val statsCount: Int,
    val dictCount: Int,
    val catalogsCount: Int
)

/**
 * Single-file offline backup & restore manager exporting library progress, folders,
 * bookmarks, highlights, notes, per-book style overrides, reading stats, custom dictionary,
 * and OPDS catalogs as one portable `.json` archive via SAF.
 */
object BackupManager {

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
        db: AureaDatabase
    ): BackupSummary = withContext(Dispatchers.IO) {
        val books = db.bookDao().getAllBooksOnce()
        val folders = db.folderDao().getAllFoldersOnce()
        val annotations = db.annotationDao().getAllAnnotationsOnce()
        val sessions = db.readingSessionDao().getAllSessionsOnce()
        val dictEntries = db.customDictionaryDao().getAllEntriesOnce()
        val catalogs = db.opdsCatalogDao().getAllCatalogsOnce()

        val root = JSONObject().apply {
            put("app", "AureaReader")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())

            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("createdAt", f.createdAt)
                    })
                }
            })

            put("books", JSONArray().apply {
                books.forEach { b ->
                    put(JSONObject().apply {
                        put("title", b.title)
                        put("author", b.author)
                        put("format", b.format)
                        put("fileName", b.filePath.substringAfterLast('/'))
                        put("folderId", b.folderId ?: JSONObject.NULL)
                        put("currentChapter", b.currentChapter)
                        put("anchorCharOffset", b.anchorCharOffset)
                        put("currentPage", b.currentPage)
                        put("audioPositionMs", b.audioPositionMs)
                        put("progress", b.progress.toDouble())
                        put("isFinished", b.isFinished)
                        put("useCustomSettings", b.useCustomSettings)
                        put("overrideThemeId", b.overrideThemeId ?: JSONObject.NULL)
                        put("overrideFontId", b.overrideFontId ?: JSONObject.NULL)
                        put("overrideFontSizeSp", b.overrideFontSizeSp?.toDouble() ?: JSONObject.NULL)
                        put("overrideLineHeight", b.overrideLineHeight?.toDouble() ?: JSONObject.NULL)
                        put("overrideMarginDp", b.overrideMarginDp?.toDouble() ?: JSONObject.NULL)
                        put("overrideJustified", b.overrideJustified ?: JSONObject.NULL)
                        put("overrideSpreadModeId", b.overrideSpreadModeId ?: JSONObject.NULL)
                    })
                }
            })

            put("annotations", JSONArray().apply {
                annotations.forEach { a ->
                    val bookTitle = books.firstOrNull { it.id == a.bookId }?.title.orEmpty()
                    put(JSONObject().apply {
                        put("bookTitle", bookTitle)
                        put("type", a.type)
                        put("chapterIndex", a.chapterIndex)
                        put("charOffset", a.charOffset)
                        put("pageIndex", a.pageIndex)
                        put("audioTimestampMs", a.audioTimestampMs)
                        put("excerpt", a.excerpt)
                        put("note", a.note)
                        put("colorId", a.colorId)
                        put("progress", a.progress.toDouble())
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("sessions", JSONArray().apply {
                sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("dateKey", s.dateKey)
                        put("bookId", s.bookId)
                        put("pagesRead", s.pagesRead)
                        put("durationSeconds", s.durationSeconds)
                    })
                }
            })

            put("customDictionary", JSONArray().apply {
                dictEntries.forEach { d ->
                    put(JSONObject().apply {
                        put("normalizedWord", d.normalizedWord)
                        put("displayWord", d.displayWord)
                        put("definition", d.definition)
                        put("partOfSpeech", d.partOfSpeech)
                    })
                }
            })

            put("opdsCatalogs", JSONArray().apply {
                catalogs.forEach { c ->
                    put(JSONObject().apply {
                        put("name", c.name)
                        put("url", c.url)
                        put("username", c.username)
                        put("isCalibre", c.isCalibre)
                    })
                }
            })
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("No se pudo escribir el archivo de respaldo.")

        BackupSummary(
            booksCount = books.size,
            foldersCount = folders.size,
            annotationsCount = annotations.size,
            statsCount = sessions.size,
            dictCount = dictEntries.size,
            catalogsCount = catalogs.size
        )
    }

    suspend fun restoreBackup(
        context: Context,
        uri: Uri,
        db: AureaDatabase
    ): BackupSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        } ?: error("No se pudo leer el archivo de respaldo.")

        val root = JSONObject(raw)
        if (root.optString("app") != "AureaReader") {
            error("El archivo seleccionado no es un respaldo válido de Áurea.")
        }

        val existingBooks = db.bookDao().getAllBooksOnce()
        val existingFolders = db.folderDao().getAllFoldersOnce().map { it.name.lowercase() }.toMutableSet()
        var foldersRestored = 0
        root.optJSONArray("folders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name").trim()
                if (name.isNotBlank() && existingFolders.add(name.lowercase())) {
                    db.folderDao().insertFolder(FolderEntity(name = name, createdAt = obj.optLong("createdAt", System.currentTimeMillis())))
                    foldersRestored++
                }
            }
        }

        var booksMatched = 0
        root.optJSONArray("books")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title")
                val match = existingBooks.firstOrNull { it.title.equals(title, ignoreCase = true) }
                if (match != null) {
                    db.bookDao().updateReadingPosition(
                        bookId = match.id,
                        chapter = obj.optInt("currentChapter", match.currentChapter),
                        charOffset = obj.optInt("anchorCharOffset", match.anchorCharOffset),
                        page = obj.optInt("currentPage", match.currentPage),
                        progress = obj.optDouble("progress", match.progress.toDouble()).toFloat(),
                        isFinished = obj.optBoolean("isFinished", match.isFinished)
                    )
                    if (obj.optBoolean("useCustomSettings", false)) {
                        db.bookDao().updateBookStyleOverrides(
                            bookId = match.id,
                            useCustom = true,
                            themeId = obj.optString("overrideThemeId").takeIf { it.isNotBlank() && it != "null" },
                            fontId = obj.optString("overrideFontId").takeIf { it.isNotBlank() && it != "null" },
                            fontSizeSp = if (obj.isNull("overrideFontSizeSp")) null else obj.optDouble("overrideFontSizeSp").toFloat(),
                            lineHeight = if (obj.isNull("overrideLineHeight")) null else obj.optDouble("overrideLineHeight").toFloat(),
                            marginDp = if (obj.isNull("overrideMarginDp")) null else obj.optDouble("overrideMarginDp").toFloat(),
                            justified = if (obj.isNull("overrideJustified")) null else obj.optBoolean("overrideJustified"),
                            spreadModeId = obj.optString("overrideSpreadModeId").takeIf { it.isNotBlank() && it != "null" }
                        )
                    }
                    booksMatched++
                }
            }
        }

        var annotationsRestored = 0
        val existingAnns = db.annotationDao().getAllAnnotationsOnce()
        root.optJSONArray("annotations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val bookTitle = obj.optString("bookTitle")
                val book = existingBooks.firstOrNull { it.title.equals(bookTitle, ignoreCase = true) } ?: continue
                val excerpt = obj.optString("excerpt")
                val dup = existingAnns.any { it.bookId == book.id && it.excerpt == excerpt && it.note == obj.optString("note") }
                if (!dup) {
                    db.annotationDao().insertAnnotation(
                        AnnotationEntity(
                            bookId = book.id,
                            type = obj.optString("type", "BOOKMARK"),
                            chapterIndex = obj.optInt("chapterIndex", 0),
                            charOffset = obj.optInt("charOffset", 0),
                            pageIndex = obj.optInt("pageIndex", 0),
                            audioTimestampMs = obj.optLong("audioTimestampMs", 0L),
                            excerpt = excerpt,
                            note = obj.optString("note", ""),
                            colorId = obj.optString("colorId", "gold"),
                            progress = obj.optDouble("progress", 0.0).toFloat(),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    annotationsRestored++
                }
            }
        }

        var statsRestored = 0
        root.optJSONArray("sessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val dateKey = obj.optString("dateKey")
                val bookId = obj.optLong("bookId")
                if (dateKey.isNotBlank()) {
                    val existing = db.readingSessionDao().getSession(dateKey, bookId)
                    if (existing == null) {
                        db.readingSessionDao().upsertSession(
                            ReadingSessionEntity(
                                dateKey = dateKey,
                                bookId = bookId,
                                pagesRead = obj.optInt("pagesRead", 0),
                                durationSeconds = obj.optLong("durationSeconds", 0L)
                            )
                        )
                        statsRestored++
                    }
                }
            }
        }

        var dictRestored = 0
        root.optJSONArray("customDictionary")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val norm = obj.optString("normalizedWord")
                if (norm.isNotBlank()) {
                    db.customDictionaryDao().upsertEntry(
                        CustomDictEntryEntity(
                            normalizedWord = norm,
                            displayWord = obj.optString("displayWord", norm),
                            definition = obj.optString("definition", ""),
                            partOfSpeech = obj.optString("partOfSpeech", "Nota personal")
                        )
                    )
                    dictRestored++
                }
            }
        }

        var catalogsRestored = 0
        val existingCatalogUrls = db.opdsCatalogDao().getAllCatalogsOnce().map { it.url.lowercase() }.toMutableSet()
        root.optJSONArray("opdsCatalogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val url = obj.optString("url")
                if (url.isNotBlank() && existingCatalogUrls.add(url.lowercase())) {
                    db.opdsCatalogDao().insertCatalog(
                        OpdsCatalogEntity(
                            name = obj.optString("name", "Catálogo OPDS"),
                            url = url,
                            username = obj.optString("username", ""),
                            isCalibre = obj.optBoolean("isCalibre", false)
                        )
                    )
                    catalogsRestored++
                }
            }
        }

        BackupSummary(booksMatched, foldersRestored, annotationsRestored, statsRestored, dictRestored, catalogsRestored)
    }
}
