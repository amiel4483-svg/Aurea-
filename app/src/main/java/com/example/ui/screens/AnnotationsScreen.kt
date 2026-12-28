package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.BookEntity
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.formatTimeMs
import com.example.ui.components.paperTexture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun AnnotationsScreen(
    annotations: List<AnnotationEntity>,
    books: List<BookEntity>,
    onOpenBook: (BookEntity, AnnotationEntity) -> Unit,
    onDeleteAnnotation: (AnnotationEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    var selectedType by remember { mutableStateOf<AnnotationType?>(null) }

    val filtered = remember(annotations, selectedType) {
        if (selectedType == null) annotations
        else annotations.filter { it.annotationType == selectedType }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha),
        contentPadding = PaddingValues(18.dp, 20.dp, 18.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    "CUADERNO DE LECTURA",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = skin.accent
                )
                Text(
                    "Notas y marcadores",
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${annotations.size} ${if (annotations.size == 1) "anotación guardada" else "anotaciones guardadas"} en tu teléfono.",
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val selected = selectedType == null
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = null },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text("Todas (${annotations.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = skin.accentContainer,
                            selectedLabelColor = skin.ink,
                            containerColor = skin.surface,
                            labelColor = skin.mutedInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = skin.border,
                            selectedBorderColor = skin.accent
                        )
                    )
                }
                items(AnnotationType.entries) { type ->
                    val count = annotations.count { it.annotationType == type }
                    val selected = selectedType == type
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = type },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text("${type.label}s ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = skin.accentContainer,
                            selectedLabelColor = skin.ink,
                            containerColor = skin.surface,
                            labelColor = skin.mutedInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = skin.border,
                            selectedBorderColor = skin.accent
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = "Sin anotaciones",
                    subtitle = "Toca cualquier palabra al leer para subrayar, escribir notas o guardar marcadores de texto y audio."
                )
            }
        } else {
            items(filtered, key = { it.id }) { ann ->
                val book = books.firstOrNull { it.id == ann.bookId }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.75.dp, skin.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (book != null) onOpenBook(book, ann) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(64.dp)
                                .background(Color(ann.highlightColor.hex), RoundedCornerShape(1.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = when (ann.annotationType) {
                                        AnnotationType.BOOKMARK -> Icons.Rounded.Bookmark
                                        AnnotationType.HIGHLIGHT -> Icons.Rounded.FormatQuote
                                        AnnotationType.NOTE -> Icons.Rounded.NoteAlt
                                    },
                                    contentDescription = null,
                                    tint = skin.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    book?.title ?: "Libro eliminado",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = PlayfairFontFamily),
                                    color = skin.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (ann.audioTimestampMs > 0L) {
                                    Text(
                                        formatTimeMs(ann.audioTimestampMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = skin.mutedInk
                                    )
                                }
                            }
                            Text(
                                "«${ann.excerpt}»",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                                color = skin.ink,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ann.note.isNotBlank()) {
                                Text(
                                    ann.note,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = skin.mutedInk
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteAnnotation(ann) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = skin.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
