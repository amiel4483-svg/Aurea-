package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BookEntity
import com.example.data.parser.OcrPageResult
import com.example.data.parser.UnifiedBookParser
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.ReaderPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfBookViewer(
    book: BookEntity,
    currentPage: Int,
    twoPageMode: Boolean,
    invertInDark: Boolean,
    palette: ReaderPalette,
    onPageCountReady: (Int) -> Unit,
    onTapLeft: () -> Unit,
    onTapCenter: () -> Unit,
    onTapRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cache = remember {
        object : LruCache<Int, Bitmap>(3) {
            override fun entryRemoved(evicted: Boolean, key: Int?, oldValue: Bitmap?, newValue: Bitmap?) = Unit
        }
    }

    var leftBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rightBitmap by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(book.filePath) {
        try {
            val file = File(book.filePath)
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val r = PdfRenderer(descriptor)
            pfd = descriptor
            renderer = r
            pageCount = r.pageCount.coerceAtLeast(1)
            onPageCountReady(pageCount)
        } catch (e: Exception) {
            errorMsg = "No se pudo abrir el PDF: ${e.localizedMessage}"
        }
        onDispose {
            try { renderer?.close() } catch (_: Exception) { }
            try { pfd?.close() } catch (_: Exception) { }
            cache.evictAll()
        }
    }

    LaunchedEffect(renderer, currentPage, twoPageMode) {
        val r = renderer ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            fun renderPage(index: Int): Bitmap? {
                if (index < 0 || index >= r.pageCount) return null
                cache.get(index)?.let { if (!it.isRecycled) return it }
                return try {
                    r.openPage(index).use { page ->
                        val w = (page.width * 1.8f).toInt().coerceIn(500, 1400)
                        val h = (page.height * 1.8f).toInt().coerceIn(700, 1900)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        cache.put(index, bmp)
                        bmp
                    }
                } catch (_: Exception) { null }
            }
            leftBitmap = renderPage(currentPage)
            rightBitmap = if (twoPageMode) renderPage(currentPage + 1) else null
        }
    }

    val invertMatrix = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        if (errorMsg != null) {
            Text(errorMsg!!, color = palette.ink, modifier = Modifier.align(Alignment.Center).padding(24.dp))
        } else {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    leftBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Página PDF ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (palette.isDark && invertInDark) invertMatrix else null,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp)
                        )
                    } ?: CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
                if (twoPageMode) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(listOf(palette.background, palette.spineDark, palette.background))
                            )
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        rightBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Página PDF ${currentPage + 2}",
                                contentScale = ContentScale.Fit,
                                colorFilter = if (palette.isDark && invertInDark) invertMatrix else null,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.25f).fillMaxHeight().clickable { onTapLeft() })
            Box(modifier = Modifier.weight(0.50f).fillMaxHeight().clickable { onTapCenter() })
            Box(modifier = Modifier.weight(0.25f).fillMaxHeight().clickable { onTapRight() })
        }
    }
}

@Composable
fun ComicBookViewer(
    book: BookEntity,
    currentPage: Int,
    twoPageMode: Boolean,
    palette: ReaderPalette,
    onPageCountReady: (Int) -> Unit,
    onTapLeft: () -> Unit,
    onTapCenter: () -> Unit,
    onTapRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    var comicInfo by remember { mutableStateOf<UnifiedBookParser.ComicInfo?>(null) }
    var leftBytes by remember { mutableStateOf<ByteArray?>(null) }
    var rightBytes by remember { mutableStateOf<ByteArray?>(null) }

    LaunchedEffect(book.filePath) {
        val info = withContext(Dispatchers.IO) { UnifiedBookParser.inspectComic(File(book.filePath)) }
        comicInfo = info
        if (info.pageNames.isNotEmpty()) onPageCountReady(info.pageNames.size)
    }

    LaunchedEffect(comicInfo, currentPage, twoPageMode) {
        val info = comicInfo ?: return@LaunchedEffect
        val file = File(book.filePath)
        withContext(Dispatchers.IO) {
            leftBytes = info.pageNames.getOrNull(currentPage)?.let { UnifiedBookParser.extractComicPage(file, it) }
            rightBytes = if (twoPageMode) info.pageNames.getOrNull(currentPage + 1)?.let { UnifiedBookParser.extractComicPage(file, it) } else null
        }
    }

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        val info = comicInfo
        when {
            info == null -> CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.align(Alignment.Center))
            info.error != null -> Text(
                info.error,
                color = palette.ink,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center).padding(28.dp)
            )
            else -> Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    leftBytes?.let { bytes ->
                        AsyncImage(
                            model = bytes,
                            contentDescription = "Página cómic ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                if (twoPageMode && rightBytes != null) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(palette.background, palette.spineDark, palette.background)))
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = rightBytes,
                            contentDescription = "Página cómic ${currentPage + 2}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.25f).fillMaxHeight().clickable { onTapLeft() })
            Box(modifier = Modifier.weight(0.50f).fillMaxHeight().clickable { onTapCenter() })
            Box(modifier = Modifier.weight(0.25f).fillMaxHeight().clickable { onTapRight() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfOcrSheet(
    book: BookEntity,
    currentPage: Int,
    ocrRunning: Boolean,
    ocrProgress: Pair<Int, Int>,
    results: List<OcrPageResult>,
    onStartOcr: (startPage: Int, maxPages: Int) -> Unit,
    onConvertOcrToEpub: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalAureaSkin.current
    var search by remember { mutableStateOf("") }
    val filtered = remember(results, search) {
        if (search.isBlank()) results
        else results.filter { it.text.contains(search, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = skin.surface,
        contentColor = skin.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = skin.accent)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "OCR para PDF escaneado",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                        color = skin.ink
                    )
                    Text("Reconocimiento de texto en el teléfono (ML Kit offline)", style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                }
            }

            if (ocrRunning) {
                val (cur, tot) = ocrProgress
                Text("Analizando página $cur de $tot…", style = MaterialTheme.typography.labelMedium, color = skin.accent)
                LinearProgressIndicator(
                    progress = { if (tot > 0) cur.toFloat() / tot.toFloat() else 0f },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = skin.accent,
                    trackColor = skin.border
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onStartOcr(currentPage, 15) },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Escanear desde pág. ${currentPage + 1}")
                    }
                    if (results.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onConvertOcrToEpub(); onDismiss() },
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.85.dp, skin.accent)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = skin.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("A EPUB", color = skin.ink)
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar dentro del texto OCR…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = skin.accent) },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = skin.accent,
                        unfocusedBorderColor = skin.border,
                        focusedTextColor = skin.ink,
                        unfocusedTextColor = skin.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.pageIndex }) { page ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = skin.paperPanel,
                            border = BorderStroke(0.65.dp, skin.border),
                            modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(page.pageIndex); onDismiss() }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Página ${page.pageIndex + 1}", style = MaterialTheme.typography.labelMedium, color = skin.accent)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    page.text.ifBlank { "(Sin texto detectado)" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = skin.ink,
                                    maxLines = 6
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
