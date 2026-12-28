package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily
import java.io.File
import java.util.Locale

fun drawableIdForName(name: String?): Int? = when (name) {
    "img_cover_quijote" -> R.drawable.img_cover_quijote
    "img_cover_poemas" -> R.drawable.img_cover_poemas
    "img_cover_cosmos" -> R.drawable.img_cover_cosmos
    "img_hero_library" -> R.drawable.img_hero_library
    else -> null
}

/**
 * Physical hardcover book artwork featuring:
 * - Rounded left cloth spine ridge
 * - Subtle right cream page-block edge
 * - Delicate classic gold-foil/ink border frame for imported files
 */
@Composable
fun BookCoverArtwork(
    book: BookEntity,
    modifier: Modifier = Modifier,
    showTitleOverlay: Boolean = true,
    showPageThickness: Boolean = true
) {
    val skin = LocalAureaSkin.current
    val coverFile = book.coverPath?.let { File(it) }?.takeIf { it.exists() }
    val drawableRes = drawableIdForName(book.coverDrawableName)
    val model: Any? = coverFile ?: drawableRes
    val previewPainter = if (LocalInspectionMode.current && drawableRes != null) {
        painterResource(drawableRes)
    } else null

    val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 4.dp, bottomEnd = 4.dp)

    Box(modifier = modifier) {
        // Cream paper page-block thickness peeking out on right edge
        if (showPageThickness) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.96f)
                    .width(5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFB5AA93), skin.pageEdgePaper, Color(0xFFCFC4AC))
                        ),
                        RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)
                    )
                    .border(0.4.dp, Color(0xFF8E826D).copy(alpha = 0.5f), RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
            )
        }

        // Front hardcover board
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = if (showPageThickness) 4.dp else 0.dp)
                .shadow(
                    elevation = if (skin.isDark) 4.dp else 6.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.4f),
                    spotColor = Color.Black.copy(alpha = 0.5f)
                )
                .clip(shape)
                .background(
                    if (model != null) Color(0xFF23201C)
                    else clothColorForBook(book.id)
                )
                .border(0.6.dp, Color.Black.copy(alpha = 0.25f), shape)
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = "Portada de ${book.title}",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.58f to Color.Black.copy(alpha = 0.14f),
                                1.0f to Color.Black.copy(alpha = if (showTitleOverlay) 0.78f else 0.28f)
                            )
                        )
                )
            } else {
                // Classic linen cloth printed binding for imported books without embedded cover
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp)
                        .border(0.75.dp, Color(0xFFCBB685).copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (book.bookFormat.isAudio) Icons.Rounded.Headphones else Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFFD6C396).copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlayfairFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = Color(0xFFF3ECE0),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(0.7.dp)
                                .background(Color(0xFFCBB685).copy(alpha = 0.6f))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = Color(0xFFD2C8B6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Realistic rounded spine crease groove along the left edge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = 0.46f),
                            0.28f to Color.White.copy(alpha = 0.14f),
                            0.55f to Color.Black.copy(alpha = 0.30f),
                            1.0f to Color.Transparent
                        )
                    )
            )

            // Discreet matte bookmark ribbon peeking down top-right if reading
            if (book.progress > 0f && !book.isFinished) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp)
                        .width(7.dp)
                        .height(22.dp)
                        .background(skin.accent.copy(alpha = 0.90f))
                )
            }

            if (book.isFinished) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Terminado",
                    tint = Color(0xFFE7DFCF),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }

            if (showTitleOverlay && model != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, bottom = 7.dp)
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PlayfairFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 13.5.sp
                        ),
                        color = Color(0xFFF5EFE3),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun clothColorForBook(id: Long): Color {
    val swatches = listOf(
        Color(0xFF2D2B28), // Charcoal linen
        Color(0xFF3E352B), // Espresso buckram
        Color(0xFF2E3833), // Slate sage cloth
        Color(0xFF3F2E2B), // Muted oxblood
        Color(0xFF2D333C)  // Deep slate navy
    )
    return swatches[(id % swatches.size).toInt().coerceAtLeast(0)]
}

@Composable
fun FormatBadge(format: BookFormat, modifier: Modifier = Modifier) {
    val skin = LocalAureaSkin.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(2.dp),
        color = skin.surface.copy(alpha = 0.92f),
        border = BorderStroke(0.6.dp, skin.strongBorder)
    ) {
        Text(
            text = format.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.9.sp,
                fontSize = 9.sp
            ),
            color = skin.ink,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

/**
 * Physical book standing on a wooden bookshelf with deterministic subtle tilt,
 * cloth spine shadow, cream page-block edge, and quiet serif label below.
 */
@Composable
fun ShelfBookItem(
    book: BookEntity,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiltDeg = when ((book.id % 5L).toInt()) {
        0 -> -1.1f
        1 -> 0.8f
        2 -> -0.5f
        3 -> 1.2f
        else -> 0.0f
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("book_card_${book.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { rotationZ = tiltDeg }
        ) {
            BookCoverArtwork(
                book = book,
                showTitleOverlay = true,
                showPageThickness = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
            )
            // Soft contact shadow directly beneath the book board
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.92f)
                    .height(5.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent))
                    )
            )
        }
    }
}

@Composable
fun GoldDivider(modifier: Modifier = Modifier) {
    val skin = LocalAureaSkin.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.75.dp,
        color = skin.border
    )
}

@Composable
fun MiniAudioPlayerBar(
    book: BookEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_audio_player"),
        color = skin.surface,
        border = BorderStroke(0.8.dp, skin.strongBorder),
        shape = RoundedCornerShape(2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = skin.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = skin.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTimeMs(positionMs)} / ${formatTimeMs(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = skin.mutedInk
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        tint = skin.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = skin.accent,
                trackColor = skin.border
            )
        }
    }
}

@Composable
fun EditorialEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val skin = LocalAureaSkin.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .border(0.8.dp, skin.strongBorder, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = null,
                tint = skin.mutedInk,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = skin.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = skin.mutedInk,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
    else -> "$bytes B"
}
