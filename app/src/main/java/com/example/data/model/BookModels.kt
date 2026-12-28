package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BookFormat(val label: String, val isAudio: Boolean = false, val isComic: Boolean = false) {
    EPUB("EPUB"),
    PDF("PDF"),
    MOBI("MOBI"),
    FB2("FB2"),
    DOCX("DOCX"),
    TXT("TXT"),
    CBZ("CBZ", isComic = true),
    CBR("CBR", isComic = true),
    MP3("MP3", isAudio = true),
    M4B("M4B", isAudio = true),
    WAV("WAV", isAudio = true);

    val isTextReflowable: Boolean
        get() = this in listOf(EPUB, MOBI, FB2, DOCX, TXT)

    companion object {
        fun fromFileName(name: String): BookFormat {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "epub" -> EPUB
                "pdf" -> PDF
                "mobi", "azw", "azw3", "prc" -> MOBI
                "fb2" -> FB2
                "docx" -> DOCX
                "txt", "md", "text" -> TXT
                "cbz", "zip" -> CBZ
                "cbr", "rar" -> CBR
                "mp3" -> MP3
                "m4b", "m4a", "aac" -> M4B
                "wav" -> WAV
                else -> TXT
            }
        }
    }
}

enum class AppAppearanceMode(val id: String, val label: String, val description: String) {
    PAPER("paper", "Papel crema", "Tinta negra sobre papel hueso"),
    SEPIA("sepia", "Sepia", "Pergamino clásico cálido"),
    OLED("oled", "OLED Negro", "Papel negro puro para noche"),
    AUTO("auto", "Automático", "Papel de día · OLED de 20:00 a 07:00");

    companion object {
        fun fromId(id: String): AppAppearanceMode = entries.find { it.id == id } ?: PAPER
    }
}

enum class ReadingTheme(
    val id: String,
    val label: String,
    val description: String
) {
    PAPER("paper", "Papel crema", "Blanco hueso y tinta negra"),
    SEPIA("sepia", "Sepia", "Pergamino suave"),
    OBSIDIAN("obsidian", "Carbón", "Oscuro mate"),
    OLED("oled", "OLED Negro", "Negro puro #000000");

    companion object {
        fun fromId(id: String): ReadingTheme = entries.find { it.id == id } ?: PAPER
    }
}

enum class ReaderFont(val id: String, val label: String) {
    LORA("lora", "Lora"),
    MERRIWEATHER("merriweather", "Merriweather"),
    PLAYFAIR("playfair", "Playfair Display"),
    INTER("inter", "Inter"),
    MONO("mono", "JetBrains Mono");

    companion object {
        fun fromId(id: String): ReaderFont = entries.find { it.id == id } ?: LORA
    }
}

enum class SpreadMode(val id: String, val label: String) {
    AUTO("auto", "Auto plegable"),
    SINGLE("single", "1 columna"),
    DOUBLE("double", "2 columnas");

