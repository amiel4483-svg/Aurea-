package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OpdsCatalogEntity
import com.example.data.network.OpdsEntry
import com.example.data.network.OpdsFeedResult
import com.example.ui.components.paperTexture
import com.example.ui.theme.LocalAureaSkin
import com.example.ui.theme.PlayfairFontFamily

@Composable
fun OpdsScreen(
    catalogs: List<OpdsCatalogEntity>,
    currentFeed: OpdsFeedResult?,
    isLoading: Boolean,
    downloadProgress: Float?,
    onBack: () -> Unit,
    onAddCatalog: (name: String, url: String, user: String, pass: String, isCalibre: Boolean) -> Unit,
    onDeleteCatalog: (OpdsCatalogEntity) -> Unit,
    onBrowseCatalog: (OpdsCatalogEntity, String?) -> Unit,
    onDownloadEntry: (OpdsCatalogEntity, OpdsEntry) -> Unit,
    onClearFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalAureaSkin.current
    var activeCatalog by remember { mutableStateOf<OpdsCatalogEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (currentFeed != null) {
            onClearFeed()
            activeCatalog = null
        } else {
            onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .paperTexture(skin.background, skin.isDark, skin.grainAlpha)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (currentFeed != null) {
                    onClearFeed()
                    activeCatalog = null
                } else onBack()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = skin.ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentFeed?.feedTitle ?: "OPDS y Calibre Wi-Fi",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = PlayfairFontFamily),
                    color = skin.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (currentFeed != null) "Toca un libro para descargarlo al teléfono" else "Descarga tus propios libros desde tu PC",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = skin.mutedInk
                )
            }
            if (currentFeed == null) {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_opds_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Añadir servidor OPDS", tint = skin.ink)
                }
            }
        }
        HorizontalDivider(color = skin.strongBorder, thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))

        if (downloadProgress != null) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Descargando libro… ${(downloadProgress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = skin.accent)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = skin.accent,
                    trackColor = skin.border
                )
            }
        }

        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = skin.accent, strokeWidth = 2.dp)
                Spacer(Modifier.height(12.dp))
                Text("Conectando con el catálogo…", color = skin.mutedInk, fontStyle = FontStyle.Italic)
            }
        } else if (currentFeed != null && activeCatalog != null) {
            val cat = activeCatalog!!
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentFeed.error != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = skin.surface,
                            border = BorderStroke(0.85.dp, skin.error)
                        ) {
                            Text(
                                currentFeed.error,
                                color = skin.ink,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                items(currentFeed.entries) { entry ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.surface,
                        border = BorderStroke(0.75.dp, skin.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (entry.downloadUrl != null) onDownloadEntry(cat, entry)
                                else if (entry.navUrl != null) onBrowseCatalog(cat, entry.navUrl)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (entry.downloadUrl != null) Icons.Rounded.Download else Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = skin.accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlayfairFontFamily), color = skin.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (entry.downloadUrl != null) "${entry.author} · ${entry.formatLabel}" else "Explorar subcatálogo",
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = skin.mutedInk
                                )
                            }
                        }
                    }
                }
                currentFeed.nextPageUrl?.let { nextUrl ->
                    item {
                        Button(
                            onClick = { onBrowseCatalog(cat, nextUrl) },
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Cargar página siguiente") }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.accentContainer,
                        border = BorderStroke(0.85.dp, skin.accent.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Computer, contentDescription = null, tint = skin.accent)
                                Text("Cómo conectar Calibre por Wi-Fi", style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                            }
                            Text(
                                "1. En tu computadora abre Calibre → Conectar/Compartir → Iniciar servidor de contenidos.\n" +
                                    "2. Añade aquí la dirección local seguida de /opds (ej. http://192.168.1.50:8080/opds).\n" +
                                    "3. Los libros se descargan directamente al almacenamiento local, sin nube ni rastreo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = skin.mutedInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Añadir Calibre u OPDS")
                            }
                        }
                    }
                }

                items(catalogs, key = { it.id }) { catalog ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = skin.surface,
                        border = BorderStroke(0.75.dp, skin.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeCatalog = catalog
                                onBrowseCatalog(catalog, null)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (catalog.isCalibre) Icons.Rounded.Computer else Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = skin.accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(catalog.name, style = MaterialTheme.typography.titleMedium.copy(fontFamily = PlayfairFontFamily), color = skin.ink)
                                Text(catalog.url, style = MaterialTheme.typography.bodySmall, color = skin.mutedInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteCatalog(catalog) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar catálogo", tint = skin.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("Calibre PC") }
        var url by remember { mutableStateOf("http://192.168.1.") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var isCalibre by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = skin.surface,
            shape = RoundedCornerShape(4.dp),
            title = { Text("Nuevo servidor OPDS / Calibre", color = skin.ink, style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = opdsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL OPDS") },
                        placeholder = { Text("http://192.168.1.50:8080/opds") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = opdsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("Usuario (opcional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = opdsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Contraseña (opcional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        colors = opdsFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Es servidor Calibre Wi-Fi", color = skin.ink, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = isCalibre,
                            onCheckedChange = { isCalibre = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = skin.onAccent, checkedTrackColor = skin.accent)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCatalog(name, url, user, pass, isCalibre)
                        showAddDialog = false
                    },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = skin.ink, contentColor = skin.surface)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancelar", color = skin.mutedInk) }
            }
        )
    }
}

@Composable
private fun opdsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalAureaSkin.current.accent,
    unfocusedBorderColor = LocalAureaSkin.current.border,
    focusedTextColor = LocalAureaSkin.current.ink,
    unfocusedTextColor = LocalAureaSkin.current.ink,
    focusedLabelColor = LocalAureaSkin.current.accent,
    unfocusedLabelColor = LocalAureaSkin.current.mutedInk
)
