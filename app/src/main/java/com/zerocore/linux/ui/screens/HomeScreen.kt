package com.zerocore.linux.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerocore.linux.R
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.engine.ProotDiagnostics
import com.zerocore.linux.ui.theme.ZcAmber
import com.zerocore.linux.ui.theme.ZcCyan
import com.zerocore.linux.ui.theme.ZcGreen

@Composable
fun HomeScreen(
    diagnostics: ProotDiagnostics,
    installed: List<InstalledDistro>,
    activeDistro: InstalledDistro?,
    onOpenDistros: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenCode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Hero Card
        ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher),
                    contentDescription = "ZEROCORE Logo",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ZEROCORE",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "No-Root Linux Distros · Material 3",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenSettings,
                    label = { Text(if (diagnostics.available) "PRoot Ready" else "PRoot Missing") },
                    leadingIcon = {
                        Icon(
                            if (diagnostics.available) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (diagnostics.available) ZcGreen else ZcAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = onOpenDistros,
                    label = { Text("${installed.size} Distro${if (installed.size == 1) "" else "s"}") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
                AssistChip(
                    onClick = onOpenSettings,
                    label = { Text(diagnostics.deviceAbi) }
                )
            }
        }

        // Active Container Card
        Card(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "ACTIVE LINUX CONTAINER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (activeDistro != null) {
                    Text(
                        "${activeDistro.name} ${activeDistro.version}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Shell: ${activeDistro.defaultShell} · Package mgr: ${activeDistro.packageManager.displayName} · /workspace mounted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onOpenTerminal, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Shell")
                        }
                        FilledTonalButton(onClick = onOpenCode, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Code")
                        }
                    }
                } else {
                    Text(
                        "No Linux distro installed yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Install Alpine Linux (~3.8 MB, fast) or Ubuntu 24.04 LTS (~29.9 MB) with zero root and zero kernel patching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onOpenDistros, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install Linux Distro")
                    }
                }
            }
        }

        // Quick Actions
        Text(
            "WORKSTATION",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionCard(
                title = "Distros",
                subtitle = "Alpine, Ubuntu & custom .tar.gz",
                icon = Icons.Rounded.Layers,
                modifier = Modifier.weight(1f),
                onClick = onOpenDistros
            )
            QuickActionCard(
                title = "Terminal",
                subtitle = "Live PRoot shell session",
                icon = Icons.Rounded.Terminal,
                modifier = Modifier.weight(1f),
                onClick = onOpenTerminal
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionCard(
                title = "Code Studio",
                subtitle = "16+ langs inside Linux + Web",
                icon = Icons.Rounded.Code,
                modifier = Modifier.weight(1f),
                onClick = onOpenCode
            )
            QuickActionCard(
                title = "Settings",
                subtitle = "DNS, PRoot status & theme",
                icon = Icons.Rounded.Tune,
                modifier = Modifier.weight(1f),
                onClick = onOpenSettings
            )
        }

        // Honest Architecture Note (No-Root vs Droidspaces)
        OutlinedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ZcCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("No-Root PRoot Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "ZEROCORE runs real ARM64/x86_64 Linux distributions using bundled static PRoot (ptrace syscall translation). " +
                        "No root or kernel patching is needed. Unlike rooted Droidspaces/LXC, real systemd PID 1 and kernel cgroups/veth bridges are not emulated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
