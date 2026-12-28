package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAureaSkin
import kotlin.random.Random

/**
 * Draws subtle cotton-fiber printed paper grain directly onto any background
 * with zero bitmap allocations — works smoothly on Paper Cream, Sepia, and OLED Black.
 */
fun Modifier.paperTexture(
    baseColor: Color,
    isDark: Boolean,
    grainAlpha: Float = 0.04f
): Modifier = this
    .background(baseColor)
    .drawBehind {
        val speckColor = if (isDark) Color.White.copy(alpha = grainAlpha * 0.65f)
        else Color(0xFF4A3D28).copy(alpha = grainAlpha)
        val rng = Random(1337)
        val count = ((size.width * size.height) / 1100f).toInt().coerceIn(80, 900)
        for (i in 0 until count) {
            val x = rng.nextFloat() * size.width
            val y = rng.nextFloat() * size.height
            val w = 1f + rng.nextFloat() * 1.4f
            drawRect(
                color = speckColor,
                topLeft = Offset(x, y),
                size = Size(w, w)
            )
        }
        // Subtle horizontal laid-paper watermark lines
        val lineColor = if (isDark) Color.White.copy(alpha = 0.012f)
        else Color(0xFF5A4A32).copy(alpha = 0.018f)
        var y = 0f
        while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7f)
            y += 38f
        }
    }

/**
 * Realistic dark walnut wooden bookshelf plank with subtle horizontal wood grain,
 * bevel lip highlight, and soft wall drop shadow beneath the shelf.
 */
@Composable
fun WoodenShelfPlank(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp
) {
    val skin = LocalAureaSkin.current
    Box(modifier = modifier.fillMaxWidth().height(height + 10.dp)) {
        // Soft shadow cast onto the paper wall beneath the wooden shelf
        Canvas(modifier = Modifier.fillMaxWidth().height(height + 10.dp)) {
            val plankH = height.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (skin.isDark) 0.55f else 0.28f),
                    1f to Color.Transparent
                ),
                topLeft = Offset(0f, plankH),
                size = Size(size.width, 10.dp.toPx())
            )
            // Top warm bevel surface where books stand
            drawRect(
                brush = Brush.verticalGradient(
                    0f to skin.shelfEdge,
                    0.28f to skin.shelfTop,
                    0.65f to skin.shelfMid,
                    1f to skin.shelfDeep
                ),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, plankH)
            )
            // Subtle wood grain fibers
            val rng = Random(77)
            for (g in 0 until 14) {
                val gy = (g + 0.5f) / 14f * plankH
                val grainColor = if (g % 2 == 0) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f)
                val offsetShift = rng.nextFloat() * 40f
                drawLine(
                    color = grainColor,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy + (rng.nextFloat() - 0.5f) * 2.5f),
                    strokeWidth = 0.9f + (offsetShift % 1.2f)
                )
            }
            // Thin muted-brass front edge inlay line
            drawLine(
                color = skin.accent.copy(alpha = 0.35f),
                start = Offset(0f, plankH * 0.28f),
                end = Offset(size.width, plankH * 0.28f),
                strokeWidth = 0.8f
            )
        }
    }
}
