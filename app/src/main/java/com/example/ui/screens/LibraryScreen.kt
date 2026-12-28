package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookEntity
import com.example.data.model.FolderEntity
import com.example.ui.components.BookCoverArtwork
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.FormatBadge
import com.example.ui.components.ShelfBookItem
import com.example.ui.components.WoodenShelfPlank
import com.example.ui.components.formatFileSize
import com.example.ui.components.paperTexture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    books: List<BookEntity>,
    folders: List<FolderEntity>,
    isGridMode: Boolean,
    foldingStateLabel: String,
    onToggleGridMode: () -> Unit,
    onOpenBook: (BookEntity) -> Unit,
    onImportClick: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onMoveBookToFolder: (Long, Long?) -> Unit,
    onConvertBook: (BookEntity) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    onOpenOpds: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var selectedBookForMenu by remember { mutableStateOf<BookEntity?>(null) }
    var bookToMove by remember { mutableStateOf<BookEntity?>(null) }

    val lastOpenedBook = remember(books) {
        books.filter { !it.bookFormat.isAudio && it.lastOpenedAt > 0 }.maxByOrNull { it.lastOpenedAt }
            ?: books.firstOrNull { !it.bookFormat.isAudio }
    }

    val filteredBooks = remember(books, searchQuery, selectedFolderId) {
        val q = searchQuery.trim().lowercase()
        books.filter { b ->
            val matchFolder = when (selectedFolderId) {
                null -> true
                -1L -> b.bookFormat.isAudio
                -2L -> b.progress > 0f && !b.isFinished && !b.bookFormat.isAudio
                else -> b.folderId == selectedFolderId
            }
            val matchQuery = q.isBlank() ||
                b.title.lowercase().contains(q) ||
                b.author.lowercase().contains(q) ||
                b.bookFormat.label.lowercase().contains(q)
            matchFolder && matchQuery
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val shelfColumns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                // Classic Printed Masthead Header
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ÁUREA",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 30.sp,
                                        letterSpacing = 4.sp
                                    ),
                                    color = skin.ink
                                )
                                Text(
                                    text = "$foldingStateLabel · ${books.size} ${if (books.size == 1) "ejemplar" else "ejemplares"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.0.sp,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = skin.mutedInk
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onOpenOpds, modifier = Modifier.testTag("open_opds_button")) {
                                    Icon(Icons.Rounded.Wifi, contentDescription = "OPDS y Calibre Wi-Fi", tint = skin.ink, modifier = Modifier.size(21.dp))
                                }
                                IconButton(onClick = onOpenStats, modifier = Modifier.testTag("open_stats_button")) {
                                    Icon(Icons.Rounded.BarChart, contentDescription = "Estadísticas", tint = skin.ink, modifier = Modifier.size(21.dp))
                                }
                                IconButton(onClick = onToggleGridMode, modifier = Modifier.testTag("toggle_grid_mode")) {
                                    Icon(
                                        imageVector = if (isGridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                                        contentDescription = if (isGridMode) "Lista de catálogo" else "Estantería",
                                        tint = skin.ink,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        // Double printed masthead rule
                        HorizontalDivider(thickness = 1.4.dp, color = skin.ink)
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(thickness = 0.6.dp, color = skin.strongBorder)

                        // Minimalist ink-ruled search line
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, skin.border, RoundedCornerShape(2.dp))
                                .background(skin.surface.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = skin.mutedInk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Buscar título, autor o formato…",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                        color = skin.mutedInk
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = skin.ink),
                                    cursorBrush = SolidColor(skin.accent),
                                    modifier = Modifier.fillMaxWidth().testTag("library_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = skin.mutedInk, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Classic Paper Index Tabs (Folders)
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            PaperIndexTab("Todas", selectedFolderId == null) { selectedFolderId = null }
                        }
                        item {
                            PaperIndexTab("En lectura", selectedFolderId == -2L) { selectedFolderId = -2L }
                        }
                        item {
                            PaperIndexTab("Audiolibros", selectedFolderId == -1L) { selectedFolderId = -1L }
                        }
                        items(folders, key = { it.id }) { folder ->
                            PaperIndexTab(folder.name, selectedFolderId == folder.id) { selectedFolderId = folder.id }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .clickable { showNewFolderDialog = true }
                                    .padding(vertical = 8.dp)
                                    .testTag("add_folder_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Nueva carpeta", tint = skin.accent, modifier = Modifier.size(15.dp))
                                Text("+ Carpeta", style = MaterialTheme.typography.labelMedium, color = skin.accent)
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.75.dp,
                        color = skin.border
                    )
                }

                // Physical Book on Desk: "Continuar leyendo"
                if (lastOpenedBook != null && searchQuery.isBlank() && selectedFolderId == null) {
                    item {
                        DeskContinueBookSection(
                            book = lastOpenedBook,
                            onResume = { onOpenBook(lastOpenedBook) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }

                // Active folder delete option if inside a custom folder
                val activeFolder = folders.firstOrNull { it.id == selectedFolderId }
                if (activeFolder != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ESTANTE · ${activeFolder.name.uppercase()}",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                color = skin.mutedInk
                            )
                            TextButton(onClick = {
                                onDeleteFolder(activeFolder)
                                selectedFolderId = null
                            }) {
                                Text("Eliminar carpeta", style = MaterialTheme.typography.labelMedium, color = skin.error)
                            }
                        }
                    }
                }

                if (filteredBooks.isEmpty()) {
                    item {
                        EditorialEmptyState(
                            title = if (searchQuery.isNotBlank()) "Sin hallazgos" else "Estantería vacía",
                            subtitle = if (searchQuery.isNotBlank())
                                "Ningún ejemplar coincide con «$searchQuery»."
                            else
                                "Añade libros EPUB, PDF, MOBI, FB2, DOCX, TXT, CBZ o audiolibros MP3/M4B desde tu dispositivo o Calibre por Wi-Fi.",
                            action = {
                                OutlinedButton(
                                    onClick = onImportClick,
                                    border = BorderStroke(1.dp, skin.ink)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = skin.ink)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Añadir libro", color = skin.ink)
                                }
                            }
                        )
                    }
                } else if (isGridMode) {
                    // REAL WOODEN BOOKSHELF ROWS
                    val rows = filteredBooks.chunked(shelfColumns)
                    items(rows.size) { rowIndex ->
                        val rowItems = rows[rowIndex]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                rowItems.forEach { book ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        ShelfBookItem(
                                            book = book,
                                            onClick = { onOpenBook(book) },
                                            onMoreClick = { selectedBookForMenu = book }
                                        )
                                        // Discreet menu trigger in top-left corner of spine
                                        IconButton(
                                            onClick = { selectedBookForMenu = book },
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .testTag("book_menu_${book.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.MoreVert,
                                                contentDescription = "Opciones del libro",
                                                tint = Color(0xFFF3ECE0).copy(alpha = 0.85f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                repeat(shelfColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            // Dark walnut wood shelf plank directly underneath the books
                            WoodenShelfPlank(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                height = 18.dp
                            )
                            // Quiet printed progress & author captions below the wooden shelf
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(22.dp)
                            ) {
                                rowItems.forEach { book ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = book.author,
                                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                            color = skin.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${book.bookFormat.label} · ${(book.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                                            color = if (book.progress > 0f) skin.accent else skin.mutedInk.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                repeat(shelfColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    // Classic Library Index Ledger List
                    items(filteredBooks, key = { it.id }) { book ->
                        CatalogListRow(
                            book = book,
                            folderName = folders.firstOrNull { it.id == book.folderId }?.name,
                            onClick = { onOpenBook(book) },
                            onMoreClick = { selectedBookForMenu = book },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }

        // Restrained flat charcoal/ink stamped Import button
        Surface(
            shape = RoundedCornerShape(2.dp),
            color = skin.ink,
            border = BorderStroke(0.8.dp, skin.accent.copy(alpha = 0.6f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .clickable(onClick = onImportClick)
                .testTag("import_book_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Importar libro", tint = skin.surface, modifier = Modifier.size(18.dp))
                Text(
                    "IMPORTAR",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = skin.surface
                )
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = skin.surface,
            title = { Text("Nueva carpeta", color = skin.ink, style = MaterialTheme.typography.headlineMedium) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("Ej. Novela, Ensayo, Manga…", color = skin.mutedInk) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = skin.ink,
                        unfocusedBorderColor = skin.border,
                        focusedTextColor = skin.ink,
                        unfocusedTextColor = skin.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(newFolderName)
                        newFolderName = ""
                        showNewFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancelar", color = skin.mutedInk) }
            }
        )
    }

    selectedBookForMenu?.let { book ->
        ModalBottomSheet(onDismissRequest = { selectedBookForMenu = null }, containerColor = skin.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleLarge, color = skin.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${book.author} · ${book.bookFormat.label} · ${formatFileSize(book.fileSizeBytes)}", style = MaterialTheme.typography.bodyMedium, color = skin.mutedInk)
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = skin.border)
                Spacer(Modifier.height(6.dp))
                SheetMenuRow(
                    icon = if (book.bookFormat.isAudio) Icons.Rounded.Headphones else Icons.Rounded.MenuBook,
                    label = if (book.bookFormat.isAudio) "Reproducir audiolibro" else "Abrir ejemplar",
                    onClick = { selectedBookForMenu = null; onOpenBook(book) }
                )
                SheetMenuRow(
                    icon = Icons.Rounded.DriveFileMove,
                    label = "Mover a carpeta",
                    onClick = { bookToMove = book; selectedBookForMenu = null }
                )
                if (!book.bookFormat.isAudio && !book.bookFormat.isComic) {
                    SheetMenuRow(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Convertir a EPUB 3",
                        onClick = { selectedBookForMenu = null; onConvertBook(book) }
                    )
                }
                SheetMenuRow(
                    icon = Icons.Rounded.Delete,
                    label = "Retirar del teléfono",
                    tint = skin.error,
                    onClick = { selectedBookForMenu = null; onDeleteBook(book) }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    bookToMove?.let { book ->
        AlertDialog(
            onDismissRequest = { bookToMove = null },
            containerColor = skin.surface,
            title = { Text("Mover «${book.title}»", color = skin.ink, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onMoveBookToFolder(book.id, null); bookToMove = null }.padding(12.dp)
                    ) {
                        Text("Sin carpeta (solo en Todas)", color = if (book.folderId == null) skin.accent else skin.ink)
                    }
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onMoveBookToFolder(book.id, folder.id); bookToMove = null }.padding(12.dp)
                        ) {
                            Text(folder.name, color = if (book.folderId == folder.id) skin.accent else skin.ink)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { bookToMove = null }) { Text("Cerrar", color = skin.mutedInk) }
            }
        )
    }
}

@Composable
private fun PaperIndexTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val skin = LocalAureaSkin.current
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                letterSpacing = 0.6.sp
            ),
            color = if (selected) skin.ink else skin.mutedInk,
            maxLines = 1
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(1.8.dp)
                .background(skin.accent)
        )
    }
}

@Composable
private fun DeskContinueBookSection(
    book: BookEntity,
    onResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, skin.border, RoundedCornerShape(2.dp))
                .background(skin.surface.copy(alpha = 0.72f))
                .clickable(onClick = onResume)
                .padding(14.dp)
                .testTag("continue_reading_card"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArtwork(
                book = book,
                showTitleOverlay = false,
                showPageThickness = true,
                modifier = Modifier
                    .width(56.dp)
                    .aspectRatio(0.68f)
                    .graphicsLayer { rotationZ = -2.2f }
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "EN LECTURA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = skin.accent
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${book.author} · ${(book.progress * 100).toInt()}% leído",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = skin.mutedInk,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Retomar lectura →",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                    color = skin.ink
                )
            }
        }
    }
}

@Composable
private fun CatalogListRow(
    book: BookEntity,
    folderName: String?,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    Column(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArtwork(
                book = book,
                showTitleOverlay = false,
                showPageThickness = true,
                modifier = Modifier.width(42.dp).aspectRatio(0.68f)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = skin.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(book.author)
                        if (folderName != null) append(" · $folderName")
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = skin.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormatBadge(book.bookFormat)
                    Text("${(book.progress * 100).toInt()}% leído", style = MaterialTheme.typography.labelSmall, color = skin.accent)
                }
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones", tint = skin.mutedInk)
            }
        }
        HorizontalDivider(thickness = 0.6.dp, color = skin.border)
    }
}

@Composable
private fun SheetMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val skin = LocalAureaSkin.current
    val resolvedTint = tint ?: skin.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: skin.accent, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = resolvedTint)
    }
}
