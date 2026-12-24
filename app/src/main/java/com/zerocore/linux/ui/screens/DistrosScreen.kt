package com.zerocore.linux.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerocore.linux.data.DistroCatalog
import com.zerocore.linux.data.DistroSpec
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.engine.ProotEngine
import com.zerocore.linux.ui.theme.ZcGreen
import kotlinx.coroutines.launch

@Composable
fun DistrosScreen(
    engine: ProotEngine,
    installed: List<InstalledDistro>,
    activeDistroId: String?,
    onRefresh: () -> Unit,
    onSelectAndOpenTerminal: (InstalledDistro) -> Unit
) {
    val scope = rememberCoroutineScope()
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var busyProgress by remember { mutableStateOf<Float?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<InstalledDistro?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && busyMessage == null) {
            scope.launch {
                errorMessage = null
                busyMessage = "Importing local archive..."
                busyProgress = null
                runCatching {
                    engine.installFromLocalUri("custom-${System.currentTimeMillis() % 10000}", uri) { msg, prog ->
                        busyMessage = msg
                        busyProgress = prog
                    }
                }.onFailure {
                    errorMessage = it.message ?: "Import failed"
                }
                busyMessage = null
                busyProgress = null
                onRefresh()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Linux Containers", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("No-root PRoot rootfs manager", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(onClick = { showUrlDialog = true }, enabled = busyMessage == null) {
                    Icon(Icons.Rounded.Link, contentDescription = "Install from HTTPS URL")
                }
                FilledTonalIconButton(
                    onClick = { filePicker.launch(arrayOf("application/gzip", "application/x-gzip", "application/octet-stream", "*/*")) },
                    enabled = busyMessage == null
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Import local tar.gz")
                }
            }
        }

        busyMessage?.let { msg ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    val p = busyProgress
                    if (p != null) {
                        LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        errorMessage?.let { err ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { errorMessage = null }) { Text("Dismiss") }
                }
            }
        }

        if (installed.isNotEmpty()) {
            Text("INSTALLED", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            installed.forEach { d ->
                val isActive = d.id == activeDistroId
                var sizeText by remember(d.id, d.sizeBytes) { mutableStateOf(engine.formatBytes(d.sizeBytes)) }
                LaunchedEffect(d.id) {
                    if (d.sizeBytes == 0L) {
                        sizeText = engine.formatBytes(engine.computeContainerSize(d.id))
                    }
                }
                ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = if (isActive) ZcGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${d.name} ${d.version}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${d.packageManager.displayName} · ${d.defaultShell} · $sizeText · ${d.sourceLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (isActive) {
                                AssistChip(onClick = {}, label = { Text("ACTIVE") })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    engine.setActiveDistroId(d.id)
                                    onRefresh()
                                    onSelectAndOpenTerminal(d)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Boot Shell")
                            }
                            OutlinedButton(
                                onClick = { pendingDelete = d },
                                enabled = busyMessage == null
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Text("OFFICIAL CATALOG", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        DistroCatalog.builtIn.forEach { spec: DistroSpec ->
            val already = installed.any { it.id == spec.id }
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(spec.accentHex).copy(alpha = 0.2f)
                        ) {
                            Icon(
                                Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = Color(spec.accentHex),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${spec.name} ${spec.version}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${spec.approxSizeLabel} · ${spec.packageManager.displayName} · HTTPS official mirror",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(spec.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        enabled = busyMessage == null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                errorMessage = null
                                busyMessage = "Starting ${spec.name} install..."
                                busyProgress = 0f
                                runCatching {
                                    engine.installBuiltIn(spec) { msg, prog ->
                                        busyMessage = msg
                                        busyProgress = prog
                                    }
                                }.onFailure {
                                    errorMessage = it.message ?: "Install failed"
                                }
                                busyMessage = null
                                busyProgress = null
                                onRefresh()
                            }
                        }
                    ) {
                        Icon(if (already) Icons.Rounded.Refresh else Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (already) "Reinstall ${spec.name}" else "Download & Install")
                    }
                }
            }
        }

        OutlinedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Want Debian, Fedora, Kali, or Arch?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Tap the Link button above to install any HTTPS `.tar.gz` rootfs tarball, or the Folder button to import a downloaded rootfs from your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showUrlDialog) {
        var name by remember { mutableStateOf("custom-linux") }
        var url by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Install Custom Rootfs (.tar.gz)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Container Name") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("HTTPS .tar.gz URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showUrlDialog = false
                    scope.launch {
                        errorMessage = null
                        busyMessage = "Downloading custom rootfs..."
                        busyProgress = 0f
                        runCatching {
                            engine.installFromUrl(name, name, "custom", url.trim()) { msg, prog ->
                                busyMessage = msg
                                busyProgress = prog
                            }
                        }.onFailure { errorMessage = it.message ?: "Download failed" }
                        busyMessage = null
                        busyProgress = null
                        onRefresh()
                    }
                }) { Text("Install") }
            },
            dismissButton = { TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") } }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This permanently deletes the container rootfs from app storage.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            engine.deleteDistro(target.id)
                            onRefresh()
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}
