package com.zerocore.linux.ui.screens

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerocore.linux.engine.ProotDiagnostics
import com.zerocore.linux.engine.ProotEngine

@Composable
fun SettingsScreen(
    engine: ProotEngine,
    diagnostics: ProotDiagnostics,
    useDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit
) {
    var dnsText by remember { mutableStateOf(engine.getDnsServers()) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        // Material 3 Appearance
        ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Material You Dynamic Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Matches system wallpaper palette on Android 12+.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = useDynamicColor, onCheckedChange = onDynamicColorChange)
            }
        }

        // DNS Settings
        ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Container DNS (/etc/resolv.conf)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = dnsText,
                    onValueChange = { dnsText = it; savedMsg = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("One nameserver IP per line") },
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
                    minLines = 2
                )
                Button(onClick = {
                    engine.setDnsServers(dnsText)
                    savedMsg = "Saved. Applied next time a container boots."
                }) { Text("Save DNS") }
                savedMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // PRoot Runtime Diagnostics
        ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("PRoot Engine Diagnostics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(diagnostics.note, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                DiagLine("Device ABI", diagnostics.deviceAbi)
                DiagLine("Android", "${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
                DiagLine("PRoot binary", diagnostics.prootPath)
                DiagLine("Loader", diagnostics.loaderPath)
                DiagLine("Loader32", diagnostics.loader32Path)
                DiagLine("Containers dir", engine.containersDir.absolutePath)
                DiagLine("Shared /workspace", engine.sharedWorkspace.absolutePath)
            }
        }

        // Android 12+ Phantom Process Killer Guide
        OutlinedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Android 12+ Background Tip", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "If Android terminates long builds with exit code 9 (Phantom Process Killer), enable " +
                        "Developer Options → 'Disable child process restrictions' on Android 14+, or run via ADB:\n" +
                        "adb shell settings put global settings_enable_monitor_phantom_procs false",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun DiagLine(label: String, value: String) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
    }
}