    companion object {
        fun fromId(id: String): SpreadMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class TapZonePreset(val id: String, val label: String, val description: String) {
    CLASSIC("classic", "Clásico", "Izq: atrás · Centro: menú · Der: siguiente"),
    RIGHT_HAND("right_hand", "Mano derecha", "Izq: atrás · Der y abajo: siguiente"),
    EDGES_ONLY("edges_only", "Solo bordes", "18% bordes para evitar toques accidentales"),
    INVERTED("inverted", "Invertido", "Izq: siguiente · Der: atrás (estilo manga)");

    companion object {
        fun fromId(id: String): TapZonePreset = entries.find { it.id == id } ?: CLASSIC
    }
}

enum class BrightnessEdge(val id: String, val label: String) {
    LEFT("left", "Borde izquierdo"),
    RIGHT("right", "Borde derecho"),
    OFF("off", "Desactivado");

    companion object {
        fun fromId(id: String): BrightnessEdge = entries.find { it.id == id } ?: LEFT
    }
}

enum class TranslateLang(val code: String, val label: String) {
    EN("en", "Inglés"),
    ES("es", "Español"),
    FR("fr", "Francés"),
    IT("it", "Italiano"),
    DE("de", "Alemán"),
    PT("pt", "Portugués");

    companion object {
        fun fromCode(code: String): TranslateLang = entries.find { it.code == code } ?: EN
    }
}

enum class AnnotationType(val label: String) {
    BOOKMARK("Marcador"),
    HIGHLIGHT("Subrayado"),
    NOTE("Nota")
}

enum class HighlightColor(val id: String, val label: String, val hex: Long) {
    GOLD("gold", "Oro", 0xFFD4AF37),
    AMBER("amber", "Ámbar", 0xFFD98A3D),
    SAGE("sage", "Salvia", 0xFF7CA382),
    ROSE("rose", "Rosa", 0xFFC27B88);

    companion object {
        fun fromId(id: String): HighlightColor = entries.find { it.id == id } ?: GOLD
    }
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "books",
    indices = [Index(value = ["folderId"])]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val format: String,
    val filePath: String,
    val coverPath: String? = null,
    val coverDrawableName: String? = null,
    val folderId: Long? = null,
    val fileSizeBytes: Long = 0,
    val totalUnits: Int = 1,
    val currentChapter: Int = 0,
    val anchorCharOffset: Int = 0,
    val currentPage: Int = 0,
    val audioPositionMs: Long = 0L,
    val audioDurationMs: Long = 0L,
    val progress: Float = 0f,
    val isFinished: Boolean = false,
    val isSample: Boolean = false,
    val isDrmRejected: Boolean = false,
    // Per-book typography & theme memory
    val useCustomSettings: Boolean = false,
    val overrideThemeId: String? = null,
    val overrideFontId: String? = null,
    val overrideFontSizeSp: Float? = null,
    val overrideLineHeight: Float? = null,
    val overrideMarginDp: Float? = null,
    val overrideJustified: Boolean? = null,
    val overrideSpreadModeId: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L
) {
    val bookFormat: BookFormat
        get() = try { BookFormat.valueOf(format) } catch (_: Exception) { BookFormat.TXT }
}

@Entity(
    tableName = "annotations",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"])]
)
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val type: String,
    val chapterIndex: Int = 0,
    val charOffset: Int = 0,
    val pageIndex: Int = 0,
    val audioTimestampMs: Long = 0L,
    val excerpt: String,
    val note: String = "",
    val colorId: String = HighlightColor.GOLD.id,
    val progress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
) {
    val annotationType: AnnotationType
        get() = try { AnnotationType.valueOf(type) } catch (_: Exception) { AnnotationType.BOOKMARK }
    val highlightColor: HighlightColor
        get() = HighlightColor.fromId(colorId)
}

@Entity(tableName = "custom_dictionary")
data class CustomDictEntryEntity(
    @PrimaryKey val normalizedWord: String,
    val displayWord: String,
    val definition: String,
    val partOfSpeech: String = "Nota personal",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reading_sessions",
    indices = [Index(value = ["dateKey"])]
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,          // yyyy-MM-dd
    val bookId: Long,
    val pagesRead: Int = 0,
    val durationSeconds: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "opds_catalogs")
data class OpdsCatalogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val username: String = "",
    val password: String = "",
    val isCalibre: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

data class BookChapter(
    val title: String,
    val paragraphs: List<String>
)

data class ParsedBook(
    val title: String,
    val author: String,
    val chapters: List<BookChapter>,
    val extractedCoverBytes: ByteArray? = null,
    val isDrmProtected: Boolean = false,
    val warningMessage: String? = null
)

data class ReaderPreferences(
    val appAppearanceMode: AppAppearanceMode = AppAppearanceMode.PAPER,
    val theme: ReadingTheme = ReadingTheme.PAPER,
    val font: ReaderFont = ReaderFont.LORA,
    val fontSizeSp: Float = 18f,
    val lineHeightMultiplier: Float = 1.60f,
    val horizontalMarginDp: Float = 26f,
    val justified: Boolean = true,
    val spreadMode: SpreadMode = SpreadMode.AUTO,
    val pageTurnAnimation: Boolean = true,
    val pageTurnSound: Boolean = false,
    val einkRefreshEnabled: Boolean = false,
    val volumeKeysTurnPage: Boolean = true,
    val bluetoothDoubleTapEnabled: Boolean = true,
    val tapZonePreset: TapZonePreset = TapZonePreset.CLASSIC,
    val brightnessEdge: BrightnessEdge = BrightnessEdge.LEFT,
    val gestureBrightnessEnabled: Boolean = true,
    val readerBrightness: Float = -1f,
    val warmFilterStrength: Float = 0f,
    val breakReminderMinutes: Int = 30,
    val invertPdfInDarkMode: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoScrollSpeed: Float = 1.0f,
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsVoiceName: String = "",
    val translateSourceLang: TranslateLang = TranslateLang.ES,
    val translateTargetLang: TranslateLang = TranslateLang.EN,
    val audioSpeed: Float = 1.0f,
    val libraryGridMode: Boolean = true
)

data class DictionaryResult(
    val word: String,
    val lemma: String,
    val partOfSpeech: String,
    val definition: String,
    val isCustom: Boolean = false,
    val found: Boolean = true
)

/**
 * Resolves effective reading style by layering per-book overrides over global preferences.
 */
fun ReaderPreferences.effectiveFor(book: BookEntity?): ReaderPreferences {
    if (book == null || !book.useCustomSettings) return this
    return copy(
        theme = book.overrideThemeId?.let { ReadingTheme.fromId(it) } ?: theme,
        font = book.overrideFontId?.let { ReaderFont.fromId(it) } ?: font,
        fontSizeSp = book.overrideFontSizeSp ?: fontSizeSp,
        lineHeightMultiplier = book.overrideLineHeight ?: lineHeightMultiplier,
        horizontalMarginDp = book.overrideMarginDp ?: horizontalMarginDp,
        justified = book.overrideJustified ?: justified,
        spreadMode = book.overrideSpreadModeId?.let { SpreadMode.fromId(it) } ?: spreadMode
    )
}
