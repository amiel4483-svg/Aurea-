package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dictionary.SpanishDictionary
import com.example.data.model.AppAppearanceMode
import com.example.data.model.BrightnessEdge
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.ReaderPreferences
import com.example.data.model.ReadingTheme
import com.example.data.model.SpreadMode
import com.example.data.model.TapZonePreset
import com.example.ui.components.paperTexture
import com.example.ui.foldable.FoldablePosture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun SettingsScreen(
    prefs: ReaderPreferences,
    foldablePosture: FoldablePosture,
    customDictEntries: List<CustomDictEntryEntity>,
    onUpdateAppAppearanceMode: (AppAppearanceMode) -> Unit,
    onUpdateTheme: (ReadingTheme) -> Unit,
    onUpdateSpreadMode: (SpreadMode) -> Unit,
    onUpdatePageTurnAnimation: (Boolean) -> Unit,
    onUpdatePageTurnSound: (Boolean) -> Unit,
    onUpdateEinkRefresh: (Boolean) -> Unit,
    onUpdateVolumeKeys: (Boolean) -> Unit,
    onUpdateBtDoubleTap: (Boolean) -> Unit,
    onUpdateTapZonePreset: (TapZonePreset) -> Unit,
    onUpdateBrightnessEdge: (BrightnessEdge) -> Unit,
    onUpdateWarmFilter: (Float) -> Unit,
    onUpdateBreakReminder: (Int) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onDeleteCustomWord: (CustomDictEntryEntity) -> Unit,
    onOpenStats: () -> Unit,
    onOpenOpds: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    val breakOptions = listOf(0 to "Apagado", 20 to "20 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")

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
                    "CONFIGURACIÓN",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = skin.accent
                )
                Text(
                    "Ajustes",
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink
                )
                Text(
                    "Optimizado para Huawei Mate X6 y pantallas plegables",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = LoraFontFamily, fontStyle = FontStyle.Italic),
                    color = skin.mutedInk
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = skin.strongBorder, thickness = 1.dp)
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = skin.border, thickness = 0.5.dp)
            }
        }

        // Privacy Guarantee Banner
        item {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = skin.accentContainer,
                border = BorderStroke(0.85.dp, skin.accent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = skin.accent, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("100% offline · Sin cuentas · Sin anuncios", style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                        Text(
                            "Tus libros permanecen solo en tu teléfono. Solo libros propios sin DRM. Sin rastreo ni telemetría.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = skin.mutedInk
                        )
                    }
                }
            }
        }

        // Quick Hub Shortcuts (Stats + OPDS Calibre)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.75.dp, skin.border),
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenStats).testTag("settings_stats_card")
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = skin.accent)
                        Column {
                            Text("Estadísticas", style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                            Text("Racha y páginas", style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = skin.surface,
                    border = BorderStroke(0.75.dp, skin.border),
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenOpds).testTag("settings_opds_card")
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = skin.accent)
                        Column {
                            Text("OPDS / Calibre", style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                            Text("Bajar por Wi-Fi", style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                        }
                    }
                }
            }
        }

        // App Appearance Mode (Paper Cream / Sepia / OLED Pure Black / Auto)
        item {
            SettingsCard("Apariencia de toda la app") {
                Text(
                    "Elige el papel y la tinta de la biblioteca y del lector, o cambia automáticamente por hora.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = skin.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppAppearanceMode.entries) { mode ->
                        val selected = prefs.appAppearanceMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateAppAppearanceMode(mode) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(mode.label) },
                            colors = chipColors(),
                            border = chipBorder(selected),
                            modifier = Modifier.testTag("appearance_chip_${mode.id}")
                        )
                    }
                }
                Text(
                    prefs.appAppearanceMode.description,
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = skin.accent
                )
            }
        }

        // E-Ink & Real Book Feel
        item {
            SettingsCard("Sensación de libro real y tinta electrónica") {
                ToggleRow("Animación de hoja que se dobla", prefs.pageTurnAnimation, Icons.Rounded.AutoStories, onUpdatePageTurnAnimation, "settings_toggle_page_anim")
                ToggleRow("Sonido suave de papel al pasar página", prefs.pageTurnSound, Icons.Rounded.GraphicEq, onUpdatePageTurnSound, "settings_toggle_page_sound")
                ToggleRow("Refresco breve tipo e-ink al girar hoja", prefs.einkRefreshEnabled, Icons.Rounded.FlashOn, onUpdateEinkRefresh, "settings_toggle_eink_refresh")
            }
        }

        // Backup & Restore (Single File)
        item {
            SettingsCard("Respaldo en un solo archivo") {
                Text(
                    "Exporta o restaura tu progreso, carpetas, marcadores, subrayados, notas, estadísticas y catálogo OPDS en un archivo portátil.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = skin.mutedInk
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { exportLauncher.launch("aurea_respaldo.json") },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Exportar")
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(0.85.dp, skin.accent),
                        modifier = Modifier.weight(1f).testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = skin.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar", color = skin.ink)
                    }
                }
            }
        }

        // Foldable & Default Reading Theme
        item {
            SettingsCard("Plegable y papel de lectura") {
                Text("Estado detectado: ${foldablePosture.foldingStateLabel}", style = MaterialTheme.typography.labelMedium, color = skin.accent)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SpreadMode.entries) { m ->
                        val selected = prefs.spreadMode == m
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateSpreadMode(m) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(m.label) },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Papel predeterminado del lector", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReadingTheme.entries) { t ->
                        val selected = prefs.theme == t
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateTheme(t) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(t.label) },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }
            }
        }

        // Eye Protection
        item {
            SettingsCard("Protección de la vista") {
                LabeledGoldSlider(
                    label = "Filtro cálido nocturno",
                    valueText = "${(prefs.warmFilterStrength * 100).toInt()}%",
                    value = prefs.warmFilterStrength,
                    range = 0f..0.60f,
                    onValueChange = onUpdateWarmFilter
                )
                Text("Recordatorio de descanso visual", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(breakOptions) { (min, label) ->
                        val selected = prefs.breakReminderMinutes == min
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateBreakReminder(min) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(label) },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }
                ToggleRow("Mantener pantalla encendida al leer", prefs.keepScreenOn, Icons.Rounded.Book, onUpdateKeepScreenOn)
            }
        }

        // Gestures & Hardware Controls
        item {
            SettingsCard("Gestos y controles físicos") {
                ToggleRow("Pasar página con botones de volumen", prefs.volumeKeysTurnPage, Icons.Rounded.VolumeUp, onUpdateVolumeKeys)
                ToggleRow("Doble toque en audífonos Bluetooth", prefs.bluetoothDoubleTapEnabled, Icons.Rounded.Headset, onUpdateBtDoubleTap)
                Spacer(Modifier.height(4.dp))
                Text("Zonas de toque para pasar página", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TapZonePreset.entries) { preset ->
                        val selected = prefs.tapZonePreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateTapZonePreset(preset) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(preset.label) },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }
                Text(prefs.tapZonePreset.description, style = MaterialTheme.typography.labelSmall, color = skin.mutedInk)
                Spacer(Modifier.height(4.dp))
                Text("Gesto vertical de brillo", style = MaterialTheme.typography.labelLarge, color = skin.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BrightnessEdge.entries) { edge ->
                        val selected = prefs.brightnessEdge == edge
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateBrightnessEdge(edge) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(edge.label) },
                            colors = chipColors(),
                            border = chipBorder(selected)
                        )
                    }
                }
            }
        }

        // Custom Offline Dictionary
        item {
            SettingsCard("Diccionario offline (${SpanishDictionary.builtInCount() + customDictEntries.size} entradas)") {
                Text(
                    "Incluye ${SpanishDictionary.builtInCount()} términos literarios integrados y ${customDictEntries.size} definiciones añadidas por ti.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = skin.mutedInk
                )
                customDictEntries.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.displayWord, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontFamily = PlayfairFontFamily), color = skin.ink)
                            Text(entry.definition, style = MaterialTheme.typography.bodyMedium, color = skin.mutedInk, maxLines = 2)
                        }
                        IconButton(onClick = { onDeleteCustomWord(entry) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar palabra", tint = skin.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = skin.mutedInk, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Áurea 1.0 · Sin DRM · Cero consumo en segundo plano",
                    style = MaterialTheme.typography.labelSmall,
                    color = skin.mutedInk
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val skin = LocalAureaSkin.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = skin.surface,
        border = BorderStroke(0.75.dp, skin.border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily),
                color = skin.ink
            )
            HorizontalDivider(color = skin.border.copy(alpha = 0.6f), thickness = 0.5.dp)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    icon: ImageVector,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val skin = LocalAureaSkin.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = skin.accent, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = skin.ink)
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

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LocalAureaSkin.current.accentContainer,
    selectedLabelColor = LocalAureaSkin.current.ink,
    containerColor = LocalAureaSkin.current.paperPanel,
    labelColor = LocalAureaSkin.current.mutedInk
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = LocalAureaSkin.current.border,
    selectedBorderColor = LocalAureaSkin.current.accent
)
