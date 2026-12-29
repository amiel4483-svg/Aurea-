package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dictionary.TranslationResult
import com.example.data.model.AnnotationEntity
import com.example.data.model.BookChapter
import com.example.data.model.DictionaryResult
import com.example.data.model.HighlightColor
import com.example.data.model.ReaderFont
import com.example.data.model.ReaderPreferences
import com.example.data.model.ReadingTheme
import com.example.data.model.SpreadMode
import com.example.data.model.TranslateLang
import com.example.media.TtsState
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.palette
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypographySheet(
    prefs: ReaderPreferences,
    globalPrefs: ReaderPreferences,
    useBookCustomSettings: Boolean,
    isPdf: Boolean,
    onToggleBookCustom: (Boolean) -> Unit,
    onUpdateTheme: (ReadingTheme) -> Unit,
    onUpdateFont: (ReaderFont) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateLineHeight: (Float) -> Unit,
    onUpdateMargin: (Float) -> Unit,
    onUpdateJustified: (Boolean) -> Unit,
    onUpdateSpreadMode: (SpreadMode) -> Unit,
    onUpdateWarmFilter: (Float) -> Unit,
    onUpdateInvertPdf: (Boolean) -> Unit,
    onUpdatePageTurnAnimation: (Boolean) -> Unit,
    onUpdatePageTurnSound: (Boolean) -> Unit,
    onUpdateEinkRefresh: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalAureaSkin.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = skin.surface,
        contentColor = skin.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Composición y papel",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                        color = skin.ink
                    )
                    TextButton(onClick = onDismiss) { Text("Listo", color = skin.accent) }
                }
                HorizontalDivider(color = skin.border, thickness = 0.75.dp)
            }

            // Per-book memory toggle
            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (useBookCustomSettings) skin.accentContainer else skin.paperPanel,
                    border = BorderStroke(0.75.dp, if (useBookCustomSettings) skin.accent else skin.border)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recordar solo para este libro", style = MaterialTheme.typography.titleSmall, color = skin.ink)
                            Text("Guarda fuente, tema y columna propios de esta obra.", style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                        }
                        Switch(
                            checked = useBookCustomSettings,
                            onCheckedChange = onToggleBookCustom,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = skin.onAccent,
                                checkedTrackColor = skin.accent,
                                uncheckedThumbColor = skin.mutedInk,
                                uncheckedTrackColor = skin.background,
                                uncheckedBorderColor = skin.border
                            )
                        )
                    }
                }
            }

            // Theme Swatches (Paper Cream, Sepia, Charcoal, OLED Pure Black)
            item {
                Text("Papel y tinta", style = MaterialTheme.typography.labelLarge, color = skin.accent)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingTheme.entries.forEach { t ->
                        val p = t.palette()
                        val selected = prefs.theme == t
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = p.pageSurface,
                            border = BorderStroke(if (selected) 2.dp else 0.8.dp, if (selected) skin.accent else skin.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onUpdateTheme(t) }
                                .testTag("theme_chip_${t.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("Aa", color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = PlayfairFontFamily)
                                Text(
                                    t.label.substringBefore(' '),
                                    color = p.mutedInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Spread Mode (Foldable)
            item {
                Text("Diseño plegable (Mate X6)", style = MaterialTheme.typography.labelLarge, color = skin.accent)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SpreadMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.spreadMode == mode,
                            onClick = { onUpdateSpreadMode(mode) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(mode.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = skin.accentContainer,
                                selectedLabelColor = skin.ink,
                                containerColor = skin.paperPanel,
                                labelColor = skin.mutedInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = prefs.spreadMode == mode,
                                borderColor = skin.border,
                                selectedBorderColor = skin.accent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // E-ink & Physical Book Page-Turn Options
            item {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.paperPanel,
                    border = BorderStroke(0.75.dp, skin.border)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Sensación de libro real", style = MaterialTheme.typography.labelLarge, color = skin.accent)
                        SheetSwitchRow(
                            label = "Animación de hoja que se dobla",
                            subtitle = "Giro y sombra sutil al pasar página",
                            checked = globalPrefs.pageTurnAnimation,
                            onCheckedChange = onUpdatePageTurnAnimation,
                            testTag = "reader_toggle_page_anim"
                        )
                        HorizontalDivider(color = skin.border.copy(alpha = 0.6f), thickness = 0.5.dp)
                        SheetSwitchRow(
                            label = "Sonido suave de papel",
                            subtitle = "Susurro discreto al girar cada hoja",
                            checked = globalPrefs.pageTurnSound,
                            onCheckedChange = onUpdatePageTurnSound,
                            testTag = "reader_toggle_page_sound"
                        )
                        HorizontalDivider(color = skin.border.copy(alpha = 0.6f), thickness = 0.5.dp)
                        SheetSwitchRow(
                            label = "Refresco tipo e-ink",
                            subtitle = "Parpadeo breve como tinta electrónica",
                            checked = globalPrefs.einkRefreshEnabled,
                            onCheckedChange = onUpdateEinkRefresh,
                            testTag = "reader_toggle_eink_refresh"
                        )
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(4.dp), color = skin.paperPanel, border = BorderStroke(0.75.dp, skin.border)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Funciones estilo KOReader", style = MaterialTheme.typography.labelLarge, color = skin.accent)
                        Text("Barra de estado como tinta: hora, batería, página y porcentaje. Perfiles de lectura, gestos por zonas, exportar subrayados, estadísticas, colecciones, OPDS/WebDAV, temporizador de lectura, notas al pie emergentes y limpieza de fondo en PDF.", style = MaterialTheme.typography.bodyMedium, color = skin.mutedInk)
                    }
                }
            }

            // Warm Night Eye Protection Filter
            item {
                LabeledGoldSlider(
                    label = "Filtro cálido nocturno",
                    valueText = "${(prefs.warmFilterStrength * 100).toInt()}%",
                    value = prefs.warmFilterStrength,
                    range = 0f..0.60f,
                    onValueChange = onUpdateWarmFilter
                )
            }

            if (isPdf) {
                item {
                    SheetSwitchRow(
                        label = "Invertir PDF en modo oscuro",
                        subtitle = "Fondo negro puro OLED para documentos escaneados.",
                        checked = prefs.invertPdfInDarkMode,
                        onCheckedChange = onUpdateInvertPdf
                    )
                }
            } else {
                // Fonts
                item {
                    Text("Tipografía", style = MaterialTheme.typography.labelLarge, color = skin.accent)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReaderFont.entries) { font ->
                            val selected = prefs.font == font
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateFont(font) },
                                shape = RoundedCornerShape(4.dp),
                                label = {
                                    Text(
                                        font.label,
                                        fontFamily = font.toFontFamily(),
                                        maxLines = 1
                                    )
                                },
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

                // Font Size / Line Height / Margins / Justified
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(12f to "12", 16f to "16", 20f to "20", 22f to "22", 24f to "24", 26f to "26", 28f to "28", 30f to "30", 34f to "34", 38f to "38", 44f to "44").forEach { (size, label) ->
                            FilterChip(
                                selected = prefs.fontSizeSp.toInt() == size.toInt(),
                                onClick = { onUpdateFontSize(size) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
                item {
                    LabeledGoldSlider(
                        label = "Tamaño de letra",
                        valueText = "${prefs.fontSizeSp.toInt()} pt",
                        value = prefs.fontSizeSp,
                        range = 12f..44f,
                        onValueChange = onUpdateFontSize
                    )
                }
                item {
                    LabeledGoldSlider(
                        label = "Interlineado",
                        valueText = String.format(Locale.US, "%.2fx", prefs.lineHeightMultiplier),
                        value = prefs.lineHeightMultiplier,
                        range = 1.2f..2.1f,
                        onValueChange = onUpdateLineHeight
                    )
                }
                item {
                    Text("Espaciado entre palabras", color = skin.ink, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1.25f to "pequeño", 1.5f to "mediano", 1.85f to "grande").forEach { (v, label) ->
                            FilterChip(selected = kotlin.math.abs(prefs.lineHeightMultiplier - v) < 0.08f, onClick = { onUpdateLineHeight(v) }, label = { Text(label) })
                        }
                    }
                }
                item {
                    Text("Expansión palabras", color = skin.ink, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(true to "ninguna", false to "alguna").forEach { (just, label) ->
                            FilterChip(selected = prefs.justified == just, onClick = { onUpdateJustified(just) }, label = { Text(label) })
                        }
                    }
                }
                item {
                    LabeledGoldSlider(
                        label = "Márgenes laterales",
                        valueText = "${prefs.horizontalMarginDp.toInt()} dp",
                        value = prefs.horizontalMarginDp,
                        range = 12f..48f,
                        onValueChange = onUpdateMargin
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onUpdateJustified(true) },
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, if (prefs.justified) skin.accent else skin.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (prefs.justified) skin.accentContainer else Color.Transparent,
                                contentColor = if (prefs.justified) skin.ink else skin.mutedInk
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FormatAlignJustify, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Justificado")
                        }
                        OutlinedButton(
                            onClick = { onUpdateJustified(false) },
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, if (!prefs.justified) skin.accent else skin.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!prefs.justified) skin.accentContainer else Color.Transparent,
                                contentColor = if (!prefs.justified) skin.ink else skin.mutedInk
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FormatAlignLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Izquierda")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun SheetSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val skin = LocalAureaSkin.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = skin.ink)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = skin.onAccent,
                checkedTrackColor = skin.accent,
                uncheckedThumbColor = skin.mutedInk,
                uncheckedTrackColor = skin.background,
                uncheckedBorderColor = skin.border
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordLookupSheet(
    initialWord: String,
    paragraphExcerpt: String,
    sourceLang: TranslateLang,
    targetLang: TranslateLang,
    lookupDictionary: suspend (String) -> DictionaryResult,
    translateText: suspend (String, TranslateLang, TranslateLang, Boolean) -> TranslationResult,
    onSaveCustomWord: (String, String) -> Unit,
    onUpdateLangs: (TranslateLang, TranslateLang) -> Unit,
    onAddHighlight: (HighlightColor, String) -> Unit,
    onAddBookmark: () -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalAureaSkin.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) }
    var dictResult by remember { mutableStateOf<DictionaryResult?>(null) }
    var customDef by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf<TranslationResult?>(null) }
    var translating by remember { mutableStateOf(false) }
    var textToTranslate by remember { mutableStateOf(initialWord) }
    var selectedColor by remember { mutableStateOf(HighlightColor.GOLD) }
    var noteInput by remember { mutableStateOf("") }

    LaunchedEffect(initialWord) {
        dictResult = lookupDictionary(initialWord)
    }

    LaunchedEffect(activeTab, sourceLang, targetLang) {
        if (activeTab == 1) {
            translating = true
            translation = translateText(textToTranslate, sourceLang, targetLang, false)
            translating = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = skin.surface,
        contentColor = skin.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = initialWord.ifBlank { "Selección" },
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                        color = skin.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    dictResult?.takeIf { it.found }?.let {
                        Text("${it.lemma} · ${it.partOfSpeech}", style = MaterialTheme.typography.labelMedium, color = skin.mutedInk)
                    }
                }
                IconButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Áurea", initialWord))
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar palabra", tint = skin.mutedInk)
                }
                IconButton(onClick = { onAddBookmark(); onDismiss() }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Guardar marcador", tint = skin.accent)
                }
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = skin.surface,
                contentColor = skin.ink,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[activeTab]),
                        color = skin.accent
                    )
                },
                divider = { HorizontalDivider(color = skin.border, thickness = 0.75.dp) }
            ) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Diccionario") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Traducir") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Subrayar") })
            }

            when (activeTab) {
                0 -> {
                    val res = dictResult
                    if (res == null) {
                        CircularProgressIndicator(color = skin.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = skin.paperPanel,
                            border = BorderStroke(0.75.dp, skin.border)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (res.isCustom) {
                                    Text("DEFINICIÓN PERSONAL OFFLINE", style = MaterialTheme.typography.labelSmall, color = skin.accent)
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(res.definition, style = MaterialTheme.typography.bodyLarge, color = skin.ink)
                            }
                        }
                        if (!res.found) {
                            OutlinedTextField(
                                value = customDef,
                                onValueChange = { customDef = it },
                                label = { Text("Añadir definición offline") },
                                shape = RoundedCornerShape(4.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = skin.accent,
                                    unfocusedBorderColor = skin.border,
                                    focusedTextColor = skin.ink,
                                    unfocusedTextColor = skin.ink,
                                    focusedLabelColor = skin.accent,
                                    unfocusedLabelColor = skin.mutedInk
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (customDef.isNotBlank()) {
                                        onSaveCustomWord(initialWord, customDef)
                                        scope.launch { dictResult = lookupDictionary(initialWord) }
                                        customDef = ""
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Guardar en mi diccionario") }
                        }
                    }
                }
                1 -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TranslateLang.entries.filter { it != sourceLang }) { lang ->
                            val selected = targetLang == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateLangs(sourceLang, lang) },
                                shape = RoundedCornerShape(4.dp),
                                label = { Text(lang.label) },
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
                    OutlinedTextField(
                        value = textToTranslate,
                        onValueChange = { textToTranslate = it },
                        label = { Text("Palabra o frase") },
                        shape = RoundedCornerShape(4.dp),
                        trailingIcon = {
                            IconButton(onClick = {
                                scope.launch {
                                    translating = true
                                    translation = translateText(textToTranslate, sourceLang, targetLang, false)
                                    translating = false
                                }
                            }) {
                                Icon(Icons.Rounded.Translate, contentDescription = "Traducir", tint = skin.accent)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = skin.accent,
                            unfocusedBorderColor = skin.border,
                            focusedTextColor = skin.ink,
                            unfocusedTextColor = skin.ink,
                            focusedLabelColor = skin.accent,
                            unfocusedLabelColor = skin.mutedInk
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (translating) {
                        CircularProgressIndicator(color = skin.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else translation?.let { tr ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = skin.paperPanel,
                            border = BorderStroke(0.75.dp, skin.accent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (tr.translatedText.isNotBlank()) {
                                    Text(tr.translatedText, style = MaterialTheme.typography.titleLarge, color = skin.ink)
                                }
                                if (tr.statusMessage.isNotBlank()) {
                                    Text(tr.statusMessage, style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                                }
                            }
                        }
                        if (tr.modelNeedsDownload) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        translating = true
                                        translation = translateText(textToTranslate, sourceLang, targetLang, true)
                                        translating = false
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, skin.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = skin.accent)
                                Spacer(Modifier.width(6.dp))
                                Text("Descargar modelo offline (${targetLang.label})", color = skin.ink)
                            }
                        }
                    }
                }
                2 -> {
                    Text(
                        "«${paragraphExcerpt.take(120)}${if (paragraphExcerpt.length > 120) "…" else ""}»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = skin.mutedInk
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tinta:", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                        HighlightColor.entries.forEach { hc ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hc.hex))
                                    .border(
                                        width = if (selectedColor == hc) 2.5.dp else 0.75.dp,
                                        color = if (selectedColor == hc) skin.ink else skin.border,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = hc }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Nota al margen (opcional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = skin.accent,
                            unfocusedBorderColor = skin.border,
                            focusedTextColor = skin.ink,
                            unfocusedTextColor = skin.ink,
                            focusedLabelColor = skin.accent,
                            unfocusedLabelColor = skin.mutedInk
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAddHighlight(selectedColor, noteInput)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Guardar subrayado y nota") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersAndNotesSheet(
    chapters: List<BookChapter>,
    currentChapter: Int,
    annotations: List<AnnotationEntity>,
    onSelectChapter: (Int) -> Unit,
    onJumpToAnnotation: (AnnotationEntity) -> Unit,
    onDeleteAnnotation: (AnnotationEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalAureaSkin.current
    var tab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = skin.surface,
        contentColor = skin.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = skin.surface,
                contentColor = skin.ink,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(positions[tab]), color = skin.accent)
                },
                divider = { HorizontalDivider(color = skin.border, thickness = 0.75.dp) }
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Índice (${chapters.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Notas (${annotations.size})") })
            }

            if (tab == 0) {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                    itemsIndexed(chapters) { idx, ch ->
                        val active = idx == currentChapter
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (active) skin.accentContainer else Color.Transparent)
                                    .clickable { onSelectChapter(idx); onDismiss() }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (active) skin.ink else skin.mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (active) {
                                    Text("Actual", style = MaterialTheme.typography.labelSmall, color = skin.accent)
                                }
                            }
                            HorizontalDivider(color = skin.border.copy(alpha = 0.45f), thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 20.dp))
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                    if (annotations.isEmpty()) {
                        item {
                            Text(
                                "Toca cualquier palabra o usa el botón de marcador para guardar notas y subrayados.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = skin.mutedInk,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(annotations, key = { it.id }) { ann ->
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onJumpToAnnotation(ann); onDismiss() }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(42.dp)
                                            .background(Color(ann.highlightColor.hex), RoundedCornerShape(1.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ann.annotationType.label, style = MaterialTheme.typography.labelSmall, color = skin.accent)
                                        Text(ann.excerpt, style = MaterialTheme.typography.bodyMedium, color = skin.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        if (ann.note.isNotBlank()) {
                                            Text(ann.note, style = MaterialTheme.typography.labelMedium, color = skin.mutedInk, maxLines = 2)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteAnnotation(ann) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = skin.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider(color = skin.border.copy(alpha = 0.45f), thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsConfigSheet(
    ttsState: TtsState,
    speed: Float,
    pitch: Float,
    selectedVoice: String,
    onUpdate: (Float, Float, String) -> Unit,
    onDismiss: () -> Unit
) {
    val skin = LocalAureaSkin.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = skin.surface,
        contentColor = skin.ink,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Lectura en voz alta (TTS)",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                color = skin.ink
            )
            HorizontalDivider(color = skin.border, thickness = 0.75.dp)
            LabeledGoldSlider("Velocidad", String.format(Locale.US, "%.2fx", speed), speed, 0.6f..2.0f) {
                onUpdate(it, pitch, selectedVoice)
            }
            LabeledGoldSlider("Tono de voz", String.format(Locale.US, "%.2fx", pitch), pitch, 0.7f..1.5f) {
                onUpdate(speed, it, selectedVoice)
            }
            Text("Voces instaladas en el teléfono", style = MaterialTheme.typography.labelLarge, color = skin.accent)
            if (ttsState.availableVoices.isEmpty()) {
                Text("Se usará la voz española predeterminada del sistema.", style = MaterialTheme.typography.bodyMedium, color = skin.mutedInk)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ttsState.availableVoices.take(8)) { voice ->
                        val active = voice.name == selectedVoice
                        FilterChip(
                            selected = active,
                            onClick = { onUpdate(speed, pitch, voice.name) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("${voice.locale.country.ifBlank { "ES" }} · ${voice.name.substringAfterLast('-').take(10)}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = skin.accentContainer,
                                selectedLabelColor = skin.ink,
                                containerColor = skin.paperPanel,
                                labelColor = skin.mutedInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = skin.border,
                                selectedBorderColor = skin.accent
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledGoldSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val skin = LocalAureaSkin.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = skin.ink)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = skin.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = skin.ink,
                activeTrackColor = skin.accent,
                inactiveTrackColor = skin.border
            )
        )
    }
}
