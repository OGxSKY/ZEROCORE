package com.zerocore.linux.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.engine.AnsiText
import com.zerocore.linux.engine.ProotEngine
import com.zerocore.linux.ui.theme.ZcGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun TerminalScreen(
    engine: ProotEngine,
    activeDistro: InstalledDistro?,
    onOpenDistros: () -> Unit
) {
    if (activeDistro == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.secondary)
                Text("No Linux distro selected", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Install Alpine Linux or Ubuntu from the Distros tab to launch a live PRoot shell.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onOpenDistros) { Text("Go to Distros") }
            }
        }
        return
    }

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var output by remember(activeDistro.id) { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var process by remember(activeDistro.id) { mutableStateOf<Process?>(null) }
    var running by remember(activeDistro.id) { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(12.5f) }
    val history = remember { mutableStateListOf<String>() }
    var historyIdx by remember { mutableIntStateOf(-1) }

    fun startShell() {
        process?.let {
            runCatching {
                if (Build.VERSION.SDK_INT >= 26) it.destroyForcibly() else it.destroy()
            }
        }
        val diag = engine.diagnostics()
        if (!diag.available) {
            output = "[PRoot unavailable] ${diag.note}\n"
            running = false
            return
        }
        output = "Booting ${activeDistro.name} ${activeDistro.version} via PRoot (${diag.deviceAbi})...\n" +
            "Package manager: ${activeDistro.packageManager.displayName} · /workspace mounted\n\n"
        running = true
        scope.launch(Dispatchers.IO) {
            runCatching {
                val proc = engine.startInteractiveShell(activeDistro)
                withContext(Dispatchers.Main) { process = proc }
                val reader = BufferedReader(InputStreamReader(proc.inputStream))
                val buf = CharArray(1024)
                while (true) {
                    val n = reader.read(buf)
                    if (n == -1) break
                    val chunk = AnsiText.strip(String(buf, 0, n))
                    withContext(Dispatchers.Main) {
                        output = (output + chunk).takeLast(60_000)
                    }
                }
                val code = proc.waitFor()
                withContext(Dispatchers.Main) {
                    output += "\n[shell exited with code $code]\n"
                    running = false
                    process = null
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    output += "\n[shell error] ${err.message}\n"
                    running = false
                    process = null
                }
            }
        }
    }

    LaunchedEffect(activeDistro.id) {
        startShell()
    }

    LaunchedEffect(output.length) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    DisposableEffect(activeDistro.id) {
        onDispose {
            process?.let {
                runCatching { if (Build.VERSION.SDK_INT >= 26) it.destroyForcibly() else it.destroy() }
            }
        }
    }

    fun sendCommand(raw: String) {
        val cmd = raw
        if (cmd.isNotBlank()) {
            history.add(cmd)
            if (history.size > 100) history.removeAt(0)
        }
        historyIdx = -1
        if (cmd.trim() == "clear") {
            output = ""
            input = ""
            return
        }
        output += "$ $cmd\n"
        scope.launch(Dispatchers.IO) {
            engine.sendInput(process, "$cmd\n")
        }
        input = ""
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Top Status Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Circle,
                    contentDescription = null,
                    tint = if (running) ZcGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(10.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "root@${activeDistro.id}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(9.5f) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Smaller text", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(20f) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Larger text", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { output = "" }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ClearAll, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { startShell() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Restart shell", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Terminal Output Buffer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF07090F), RoundedCornerShape(14.dp))
                .padding(12.dp)
                .verticalScroll(scrollState)
        ) {
            Text(
                text = output.ifEmpty { "Connecting..." },
                color = Color(0xFFD1FAE5),
                fontFamily = FontFamily.Monospace,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 4f).sp
            )
        }

        // Quick Control & Package Bar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val keys = listOf(
                "Ctrl+C" to { scope.launch(Dispatchers.IO) { engine.sendInput(process, "\u0003") }; Unit },
                "Ctrl+D" to { scope.launch(Dispatchers.IO) { engine.sendInput(process, "\u0004") }; Unit },
                "TAB" to { scope.launch(Dispatchers.IO) { engine.sendInput(process, "\t") }; Unit },
                "↑" to {
                    if (history.isNotEmpty()) {
                        historyIdx = if (historyIdx <= 0) history.lastIndex else historyIdx - 1
                        input = history[historyIdx]
                    }
                },
                "↓" to {
                    if (history.isNotEmpty() && historyIdx >= 0) {
                        historyIdx = if (historyIdx >= history.lastIndex) -1 else historyIdx + 1
                        input = if (historyIdx == -1) "" else history[historyIdx]
                    }
                },
                "uname -a" to { sendCommand("uname -a") },
                "ls -la" to { sendCommand("ls -la") },
                "cat /etc/os-release" to { sendCommand("cat /etc/os-release") },
                activeDistro.packageManager.updateCmd to { sendCommand(activeDistro.packageManager.updateCmd) }
            )
            keys.forEach { (label, action) ->
                SuggestionChip(onClick = action, label = { Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp) })
            }
        }

        // Command Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type Linux command...", fontFamily = FontFamily.Monospace) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (running) sendCommand(input) })
            )
            FilledIconButton(
                onClick = { if (running) sendCommand(input) else startShell() },
                modifier = Modifier.size(50.dp)
            ) {
                Icon(
                    if (running) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.PlayArrow,
                    contentDescription = if (running) "Run command" else "Start shell"
                )
            }
        }
    }
}
