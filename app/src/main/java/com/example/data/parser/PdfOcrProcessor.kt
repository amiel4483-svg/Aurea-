package com.example.data.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.model.BookChapter
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.coroutines.resume

data class OcrPageResult(
    val pageIndex: Int,
    val text: String
)

/**
 * On-device ML Kit OCR processor for scanned PDFs.
 * Processes strictly ONE page bitmap at a time and recycles immediately to prevent OOM
 * on large 500 MB+ scanned PDFs. Completely offline.
 */
object PdfOcrProcessor {

    private fun cacheFileFor(context: Context, bookId: Long): File {
        val dir = File(context.filesDir, "ocr_cache").apply { mkdirs() }
        return File(dir, "book_${bookId}_ocr.json")
    }

    suspend fun loadCachedOcr(context: Context, bookId: Long): List<OcrPageResult> = withContext(Dispatchers.IO) {
        val file = cacheFileFor(context, bookId)
        if (!file.exists()) return@withContext emptyList()
        return@withContext try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                OcrPageResult(obj.getInt("page"), obj.getString("text"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveCachedOcr(context: Context, bookId: Long, pages: List<OcrPageResult>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        pages.forEach { p ->
            arr.put(JSONObject().apply {
                put("page", p.pageIndex)
                put("text", p.text)
            })
        }
        cacheFileFor(context, bookId).writeText(arr.toString(), Charsets.UTF_8)
    }

    suspend fun runOcrOnPdf(
        context: Context,
        pdfFile: File,
        bookId: Long,
        startPage: Int = 0,
        maxPages: Int = 25,
        onProgress: (current: Int, total: Int) -> Unit
    ): List<OcrPageResult> = withContext(Dispatchers.IO) {
        val existing = loadCachedOcr(context, bookId).associateBy { it.pageIndex }.toMutableMap()
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            PdfRenderer(pfd).use { renderer ->
                val pageCount = renderer.pageCount
                val first = startPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val last = (first + maxPages).coerceAtMost(pageCount)
                val totalToProcess = (last - first).coerceAtLeast(1)

                for (pageIdx in first until last) {
                    onProgress(pageIdx - first + 1, totalToProcess)
                    if (existing.containsKey(pageIdx) && existing[pageIdx]!!.text.isNotBlank()) {
                        continue
                    }
                    val bitmap = renderer.openPage(pageIdx).use { page ->
                        val scale = 2.0f
                        val w = (page.width * scale).toInt().coerceIn(400, 1800)
                        val h = (page.height * scale).toInt().coerceIn(400, 2400)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                    val recognized = try {
                        recognizeBitmap(recognizer, bitmap)
                    } finally {
                        bitmap.recycle()
                    }
                    existing[pageIdx] = OcrPageResult(pageIdx, recognized.trim())
                }
            }
        } finally {
            pfd.close()
            recognizer.close()
        }

        val sorted = existing.values.sortedBy { it.pageIndex }
        saveCachedOcr(context, bookId, sorted)
        sorted
    }

    private suspend fun recognizeBitmap(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        bitmap: Bitmap
    ): String = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                if (cont.isActive) cont.resume(visionText.text.orEmpty())
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume("")
            }
    }

    fun toChapters(results: List<OcrPageResult>): List<BookChapter> {
        return results
            .filter { it.text.isNotBlank() }
            .map { res ->
                val paras = res.text
                    .split(Regex("\\n{2,}"))
                    .map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
                    .filter { it.isNotEmpty() }
                BookChapter("Página ${res.pageIndex + 1}", paras.ifEmpty { listOf(res.text.trim()) })
            }
    }
}
