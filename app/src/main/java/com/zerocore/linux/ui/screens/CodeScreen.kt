package com.zerocore.linux.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zerocore.linux.data.CodeLanguage
import com.zerocore.linux.data.CodeLanguageCatalog
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.data.PackageManagerType
import com.zerocore.linux.engine.ProotEngine
import kotlinx.coroutines.launch
import java.io.File

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodeScreen(
    engine: ProotEngine,
    activeDistro: InstalledDistro?,
    onOpenDistros: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedLang by remember { mutableStateOf(CodeLanguageCatalog.all.first()) }
    var code by remember(selectedLang.id) { mutableStateOf(selectedLang.template) }
    var consoleOutput by remember { mutableStateOf("Tap Run to execute inside your Linux container (or live WebView for HTML/JS).") }
    var running by remember { mutableStateOf(false) }
    var showWebPreview by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var missingInstallCmd by remember { mutableStateOf<String?>(null) }

    fun runCurrentCode() {
        missingInstallCmd = null
        if (selectedLang.isWebPreview) {
            showWebPreview = true
            consoleOutput = "Rendered HTML/CSS/JS in sandboxed live WebView."
            return
        }
        val distro = activeDistro
        if (distro == null) {
            consoleOutput = "No Linux distro installed. Go to Distros and install Alpine Linux (~3.8 MB) or Ubuntu first!"
            return
        }
        showWebPreview = false
        running = true
        consoleOutput = "[${distro.name}] Running ${selectedLang.name}...\n"
        scope.launch {
            val codeDir = File(engine.sharedWorkspace, "code").apply { mkdirs() }
            val fileName = CodeLanguageCatalog.fileNameFor(selectedLang)
            File(codeDir, fileName).writeText(code)

            // Probe if compiler/interpreter exists inside the container before running
            val checkCmd = "command -v ${selectedLang.checkBinary} >/dev/null 2>&1"
            val hasTool = if (selectedLang.checkBinary.isBlank()) true
            else engine.runCommand(distro, checkCmd) {} == 0

            if (!hasTool) {
                val pkg = when (distro.packageManager) {
                    PackageManagerType.APK -> selectedLang.apkPackage
                    PackageManagerType.APT -> selectedLang.aptPackage
                    else -> selectedLang.apkPackage
                }
                val installCmd = if (distro.packageManager == PackageManagerType.APT) {
                    "apt-get update && apt-get install -y $pkg"
                } else {
                    "${distro.packageManager.installPrefix} $pkg"
                }
                missingInstallCmd = installCmd
                consoleOutput = "'${selectedLang.checkBinary}' is not installed in ${distro.name} yet.\n" +
                    "Tap 'Install Toolchain' below to install it offline-ready via:\n  $installCmd\n"
                running = false
                return@launch
            }

            val cmd = "cd /workspace/code && ${selectedLang.runCommand}"
            val exit = engine.runCommand(distro, cmd) { line ->
                consoleOutput = (consoleOutput + line + "\n").takeLast(40_000)
            }
            consoleOutput += "\n[exit $exit]"
            running = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { showLangMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(selectedLang.name, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = showLangMenu, onDismissRequest = { showLangMenu = false }) {
                    CodeLanguageCatalog.all.forEach { lang: CodeLanguage ->
                        DropdownMenuItem(
                            text = { Text(lang.name) },
                            onClick = {
                                selectedLang = lang
                                missingInstallCmd = null
                                showWebPreview = lang.isWebPreview
                                showLangMenu = false
                            }
                        )
                    }
                }
            }
            Button(
                onClick = { runCurrentCode() },
                enabled = !running
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (running) "Running" else "Run")
            }
        }

        // Quick Language Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CodeLanguageCatalog.all.take(8).forEach { lang ->
                FilterChip(
                    selected = lang.id == selectedLang.id,
                    onClick = {
                        selectedLang = lang
                        missingInstallCmd = null
                        showWebPreview = lang.isWebPreview
                    },
                    label = { Text(lang.extension.uppercase()) }
                )
            }
        }

        // Code Editor
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = { Text(CodeLanguageCatalog.fileNameFor(selectedLang), fontFamily = FontFamily.Monospace) },
            textStyle = LocalTextStyle.current.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            ),
            shape = RoundedCornerShape(14.dp)
        )

        // One-tap install button when compiler isn't installed yet inside the container
        missingInstallCmd?.let { installCmd ->
            val distro = activeDistro
            if (distro != null) {
                FilledTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !running,
                    onClick = {
                        running = true
                        missingInstallCmd = null
                        consoleOutput = "[${distro.name}] $ $installCmd\n"
                        scope.launch {
                            val exit = engine.runCommand(distro, installCmd) { line ->
                                consoleOutput = (consoleOutput + line + "\n").takeLast(40_000)
                            }
                            consoleOutput += "\n[install finished with exit $exit]"
                            running = false
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Install Toolchain (${distro.packageManager.displayName})")
                }
            }
        }

        // Output Console or Sandboxed WebView Preview
        if (showWebPreview && selectedLang.isWebPreview) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(190.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(null, code, "text/html", "UTF-8", null)
                    }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(Color(0xFF07090F), RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (activeDistro == null && !selectedLang.isWebPreview) {
                    TextButton(onClick = onOpenDistros) {
                        Text("Install a Linux Distro to run ${selectedLang.name} offline →")
                    }
                }
                Text(
                    text = consoleOutput,
                    color = Color(0xFFCBD5E1),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
