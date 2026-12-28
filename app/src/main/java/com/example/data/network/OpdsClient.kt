package com.example.data.network

import android.util.Base64
import com.example.data.model.OpdsCatalogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class OpdsEntry(
    val title: String,
    val author: String,
    val summary: String,
    val downloadUrl: String?,
    val formatLabel: String,
    val navUrl: String? = null
)

data class OpdsFeedResult(
    val feedTitle: String,
    val entries: List<OpdsEntry>,
    val nextPageUrl: String? = null,
    val error: String? = null
)

/**
 * Lightweight zero-dependency OPDS 1.2 Atom XML client supporting Calibre Content Server
 * over local Wi-Fi (e.g., http://192.168.1.10:8080/opds) and personal OPDS libraries.
 * Strictly invoked only by explicit user action — zero telemetry or background polling.
 */
object OpdsClient {

    suspend fun fetchFeed(catalog: OpdsCatalogEntity, overrideUrl: String? = null): OpdsFeedResult =
        withContext(Dispatchers.IO) {
            val targetUrl = (overrideUrl ?: catalog.url).trim()
            if (targetUrl.isBlank()) {
                return@withContext OpdsFeedResult("OPDS", emptyList(), error = "URL vacía.")
            }
            val normalizedUrl = if (targetUrl.startsWith("http://") || targetUrl.startsWith("https://")) {
                targetUrl
            } else {
                "http://$targetUrl"
            }

            try {
                val conn = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 12000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/atom+xml, application/xml, text/xml")
                    applyBasicAuth(this, catalog.username, catalog.password)
                }

                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    return@withContext OpdsFeedResult(
                        catalog.name,
                        emptyList(),
                        error = "El servidor respondió con código HTTP $code. Verifica que Calibre esté encendido en la misma red Wi-Fi."
                    )
                }

                val baseUri = URI(normalizedUrl)
                val result = conn.inputStream.buffered().use { stream ->
                    parseAtomFeed(stream, baseUri, catalog.name)
                }
                conn.disconnect()
                result
            } catch (e: Exception) {
                OpdsFeedResult(
                    catalog.name,
                    emptyList(),
                    error = "No se pudo conectar (${e.localizedMessage ?: "sin respuesta"}). Revisa la IP/puerto y que ambos dispositivos compartan Wi-Fi."
                )
            }
        }

    suspend fun downloadBook(
        catalog: OpdsCatalogEntity,
        downloadUrl: String,
        targetFile: File,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            targetFile.parentFile?.mkdirs()
            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                applyBasicAuth(this, catalog.username, catalog.password)
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext false
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            conn.inputStream.buffered(64 * 1024).use { input ->
                FileOutputStream(targetFile).buffered(64 * 1024).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            true
        } catch (_: Exception) {
            targetFile.delete()
            false
        }
    }

    private fun applyBasicAuth(conn: HttpURLConnection, user: String, pass: String) {
        if (user.isNotBlank()) {
            val encoded = Base64.encodeToString("$user:$pass".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            conn.setRequestProperty("Authorization", "Basic $encoded")
        }
    }

    private fun parseAtomFeed(stream: java.io.InputStream, baseUri: URI, fallbackTitle: String): OpdsFeedResult {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(stream, null) }

        var feedTitle = fallbackTitle
        var nextPageUrl: String? = null
        val entries = mutableListOf<OpdsEntry>()

        var inEntry = false
        var tag = ""
        var title = ""
        var author = ""
        var summary = ""
        var downloadUrl: String? = null
        var formatLabel = "EPUB"
        var navUrl: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name.substringAfter(':').lowercase()
                    tag = name
                    when (name) {
                        "entry" -> {
                            inEntry = true
                            title = ""; author = ""; summary = ""
                            downloadUrl = null; navUrl = null; formatLabel = "EPUB"
                        }
                        "link" -> {
                            val rel = parser.getAttributeValue(null, "rel").orEmpty().lowercase()
                            val type = parser.getAttributeValue(null, "type").orEmpty().lowercase()
                            val href = parser.getAttributeValue(null, "href").orEmpty()
                            if (href.isNotBlank()) {
                                val resolved = resolveUrl(baseUri, href)
                                if (!inEntry && rel == "next") {
                                    nextPageUrl = resolved
                                } else if (inEntry) {
                                    when {
                                        rel.contains("acquisition") || isBookMime(type) -> {
                                            val newFmt = mimeToFormat(type, href)
                                            // Prefer EPUB over other formats when multiple links exist
                                            if (downloadUrl == null || newFmt == "EPUB") {
                                                downloadUrl = resolved
                                                formatLabel = newFmt
                                            }
                                        }
                                        type.contains("atom+xml") || rel == "subsection" -> {
                                            if (navUrl == null) navUrl = resolved
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        if (!inEntry && tag == "title" && feedTitle == fallbackTitle) feedTitle = text
                        if (inEntry) {
                            when (tag) {
                                "title" -> if (title.isBlank()) title = text
                                "name" -> author = if (author.isBlank()) text else "$author, $text"
                                "summary", "content" -> if (summary.isBlank()) summary = text.replace(Regex("<[^>]+>"), " ").trim()
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name.substringAfter(':').lowercase()
                    if (name == "entry" && inEntry) {
                        if (title.isNotBlank() && (downloadUrl != null || navUrl != null)) {
                            entries.add(
                                OpdsEntry(
                                    title = title,
                                    author = author.ifBlank { if (downloadUrl != null) "Autor desconocido" else "Catálogo" },
                                    summary = summary.take(180),
                                    downloadUrl = downloadUrl,
                                    formatLabel = formatLabel,
                                    navUrl = navUrl
                                )
                            )
                        }
                        inEntry = false
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }

        return OpdsFeedResult(feedTitle, entries, nextPageUrl)
    }

    private fun resolveUrl(baseUri: URI, href: String): String = try {
        baseUri.resolve(href).toString()
    } catch (_: Exception) {
        href
    }

    private fun isBookMime(type: String): Boolean =
        type.contains("epub") || type.contains("pdf") || type.contains("mobipocket") ||
            type.contains("fictionbook") || type.contains("text/plain") || type.contains("comicbook")

    private fun mimeToFormat(type: String, href: String): String = when {
        type.contains("epub") || href.endsWith(".epub", true) -> "EPUB"
        type.contains("pdf") || href.endsWith(".pdf", true) -> "PDF"
        type.contains("mobi") || href.endsWith(".mobi", true) -> "MOBI"
        type.contains("fictionbook") || href.endsWith(".fb2", true) -> "FB2"
        type.contains("comicbook") || href.endsWith(".cbz", true) -> "CBZ"
        type.contains("plain") || href.endsWith(".txt", true) -> "TXT"
        else -> "EPUB"
    }
}
