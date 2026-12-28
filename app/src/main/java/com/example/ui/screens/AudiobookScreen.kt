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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.BookEntity
import com.example.media.AudiobookState
import com.example.ui.components.BookCoverArtwork
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.formatTimeMs
import com.example.ui.components.paperTexture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun AudiobookScreen(
    audiobooks: List<BookEntity>,
    state: AudiobookState,
    annotations: List<AnnotationEntity>,
    onSelectAudiobook: (BookEntity) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBy: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onAddBookmark: (bookId: Long, positionMs: Long, note: String, progress: Float) -> Unit,
    onDeleteAnnotation: (AnnotationEntity) -> Unit,
    onImportAudioClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    val active = state.activeBook ?: audiobooks.firstOrNull()
    val audioBookmarks = remember(annotations, active?.id) {
        if (active == null) emptyList()
        else annotations.filter { it.bookId == active.id && it.annotationType == AnnotationType.BOOKMARK }
            .sortedBy { it.audioTimestampMs }
    }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkNote by remember { mutableStateOf("") }

    val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val timerOptions = remember { listOf(null to "Apagado", 5 to "5m", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha),
        contentPadding = PaddingValues(18.dp, 20.dp, 18.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "EDICIÓN SONORA",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = skin.accent
                        )
                        Text(
                            "Audiolibros",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = PlayfairFontFamily),
                            color = skin.ink
                        )
                        Text(
                            "MP3, M4B y WAV · con temporizador y marcadores",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                            color = skin.mutedInk
                        )
                    }
                    IconButton(onClick = onImportAudioClick, modifier = Modifier.testTag("import_audio_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "Importar audiolibro", tint = skin.ink)
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = skin.strongBorder, thickness = 1.dp)
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = skin.border, thickness = 0.5.dp)
            }
        }

        if (active == null) {
            item {
                EditorialEmptyState(
                    title = "Sin audiolibros",
                    subtitle = "Importa archivos MP3 o M4B desde tu teléfono para escucharlos offline con velocidad ajustable y temporizador de apagado.",
                    action = {
                        Button(
                            onClick = onImportAudioClick,
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Importar audiolibro")
                        }
                    }
                )
            }
        } else {
            // Printed Audio-Edition Sleeve Card
            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.9.dp, skin.border),
                    shadowElevation = if (skin.isDark) 0.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BookCoverArtwork(
                            book = active,
                            showTitleOverlay = false,
                            modifier = Modifier
                                .width(172.dp)
                                .aspectRatio(1f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            active.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                            color = skin.ink,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            active.author,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                            color = skin.accent
                        )

                        if (state.error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(state.error, color = skin.error, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        }

                        Spacer(Modifier.height(16.dp))

                        val duration = (if (state.activeBook?.id == active.id) state.durationMs else active.audioDurationMs).coerceAtLeast(1L)
                        val position = (if (state.activeBook?.id == active.id) state.positionMs else active.audioPositionMs).coerceIn(0L, duration)

                        Slider(
                            value = position.toFloat(),
                            onValueChange = {
                                if (state.activeBook?.id != active.id) onSelectAudiobook(active)
                                onSeekTo(it.toLong())
                            },
                            valueRange = 0f..duration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = skin.ink,
                                activeTrackColor = skin.accent,
                                inactiveTrackColor = skin.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTimeMs(position), style = MaterialTheme.typography.labelMedium, color = skin.mutedInk)
                            Text("-${formatTimeMs((duration - position).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelMedium, color = skin.mutedInk)
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onSkipBy(-15_000L) }) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "Retroceder 15 segundos", tint = skin.ink, modifier = Modifier.size(30.dp))
                            }
                            Surface(
                                shape = CircleShape,
                                color = skin.ink,
                                border = BorderStroke(1.dp, skin.accent.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (state.activeBook?.id != active.id) onSelectAudiobook(active)
                                        else onTogglePlay()
                                    }
                                    .testTag("audio_play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.activeBook?.id == active.id && state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                                        tint = skin.surface,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onSkipBy(30_000L) }) {
                                Icon(Icons.Rounded.Forward30, contentDescription = "Adelantar 30 segundos", tint = skin.ink, modifier = Modifier.size(30.dp))
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(speedOptions) { speed ->
                                val selected = kotlin.math.abs(state.speed - speed) < 0.05f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetSpeed(speed) },
                                    shape = RoundedCornerShape(4.dp),
                                    label = { Text("${speed}x", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = skin.accentContainer,
                                        selectedLabelColor = skin.ink,
                                        containerColor = skin.paperPanel,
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
                }
            }

            // Sleep Timer Card
            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.75.dp, skin.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = skin.accent)
                                Text("Temporizador de apagado", style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                            }
                            if (state.sleepRemainingSeconds > 0L) {
                                Text(
                                    formatTimeMs(state.sleepRemainingSeconds * 1000L),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = skin.accent
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(timerOptions) { (min, label) ->
                                val selected = state.sleepTimerMinutesSelected == min
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetSleepTimer(min) },
                                    shape = RoundedCornerShape(4.dp),
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = skin.accentContainer,
                                        selectedLabelColor = skin.ink,
                                        containerColor = skin.paperPanel,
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
                }
            }

            // Audio Bookmarks Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Marcadores de audio (${audioBookmarks.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                        color = skin.ink
                    )
                    TextButton(onClick = { showBookmarkDialog = true }, modifier = Modifier.testTag("add_audio_bookmark_button")) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = skin.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Marcar momento", color = skin.ink)
                    }
                }
            }

            if (audioBookmarks.isEmpty()) {
                item {
                    Text(
                        "Sin marcadores aún. Guarda momentos clave mientras escuchas.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = skin.mutedInk
                    )
                }
            } else {
                items(audioBookmarks, key = { it.id }) { bm ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.surface,
                        border = BorderStroke(0.65.dp, skin.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (state.activeBook?.id != active.id) onSelectAudiobook(active)
                                onSeekTo(bm.audioTimestampMs)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                formatTimeMs(bm.audioTimestampMs),
                                style = MaterialTheme.typography.labelLarge,
                                color = skin.accent,
                                modifier = Modifier.width(64.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.note.ifBlank { bm.excerpt }, style = MaterialTheme.typography.bodyMedium, color = skin.ink, maxLines = 2)
                            }
                            IconButton(onClick = { onDeleteAnnotation(bm) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar marcador", tint = skin.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (audiobooks.size > 1) {
                item {
                    Text("Todos tus audiolibros", style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                }
                items(audiobooks, key = { it.id }) { book ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (book.id == active.id) skin.accentContainer else skin.surface,
                        border = BorderStroke(0.75.dp, if (book.id == active.id) skin.accent else skin.border),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectAudiobook(book) }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = skin.accent)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(book.title, style = MaterialTheme.typography.titleSmall, color = skin.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(book.author, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = skin.mutedInk)
                            }
                            Text(formatTimeMs(book.audioDurationMs), style = MaterialTheme.typography.labelSmall, color = skin.accent)
                        }
                    }
                }
            }
        }
    }

    if (showBookmarkDialog && active != null) {
        val pos = if (state.activeBook?.id == active.id) state.positionMs else active.audioPositionMs
        val dur = (if (state.activeBook?.id == active.id) state.durationMs else active.audioDurationMs).coerceAtLeast(1L)
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            containerColor = skin.surface,
            shape = RoundedCornerShape(4.dp),
            title = { Text("Marcador en ${formatTimeMs(pos)}", color = skin.ink, fontFamily = PlayfairFontFamily) },
            text = {
                OutlinedTextField(
                    value = bookmarkNote,
                    onValueChange = { bookmarkNote = it },
                    placeholder = { Text("Ej. Cita inspiradora…") },
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = skin.accent,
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
                        onAddBookmark(active.id, pos, bookmarkNote, (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                        bookmarkNote = ""
                        showBookmarkDialog = false
                    },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkDialog = false }) { Text("Cancelar", color = skin.mutedInk) }
            }
        )
    }
}
