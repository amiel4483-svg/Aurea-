package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dictionary.OfflineTranslator
import com.example.data.dictionary.SpanishDictionary
import com.example.data.dictionary.TranslationResult
import com.example.data.local.AureaDatabase
import com.example.data.local.BackupSummary
import com.example.data.local.PreferencesManager
import com.example.data.model.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.AppAppearanceMode
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.BrightnessEdge
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.DictionaryResult
import com.example.data.model.FolderEntity
import com.example.data.model.HighlightColor
import com.example.data.model.OpdsCatalogEntity
import com.example.data.model.ReaderFont
import com.example.data.model.ReaderPreferences
import com.example.data.model.ReadingSessionEntity
import com.example.data.model.ReadingTheme
import com.example.data.model.SpreadMode
import com.example.data.model.TapZonePreset
import com.example.data.model.TranslateLang
import com.example.data.network.OpdsEntry
import com.example.data.network.OpdsFeedResult
import com.example.data.parser.OcrPageResult
import com.example.data.repository.LibraryRepository
import com.example.media.AudiobookController
import com.example.media.AudiobookState
import com.example.media.TtsController
import com.example.media.TtsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class OpStatus(
    val isLoading: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val lastConvertedFile: File? = null
)

class AureaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AureaDatabase.getInstance(application)
    val repository = LibraryRepository(application, db)
    val prefsManager = PreferencesManager(application)

    val audiobookController = AudiobookController { bookId, posMs, durMs ->
        viewModelScope.launch {
            repository.saveAudioPosition(bookId, posMs, durMs)
        }
    }
    val ttsController = TtsController(application)

    val books: StateFlow<List<BookEntity>> = repository.allBooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val annotations: StateFlow<List<AnnotationEntity>> = repository.allAnnotations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customDictEntries: StateFlow<List<CustomDictEntryEntity>> = repository.allDictEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingSessions: StateFlow<List<ReadingSessionEntity>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val opdsCatalogs: StateFlow<List<OpdsCatalogEntity>> = repository.allOpdsCatalogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<ReaderPreferences> = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderPreferences())

    val audiobookState: StateFlow<AudiobookState> = audiobookController.state
    val ttsState: StateFlow<TtsState> = ttsController.state

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _converterStatus = MutableStateFlow(OpStatus())
    val converterStatus: StateFlow<OpStatus> = _converterStatus.asStateFlow()

    private val _opdsFeed = MutableStateFlow<OpdsFeedResult?>(null)
    val opdsFeed: StateFlow<OpdsFeedResult?> = _opdsFeed.asStateFlow()

    private val _opdsLoading = MutableStateFlow(false)
    val opdsLoading: StateFlow<Boolean> = _opdsLoading.asStateFlow()

    private val _opdsDownloadProgress = MutableStateFlow<Float?>(null)
    val opdsDownloadProgress: StateFlow<Float?> = _opdsDownloadProgress.asStateFlow()

    private val _ocrRunning = MutableStateFlow(false)
    val ocrRunning: StateFlow<Boolean> = _ocrRunning.asStateFlow()

    private val _ocrProgress = MutableStateFlow(0 to 0)
    val ocrProgress: StateFlow<Pair<Int, Int>> = _ocrProgress.asStateFlow()

    private val _ocrResults = MutableStateFlow<List<OcrPageResult>>(emptyList())
    val ocrResults: StateFlow<List<OcrPageResult>> = _ocrResults.asStateFlow()

    // Hardware event signals dispatched from MainActivity (volume keys / Bluetooth headset double-tap)
    private val _hardwarePageTurn = MutableStateFlow<Pair<Long, Int>?>(null) // timestamp, delta (+1/-1)
    val hardwarePageTurn: StateFlow<Pair<Long, Int>?> = _hardwarePageTurn.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureStarterLibrary()
        }
    }

    fun emitHardwarePageTurn(delta: Int) {
        _hardwarePageTurn.value = System.currentTimeMillis() to delta
    }

    fun clearHardwarePageTurn() {
        _hardwarePageTurn.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // ────────────────────────── Import & Library ──────────────────────────

    fun importFile(uri: Uri, targetFolderId: Long? = null, onImported: ((BookEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val result = repository.importFromUri(uri, targetFolderId)
            result.onSuccess { book ->
                _toastMessage.value = "Importado: «${book.title}» (${book.bookFormat.label})"
                onImported?.invoke(book)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "No se pudo importar el archivo."
            }
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            if (audiobookState.value.activeBook?.id == book.id) {
                audiobookController.pause()
            }
            repository.deleteBook(book)
            _toastMessage.value = "Eliminado: «${book.title}»"
        }
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name)
            _toastMessage.value = "Carpeta «${name.trim()}» creada"
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repository.deleteFolder(folder)
            _toastMessage.value = "Carpeta eliminada"
        }
    }

    fun moveBookToFolder(bookId: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.moveBookToFolder(bookId, folderId)
            _toastMessage.value = "Ubicación actualizada"
        }
    }

    // ────────────────────────── Reader & Per-Book Style ──────────────────────────

    fun saveReadingPosition(bookId: Long, chapter: Int, charOffset: Int, page: Int, progress: Float) {
        viewModelScope.launch {
            repository.saveReadingPosition(bookId, chapter, charOffset, page, progress)
        }
    }

    fun recordReadingStats(bookId: Long, addPages: Int, addSeconds: Long) {
        viewModelScope.launch {
            repository.recordReadingStats(bookId, addPages, addSeconds)
        }
    }

    fun saveBookStyleOverrides(bookId: Long, useCustom: Boolean, style: ReaderPreferences) {
        viewModelScope.launch {
            repository.saveBookStyleOverrides(bookId, useCustom, style)
            _toastMessage.value = if (useCustom) "Ajustes guardados solo para este libro" else "Usando ajustes globales"
        }
    }

    // ────────────────────────── Annotations & Dictionary & Translation ──────────────────────────

    fun addAnnotation(
        bookId: Long,
        type: AnnotationType,
        chapterIndex: Int = 0,
        charOffset: Int = 0,
        pageIndex: Int = 0,
        audioTimestampMs: Long = 0L,
        excerpt: String,
        note: String = "",
        color: HighlightColor = HighlightColor.GOLD,
        progress: Float = 0f
    ) {
        viewModelScope.launch {
            repository.addAnnotation(
                AnnotationEntity(
                    bookId = bookId,
                    type = type.name,
                    chapterIndex = chapterIndex,
                    charOffset = charOffset,
                    pageIndex = pageIndex,
                    audioTimestampMs = audioTimestampMs,
                    excerpt = excerpt.take(280),
                    note = note.trim(),
                    colorId = color.id,
                    progress = progress.coerceIn(0f, 1f)
                )
            )
            _toastMessage.value = "${type.label} guardado"
        }
    }

    fun deleteAnnotation(annotation: AnnotationEntity) {
        viewModelScope.launch {
            repository.deleteAnnotation(annotation)
            _toastMessage.value = "Anotación eliminada"
        }
    }

    suspend fun lookupWord(rawWord: String): DictionaryResult {
        val norm = SpanishDictionary.normalize(SpanishDictionary.cleanDisplayWord(rawWord))
        val custom = repository.findCustomWord(norm)
        return SpanishDictionary.lookup(rawWord, custom)
    }

    fun saveCustomWord(word: String, definition: String) {
        val display = SpanishDictionary.cleanDisplayWord(word).ifBlank { word.trim() }
        val norm = SpanishDictionary.normalize(display)
        if (norm.isBlank() || definition.isBlank()) return
        viewModelScope.launch {
            repository.upsertCustomWord(
                CustomDictEntryEntity(
                    normalizedWord = norm,
                    displayWord = display,
                    definition = definition.trim()
                )
            )
            _toastMessage.value = "Guardado en tu diccionario offline"
        }
    }

    fun deleteCustomWord(entry: CustomDictEntryEntity) {
        viewModelScope.launch { repository.deleteCustomWord(entry) }
    }

    suspend fun translateText(
        text: String,
        source: TranslateLang,
        target: TranslateLang,
        allowDownload: Boolean = false
    ): TranslationResult = OfflineTranslator.translate(text, source, target, allowDownload)

    // ────────────────────────── Converter to EPUB ──────────────────────────

    fun convertLibraryBookToEpub(book: BookEntity, customTitle: String, customAuthor: String) {
        viewModelScope.launch {
            _converterStatus.value = OpStatus(isLoading = true, message = "Convirtiendo a EPUB 3…")
            val result = repository.convertFileToEpub(
                sourceFile = File(book.filePath),
                sourceFormat = book.bookFormat,
                customTitle = customTitle.ifBlank { book.title },
                customAuthor = customAuthor.ifBlank { book.author },
                saveToLibrary = true
            )
            result.onSuccess { (file, saved) ->
                _converterStatus.value = OpStatus(
                    isLoading = false,
                    message = "EPUB creado y añadido a tu biblioteca: «${saved?.title ?: customTitle}»",
                    lastConvertedFile = file
                )
            }.onFailure { err ->
                _converterStatus.value = OpStatus(
                    isLoading = false,
                    message = err.localizedMessage ?: "Error al convertir el archivo.",
                    isError = true
                )
            }
        }
    }

    fun convertExternalUriToEpub(uri: Uri, customTitle: String, customAuthor: String) {
        viewModelScope.launch {
            _converterStatus.value = OpStatus(isLoading = true, message = "Leyendo y empaquetando EPUB 3…")
            val result = repository.convertUriToEpub(uri, customTitle, customAuthor)
            result.onSuccess { (file, saved) ->
                _converterStatus.value = OpStatus(
                    isLoading = false,
                    message = "Convertido con éxito: «${saved?.title}»",
                    lastConvertedFile = file
                )
            }.onFailure { err ->
                _converterStatus.value = OpStatus(
                    isLoading = false,
                    message = err.localizedMessage ?: "No se pudo convertir este archivo.",
                    isError = true
                )
            }
        }
    }

    fun exportLastConvertedEpub(targetUri: Uri) {
        val file = _converterStatus.value.lastConvertedFile ?: return
        viewModelScope.launch {
            repository.exportFileToUri(file, targetUri).onSuccess {
                _toastMessage.value = "EPUB exportado correctamente"
            }.onFailure {
                _toastMessage.value = "No se pudo exportar el EPUB"
            }
        }
    }

    fun clearConverterStatus() {
        _converterStatus.value = OpStatus()
    }

    // ────────────────────────── OCR for Scanned PDFs ──────────────────────────

    fun loadCachedOcr(bookId: Long) {
        viewModelScope.launch {
            _ocrResults.value = repository.loadCachedOcr(bookId)
        }
    }

    fun runOcrForBook(book: BookEntity, startPage: Int = 0, maxPages: Int = 20) {
        if (_ocrRunning.value) return
        viewModelScope.launch {
            _ocrRunning.value = true
            _ocrProgress.value = 0 to maxPages
            val res = repository.runPdfOcr(book, startPage, maxPages) { cur, tot ->
                _ocrProgress.value = cur to tot
            }
            _ocrRunning.value = false
            res.onSuccess { pages ->
                _ocrResults.value = pages
                val withText = pages.count { it.text.isNotBlank() }
                _toastMessage.value = "OCR completado: $withText páginas reconocidas"
            }.onFailure { err ->
                _toastMessage.value = "Error en OCR: ${err.localizedMessage}"
            }
        }
    }

    fun convertOcrResultsToEpub(book: BookEntity) {
        val pages = _ocrResults.value
        if (pages.isEmpty()) return
        viewModelScope.launch {
            repository.convertOcrToEpub(book, pages).onSuccess { saved ->
                _toastMessage.value = "EPUB buscable creado: «${saved.title}»"
            }.onFailure {
                _toastMessage.value = "No se pudo convertir OCR a EPUB"
            }
        }
    }

    // ────────────────────────── OPDS / Calibre Wi-Fi ──────────────────────────

    fun addOpdsCatalog(name: String, url: String, user: String, pass: String, isCalibre: Boolean) {
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.addOpdsCatalog(name, url, user, pass, isCalibre)
            _toastMessage.value = "Catálogo guardado"
        }
    }

    fun deleteOpdsCatalog(catalog: OpdsCatalogEntity) {
        viewModelScope.launch { repository.deleteOpdsCatalog(catalog) }
    }

    fun browseOpdsCatalog(catalog: OpdsCatalogEntity, overrideUrl: String? = null) {
        viewModelScope.launch {
            _opdsLoading.value = true
            _opdsFeed.value = repository.browseOpds(catalog, overrideUrl)
            _opdsLoading.value = false
        }
    }

    fun clearOpdsFeed() {
        _opdsFeed.value = null
    }

    fun downloadFromOpds(catalog: OpdsCatalogEntity, entry: OpdsEntry) {
        viewModelScope.launch {
            _opdsDownloadProgress.value = 0f
            val res = repository.downloadOpdsBook(catalog, entry) { p ->
                _opdsDownloadProgress.value = p
            }
            _opdsDownloadProgress.value = null
            res.onSuccess { book ->
                _toastMessage.value = "Descargado a tu biblioteca: «${book.title}»"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Error al descargar libro"
            }
        }
    }

    // ────────────────────────── Backup / Restore ──────────────────────────

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackup(uri).onSuccess { s ->
                _toastMessage.value = formatBackupMsg("Respaldo guardado", s)
            }.onFailure { err ->
                _toastMessage.value = "Error al respaldar: ${err.localizedMessage}"
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            repository.restoreBackup(uri).onSuccess { s ->
                _toastMessage.value = formatBackupMsg("Respaldo restaurado", s)
            }.onFailure { err ->
                _toastMessage.value = "Error al restaurar: ${err.localizedMessage}"
            }
        }
    }

    private fun formatBackupMsg(prefix: String, s: BackupSummary): String =
        "$prefix · ${s.booksCount} libros, ${s.annotationsCount} notas, ${s.foldersCount} carpetas"

    // ────────────────────────── Preferences ──────────────────────────

    fun updateAppAppearanceMode(m: AppAppearanceMode) = viewModelScope.launch { prefsManager.updateAppAppearanceMode(m) }
    fun updatePageTurnAnimation(v: Boolean) = viewModelScope.launch { prefsManager.updatePageTurnAnimation(v) }
    fun updatePageTurnSound(v: Boolean) = viewModelScope.launch { prefsManager.updatePageTurnSound(v) }
    fun updateEinkRefresh(v: Boolean) = viewModelScope.launch { prefsManager.updateEinkRefresh(v) }
    fun updateTheme(t: ReadingTheme) = viewModelScope.launch { prefsManager.updateTheme(t) }
    fun updateFont(f: ReaderFont) = viewModelScope.launch { prefsManager.updateFont(f) }
    fun updateFontSize(v: Float) = viewModelScope.launch { prefsManager.updateFontSize(v) }
    fun updateLineHeight(v: Float) = viewModelScope.launch { prefsManager.updateLineHeight(v) }
    fun updateMargin(v: Float) = viewModelScope.launch { prefsManager.updateHorizontalMargin(v) }
    fun updateJustified(v: Boolean) = viewModelScope.launch { prefsManager.updateJustified(v) }
    fun updateSpreadMode(m: SpreadMode) = viewModelScope.launch { prefsManager.updateSpreadMode(m) }
    fun updateVolumeKeys(v: Boolean) = viewModelScope.launch { prefsManager.updateVolumeKeys(v) }
    fun updateBluetoothDoubleTap(v: Boolean) = viewModelScope.launch { prefsManager.updateBluetoothDoubleTap(v) }
    fun updateTapZonePreset(p: TapZonePreset) = viewModelScope.launch { prefsManager.updateTapZonePreset(p) }
    fun updateBrightnessEdge(e: BrightnessEdge) = viewModelScope.launch { prefsManager.updateBrightnessEdge(e) }
    fun updateReaderBrightness(v: Float) = viewModelScope.launch { prefsManager.updateReaderBrightness(v) }
    fun updateWarmFilter(v: Float) = viewModelScope.launch { prefsManager.updateWarmFilter(v) }
    fun updateBreakReminder(min: Int) = viewModelScope.launch { prefsManager.updateBreakReminder(min) }
    fun updateInvertPdf(v: Boolean) = viewModelScope.launch { prefsManager.updateInvertPdf(v) }
    fun updateKeepScreenOn(v: Boolean) = viewModelScope.launch { prefsManager.updateKeepScreenOn(v) }
    fun updateAutoScrollSpeed(v: Float) = viewModelScope.launch { prefsManager.updateAutoScrollSpeed(v) }
    fun updateTtsSettings(speed: Float, pitch: Float, voice: String) =
        viewModelScope.launch {
            ttsController.configure(speed, pitch, voice)
            prefsManager.updateTtsSettings(speed, pitch, voice)
        }
    fun updateTranslateLangs(src: TranslateLang, dst: TranslateLang) =
        viewModelScope.launch { prefsManager.updateTranslateLangs(src, dst) }
    fun updateAudioSpeed(speed: Float) = viewModelScope.launch {
        audiobookController.setSpeed(speed)
        prefsManager.updateAudioSpeed(speed)
    }
    fun updateLibraryGridMode(grid: Boolean) = viewModelScope.launch { prefsManager.updateLibraryGridMode(grid) }

    override fun onCleared() {
        super.onCleared()
        audiobookController.release()
        ttsController.release()
    }
}
