package com.example.ui.foldable

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * Tracks real hardware hinge state via Jetpack WindowManager so Áurea adapts seamlessly
 * between the vertical cover screen and the nearly-square 2440x2240 unfolded display
 * on Huawei Mate X6 and other foldables.
 */
data class FoldablePosture(
    val hasVerticalHinge: Boolean = false,
    val isHalfOpened: Boolean = false,
    val hingeWidthDp: Dp = 0.dp,
    val hingeLeftDp: Dp = 0.dp,
    val hingeTopDp: Dp = 0.dp,
    val isTabletop: Boolean = false,
    val foldingStateLabel: String = "Pantalla compacta"
)

@Composable
fun rememberFoldablePosture(): FoldablePosture {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = remember(context) { context.findActivity() }
    var posture by remember { mutableStateOf(FoldablePosture()) }

    LaunchedEffect(activity) {
        if (activity == null) return@LaunchedEffect
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { layoutInfo ->
                    val fold = layoutInfo.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                    posture = if (fold != null) {
                        val isVertical = fold.orientation == FoldingFeature.Orientation.VERTICAL
                        val isHorizontal = fold.orientation == FoldingFeature.Orientation.HORIZONTAL
                        val isHalf = fold.state == FoldingFeature.State.HALF_OPENED
                        val hingeW = with(density) { fold.bounds.width().toDp() }
                        val hingeL = with(density) { fold.bounds.left.toDp() }
                        val hingeT = with(density) { fold.bounds.top.toDp() }
                        FoldablePosture(
                            hasVerticalHinge = isVertical,
                            isHalfOpened = isHalf,
                            hingeWidthDp = hingeW,
                            hingeLeftDp = hingeL,
                            hingeTopDp = hingeT,
                            isTabletop = isHorizontal && isHalf,
                            foldingStateLabel = when {
                                isVertical && isHalf -> "Libro abierto (pliegue activo)"
                                isVertical -> "Pantalla desplegada"
                                isHorizontal && isHalf -> "Modo atril"
                                else -> "Pantalla abierta"
                            }
                        )
                    } else {
                        FoldablePosture(foldingStateLabel = "Automático")
                    }
                }
        } catch (_: Exception) {
            posture = FoldablePosture()
        }
    }
    return posture
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
