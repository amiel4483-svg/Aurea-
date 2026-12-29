package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import android.os.BatteryManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.dictionary.SpanishDictionary
import com.example.data.dictionary.TranslationResult
import com.example.data.model.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.BookChapter
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.BrightnessEdge
import com.example.data.model.DictionaryResult
import com.example.data.model.HighlightColor
import com.example.data.model.ReaderPreferences
import com.example.data.model.SpreadMode
import com.example.data.model.TapZonePreset
import com.example.data.model.TranslateLang
import com.example.data.model.effectiveFor
import com.example.data.parser.OcrPageResult
import com.example.media.PaperSoundPlayer
import com.example.media.TtsController
import com.example.media.TtsState
import com.example.ui.components.paperTexture
import com.example.ui.foldable.FoldablePosture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.ReaderPalette
import com.example.ui.theme.palette
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private data class ReflowablePage(
    val chapterIndex: Int,
    val startCharOffset: Int,
    val startParagraphIndex: Int,
    val paragraphs: List<Pair<Int, String>>
)

@Composable
fun ReaderScreen(
    book: BookEntity,
    globalPrefs: ReaderPreferences,
    annotations: List<AnnotationEntity>,
    foldablePosture: FoldablePosture,
    ttsController: TtsController,
    ttsState: TtsState,
    hardwarePageTurn: Pair<Long, Int>?,
    ocrRunning: Boolean,
    ocrProgress: Pair<Int, Int>,
    ocrResults: List<OcrPageResult>,
    onConsumeHardwarePageTurn: () -> Unit,
    onLoadChapters: suspend () -> List<BookChapter>,
    onSavePosition: (chapter: Int, charOffset: Int, page: Int, progress: Float) -> Unit,
    onRecordStats: (addPages: Int, addSeconds: Long) -> Unit,
    onSaveBookStyle: (useCustom: Boolean, style: ReaderPreferences) -> Unit,
    onUpdateGlobalPrefs: (ReaderPreferences.() -> ReaderPreferences) -> Unit,
    onUpdateTtsSettings: (Float, Float, String) -> Unit,
    onAddAnnotation: (type: AnnotationType, chapter: Int, charOffset: Int, page: Int, excerpt: String, note: String, color: HighlightColor, progress: Float) -> Unit,
    onDeleteAnnotation: (AnnotationEntity) -> Unit,
    onLookupWord: suspend (String) -> DictionaryResult,
    onSaveCustomWord: (String, String) -> Unit,
    onTranslateText: suspend (String, TranslateLang, TranslateLang, Boolean) -> TranslationResult,
    onUpdateTranslateLangs: (TranslateLang, TranslateLang) -> Unit,
    onLoadCachedOcr: () -> Unit,
    onRunOcr: (startPage: Int, maxPages: Int) -> Unit,
    onConvertOcrToEpub: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        ttsController.stop()
        onBack()
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findReaderActivity() }
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val skin = LocalAureaSkin.current

    var localStyle by remember(book.id, book.useCustomSettings, globalPrefs) {
        mutableStateOf(globalPrefs.effectiveFor(book))
    }
    var useCustomForBook by remember(book.id) { mutableStateOf(book.useCustomSettings) }
    val palette = localStyle.theme.palette()

    var chapters by remember(book.id) { mutableStateOf<List<BookChapter>>(emptyList()) }
    var isLoadingBook by remember(book.id) { mutableStateOf(book.bookFormat.isTextReflowable) }

    // Anchor-based reading position so Mate X6 fold/unfold NEVER loses the exact paragraph
    var anchorChapter by remember(book.id) { mutableIntStateOf(book.currentChapter) }
    var anchorCharOffset by remember(book.id) { mutableIntStateOf(book.anchorCharOffset) }
    var currentMediaPage by remember(book.id) { mutableIntStateOf(book.currentPage) }
    var totalMediaPages by remember(book.id) { mutableIntStateOf(book.totalUnits.coerceAtLeast(1)) }

    // Physical page-turn direction & e-ink refresh pulse
    var lastTurnDirection by remember { mutableIntStateOf(1) }
    var pageTurnCounter by remember { mutableIntStateOf(0) }
    val einkFlashAlpha = remember { Animatable(0f) }
    val pageCurlProgress = remember { Animatable(1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    var showChrome by remember { mutableStateOf(false) }
    var inkClock by remember { mutableStateOf("") }
    var inkBattery by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            inkClock = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            inkBattery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            delay(20000L)
        }
    }
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.hide(WindowInsetsCompat.Type.statusBars())
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose { controller?.show(WindowInsetsCompat.Type.statusBars()) }
    }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showTtsSheet by remember { mutableStateOf(false) }
    var showOcrSheet by remember { mutableStateOf(false) }
    var wordSheetState by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var currentBrightness by remember { mutableFloatStateOf(localStyle.readerBrightness.takeIf { it > 0 } ?: 0.55f) }
    var autoScrollActive by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(globalPrefs.autoScrollSpeed) }
    var showRestReminder by remember { mutableStateOf(false) }
    var activeSecondsAccumulator by remember { mutableLongStateOf(0L) }
    var pagesTurnedInSession by remember { mutableIntStateOf(0) }
    var isAppInForeground by remember { mutableStateOf(true) }

    LaunchedEffect(book.id) {
        if (book.bookFormat.isTextReflowable) {
            isLoadingBook = true
            chapters = onLoadChapters()
            isLoadingBook = false
        } else if (book.bookFormat == BookFormat.PDF) {
            onLoadCachedOcr()
        }
    }

    // Optional e-ink refresh blink + 3D curl animation pulse on every page turn
    LaunchedEffect(pageTurnCounter) {
        if (pageTurnCounter == 0) return@LaunchedEffect
        if (globalPrefs.pageTurnAnimation) {
            pageCurlProgress.snapTo(0f)
            pageCurlProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        } else {
            pageCurlProgress.snapTo(1f)
        }
    }

    LaunchedEffect(pageTurnCounter, globalPrefs.einkRefreshEnabled) {
        if (pageTurnCounter == 0 || !globalPrefs.einkRefreshEnabled) return@LaunchedEffect
        einkFlashAlpha.snapTo(0.88f)
        delay(65L)
        einkFlashAlpha.animateTo(0f, tween(durationMillis = 90))
    }

    DisposableEffect(localStyle.keepScreenOn, view) {
        view.keepScreenOn = localStyle.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppInForeground = false
                    autoScrollActive = false
                    if (activeSecondsAccumulator >= 5L || pagesTurnedInSession > 0) {
                        onRecordStats(pagesTurnedInSession, activeSecondsAccumulator)
                        activeSecondsAccumulator = 0L
                        pagesTurnedInSession = 0
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (activeSecondsAccumulator >= 5L || pagesTurnedInSession > 0) {
                onRecordStats(pagesTurnedInSession, activeSecondsAccumulator)
            }
        }
    }

    LaunchedEffect(isAppInForeground, globalPrefs.breakReminderMinutes) {
        if (!isAppInForeground) return@LaunchedEffect
        var elapsedForBreakSec = 0L
        while (isActive) {
            delay(1000L)
            activeSecondsAccumulator += 1L
            elapsedForBreakSec += 1L
            if (activeSecondsAccumulator >= 30L) {
                onRecordStats(pagesTurnedInSession, activeSecondsAccumulator)
                activeSecondsAccumulator = 0L
                pagesTurnedInSession = 0
            }
            val limitMin = globalPrefs.breakReminderMinutes
            if (limitMin > 0 && elapsedForBreakSec >= limitMin * 60L) {
                showRestReminder = true
                elapsedForBreakSec = 0L
            }
        }
    }

    DisposableEffect(activity) {
        val originalBrightness = activity?.window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            activity?.window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = originalBrightness
                w.attributes = lp
            }
        }
    }

    fun applyBrightness(value: Float) {
        val clamped = value.coerceIn(0.03f, 1.0f)
        currentBrightness = clamped
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = clamped
            w.attributes = lp
        }
    }

    LaunchedEffect(showBrightnessHud, currentBrightness) {
        if (showBrightnessHud) {
            delay(1400L)
            showBrightnessHud = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .paperTexture(palette.background, palette.isDark, palette.grainAlpha * 0.85f)
    ) {
        val isTwoColumn = when (localStyle.spreadMode) {
            SpreadMode.DOUBLE -> true
            SpreadMode.SINGLE -> false
            SpreadMode.AUTO -> foldablePosture.hasVerticalHinge || maxWidth >= 600.dp
        }

        val charsPerPage = remember(maxWidth, maxHeight, isTwoColumn, localStyle.fontSizeSp, localStyle.lineHeightMultiplier, localStyle.horizontalMarginDp) {
            val colWidthDp = (if (isTwoColumn) maxWidth / 2f else maxWidth) - (localStyle.horizontalMarginDp * 2).dp
            val charsPerLine = ((colWidthDp.value / (localStyle.fontSizeSp * 0.46f)).toInt()).coerceIn(22, 85)
            val usableHeightDp = (maxHeight.value - 64f).coerceAtLeast(220f)
            val lineHeightDp = localStyle.fontSizeSp * localStyle.lineHeightMultiplier
            val linesPerPage = (usableHeightDp / lineHeightDp).toInt().coerceIn(8, 52)
            (charsPerLine * linesPerPage * 1.02f).toInt().coerceIn(260, 3100)
        }

        val allPages = remember(chapters, charsPerPage) {
            buildPaginatedPages(chapters, charsPerPage)
        }

        val currentPageIndex = remember(allPages, anchorChapter, anchorCharOffset) {
            if (allPages.isEmpty()) 0
            else {
                val found = allPages.indexOfLast {
                    it.chapterIndex < anchorChapter ||
                        (it.chapterIndex == anchorChapter && it.startCharOffset <= anchorCharOffset)
                }
                found.coerceIn(0, allPages.lastIndex)
            }
        }

        val pageStep = if (isTwoColumn) 2 else 1

        fun navigateBy(deltaPages: Int) {
            val dir = if (deltaPages >= 0) 1 else -1
            if (book.bookFormat.isTextReflowable) {
                if (allPages.isEmpty()) return
                val target = (currentPageIndex + deltaPages * pageStep).coerceIn(0, allPages.lastIndex)
                if (target != currentPageIndex) {
                    lastTurnDirection = dir
                    pageTurnCounter += 1
                    if (globalPrefs.pageTurnSound) PaperSoundPlayer.play()
                    val p = allPages[target]
                    anchorChapter = p.chapterIndex
                    anchorCharOffset = p.startCharOffset
                    pagesTurnedInSession += 1
                    val prog = if (allPages.size > 1) target.toFloat() / allPages.lastIndex.toFloat() else 1f
                    onSavePosition(p.chapterIndex, p.startCharOffset, target, prog)
                }
            } else {
                val target = (currentMediaPage + deltaPages * pageStep).coerceIn(0, (totalMediaPages - 1).coerceAtLeast(0))
                if (target != currentMediaPage) {
                    lastTurnDirection = dir
                    pageTurnCounter += 1
                    if (globalPrefs.pageTurnSound) PaperSoundPlayer.play()
                    currentMediaPage = target
                    pagesTurnedInSession += 1
                    val prog = if (totalMediaPages > 1) target.toFloat() / (totalMediaPages - 1).toFloat() else 1f
                    onSavePosition(0, 0, target, prog)
                }
            }
        }

        LaunchedEffect(hardwarePageTurn) {
            val event = hardwarePageTurn ?: return@LaunchedEffect
            navigateBy(event.second)
            onConsumeHardwarePageTurn()
        }

        val scrollState = rememberScrollState()
        LaunchedEffect(currentPageIndex) {
            scrollState.scrollTo(0)
        }

        LaunchedEffect(autoScrollActive, autoScrollSpeed, isAppInForeground) {
            if (!autoScrollActive || !isAppInForeground) return@LaunchedEffect
            while (isActive) {
                if (scrollState.value < scrollState.maxValue) {
                    scrollState.scrollTo((scrollState.value + (autoScrollSpeed * 2.2f).toInt().coerceAtLeast(1)))
                } else {
                    navigateBy(1)
                    scrollState.scrollTo(0)
                }
                delay(32L)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(globalPrefs.tapZonePreset) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f; dragOffsetPx = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount
                            dragOffsetPx = totalDrag
                        },
                        onDragEnd = {
                            if (totalDrag < -90f) navigateBy(1)
                            else if (totalDrag > 90f) navigateBy(-1)
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f }
                    )
                }
        ) {
            when {
                book.bookFormat == BookFormat.PDF -> {
                    PdfBookViewer(
                        book = book,
                        currentPage = currentMediaPage,
                        twoPageMode = isTwoColumn,
                        invertInDark = localStyle.invertPdfInDarkMode,
                        palette = palette,
                        onPageCountReady = { totalMediaPages = it },
                        onTapLeft = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) 1 else -1) },
                        onTapCenter = { showChrome = !showChrome },
                        onTapRight = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) -1 else 1) }
                    )
                }
                book.bookFormat.isComic -> {
                    ComicBookViewer(
                        book = book,
                        currentPage = currentMediaPage,
                        twoPageMode = isTwoColumn,
                        palette = palette,
                        onPageCountReady = { totalMediaPages = it },
                        onTapLeft = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) 1 else -1) },
                        onTapCenter = { showChrome = !showChrome },
                        onTapRight = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) -1 else 1) }
                    )
                }
                isLoadingBook -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Abriendo «${book.title}»…",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                            color = palette.mutedInk
                        )
                    }
                }
                else -> {
                    val totalPages = allPages.size.coerceAtLeast(1)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(scrollState)
                            .padding(
                                horizontal = 0.dp,
                                vertical = 0.dp
                            )
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(inkClock, color = palette.mutedInk, fontSize = 12.sp, fontFamily = LoraFontFamily)
                            Text(if (inkBattery >= 0) "$inkBattery%" else "", color = palette.mutedInk, fontSize = 12.sp, fontFamily = LoraFontFamily)
                        }
                        // Real printed book sheet with subtle 3D page-turn curl animation
                        val spreadKey = currentPageIndex
                        AnimatedContent(
                            targetState = spreadKey,
                            transitionSpec = {
                                if (!globalPrefs.pageTurnAnimation) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    val forward = lastTurnDirection >= 0
                                    (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { w ->
                                        if (forward) w / 4 else -w / 4
                                    } + fadeIn(tween(240))) togetherWith (
                                        slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { w ->
                                            if (forward) -w / 3 else w / 3
                                        } + fadeOut(tween(200))
                                    )
                                }
                            },
                            label = "book_page_curl"
                        ) { targetIdx ->
                            val leftPage = allPages.getOrNull(targetIdx)
                            val rightPage = if (isTwoColumn) allPages.getOrNull(targetIdx + 1) else null
                            val curl = if (globalPrefs.pageTurnAnimation) pageCurlProgress.value else 1f
                            val tiltAngle = (1f - curl) * (if (lastTurnDirection >= 0) -14f else 14f)
                            val shadowAlpha = (1f - curl) * if (palette.isDark) 0.42f else 0.18f

                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = palette.pageSurface,
                                border = null,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val dragFrac = (dragOffsetPx / 900f).coerceIn(-1f, 1f)
                                        rotationY = tiltAngle + dragFrac * 24f
                                        scaleX = 1f - kotlin.math.abs(dragFrac) * 0.82f
                                        translationX = dragOffsetPx * 0.18f
                                        shadowElevation = kotlin.math.abs(dragFrac) * 24f
                                        cameraDistance = 14f * density
                                        transformOrigin = if (lastTurnDirection >= 0) {
                                            TransformOrigin(0f, 0.5f)
                                        } else {
                                            TransformOrigin(1f, 0.5f)
                                        }
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        // Pliegue de hoja real siguiendo el dedo
                                        val dragFracDraw = (dragOffsetPx / size.width).coerceIn(-1f, 1f)
                                        if (kotlin.math.abs(dragFracDraw) > 0.01f) {
                                            val foldX = if (dragFracDraw < 0f) size.width * (1f + dragFracDraw) else size.width * dragFracDraw
                                            val foldWidth = size.width * 0.22f * kotlin.math.abs(dragFracDraw).coerceAtLeast(0.25f)
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f), Color.White.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.18f), Color.Transparent),
                                                    startX = foldX - foldWidth,
                                                    endX = foldX + foldWidth
                                                )
                                            )
                                            // reverso de la hoja
                                            drawRect(
                                                color = palette.pageSurface.copy(alpha = 0.92f),
                                                topLeft = androidx.compose.ui.geometry.Offset(if (dragFracDraw < 0f) foldX else 0f, 0f),
                                                size = androidx.compose.ui.geometry.Size(if (dragFracDraw < 0f) size.width - foldX else foldX, size.height)
                                            )
                                        }
                                        // Soft sweeping paper fold shadow during turn
                                        if (shadowAlpha > 0.005f) {
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    0f to Color.Transparent,
                                                    0.45f to Color.Black.copy(alpha = shadowAlpha * 0.65f),
                                                    0.7f to Color.Black.copy(alpha = shadowAlpha),
                                                    1f to Color.Transparent
                                                )
                                            )
                                        }
                                    }
                            ) {
                                // Subtle inner printed-sheet border frame + paper texture
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .paperTexture(palette.pageSurface, palette.isDark, palette.grainAlpha),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // LEFT PAGE (or single column)
                                    if (leftPage != null) {
                                        ReaderPageColumn(
                                            bookTitle = book.title,
                                            page = leftPage,
                                            chapterTitle = chapters.getOrNull(leftPage.chapterIndex)?.title.orEmpty(),
                                            pageNumber = targetIdx + 1,
                                            totalPages = totalPages,
                                            isLeftPage = true,
                                            isTwoColumn = isTwoColumn,
                                            style = localStyle,
                                            palette = palette,
                                            highlights = annotations.filter { it.chapterIndex == leftPage.chapterIndex },
                                            ttsActiveParagraph = if (ttsState.isSpeaking && anchorChapter == leftPage.chapterIndex) ttsState.activeParagraphIndex else -1,
                                            onWordTap = { word, para -> wordSheetState = word to para },
                                            onZoneTapLeft = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) 1 else -1) },
                                            onZoneTapCenter = { showChrome = !showChrome },
                                            onZoneTapRight = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) -1 else 1) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // CENTER BOOK SPINE CREASE aligned with Huawei Mate X6 vertical fold hinge
                                    if (isTwoColumn) {
                                        val spineWidth = if (foldablePosture.hingeWidthDp > 16.dp) foldablePosture.hingeWidthDp else 24.dp
                                        Box(
                                            modifier = Modifier
                                                .width(spineWidth)
                                                .fillMaxHeight()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        0.0f to Color.Transparent,
                                                        0.32f to palette.spineDark.copy(alpha = 0.55f),
                                                        0.50f to palette.spineDark,
                                                        0.68f to palette.spineDark.copy(alpha = 0.55f),
                                                        1.0f to Color.Transparent
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(0.8.dp)
                                                    .fillMaxHeight()
                                                    .background(
                                                        palette.accent.copy(alpha = if (foldablePosture.isHalfOpened) 0.52f else 0.16f)
                                                    )
                                            )
                                        }

                                        // RIGHT PAGE
                                        if (rightPage != null) {
                                            ReaderPageColumn(
                                                bookTitle = book.title,
                                                page = rightPage,
                                                chapterTitle = chapters.getOrNull(rightPage.chapterIndex)?.title.orEmpty(),
                                                pageNumber = targetIdx + 2,
                                                totalPages = totalPages,
                                                isLeftPage = false,
                                                isTwoColumn = true,
                                                style = localStyle,
                                                palette = palette,
                                                highlights = annotations.filter { it.chapterIndex == rightPage.chapterIndex },
                                                ttsActiveParagraph = if (ttsState.isSpeaking && anchorChapter == rightPage.chapterIndex) ttsState.activeParagraphIndex else -1,
                                                onWordTap = { word, para -> wordSheetState = word to para },
                                                onZoneTapLeft = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) 1 else -1) },
                                                onZoneTapCenter = { showChrome = !showChrome },
                                                onZoneTapRight = { navigateBy(if (globalPrefs.tapZonePreset == TapZonePreset.INVERTED) -1 else 1) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .padding(24.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "— Fin del volumen —",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = LoraFontFamily,
                                                        fontStyle = FontStyle.Italic
                                                    ),
                                                    color = palette.mutedInk
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional E-Ink monochrome refresh pulse overlay
            if (einkFlashAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            (if (palette.isDark) Color(0xFFDCD6C9) else Color(0xFF1F1C18))
                                .copy(alpha = einkFlashAlpha.value)
                        )
                )
            }

            // Brightness Edge Vertical Drag Gesture Strip
            if (globalPrefs.brightnessEdge != BrightnessEdge.OFF) {
                val align = if (globalPrefs.brightnessEdge == BrightnessEdge.LEFT) Alignment.CenterStart else Alignment.CenterEnd
                Box(
                    modifier = Modifier
                        .align(align)
                        .width(34.dp)
                        .fillMaxHeight(0.7f)
                        .pointerInput(currentBrightness) {
                            detectVerticalDragGestures { _, dragAmount ->
                                val delta = -dragAmount / 600f
                                applyBrightness(currentBrightness + delta)
                                showBrightnessHud = true
                            }
                        }
                )
            }

            // Warm Amber Night Eye-Protection Veil
            if (localStyle.warmFilterStrength > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFF9800).copy(alpha = localStyle.warmFilterStrength * 0.42f))
                )
            }

            // Floating Brightness HUD (flat paper/ink plaque)
            AnimatedVisibility(
                visible = showBrightnessHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.chromeBg,
                    border = BorderStroke(0.9.dp, palette.pageBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.BrightnessMedium, contentDescription = null, tint = palette.accent)
                        Text(
                            "Brillo ${(currentBrightness * 100).toInt()}%",
                            color = palette.ink,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LoraFontFamily)
                        )
                    }
                }
            }

            // Active Hands-Free Auto-Scroll Bar
            AnimatedVisibility(
                visible = autoScrollActive,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showChrome) 118.dp else 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.chromeBg,
                    border = BorderStroke(0.9.dp, palette.accent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { autoScrollActive = false }) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pausar auto-desplazamiento", tint = palette.accent)
                        }
                        Slider(
                            value = autoScrollSpeed,
                            onValueChange = {
                                autoScrollSpeed = it
                                onUpdateGlobalPrefs { copy(autoScrollSpeed = it) }
                            },
                            valueRange = 0.3f..3.0f,
                            modifier = Modifier.width(120.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.ink,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.pageBorder
                            )
                        )
                        Text(
                            String.format(Locale.US, "%.1fx", autoScrollSpeed),
                            color = palette.ink,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Active TTS Control Bar
            AnimatedVisibility(
                visible = ttsState.isSpeaking,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showChrome) 118.dp else 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.chromeBg,
                    border = BorderStroke(0.9.dp, palette.accent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { ttsController.previousParagraph() }) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Párrafo anterior", tint = palette.ink)
                        }
                        IconButton(onClick = { ttsController.stop() }) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Detener lectura en voz alta", tint = palette.accent)
                        }
                        IconButton(onClick = { ttsController.nextParagraph() }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente párrafo", tint = palette.ink)
                        }
                        IconButton(onClick = { showTtsSheet = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Configurar voz y velocidad", tint = palette.ink)
                        }
                    }
                }
            }

            // Top Chrome Bar (printed paper header strip)
            AnimatedVisibility(
                visible = showChrome,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(color = palette.chromeBg, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { ttsController.stop(); onBack() }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = palette.ink)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    book.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    buildString {
                                        append(if (isTwoColumn) "2 páginas · Lomo" else "1 página")
                                        if (useCustomForBook) append(" · Propio")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent
                                )
                            }
                            if (book.bookFormat == BookFormat.PDF) {
                                IconButton(onClick = { showOcrSheet = true }, modifier = Modifier.testTag("reader_ocr_button")) {
                                    Icon(Icons.Rounded.DocumentScanner, contentDescription = "OCR PDF escaneado", tint = palette.ink)
                                }
                            }
                            IconButton(onClick = {
                                val excerpt = if (book.bookFormat.isTextReflowable) {
                                    allPages.getOrNull(currentPageIndex)?.paragraphs?.firstOrNull()?.second?.take(120) ?: book.title
                                } else {
                                    "Página ${currentMediaPage + 1} de ${book.title}"
                                }
                                val prog = if (book.bookFormat.isTextReflowable) {
                                    if (allPages.size > 1) currentPageIndex.toFloat() / allPages.lastIndex.toFloat() else 0f
                                } else {
                                    if (totalMediaPages > 1) currentMediaPage.toFloat() / (totalMediaPages - 1).toFloat() else 0f
                                }
                                onAddAnnotation(AnnotationType.BOOKMARK, anchorChapter, anchorCharOffset, currentMediaPage, excerpt, "", HighlightColor.GOLD, prog)
                            }, modifier = Modifier.testTag("reader_bookmark_button")) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Añadir marcador", tint = palette.accent)
                            }
                            IconButton(onClick = { showChaptersSheet = true }, modifier = Modifier.testTag("reader_chapters_button")) {
                                Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "Índice y notas", tint = palette.ink)
                            }
                        }
                        HorizontalDivider(color = palette.pageBorder, thickness = 0.75.dp)
                    }
                }
            }

            // Bottom Chrome Bar (printed footer bar with hairline rule)
            AnimatedVisibility(
                visible = showChrome,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(color = palette.chromeBg, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = palette.pageBorder, thickness = 0.75.dp)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            val total = if (book.bookFormat.isTextReflowable) allPages.size.coerceAtLeast(1) else totalMediaPages.coerceAtLeast(1)
                            val cur = if (book.bookFormat.isTextReflowable) currentPageIndex else currentMediaPage
                            val pct = if (total > 1) ((cur.toFloat() / (total - 1).toFloat()) * 100).toInt() else 100

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${cur + 1}/$total", style = MaterialTheme.typography.labelMedium, color = palette.mutedInk)
                                Slider(
                                    value = cur.toFloat(),
                                    onValueChange = { idx ->
                                        val target = idx.toInt().coerceIn(0, (total - 1).coerceAtLeast(0))
                                        if (book.bookFormat.isTextReflowable && allPages.isNotEmpty()) {
                                            val p = allPages[target]
                                            anchorChapter = p.chapterIndex
                                            anchorCharOffset = p.startCharOffset
                                        } else {
                                            currentMediaPage = target
                                        }
                                    },
                                    valueRange = 0f..(total - 1).coerceAtLeast(1).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.ink,
                                        activeTrackColor = palette.accent,
                                        inactiveTrackColor = palette.pageBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text("$pct%", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { showChaptersSheet = true }) {
                                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "Contenidos y marcadores", tint = palette.ink)
                                }
                                IconButton(onClick = { showTypographySheet = true }, modifier = Modifier.testTag("reader_typography_button")) {
                                    Icon(Icons.Rounded.TextFields, contentDescription = "Tipografía y papel", tint = palette.ink)
                                }
                                if (book.bookFormat.isTextReflowable) {
                                    IconButton(onClick = {
                                        autoScrollActive = !autoScrollActive
                                    }, modifier = Modifier.testTag("reader_autoscroll_button")) {
                                        Icon(
                                            Icons.Rounded.SlowMotionVideo,
                                            contentDescription = "Desplazamiento automático",
                                            tint = if (autoScrollActive) palette.accent else palette.ink
                                        )
                                    }
                                    IconButton(onClick = {
                                        val paras = chapters.getOrNull(anchorChapter)?.paragraphs.orEmpty()
                                        if (ttsState.isSpeaking) ttsController.stop()
                                        else ttsController.startReading(
                                            paragraphs = paras,
                                            startIndex = allPages.getOrNull(currentPageIndex)?.startParagraphIndex ?: 0,
                                            speed = globalPrefs.ttsSpeed,
                                            pitch = globalPrefs.ttsPitch,
                                            voiceName = globalPrefs.ttsVoiceName,
                                            onParagraphChange = { },
                                            onComplete = {
                                                if (anchorChapter + 1 < chapters.size) {
                                                    anchorChapter++
                                                    anchorCharOffset = 0
                                                }
                                            }
                                        )
                                    }, modifier = Modifier.testTag("reader_tts_button")) {
                                        Icon(
                                            Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Leer en voz alta (TTS)",
                                            tint = if (ttsState.isSpeaking) palette.accent else palette.ink
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    val next = when (localStyle.spreadMode) {
                                        SpreadMode.AUTO -> SpreadMode.DOUBLE
                                        SpreadMode.DOUBLE -> SpreadMode.SINGLE
                                        SpreadMode.SINGLE -> SpreadMode.AUTO
                                    }
                                    localStyle = localStyle.copy(spreadMode = next)
                                    if (useCustomForBook) onSaveBookStyle(true, localStyle)
                                    else onUpdateGlobalPrefs { copy(spreadMode = next) }
                                }) {
                                    Text(
                                        text = when (localStyle.spreadMode) {
                                            SpreadMode.AUTO -> "Auto"
                                            SpreadMode.DOUBLE -> "2p"
                                            SpreadMode.SINGLE -> "1p"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTypographySheet) {
        TypographySheet(
            prefs = localStyle,
            globalPrefs = globalPrefs,
            useBookCustomSettings = useCustomForBook,
            isPdf = book.bookFormat == BookFormat.PDF,
            onToggleBookCustom = { custom ->
                useCustomForBook = custom
                onSaveBookStyle(custom, localStyle)
            },
            onUpdateTheme = {
                localStyle = localStyle.copy(theme = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(theme = it) }
            },
            onUpdateFont = {
                localStyle = localStyle.copy(font = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(font = it) }
            },
            onUpdateFontSize = {
                localStyle = localStyle.copy(fontSizeSp = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(fontSizeSp = it) }
            },
            onUpdateLineHeight = {
                localStyle = localStyle.copy(lineHeightMultiplier = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(lineHeightMultiplier = it) }
            },
            onUpdateMargin = {
                localStyle = localStyle.copy(horizontalMarginDp = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(horizontalMarginDp = it) }
            },
            onUpdateJustified = {
                localStyle = localStyle.copy(justified = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(justified = it) }
            },
            onUpdateSpreadMode = {
                localStyle = localStyle.copy(spreadMode = it)
                if (useCustomForBook) onSaveBookStyle(true, localStyle) else onUpdateGlobalPrefs { copy(spreadMode = it) }
            },
            onUpdateWarmFilter = {
                localStyle = localStyle.copy(warmFilterStrength = it)
                onUpdateGlobalPrefs { copy(warmFilterStrength = it) }
            },
            onUpdateInvertPdf = {
                localStyle = localStyle.copy(invertPdfInDarkMode = it)
                onUpdateGlobalPrefs { copy(invertPdfInDarkMode = it) }
            },
            onUpdatePageTurnAnimation = {
                onUpdateGlobalPrefs { copy(pageTurnAnimation = it) }
            },
            onUpdatePageTurnSound = {
                onUpdateGlobalPrefs { copy(pageTurnSound = it) }
            },
            onUpdateEinkRefresh = {
                onUpdateGlobalPrefs { copy(einkRefreshEnabled = it) }
            },
            onDismiss = { showTypographySheet = false }
        )
    }

    if (showChaptersSheet) {
        ChaptersAndNotesSheet(
            chapters = chapters,
            currentChapter = anchorChapter,
            annotations = annotations,
            onSelectChapter = { idx ->
                anchorChapter = idx
                anchorCharOffset = 0
                onSavePosition(idx, 0, 0, if (chapters.size > 1) idx.toFloat() / chapters.lastIndex.toFloat() else 0f)
            },
            onJumpToAnnotation = { ann ->
                if (book.bookFormat.isTextReflowable) {
                    anchorChapter = ann.chapterIndex
                    anchorCharOffset = ann.charOffset
                } else {
                    currentMediaPage = ann.pageIndex
                }
            },
            onDeleteAnnotation = onDeleteAnnotation,
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showTtsSheet) {
        TtsConfigSheet(
            ttsState = ttsState,
            speed = globalPrefs.ttsSpeed,
            pitch = globalPrefs.ttsPitch,
            selectedVoice = globalPrefs.ttsVoiceName,
            onUpdate = onUpdateTtsSettings,
            onDismiss = { showTtsSheet = false }
        )
    }

    if (showOcrSheet) {
        PdfOcrSheet(
            book = book,
            currentPage = currentMediaPage,
            ocrRunning = ocrRunning,
            ocrProgress = ocrProgress,
            results = ocrResults,
            onStartOcr = onRunOcr,
            onConvertOcrToEpub = onConvertOcrToEpub,
            onJumpToPage = { currentMediaPage = it },
            onDismiss = { showOcrSheet = false }
        )
    }

    wordSheetState?.let { (word, para) ->
        WordLookupSheet(
            initialWord = word,
            paragraphExcerpt = para,
            sourceLang = globalPrefs.translateSourceLang,
            targetLang = globalPrefs.translateTargetLang,
            lookupDictionary = onLookupWord,
            translateText = onTranslateText,
            onSaveCustomWord = onSaveCustomWord,
            onUpdateLangs = onUpdateTranslateLangs,
            onAddHighlight = { color, note ->
                onAddAnnotation(
                    if (note.isNotBlank()) AnnotationType.NOTE else AnnotationType.HIGHLIGHT,
                    anchorChapter,
                    anchorCharOffset,
                    currentMediaPage,
                    para,
                    note,
                    color,
                    book.progress
                )
            },
            onAddBookmark = {
                onAddAnnotation(
                    AnnotationType.BOOKMARK,
                    anchorChapter,
                    anchorCharOffset,
                    currentMediaPage,
                    para,
                    "",
                    HighlightColor.GOLD,
                    book.progress
                )
            },
            onDismiss = { wordSheetState = null }
        )
    }

    if (showRestReminder) {
        AlertDialog(
            onDismissRequest = { showRestReminder = false },
            containerColor = skin.surface,
            shape = RoundedCornerShape(4.dp),
            title = {
                Text(
                    "Descanso visual · 20-20-20",
                    color = skin.ink,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairFontFamily)
                )
            },
            text = {
                Text(
                    "Llevas ${globalPrefs.breakReminderMinutes} minutos leyendo. Mira un punto lejano durante 20 segundos y parpadea suavemente para cuidar tu vista.",
                    color = skin.mutedInk,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = { showRestReminder = false },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                ) { Text("Seguir leyendo") }
            }
        )
    }
}

@Composable
private fun ReaderPageColumn(
    bookTitle: String,
    page: ReflowablePage,
    chapterTitle: String,
    pageNumber: Int,
    totalPages: Int,
    isLeftPage: Boolean,
    isTwoColumn: Boolean,
    style: ReaderPreferences,
    palette: ReaderPalette,
    highlights: List<AnnotationEntity>,
    ttsActiveParagraph: Int,
    onWordTap: (String, String) -> Unit,
    onZoneTapLeft: () -> Unit,
    onZoneTapCenter: () -> Unit,
    onZoneTapRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = style.font.toFontFamily()
    val textAlign = if (style.justified) TextAlign.Justify else TextAlign.Start
    val sidePad = style.horizontalMarginDp.dp
    val headerLabel = if (isTwoColumn && isLeftPage) bookTitle else chapterTitle.ifBlank { bookTitle }

    Box(
        modifier = modifier
            .padding(
                start = if (isTwoColumn && !isLeftPage) (sidePad * 0.65f) else sidePad,
                end = if (isTwoColumn && isLeftPage) (sidePad * 0.65f) else sidePad,
                top = 18.dp,
                bottom = 12.dp
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Classic printed running header centered with wide tracking + subtle hairline rule
            Text(
                text = headerLabel.uppercase(Locale("es", "ES")),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LoraFontFamily,
                    letterSpacing = 1.6.sp,
                    fontSize = 9.5.sp
                ),
                color = palette.mutedInk.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = palette.pageBorder.copy(alpha = 0.65f), thickness = 0.5.dp)
            Spacer(Modifier.height(14.dp))

            // Chapter opening ornament & title
            if (page.startParagraphIndex == 0 && chapterTitle.isNotBlank()) {
                Text(
                    text = "✦",
                    color = palette.accent.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = chapterTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = PlayfairFontFamily,
                        fontSize = (style.fontSizeSp + 6f).sp,
                        lineHeight = (style.fontSizeSp * 1.42f).sp,
                        letterSpacing = 0.3.sp
                    ),
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(0.8.dp)
                        .background(palette.accent.copy(alpha = 0.65f))
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(16.dp))
            }

            page.paragraphs.forEachIndexed { localIdx, (origIdx, text) ->
                val isHighlighted = highlights.any { it.excerpt.take(40).isNotBlank() && text.contains(it.excerpt.take(40)) }
                val isTtsActive = origIdx == ttsActiveParagraph
                val isDropCap = page.startParagraphIndex == 0 && localIdx == 0 && text.length > 2 && text.first().isLetter()
                val bgTint = when {
                    isTtsActive -> palette.accent.copy(alpha = 0.20f)
                    isHighlighted -> palette.accent.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }

                if (isDropCap) {
                    val dropLetter = text.first().uppercaseChar().toString()
                    val remainder = text.drop(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(bgTint)
                            .padding(vertical = 4.dp, horizontal = if (bgTint != Color.Transparent) 4.dp else 0.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Illuminated printed drop-cap (capitular)
                        Box(
                            modifier = Modifier
                                .padding(end = 9.dp, top = 2.dp)
                                .border(0.9.dp, palette.accent.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                                .background(palette.accent.copy(alpha = 0.08f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dropLetter,
                                style = TextStyle(
                                    fontFamily = PlayfairFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (style.fontSizeSp * 2.55f).sp,
                                    lineHeight = (style.fontSizeSp * 2.4f).sp,
                                    color = palette.ink
                                )
                            )
                        }
                        TappableParagraphText(
                            text = remainder,
                            fontFamily = fontFamily,
                            fontSizeSp = style.fontSizeSp,
                            lineHeightMultiplier = style.lineHeightMultiplier,
                            textAlign = textAlign,
                            palette = palette,
                            onWordTap = { word -> onWordTap(word, text) },
                            onCenterTap = onZoneTapCenter,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    TappableParagraphText(
                        text = text,
                        fontFamily = fontFamily,
                        fontSizeSp = style.fontSizeSp,
                        lineHeightMultiplier = style.lineHeightMultiplier,
                        textAlign = textAlign,
                        palette = palette,
                        onWordTap = { word -> onWordTap(word, text) },
                        onCenterTap = onZoneTapCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(bgTint)
                            .padding(vertical = 5.dp, horizontal = if (bgTint != Color.Transparent) 4.dp else 0.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Classic centered printed page folio (— 12 —) with generous 48.dp edge tap zones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onZoneTapLeft() },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("‹", color = palette.mutedInk.copy(alpha = 0.4f), fontSize = 18.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .clickable { onZoneTapCenter() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "— $pageNumber —",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = LoraFontFamily,
                            letterSpacing = 1.2.sp,
                            fontSize = 11.sp
                        ),
                        color = palette.mutedInk
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onZoneTapRight() },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text("›", color = palette.mutedInk.copy(alpha = 0.4f), fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun TappableParagraphText(
    text: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    textAlign: TextAlign,
    palette: ReaderPalette,
    onWordTap: (String) -> Unit,
    onCenterTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text, palette.ink) {
        buildAnnotatedString {
            val tokens = Regex("(\\S+)(\\s*)").findAll(text)
            for (match in tokens) {
                val word = match.groupValues[1]
                val ws = match.groupValues[2]
                val clean = SpanishDictionary.cleanDisplayWord(word)
                if (clean.isNotEmpty()) {
                    pushStringAnnotation(tag = "WORD", annotation = clean)
                    withStyle(SpanStyle(color = palette.ink)) { append(word) }
                    pop()
                } else {
                    withStyle(SpanStyle(color = palette.ink)) { append(word) }
                }
                append(ws)
            }
        }
    }

    @Suppress("DEPRECATION")
    ClickableText(
        text = annotated,
        style = TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
            textAlign = textAlign,
            color = palette.ink
        ),
        onClick = { offset ->
            val hit = annotated.getStringAnnotations(tag = "WORD", start = offset, end = offset).firstOrNull()
            if (hit != null) onWordTap(hit.item) else onCenterTap()
        },
        modifier = modifier
    )
}

private fun buildPaginatedPages(chapters: List<BookChapter>, charsPerPage: Int): List<ReflowablePage> {
    val result = mutableListOf<ReflowablePage>()
    chapters.forEachIndexed { chIdx, chapter ->
        var currentList = mutableListOf<Pair<Int, String>>()
        var currentChars = 0
        var pageStartChar = 0
        var pageStartPara = 0
        var chapterCharCursor = 0

        chapter.paragraphs.forEachIndexed { pIdx, rawPara ->
            val paraLen = rawPara.length
            if (currentList.isNotEmpty() && currentChars + paraLen > charsPerPage) {
                result.add(ReflowablePage(chIdx, pageStartChar, pageStartPara, currentList.toList()))
                currentList = mutableListOf()
                currentChars = 0
                pageStartChar = chapterCharCursor
                pageStartPara = pIdx
            }
            currentList.add(pIdx to rawPara)
            currentChars += paraLen + 32
            chapterCharCursor += paraLen + 1
        }
        if (currentList.isNotEmpty()) {
            result.add(ReflowablePage(chIdx, pageStartChar, pageStartPara, currentList.toList()))
        }
    }
    return result
}

private tailrec fun Context.findReaderActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findReaderActivity()
    else -> null
}
