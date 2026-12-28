package com.example.data.parser

import android.media.MediaMetadataRetriever
import android.util.Base64
import com.example.data.model.BookChapter
import com.example.data.model.BookFormat
import com.example.data.model.ParsedBook
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.zip.ZipFile

/**
 * Streaming-first offline parser capable of opening 500 MB+ books without exhausting RAM.
 * Uses random-access ZipFile for EPUB/DOCX/CBZ, RandomAccessFile for MOBI, and
 * buffered line streaming for TXT. Rejects DRM-protected EPUBs and MOBIs cleanly.
 */
object UnifiedBookParser {

    private const val MAX_ENTRY_BYTES = 16 * 1024 * 1024
    private const val MAX_CHAPTERS_LOADED = 400
    private const val MAX_TXT_BYTES_PER_PASS = 24 * 1024 * 1024L // Safety cap for ultra-huge raw TXT

    fun parse(file: File, format: BookFormat, fallbackTitle: String): ParsedBook {
        if (!file.exists()) {
            return ParsedBook(
                title = fallbackTitle,
                author = "Autor desconocido",
                chapters = listOf(BookChapter("Error", listOf("No se encontró el archivo local.")))
            )
        }
        return try {
            when (format) {
                BookFormat.EPUB -> parseEpubStreaming(file, fallbackTitle)
                BookFormat.FB2 -> parseFb2Streaming(file, fallbackTitle)
                BookFormat.DOCX -> parseDocxStreaming(file, fallbackTitle)
                BookFormat.MOBI -> parseMobiStreaming(file, fallbackTitle)
                BookFormat.TXT -> parseTxtStreaming(file, fallbackTitle)
                BookFormat.CBZ, BookFormat.CBR -> ParsedBook(
                    title = fallbackTitle,
                    author = "Cómic / Manga",
                    chapters = emptyList()
                )
                BookFormat.PDF -> ParsedBook(
                    title = fallbackTitle,
                    author = "Documento PDF",
                    chapters = emptyList()
                )
                BookFormat.MP3, BookFormat.M4B, BookFormat.WAV -> {
                    val meta = extractAudioMetadata(file, fallbackTitle)
                    ParsedBook(
                        title = meta.title,
                        author = meta.author,
                        chapters = emptyList(),
                        extractedCoverBytes = meta.coverBytes
                    )
                }
            }
        } catch (e: Exception) {
            ParsedBook(
                title = fallbackTitle,
                author = "Autor desconocido",
                chapters = listOf(
                    BookChapter(
                        title = "Contenido",
                        paragraphs = listOf(
                            "No se pudo interpretar completamente este archivo (${e.localizedMessage ?: "formato no válido"}). Puedes probar convertirlo a EPUB desde la pestaña Conversor."
                        )
                    )
                ),
                warningMessage = e.localizedMessage
            )
        }
    }

    // ────────────────────────── EPUB (Random-Access ZipFile) ──────────────────────────

