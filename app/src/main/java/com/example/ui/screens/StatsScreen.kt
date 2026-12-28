package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookEntity
import com.example.data.model.ReadingSessionEntity
import com.example.ui.components.paperTexture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StatsScreen(
    sessions: List<ReadingSessionEntity>,
    books: List<BookEntity>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val skin = LocalAureaSkin.current

    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayLabelFmt = remember { SimpleDateFormat("E", Locale("es", "ES")) }

    val stats = remember(sessions) {
        val byDate = sessions.groupBy { it.dateKey }.mapValues { (_, list) ->
            list.sumOf { it.pagesRead } to list.sumOf { it.durationSeconds }
        }
        val totalPages = sessions.sumOf { it.pagesRead }
        val totalMinutes = (sessions.sumOf { it.durationSeconds } / 60L).toInt()

        var streak = 0
        val cal = Calendar.getInstance()
        for (i in 0 until 365) {
            val key = fmt.format(cal.time)
            val hasActivity = byDate[key]?.let { it.first > 0 || it.second > 30L } == true
            if (hasActivity) {
                streak++
            } else if (i > 0) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val last7 = (6 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = fmt.format(c.time)
            val label = dayLabelFmt.format(c.time).take(2).replaceFirstChar { it.uppercase() }
            val pages = byDate[key]?.first ?: 0
            label to pages
        }
        Triple(Triple(totalPages, totalMinutes, streak), last7, byDate.size.coerceAtLeast(1))
    }

    val (totals, last7Days, activeDays) = stats
    val (totalPages, totalMinutes, streak) = totals
    val topBooks = remember(sessions, books) {
        sessions.groupBy { it.bookId }
            .mapNotNull { (bookId, list) ->
                val book = books.firstOrNull { it.id == bookId } ?: return@mapNotNull null
                Triple(book, list.sumOf { it.pagesRead }, list.sumOf { it.durationSeconds })
            }
            .sortedByDescending { it.third }
            .take(5)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = skin.ink)
            }
            Column {
                Text(
                    "Diario de lectura",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink
                )
                Text(
                    "100% locales · nunca salen de tu teléfono",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = skin.mutedInk
                )
            }
        }
        HorizontalDivider(color = skin.strongBorder, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

        LazyColumn(
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = "$streak ${if (streak == 1) "día" else "días"}",
                        label = "Racha actual",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        icon = Icons.Rounded.AutoStories,
                        value = "$totalPages",
                        label = "Páginas leídas",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        icon = Icons.Rounded.Schedule,
                        value = if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m",
                        label = "Tiempo total",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.75.dp, skin.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Páginas por día (últimos 7 días)",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                                color = skin.ink
                            )
                            Text(
                                "Prom.: ${totalPages / activeDays}/d",
                                style = MaterialTheme.typography.labelMedium,
                                color = skin.accent
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        val maxPages = (last7Days.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        val trackColor = skin.paperPanel
                        val barColor = skin.ink
                        val accentCap = skin.accent
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                        ) {
                            val barCount = last7Days.size
                            val slotW = size.width / barCount
                            val barW = slotW * 0.48f
                            // Subtle ledger horizontal lines
                            for (row in 0..3) {
                                val y = row * (size.height / 3f)
                                drawLine(
                                    color = trackColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                            }
                            last7Days.forEachIndexed { idx, (_, pages) ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                                if (pages > 0) {
                                    val barH = (pages.toFloat() / maxPages.toFloat() * size.height)
                                        .coerceAtLeast(12f)
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                    drawRect(
                                        color = accentCap,
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(barW, 4f)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7Days.forEach { (day, pages) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(day, style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                                    Text(
                                        "$pages",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pages > 0) skin.ink else skin.mutedInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Lecturas más activas",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink
                )
            }

            if (topBooks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.surface,
                        border = BorderStroke(0.75.dp, skin.border)
                    ) {
                        Text(
                            "Empieza a leer cualquier libro para registrar tus páginas, tu racha diaria y tu tiempo real de lectura.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = skin.mutedInk,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(topBooks) { (book, pages, sec) ->
                    val mins = (sec / 60L).toInt()
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.surface,
                        border = BorderStroke(0.75.dp, skin.border)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(book.author, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = skin.mutedInk, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$pages pág.", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                                Text("${mins} min", style = MaterialTheme.typography.labelSmall, color = skin.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = skin.surface,
        border = BorderStroke(0.75.dp, skin.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = skin.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlayfairFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = skin.ink,
                maxLines = 1
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = skin.mutedInk, maxLines = 1)
        }
    }
}
