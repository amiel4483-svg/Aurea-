package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookEntity
import com.example.ui.components.FormatBadge
import com.example.ui.components.paperTexture
import com.example.ui.theme.HighlightSage
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairFontFamily
import com.example.viewmodel.OpStatus

@Composable
fun ConverterScreen(
    books: List<BookEntity>,
    status: OpStatus,
    preselectedBook: BookEntity? = null,
    onConvertLibraryBook: (BookEntity, String, String) -> Unit,
    onConvertExternalUri: (Uri, String, String) -> Unit,
    onExportConverted: (Uri) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    var selectedBook by remember(preselectedBook) { mutableStateOf(preselectedBook) }
    var customTitle by remember(preselectedBook) { mutableStateOf(preselectedBook?.title.orEmpty()) }
    var customAuthor by remember(preselectedBook) { mutableStateOf(preselectedBook?.author.orEmpty()) }

    val convertibleBooks = remember(books) {
        books.filter { !it.bookFormat.isAudio && !it.bookFormat.isComic }
    }

    val pickExternalLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onConvertExternalUri(uri, customTitle, customAuthor)
    }

    val exportEpubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri ->
        if (uri != null) onExportConverted(uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha),
        contentPadding = PaddingValues(18.dp, 20.dp, 18.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    "ENCUADERNACIÓN",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = skin.accent
                )
                Text(
                    "Conversor a EPUB 3",
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Convierte TXT, FB2, DOCX o MOBI en un archivo EPUB 3 limpio y offline dentro del teléfono.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                    color = skin.mutedInk
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = skin.strongBorder, thickness = 1.dp)
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = skin.border, thickness = 0.5.dp)
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = skin.surface,
                border = BorderStroke(0.75.dp, skin.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Metadatos de salida (opcional)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                        color = skin.ink
                    )
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Título del EPUB") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = skin.accent,
                            unfocusedBorderColor = skin.border,
                            focusedTextColor = skin.ink,
                            unfocusedTextColor = skin.ink,
                            focusedLabelColor = skin.accent,
                            unfocusedLabelColor = skin.mutedInk
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("converter_title_input")
                    )
                    OutlinedTextField(
                        value = customAuthor,
                        onValueChange = { customAuthor = it },
                        label = { Text("Autor") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = skin.accent,
                            unfocusedBorderColor = skin.border,
                            focusedTextColor = skin.ink,
                            unfocusedTextColor = skin.ink,
                            focusedLabelColor = skin.accent,
                            unfocusedLabelColor = skin.mutedInk
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("converter_author_input")
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = skin.accentContainer,
                border = BorderStroke(0.85.dp, skin.accent.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = skin.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Convertir archivo del teléfono", style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                            Text("Selecciona un TXT, FB2, DOCX o MOBI sin DRM.", style = MaterialTheme.typography.bodyMedium, color = skin.mutedInk)
                        }
                    }
                    Button(
                        onClick = {
                            onClearStatus()
                            pickExternalLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = !status.isLoading,
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                        modifier = Modifier.fillMaxWidth().testTag("convert_external_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Elegir archivo y convertir a EPUB")
                    }
                }
            }
        }

        if (status.isLoading || status.message != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(
                        0.85.dp,
                        when {
                            status.isError -> skin.error
                            status.isLoading -> skin.accent
                            else -> HighlightSage
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            when {
                                status.isLoading -> CircularProgressIndicator(color = skin.accent, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                status.isError -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = skin.error)
                                else -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HighlightSage)
                            }
                            Text(status.message.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = skin.ink, modifier = Modifier.weight(1f))
                        }
                        if (status.lastConvertedFile != null && !status.isLoading) {
                            OutlinedButton(
                                onClick = {
                                    val safeName = customTitle.ifBlank { "libro_convertido" }
                                        .replace(Regex("[^\\p{L}0-9_ -]"), "")
                                        .trim().ifBlank { "libro" } + ".epub"
                                    exportEpubLauncher.launch(safeName)
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.85.dp, skin.accent),
                                modifier = Modifier.fillMaxWidth().testTag("export_epub_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = skin.accent)
                                Spacer(Modifier.width(8.dp))
                                Text("Guardar copia .epub fuera de la app", color = skin.ink)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "O convierte un libro de tu biblioteca",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                color = skin.ink,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(convertibleBooks, key = { it.id }) { book ->
            val isSelected = selectedBook?.id == book.id
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (isSelected) skin.accentContainer else skin.surface,
                border = BorderStroke(0.75.dp, if (isSelected) skin.accent else skin.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .clickable {
                        selectedBook = book
                        customTitle = book.title
                        customAuthor = book.author
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(book.author, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = skin.mutedInk, maxLines = 1)
                    }
                    FormatBadge(book.bookFormat)
                    Button(
                        onClick = {
                            onConvertLibraryBook(
                                book,
                                if (isSelected) customTitle else book.title,
                                if (isSelected) customAuthor else book.author
                            )
                        },
                        enabled = !status.isLoading,
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EPUB", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