    private fun parseEpubStreaming(file: File, fallbackTitle: String): ParsedBook {
        ZipFile(file).use { zip ->
            // Detect Adobe ADEPT / Readium DRM early (no DRM support by design)
            val hasRightsXml = zip.getEntry("META-INF/rights.xml") != null
            val encryptionEntry = zip.getEntry("META-INF/encryption.xml")
            if (hasRightsXml) {
                return ParsedBook(
                    title = fallbackTitle,
                    author = "Protegido con DRM",
                    chapters = listOf(
                        BookChapter(
                            "Archivo con DRM no admitido",
                            listOf("Este EPUB contiene protección DRM (META-INF/rights.xml). Áurea solo admite libros propios libres de DRM, sin tienda ni cuentas.")
                        )
                    ),
                    isDrmProtected = true
                )
            }
            if (encryptionEntry != null) {
                val encXml = zip.getInputStream(encryptionEntry).use { readLimitedBytes(it).toString(Charsets.UTF_8) }
                // Font obfuscation (IDPF) is harmless; actual content encryption (AES/RSA) means DRM
                val looksLikeContentDrm = encXml.contains("http://www.w3.org/2001/04/xmlenc#aes", ignoreCase = true) ||
                    encXml.contains("rights.xml", ignoreCase = true)
                if (looksLikeContentDrm) {
                    return ParsedBook(
                        title = fallbackTitle,
                        author = "Protegido con DRM",
                        chapters = listOf(
                            BookChapter(
                                "Archivo con DRM no admitido",
                                listOf("Este EPUB tiene contenido cifrado con DRM. Áurea solo lee libros propios sin DRM.")
                            )
                        ),
                        isDrmProtected = true
                    )
                }
            }

            // Build case-insensitive lookup of entry names without reading bytes into RAM
            val entryNames = mutableListOf<String>()
            val enumeration = zip.entries()
            while (enumeration.hasMoreElements()) {
                val e = enumeration.nextElement()
                if (!e.isDirectory) {
                    sanitizeZipPath(e.name)?.let { entryNames.add(it) }
                }
            }
            fun findEntry(target: String) = entryNames.firstOrNull { it.equals(target, ignoreCase = true) }
                ?.let { name -> zip.getEntry(name) ?: zip.getEntry(name.replace('/', '\\')) }

            val containerEntry = findEntry("META-INF/container.xml")
            val opfPath = containerEntry?.let { e ->
                zip.getInputStream(e).use { parseContainerOpfPath(readLimitedBytes(it)) }
            } ?: entryNames.firstOrNull { it.endsWith(".opf", ignoreCase = true) }

            val opfDir = opfPath?.substringBeforeLast('/', "") ?: ""
            val opfEntry = opfPath?.let { findEntry(it) }

            var title = fallbackTitle
            var author = "Autor desconocido"
            val manifest = mutableMapOf<String, String>()
            val spineIds = mutableListOf<String>()
            var coverId: String? = null

            if (opfEntry != null) {
                val opfBytes = zip.getInputStream(opfEntry).use { readLimitedBytes(it) }
                safeXmlParser(ByteArrayInputStream(opfBytes)).let { parser ->
                    var event = parser.eventType
                    var currentTag = ""
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                currentTag = parser.name.substringAfter(':').lowercase()
                                when (currentTag) {
                                    "item" -> {
                                        val id = parser.getAttributeValue(null, "id")
                                        val href = parser.getAttributeValue(null, "href")
                                        val props = parser.getAttributeValue(null, "properties") ?: ""
                                        if (!id.isNullOrBlank() && !href.isNullOrBlank()) {
                                            manifest[id] = resolveRelativePath(opfDir, decodeHref(href))
                                            if (props.contains("cover-image", ignoreCase = true)) coverId = id
                                        }
                                    }
                                    "itemref" -> {
                                        parser.getAttributeValue(null, "idref")
                                            ?.takeIf { it.isNotBlank() }
                                            ?.let { spineIds.add(it) }
                                    }
                                    "meta" -> {
                                        val metaName = parser.getAttributeValue(null, "name")
                                        val content = parser.getAttributeValue(null, "content")
                                        if (metaName.equals("cover", ignoreCase = true) && !content.isNullOrBlank()) {
                                            coverId = content
                                        }
                                    }
                                }
                            }
                            XmlPullParser.TEXT -> {
                                val text = parser.text?.trim().orEmpty()
                                if (text.isNotEmpty()) {
                                    if (currentTag == "title" && title == fallbackTitle) title = text
                                    if (currentTag == "creator" && author == "Autor desconocido") author = text
                                }
                            }
                            XmlPullParser.END_TAG -> currentTag = ""
                        }
                        event = parser.next()
                    }
                }
            }

            val orderedPaths = if (spineIds.isNotEmpty()) {
                spineIds.mapNotNull { manifest[it] }
            } else {
                entryNames.filter {
                    val l = it.lowercase()
                    l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")
                }.sorted()
            }.take(MAX_CHAPTERS_LOADED)

            val chapters = mutableListOf<BookChapter>()
            orderedPaths.forEachIndexed { idx, path ->
                val e = findEntry(path) ?: return@forEachIndexed
                val html = zip.getInputStream(e).use { readLimitedBytes(it).toString(Charsets.UTF_8) }
                val (chapTitle, paras) = htmlToParagraphs(html, "Capítulo ${idx + 1}")
                if (paras.isNotEmpty()) {
                    chapters.add(BookChapter(chapTitle, paras))
                }
            }

            val coverEntry = coverId?.let { id -> manifest[id]?.let { findEntry(it) } }
                ?: entryNames.firstOrNull {
                    val l = it.lowercase()
                    l.contains("cover") && (l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".png"))
                }?.let { findEntry(it) }

            val coverBytes = coverEntry?.let { e ->
                zip.getInputStream(e).use { readLimitedBytes(it, maxBytes = 4 * 1024 * 1024) }
            }

            return ParsedBook(
                title = title.ifBlank { fallbackTitle },
                author = author.ifBlank { "Autor desconocido" },
                chapters = if (chapters.isNotEmpty()) chapters else listOf(BookChapter("Sin texto", listOf("Este EPUB no contiene capítulos de texto legibles."))),
                extractedCoverBytes = coverBytes
            )
        }
    }

    private fun parseContainerOpfPath(bytes: ByteArray): String? {
        val parser = safeXmlParser(ByteArrayInputStream(bytes))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name.substringAfter(':').equals("rootfile", ignoreCase = true)) {
                val fullPath = parser.getAttributeValue(null, "full-path")
                if (!fullPath.isNullOrBlank()) return sanitizeZipPath(fullPath)
            }
            event = parser.next()
        }
        return null
    }

    // ────────────────────────── FB2 (Streaming PullParser) ──────────────────────────

    private fun parseFb2Streaming(file: File, fallbackTitle: String): ParsedBook {
        var title = fallbackTitle
        val authorParts = mutableListOf<String>()
        var inTitleInfo = false
        var inAuthor = false
        var inBody = false
        var inSection = false
        var inSectionTitle = false
        var inBinary = false
        var binaryId = ""
        var coverId: String? = null
        var coverBytes: ByteArray? = null
        val currentParagraph = StringBuilder()
        val chapters = mutableListOf<BookChapter>()
        var currentChapterTitle = ""
        val currentChapterParas = mutableListOf<String>()
        var currentTag = ""

        FileInputStream(file).buffered(64 * 1024).use { fis ->
            val parser = safeXmlParser(fis)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name.substringAfter(':').lowercase()
                        currentTag = name
                        when (name) {
                            "title-info" -> inTitleInfo = true
                            "author" -> if (inTitleInfo) inAuthor = true
                            "body" -> if (!inBody) inBody = true
                            "section" -> if (inBody) {
                                if (inSection && currentChapterParas.isNotEmpty()) {
                                    chapters.add(
                                        BookChapter(
                                            currentChapterTitle.ifBlank { "Capítulo ${chapters.size + 1}" },
                                            currentChapterParas.toList()
                                        )
                                    )
                                    currentChapterParas.clear()
                                    currentChapterTitle = ""
                                }
                                inSection = true
                            }
                            "title" -> if (inBody && inSection) inSectionTitle = true
                            "p", "v", "subtitle" -> if (inBody) currentParagraph.clear()
                            "image" -> if (inTitleInfo) {
                                val href = parser.getAttributeValue(null, "l:href")
                                    ?: parser.getAttributeValue(null, "xlink:href")
                                    ?: parser.getAttributeValue(null, "href")
                                if (!href.isNullOrBlank()) coverId = href.removePrefix("#")
                            }
                            "binary" -> {
                                inBinary = true
                                binaryId = parser.getAttributeValue(null, "id").orEmpty()
                                currentParagraph.clear()
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text ?: ""
                        when {
                            inBinary -> if (coverBytes == null && (coverId == null || binaryId == coverId) && currentParagraph.length < 3_000_000) {
                                currentParagraph.append(text)
                            }
                            inTitleInfo && currentTag == "book-title" -> {
                                val t = text.trim()
                                if (t.isNotEmpty() && title == fallbackTitle) title = t
                            }
                            inTitleInfo && inAuthor && (currentTag == "first-name" || currentTag == "last-name") -> {
                                val t = text.trim()
                                if (t.isNotEmpty()) authorParts.add(t)
                            }
                            inBody && (inSectionTitle || currentTag == "p" || currentTag == "v" || currentTag == "subtitle") -> {
                                currentParagraph.append(text)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val name = parser.name.substringAfter(':').lowercase()
                        when (name) {
                            "title-info" -> inTitleInfo = false
                            "author" -> inAuthor = false
                            "title" -> if (inSectionTitle) {
                                currentChapterTitle = currentParagraph.toString().replace("\\s+".toRegex(), " ").trim()
                                currentParagraph.clear()
                                inSectionTitle = false
                            }
                            "p", "v", "subtitle" -> {
                                if (inBody && !inSectionTitle) {
                                    val cleaned = currentParagraph.toString().replace("\\s+".toRegex(), " ").trim()
                                    if (cleaned.isNotEmpty()) currentChapterParas.add(cleaned)
                                }
                                currentParagraph.clear()
                            }
                            "section" -> {
                                if (currentChapterParas.isNotEmpty() && chapters.size < MAX_CHAPTERS_LOADED) {
                                    chapters.add(
                                        BookChapter(
                                            currentChapterTitle.ifBlank { "Capítulo ${chapters.size + 1}" },
                                            currentChapterParas.toList()
                                        )
                                    )
                                    currentChapterParas.clear()
                                    currentChapterTitle = ""
                                }
                                inSection = false
                            }
                            "binary" -> {
                                if (coverBytes == null && binaryId.isNotBlank() && (coverId == null || binaryId == coverId)) {
                                    try {
                                        coverBytes = Base64.decode(currentParagraph.toString(), Base64.DEFAULT)
                                    } catch (_: Exception) { }
                                }
                                inBinary = false
                                currentParagraph.clear()
                            }
                        }
                        currentTag = ""
                    }
                }
                event = parser.next()
            }
        }

        if (currentChapterParas.isNotEmpty()) {
            chapters.add(BookChapter(currentChapterTitle.ifBlank { "Capítulo ${chapters.size + 1}" }, currentChapterParas.toList()))
        }

        return ParsedBook(
            title = title,
            author = authorParts.joinToString(" ").ifBlank { "Autor desconocido" },
            chapters = chapters.ifEmpty { listOf(BookChapter("Contenido", listOf("El archivo FB2 no contenía texto legible."))) },
            extractedCoverBytes = coverBytes
        )
    }

    // ────────────────────────── DOCX (Random-Access ZipFile) ──────────────────────────

    private fun parseDocxStreaming(file: File, fallbackTitle: String): ParsedBook {
        ZipFile(file).use { zip ->
            var title = fallbackTitle
            var author = "Autor desconocido"
            zip.getEntry("docProps/core.xml")?.let { core ->
                val parser = safeXmlParser(zip.getInputStream(core).buffered())
                var event = parser.eventType
                var tag = ""
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> tag = parser.name.substringAfter(':').lowercase()
                        XmlPullParser.TEXT -> {
                            val t = parser.text?.trim().orEmpty()
                            if (t.isNotEmpty()) {
                                if (tag == "title" && title == fallbackTitle) title = t
                                if (tag == "creator" && author == "Autor desconocido") author = t
                            }
                        }
                        XmlPullParser.END_TAG -> tag = ""
                    }
                    event = parser.next()
                }
            }

            val paragraphs = mutableListOf<String>()
            zip.getEntry("word/document.xml")?.let { doc ->
                val current = StringBuilder()
                var insideT = false
                zip.getInputStream(doc).buffered(64 * 1024).use { stream ->
                    val parser = safeXmlParser(stream)
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT && paragraphs.size < 12_000) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                val n = parser.name.substringAfter(':').lowercase()
                                if (n == "p") current.clear()
                                if (n == "t") insideT = true
                                if (n == "br" || n == "cr") current.append("\n")
                                if (n == "tab") current.append(" ")
                            }
                            XmlPullParser.TEXT -> if (insideT) current.append(parser.text.orEmpty())
                            XmlPullParser.END_TAG -> {
                                val n = parser.name.substringAfter(':').lowercase()
                                if (n == "t") insideT = false
                                if (n == "p") {
                                    val line = current.toString().trim()
                                    if (line.isNotEmpty()) paragraphs.add(line)
                                    current.clear()
                                }
                            }
                        }
                        event = parser.next()
                    }
                }
            }

            return ParsedBook(
                title = title,
                author = author,
                chapters = splitParagraphsIntoChapters(paragraphs)
                    .ifEmpty { listOf(BookChapter("Documento", listOf("No se encontró texto en el archivo DOCX."))) }
            )
        }
    }

    // ────────────────────────── MOBI (RandomAccessFile — Safe on 500MB+) ──────────────────────────

    private fun parseMobiStreaming(file: File, fallbackTitle: String): ParsedBook {
        RandomAccessFile(file, "r").use { raf ->
            val fileLen = raf.length()
            if (fileLen < 100L) {
                return ParsedBook(fallbackTitle, "Autor desconocido", listOf(BookChapter("Error", listOf("Archivo MOBI demasiado pequeño o dañado."))))
            }

            val nameBytes = ByteArray(32)
            raf.seek(0)
            raf.readFully(nameBytes)
            val rawDbName = String(nameBytes, Charsets.ISO_8859_1).trim('\u0000', ' ')

            raf.seek(76)
            val numRecords = raf.readUnsignedShort()
            if (numRecords <= 1 || 78L + numRecords * 8L > fileLen) {
                return parseTxtStreaming(file, fallbackTitle)
            }

            val offsets = LongArray(numRecords) { i ->
                raf.seek(78L + i * 8L)
                raf.readInt().toLong() and 0xFFFFFFFFL
            }

            val rec0Start = offsets[0]
            val rec0End = if (numRecords > 1) offsets[1] else fileLen
            val rec0Size = (rec0End - rec0Start).toInt()
            if (rec0Start < 0 || rec0End > fileLen || rec0Size < 16 || rec0Size > 2 * 1024 * 1024) {
                return ParsedBook(fallbackTitle, "Autor desconocido", listOf(BookChapter("Error", listOf("Cabecera PalmDOC no válida."))))
            }

            val rec0 = ByteArray(rec0Size)
            raf.seek(rec0Start)
            raf.readFully(rec0)
            val buf = ByteBuffer.wrap(rec0).order(ByteOrder.BIG_ENDIAN)

            val compression = buf.getShort(0).toInt() and 0xFFFF
            val recordCount = buf.getShort(8).toInt() and 0xFFFF
            val encryption = buf.getShort(12).toInt() and 0xFFFF

            if (encryption != 0) {
                return ParsedBook(
                    title = rawDbName.ifBlank { fallbackTitle },
                    author = "Protegido con DRM",
                    chapters = listOf(
                        BookChapter(
                            "Archivo con DRM no admitido",
                            listOf("Este archivo MOBI está cifrado con DRM. Áurea solo admite libros propios libres de DRM.")
                        )
                    ),
                    isDrmProtected = true
                )
            }

            var title = rawDbName.ifBlank { fallbackTitle }
            var author = "Autor desconocido"
            var charset = Charsets.UTF_8

            if (rec0Size > 132 && String(rec0, 16, 4, Charsets.US_ASCII) == "MOBI") {
                val mobiHeaderLen = buf.getInt(20)
                val encodingCode = buf.getInt(28)
                charset = if (encodingCode == 65001) Charsets.UTF_8 else Charset.forName("windows-1252")
                val fullNameOffset = buf.getInt(84)
                val fullNameLen = buf.getInt(88)
                if (fullNameLen in 1..200 && fullNameOffset + fullNameLen <= rec0Size) {
                    val fn = String(rec0, fullNameOffset, fullNameLen, charset).trim()
                    if (fn.isNotBlank()) title = fn
                }
                val exthFlags = buf.getInt(128)
                val exthStart = 16 + mobiHeaderLen
                if ((exthFlags and 0x40) != 0 && exthStart + 12 < rec0Size &&
                    String(rec0, exthStart, 4, Charsets.US_ASCII) == "EXTH"
                ) {
                    val exthCount = buf.getInt(exthStart + 8)
                    var pos = exthStart + 12
                    repeat(exthCount.coerceAtMost(100)) {
                        if (pos + 8 > rec0Size) return@repeat
                        val type = buf.getInt(pos)
                        val len = buf.getInt(pos + 4)
                        if (len < 8 || pos + len > rec0Size) return@repeat
                        val value = String(rec0, pos + 8, len - 8, charset).trim()
                        if (type == 100 && value.isNotBlank()) author = value
                        if (type == 503 && value.isNotBlank()) title = value
                        pos += len
                    }
                }
            }

            val textOut = ByteArrayOutputStream()
            val maxTextRec = recordCount.coerceAtMost(numRecords - 1).coerceAtMost(350)
            for (i in 1..maxTextRec) {
                val start = offsets[i]
                val end = if (i + 1 < numRecords) offsets[i + 1] else fileLen
                val len = (end - start).toInt()
                if (start < 0 || end > fileLen || len <= 0 || len > 1024 * 1024) continue
                val record = ByteArray(len)
                raf.seek(start)
                raf.readFully(record)
                when (compression) {
                    1 -> textOut.write(record)
                    2 -> textOut.write(decompressPalmDoc(record))
                    else -> textOut.write(record)
                }
                if (textOut.size() > 8 * 1024 * 1024) break
            }

            val decoded = textOut.toByteArray().toString(charset)
            val (_, paras) = htmlToParagraphs(decoded, "Contenido")
            return ParsedBook(
                title = title,
                author = author,
                chapters = splitParagraphsIntoChapters(paras).ifEmpty {
                    listOf(BookChapter("Aviso", listOf("Este MOBI usa compresión KF8/HUFF no compatible. Puedes convertirlo o importar su versión EPUB.")))
                }
            )
        }
    }

    private fun decompressPalmDoc(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(data.size * 2)
        var i = 0
        while (i < data.size) {
            val c = data[i++].toInt() and 0xFF
            when {
                c == 0 -> out.write(0)
                c in 1..8 -> {
                    var count = c
                    while (count-- > 0 && i < data.size) out.write(data[i++].toInt())
                }
                c in 9..0x7F -> out.write(c)
                c in 0x80..0xBF -> {
                    if (i >= data.size) break
                    val next = data[i++].toInt() and 0xFF
                    val pair = ((c shl 8) or next) and 0x3FFF
                    val dist = pair shr 3
                    val len = (pair and 0x07) + 3
                    val current = out.toByteArray()
                    var start = (current.size - dist).coerceAtLeast(0)
                    for (k in 0 until len) {
                        val idx = start + k
                        if (idx in current.indices) out.write(current[idx].toInt())
                    }
                }
                else -> {
                    out.write(' '.code)
                    out.write(c xor 0x80)
                }
            }
        }
        return out.toByteArray()
    }

    // ────────────────────────── TXT (Buffered Streaming) ──────────────────────────

    private fun parseTxtStreaming(file: File, fallbackTitle: String): ParsedBook {
        val charset = detectCharsetSample(file)
        val paragraphs = mutableListOf<String>()
        val buffer = StringBuilder()
        var bytesRead = 0L

        BufferedReader(InputStreamReader(FileInputStream(file), charset), 64 * 1024).use { reader ->
            while (bytesRead < MAX_TXT_BYTES_PER_PASS && paragraphs.size < 16_000) {
                val line = reader.readLine() ?: break
                bytesRead += line.length + 1
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    if (buffer.isNotEmpty()) {
                        paragraphs.add(buffer.toString().trim())
                        buffer.clear()
                    }
                } else if (isLikelyHeading(trimmed)) {
                    if (buffer.isNotEmpty()) {
                        paragraphs.add(buffer.toString().trim())
                        buffer.clear()
                    }
                    paragraphs.add(trimmed)
                } else {
                    if (buffer.isNotEmpty()) buffer.append(' ')
                    buffer.append(trimmed)
                }
            }
        }
        if (buffer.isNotEmpty()) paragraphs.add(buffer.toString().trim())

        val chapters = splitParagraphsIntoChapters(paragraphs)
        return ParsedBook(
            title = fallbackTitle,
            author = "Texto local",
            chapters = chapters.ifEmpty { listOf(BookChapter("Inicio", listOf("Archivo de texto vacío."))) }
        )
    }

    private fun detectCharsetSample(file: File): Charset {
        val sample = ByteArray(minOf(file.length(), 16_384L).toInt())
        FileInputStream(file).use { it.read(sample) }
        if (sample.size >= 3 && sample[0] == 0xEF.toByte() && sample[1] == 0xBB.toByte() && sample[2] == 0xBF.toByte()) {
            return Charsets.UTF_8
        }
        val utf8 = String(sample, Charsets.UTF_8)
        return if (utf8.contains('\uFFFD')) {
            try { Charset.forName("windows-1252") } catch (_: Exception) { Charsets.ISO_8859_1 }
        } else Charsets.UTF_8
    }

    // ────────────────────────── CBZ / CBR (Random-Access ZipFile) ──────────────────────────

    data class ComicInfo(val pageNames: List<String>, val isUnsupportedRar: Boolean = false, val error: String? = null)

    fun inspectComic(file: File): ComicInfo {
        if (!file.exists()) return ComicInfo(emptyList(), error = "No se encontró el archivo.")
        val magic = ByteArray(7)
        val read = FileInputStream(file).use { it.read(magic) }
        val isRar = read >= 4 && magic[0] == 0x52.toByte() && magic[1] == 0x61.toByte() &&
            magic[2] == 0x72.toByte() && magic[3] == 0x21.toByte()
        if (isRar) {
            return ComicInfo(
                emptyList(),
                isUnsupportedRar = true,
                error = "Este archivo CBR usa compresión RAR propietaria. Renómbralo a CBZ (ZIP) para leerlo offline al instante."
            )
        }
        return try {
            val images = mutableListOf<String>()
            ZipFile(file).use { zip ->
                val en = zip.entries()
                while (en.hasMoreElements()) {
                    val entry = en.nextElement()
                    if (!entry.isDirectory) {
                        val lower = entry.name.lowercase()
                        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                            lower.endsWith(".png") || lower.endsWith(".webp")
                        ) {
                            sanitizeZipPath(entry.name)?.let { images.add(it) }
                        }
                    }
                }
            }
            ComicInfo(images.sortedWith(naturalComparator))
        } catch (e: Exception) {
            ComicInfo(emptyList(), error = "No se pudo leer el archivo de cómic: ${e.localizedMessage}")
        }
    }

    fun extractComicPage(file: File, entryName: String): ByteArray? {
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry(entryName) ?: zip.getEntry(entryName.replace('/', '\\')) ?: return null
                zip.getInputStream(entry).use { readLimitedBytes(it, maxBytes = 12 * 1024 * 1024) }
            }
        } catch (_: Exception) {
            null
        }
    }

    // ────────────────────────── AUDIO MP3 / M4B ──────────────────────────

    data class AudioMeta(
        val title: String,
        val author: String,
        val durationMs: Long,
        val coverBytes: ByteArray?
    )

    fun extractAudioMetadata(file: File, fallbackTitle: String): AudioMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackTitle
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
                ?: "Audiolibro"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val art = retriever.embeddedPicture
            AudioMeta(title, artist.ifBlank { "Audiolibro" }, duration, art)
        } catch (_: Exception) {
            AudioMeta(fallbackTitle, "Audiolibro", 0L, null)
        } finally {
            try { retriever.release() } catch (_: Exception) { }
        }
    }

    // ────────────────────────── Helpers ──────────────────────────

    private fun htmlToParagraphs(html: String, defaultTitle: String): Pair<String, List<String>> {
        val noScripts = html.replace(Regex("<(script|style|head)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE), " ")
        val titleMatch = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(html)
        val h1Match = Regex("<h[12][^>]*>([\\s\\S]*?)</h[12]>", RegexOption.IGNORE_CASE).find(noScripts)
        val heading = (h1Match?.groupValues?.get(1) ?: titleMatch?.groupValues?.get(1))
            ?.let { stripTagsAndDecodeEntities(it) }
            ?.takeIf { it.isNotBlank() && it.length < 90 }
            ?: defaultTitle

        val withBreaks = noScripts
            .replace(Regex("</?(p|div|h[1-6]|li|br|blockquote|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
        val decoded = decodeHtmlEntities(withBreaks)
        val paras = decoded.split("\n")
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }

        return heading to paras
    }

    private fun stripTagsAndDecodeEntities(s: String): String =
        decodeHtmlEntities(s.replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")
        .replace("&laquo;", "«")
        .replace("&raquo;", "»")
        .replace("&hellip;", "…")
        .replace("&ldquo;", "“")
        .replace("&rdquo;", "”")
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }
        .replace(Regex("&#x([0-9a-fA-F]+);")) { m -> m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: "" }

    private fun isLikelyHeading(line: String): Boolean {
        if (line.length > 75) return false
        return Regex("^(cap[ií]tulo|libro|parte|secci[oó]n|pr[oó]logo|ep[ií]logo|prefacio|canto)\\b.*", RegexOption.IGNORE_CASE).matches(line) ||
            Regex("^[IVXLCDM]+\\.?\\s*$").matches(line)
    }

    private fun splitParagraphsIntoChapters(paragraphs: List<String>): List<BookChapter> {
        if (paragraphs.isEmpty()) return emptyList()
        val chapters = mutableListOf<BookChapter>()
        var currentTitle = "Inicio"
        val current = mutableListOf<String>()

        for (p in paragraphs) {
            if (isLikelyHeading(p) && current.isNotEmpty()) {
                chapters.add(BookChapter(currentTitle, current.toList()))
                current.clear()
                currentTitle = p
            } else if (isLikelyHeading(p) && current.isEmpty()) {
                currentTitle = p
            } else {
                current.add(p)
                if (current.size >= 45 && chapters.size < MAX_CHAPTERS_LOADED) {
                    chapters.add(BookChapter(currentTitle, current.toList()))
                    current.clear()
                    currentTitle = "Parte ${chapters.size + 1}"
                }
            }
        }
        if (current.isNotEmpty()) chapters.add(BookChapter(currentTitle, current.toList()))
        return chapters
    }

    private fun sanitizeZipPath(raw: String): String? {
        val clean = raw.replace('\\', '/').trimStart('/')
        if (clean.contains("..")) return null
        return clean.ifBlank { null }
    }

    private fun resolveRelativePath(baseDir: String, rel: String): String {
        if (baseDir.isBlank()) return rel.trimStart('/')
        val combined = "$baseDir/$rel".split('/')
        val stack = ArrayDeque<String>()
        for (part in combined) {
            when (part) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeLast()
                else -> stack.addLast(part)
            }
        }
        return stack.joinToString("/")
    }

    private fun decodeHref(href: String): String = try {
        java.net.URLDecoder.decode(href.substringBefore('#'), "UTF-8")
    } catch (_: Exception) {
        href.substringBefore('#')
    }

    private fun readLimitedBytes(zis: InputStream, maxBytes: Int = MAX_ENTRY_BYTES): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun safeXmlParser(stream: InputStream): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newPullParser().apply { setInput(stream, null) }
    }

    private val naturalComparator = Comparator<String> { a, b ->
        val regex = Regex("\\d+|\\D+")
        val partsA = regex.findAll(a.lowercase()).map { it.value }.toList()
        val partsB = regex.findAll(b.lowercase()).map { it.value }.toList()
        val count = minOf(partsA.size, partsB.size)
        for (i in 0 until count) {
            val pa = partsA[i]
            val pb = partsB[i]
            val na = pa.toLongOrNull()
            val nb = pb.toLongOrNull()
            val cmp = if (na != null && nb != null) na.compareTo(nb) else pa.compareTo(pb)
            if (cmp != 0) return@Comparator cmp
        }
        partsA.size.compareTo(partsB.size)
    }
}
