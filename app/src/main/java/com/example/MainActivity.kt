package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppAppearanceMode
import com.example.data.model.BookEntity
import com.example.data.model.ReadingTheme
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.foldable.rememberFoldablePosture
import com.example.ui.screens.AnnotationsScreen
import com.example.ui.screens.AudiobookScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OpdsScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.AureaTheme
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.resolveEffectiveTheme
import com.example.ui.theme.toSkin
import com.example.viewmodel.AureaViewModel

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY("library", "Biblioteca", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    AUDIO("audio", "Audio", Icons.Rounded.Headphones, Icons.Outlined.Headphones),
    NOTES("notes", "Notas", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    CONVERTER("converter", "Conversor", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    SETTINGS("settings", "Ajustes", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: AureaViewModel by viewModels()
    private var isReaderVisible: Boolean = false
    private var lastHeadsetTapAt: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        handleIncomingFileIntent(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val effectiveTheme = prefs.appAppearanceMode.resolveEffectiveTheme()
            val isDarkSkin = effectiveTheme.toSkin().isDark

            SideEffect {
                val style = if (isDarkSkin) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            AureaTheme(effectiveTheme = effectiveTheme) {
                AureaRootApp(
                    viewModel = viewModel,
                    onReaderVisibilityChanged = { visible -> isReaderVisible = visible }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingFileIntent(intent)
    }

    private fun handleIncomingFileIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.importFile(uri)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isReaderVisible && event.action == KeyEvent.ACTION_DOWN) {
            val prefs = viewModel.preferences.value
            if (prefs.volumeKeysTurnPage) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                        viewModel.emitHardwarePageTurn(1)
                        return true
                    }
                    KeyEvent.KEYCODE_VOLUME_UP -> {
                        viewModel.emitHardwarePageTurn(-1)
                        return true
                    }
                }
            }
            if (prefs.bluetoothDoubleTapEnabled) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_HEADSETHOOK,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        val now = System.currentTimeMillis()
                        if (now - lastHeadsetTapAt in 80L..600L) {
                            viewModel.emitHardwarePageTurn(1)
                            lastHeadsetTapAt = 0L
                            return true
                        }
                        lastHeadsetTapAt = now
                    }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        viewModel.emitHardwarePageTurn(1)
                        return true
                    }
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                        viewModel.emitHardwarePageTurn(-1)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun AureaRootApp(
    viewModel: AureaViewModel,
    onReaderVisibilityChanged: (Boolean) -> Unit
) {
    val skin = LocalAureaSkin.current
    val books by viewModel.books.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val annotations by viewModel.annotations.collectAsStateWithLifecycle()
    val customDict by viewModel.customDictEntries.collectAsStateWithLifecycle()
    val sessions by viewModel.readingSessions.collectAsStateWithLifecycle()
    val opdsCatalogs by viewModel.opdsCatalogs.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val audioState by viewModel.audiobookState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val converterStatus by viewModel.converterStatus.collectAsStateWithLifecycle()
    val opdsFeed by viewModel.opdsFeed.collectAsStateWithLifecycle()
    val opdsLoading by viewModel.opdsLoading.collectAsStateWithLifecycle()
    val opdsDownload by viewModel.opdsDownloadProgress.collectAsStateWithLifecycle()
    val ocrRunning by viewModel.ocrRunning.collectAsStateWithLifecycle()
    val ocrProgress by viewModel.ocrProgress.collectAsStateWithLifecycle()
    val ocrResults by viewModel.ocrResults.collectAsStateWithLifecycle()
    val hwTurn by viewModel.hardwarePageTurn.collectAsStateWithLifecycle()

    val foldablePosture = rememberFoldablePosture()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.LIBRARY) }
    var openReaderBookId by remember { mutableStateOf<Long?>(null) }
    var showOpdsScreen by remember { mutableStateOf(false) }
    var showStatsScreen by remember { mutableStateOf(false) }
    var converterPreselectedBook by remember { mutableStateOf<BookEntity?>(null) }

    val openReaderBook = remember(books, openReaderBookId) {
        openReaderBookId?.let { id -> books.firstOrNull { it.id == id } }
    }

    LaunchedEffect(openReaderBook != null) {
        onReaderVisibilityChanged(openReaderBook != null)
    }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFile(uri) { imported ->
                if (imported.bookFormat.isAudio) {
                    viewModel.audiobookController.loadAndPlay(imported, prefs.audioSpeed, autoPlay = true)
                    activeTab = MainTab.AUDIO
                }
            }
        }
    }

    val openBookHandler: (BookEntity) -> Unit = { book ->
        if (book.bookFormat.isAudio) {
            viewModel.audiobookController.loadAndPlay(book, prefs.audioSpeed, autoPlay = true)
            activeTab = MainTab.AUDIO
        } else {
            openReaderBookId = book.id
        }
    }

    if (openReaderBook != null) {
        val bookAnnotations = remember(annotations, openReaderBook.id) {
            annotations.filter { it.bookId == openReaderBook.id }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            ReaderScreen(
                book = openReaderBook,
                globalPrefs = prefs,
                annotations = bookAnnotations,
                foldablePosture = foldablePosture,
                ttsController = viewModel.ttsController,
                ttsState = ttsState,
                hardwarePageTurn = hwTurn,
                ocrRunning = ocrRunning,
                ocrProgress = ocrProgress,
                ocrResults = ocrResults,
                onConsumeHardwarePageTurn = { viewModel.clearHardwarePageTurn() },
                onLoadChapters = { viewModel.repository.loadParsedBook(openReaderBook).chapters },
                onSavePosition = { ch, offset, page, prog ->
                    viewModel.saveReadingPosition(openReaderBook.id, ch, offset, page, prog)
                },
                onRecordStats = { pages, sec -> viewModel.recordReadingStats(openReaderBook.id, pages, sec) },
                onSaveBookStyle = { useCustom, style -> viewModel.saveBookStyleOverrides(openReaderBook.id, useCustom, style) },
                onUpdateGlobalPrefs = { transform ->
                    val updated = prefs.transform()
                    if (updated.theme != prefs.theme) viewModel.updateTheme(updated.theme)
                    if (updated.font != prefs.font) viewModel.updateFont(updated.font)
                    if (updated.fontSizeSp != prefs.fontSizeSp) viewModel.updateFontSize(updated.fontSizeSp)
                    if (updated.lineHeightMultiplier != prefs.lineHeightMultiplier) viewModel.updateLineHeight(updated.lineHeightMultiplier)
                    if (updated.horizontalMarginDp != prefs.horizontalMarginDp) viewModel.updateMargin(updated.horizontalMarginDp)
                    if (updated.justified != prefs.justified) viewModel.updateJustified(updated.justified)
                    if (updated.spreadMode != prefs.spreadMode) viewModel.updateSpreadMode(updated.spreadMode)
                    if (updated.warmFilterStrength != prefs.warmFilterStrength) viewModel.updateWarmFilter(updated.warmFilterStrength)
                    if (updated.invertPdfInDarkMode != prefs.invertPdfInDarkMode) viewModel.updateInvertPdf(updated.invertPdfInDarkMode)
                    if (updated.autoScrollSpeed != prefs.autoScrollSpeed) viewModel.updateAutoScrollSpeed(updated.autoScrollSpeed)
                    if (updated.pageTurnAnimation != prefs.pageTurnAnimation) viewModel.updatePageTurnAnimation(updated.pageTurnAnimation)
                    if (updated.pageTurnSound != prefs.pageTurnSound) viewModel.updatePageTurnSound(updated.pageTurnSound)
                    if (updated.einkRefreshEnabled != prefs.einkRefreshEnabled) viewModel.updateEinkRefresh(updated.einkRefreshEnabled)
                },
                onUpdateTtsSettings = { s, p, v -> viewModel.updateTtsSettings(s, p, v) },
                onAddAnnotation = { type, ch, offset, page, excerpt, note, color, prog ->
                    viewModel.addAnnotation(openReaderBook.id, type, ch, offset, page, 0L, excerpt, note, color, prog)
                },
                onDeleteAnnotation = { viewModel.deleteAnnotation(it) },
                onLookupWord = { word -> viewModel.lookupWord(word) },
                onSaveCustomWord = { word, def -> viewModel.saveCustomWord(word, def) },
                onTranslateText = { text, src, dst, dl -> viewModel.translateText(text, src, dst, dl) },
                onUpdateTranslateLangs = { src, dst -> viewModel.updateTranslateLangs(src, dst) },
                onLoadCachedOcr = { viewModel.loadCachedOcr(openReaderBook.id) },
                onRunOcr = { start, max -> viewModel.runOcrForBook(openReaderBook, start, max) },
                onConvertOcrToEpub = { viewModel.convertOcrResultsToEpub(openReaderBook) },
                onBack = { openReaderBookId = null }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(16.dp).windowInsetsPadding(WindowInsets.safeDrawing)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(4.dp),
                    containerColor = skin.ink,
                    contentColor = skin.surface
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(skin.background)) {
        val useNavRail = maxWidth >= 600.dp || foldablePosture.hasVerticalHinge

        Scaffold(
            containerColor = skin.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(4.dp),
                        containerColor = skin.ink,
                        contentColor = skin.surface
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && !showOpdsScreen && !showStatsScreen) {
                    Column {
                        val activeAudio = audioState.activeBook
                        if (activeAudio != null && audioState.isPlaying && activeTab != MainTab.AUDIO) {
                            MiniAudioPlayerBar(
                                book = activeAudio,
                                isPlaying = audioState.isPlaying,
                                positionMs = audioState.positionMs,
                                durationMs = audioState.durationMs,
                                onTogglePlay = { viewModel.audiobookController.togglePlayPause() },
                                onOpenPlayer = { activeTab = MainTab.AUDIO },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        HorizontalDivider(color = skin.border, thickness = 0.75.dp)
                        NavigationBar(
                            containerColor = skin.surface,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = skin.ink,
                                        selectedTextColor = skin.ink,
                                        indicatorColor = skin.accentContainer,
                                        unselectedIconColor = skin.mutedInk,
                                        unselectedTextColor = skin.mutedInk
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !showOpdsScreen && !showStatsScreen) {
                    NavigationRail(
                        containerColor = skin.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = skin.ink,
                                    selectedTextColor = skin.ink,
                                    indicatorColor = skin.accentContainer,
                                    unselectedIconColor = skin.mutedInk,
                                    unselectedTextColor = skin.mutedInk
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .fillMaxHeight()
                            .background(skin.border)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        showOpdsScreen -> {
                            OpdsScreen(
                                catalogs = opdsCatalogs,
                                currentFeed = opdsFeed,
                                isLoading = opdsLoading,
                                downloadProgress = opdsDownload,
                                onBack = { showOpdsScreen = false; viewModel.clearOpdsFeed() },
                                onAddCatalog = { n, u, usr, pw, cal -> viewModel.addOpdsCatalog(n, u, usr, pw, cal) },
                                onDeleteCatalog = { viewModel.deleteOpdsCatalog(it) },
                                onBrowseCatalog = { cat, url -> viewModel.browseOpdsCatalog(cat, url) },
                                onDownloadEntry = { cat, entry -> viewModel.downloadFromOpds(cat, entry) },
                                onClearFeed = { viewModel.clearOpdsFeed() }
                            )
                        }
                        showStatsScreen -> {
                            StatsScreen(
                                sessions = sessions,
                                books = books,
                                onBack = { showStatsScreen = false }
                            )
                        }
                        else -> {
                            when (activeTab) {
                                MainTab.LIBRARY -> LibraryScreen(
                                    books = books,
                                    folders = folders,
                                    isGridMode = prefs.libraryGridMode,
                                    foldingStateLabel = foldablePosture.foldingStateLabel,
                                    onToggleGridMode = { viewModel.updateLibraryGridMode(!prefs.libraryGridMode) },
                                    onOpenBook = openBookHandler,
                                    onImportClick = { importFileLauncher.launch(arrayOf("*/*")) },
                                    onCreateFolder = { viewModel.createFolder(it) },
                                    onDeleteFolder = { viewModel.deleteFolder(it) },
                                    onMoveBookToFolder = { bId, fId -> viewModel.moveBookToFolder(bId, fId) },
                                    onConvertBook = { book ->
                                        converterPreselectedBook = book
                                        activeTab = MainTab.CONVERTER
                                    },
                                    onDeleteBook = { viewModel.deleteBook(it) },
                                    onOpenOpds = { showOpdsScreen = true },
                                    onOpenStats = { showStatsScreen = true }
                                )

                                MainTab.AUDIO -> AudiobookScreen(
                                    audiobooks = books.filter { it.bookFormat.isAudio },
                                    state = audioState,
                                    annotations = annotations,
                                    onSelectAudiobook = { book ->
                                        viewModel.audiobookController.loadAndPlay(book, prefs.audioSpeed, autoPlay = true)
                                    },
                                    onTogglePlay = { viewModel.audiobookController.togglePlayPause() },
                                    onSeekTo = { viewModel.audiobookController.seekTo(it) },
                                    onSkipBy = { viewModel.audiobookController.skipBy(it) },
                                    onSetSpeed = { viewModel.updateAudioSpeed(it) },
                                    onSetSleepTimer = { viewModel.audiobookController.setSleepTimer(it) },
                                    onAddBookmark = { bId, posMs, note, prog ->
                                        viewModel.addAnnotation(
                                            bookId = bId,
                                            type = com.example.data.model.AnnotationType.BOOKMARK,
                                            audioTimestampMs = posMs,
                                            excerpt = "Marca · ${com.example.ui.components.formatTimeMs(posMs)}",
                                            note = note,
                                            progress = prog
                                        )
                                    },
                                    onDeleteAnnotation = { viewModel.deleteAnnotation(it) },
                                    onImportAudioClick = { importFileLauncher.launch(arrayOf("audio/*", "*/*")) }
                                )

                                MainTab.NOTES -> AnnotationsScreen(
                                    annotations = annotations,
                                    books = books,
                                    onOpenBook = { book, ann ->
                                        if (book.bookFormat.isAudio) {
                                            viewModel.audiobookController.loadAndPlay(book, prefs.audioSpeed, autoPlay = true)
                                            viewModel.audiobookController.seekTo(ann.audioTimestampMs)
                                            activeTab = MainTab.AUDIO
                                        } else {
                                            viewModel.saveReadingPosition(book.id, ann.chapterIndex, ann.charOffset, ann.pageIndex, ann.progress)
                                            openReaderBookId = book.id
                                        }
                                    },
                                    onDeleteAnnotation = { viewModel.deleteAnnotation(it) }
                                )

                                MainTab.CONVERTER -> ConverterScreen(
                                    books = books,
                                    status = converterStatus,
                                    preselectedBook = converterPreselectedBook,
                                    onConvertLibraryBook = { b, t, a -> viewModel.convertLibraryBookToEpub(b, t, a) },
                                    onConvertExternalUri = { uri, t, a -> viewModel.convertExternalUriToEpub(uri, t, a) },
                                    onExportConverted = { uri -> viewModel.exportLastConvertedEpub(uri) },
                                    onClearStatus = { viewModel.clearConverterStatus() }
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    foldablePosture = foldablePosture,
                                    customDictEntries = customDict,
                                    onUpdateAppAppearanceMode = { mode ->
                                        viewModel.updateAppAppearanceMode(mode)
                                        when (mode) {
                                            AppAppearanceMode.PAPER -> viewModel.updateTheme(ReadingTheme.PAPER)
                                            AppAppearanceMode.SEPIA -> viewModel.updateTheme(ReadingTheme.SEPIA)
                                            AppAppearanceMode.OLED -> viewModel.updateTheme(ReadingTheme.OLED)
                                            AppAppearanceMode.AUTO -> viewModel.updateTheme(mode.resolveEffectiveTheme())
                                        }
                                    },
                                    onUpdateTheme = { viewModel.updateTheme(it) },
                                    onUpdateSpreadMode = { viewModel.updateSpreadMode(it) },
                                    onUpdatePageTurnAnimation = { viewModel.updatePageTurnAnimation(it) },
                                    onUpdatePageTurnSound = { viewModel.updatePageTurnSound(it) },
                                    onUpdateEinkRefresh = { viewModel.updateEinkRefresh(it) },
                                    onUpdateVolumeKeys = { viewModel.updateVolumeKeys(it) },
                                    onUpdateBtDoubleTap = { viewModel.updateBluetoothDoubleTap(it) },
                                    onUpdateTapZonePreset = { viewModel.updateTapZonePreset(it) },
                                    onUpdateBrightnessEdge = { viewModel.updateBrightnessEdge(it) },
                                    onUpdateWarmFilter = { viewModel.updateWarmFilter(it) },
                                    onUpdateBreakReminder = { viewModel.updateBreakReminder(it) },
                                    onUpdateKeepScreenOn = { viewModel.updateKeepScreenOn(it) },
                                    onExportBackup = { viewModel.exportBackup(it) },
                                    onRestoreBackup = { viewModel.restoreBackup(it) },
                                    onDeleteCustomWord = { viewModel.deleteCustomWord(it) },
                                    onOpenStats = { showStatsScreen = true },
                                    onOpenOpds = { showOpdsScreen = true }
                                )
                            }
                        }
                    }

                    if (useNavRail && audioState.activeBook != null && audioState.isPlaying && activeTab != MainTab.AUDIO && !showOpdsScreen && !showStatsScreen) {
                        MiniAudioPlayerBar(
                            book = audioState.activeBook!!,
                            isPlaying = audioState.isPlaying,
                            positionMs = audioState.positionMs,
                            durationMs = audioState.durationMs,
                            onTogglePlay = { viewModel.audiobookController.togglePlayPause() },
                            onOpenPlayer = { activeTab = MainTab.AUDIO },
                            modifier = Modifier
                                .align(androidx.compose.ui.Alignment.BottomCenter)
                                .padding(16.dp)
                                .fillMaxWidth(0.75f)
                        )
                    }
                }
            }
        }
    }
}
