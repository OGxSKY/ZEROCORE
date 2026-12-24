package com.zerocore.linux

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.zerocore.linux.data.InstalledDistro
import com.zerocore.linux.engine.ProotEngine
import com.zerocore.linux.ui.screens.*
import com.zerocore.linux.ui.theme.ZeroCoreTheme

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    DISTROS("Distros", Icons.Rounded.Layers),
    TERMINAL("Terminal", Icons.Rounded.Terminal),
    CODE("Code", Icons.Rounded.Code),
    SETTINGS("Settings", Icons.Rounded.Tune)
}

class MainActivity : ComponentActivity() {
    private lateinit var engine: ProotEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        engine = ProotEngine(this)
        val prefs = getSharedPreferences("zerocore_ui", Context.MODE_PRIVATE)

        setContent {
            var useDynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", false)) }
            var currentTab by remember { mutableStateOf(NavTab.HOME) }
            var installed by remember { mutableStateOf<List<InstalledDistro>>(engine.listInstalled()) }
            var activeId by remember { mutableStateOf(engine.getActiveDistroId() ?: installed.firstOrNull()?.id) }
            val diagnostics = remember { engine.diagnostics() }

            fun refreshDistros() {
                installed = engine.listInstalled()
                activeId = engine.getActiveDistroId() ?: installed.firstOrNull()?.id
            }

            val activeDistro = installed.firstOrNull { it.id == activeId }

            ZeroCoreTheme(useDynamicColor = useDynamicColor) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = {
                                        refreshDistros()
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (currentTab) {
                            NavTab.HOME -> HomeScreen(
                                diagnostics = diagnostics,
                                installed = installed,
                                activeDistro = activeDistro,
                                onOpenDistros = { currentTab = NavTab.DISTROS },
                                onOpenTerminal = { currentTab = NavTab.TERMINAL },
                                onOpenCode = { currentTab = NavTab.CODE },
                                onOpenSettings = { currentTab = NavTab.SETTINGS }
                            )
                            NavTab.DISTROS -> DistrosScreen(
                                engine = engine,
                                installed = installed,
                                activeDistroId = activeId,
                                onRefresh = { refreshDistros() },
                                onSelectAndOpenTerminal = {
                                    refreshDistros()
                                    currentTab = NavTab.TERMINAL
                                }
                            )
                            NavTab.TERMINAL -> TerminalScreen(
                                engine = engine,
                                activeDistro = activeDistro,
                                onOpenDistros = { currentTab = NavTab.DISTROS }
                            )
                            NavTab.CODE -> CodeScreen(
                                engine = engine,
                                activeDistro = activeDistro,
                                onOpenDistros = { currentTab = NavTab.DISTROS }
                            )
                            NavTab.SETTINGS -> SettingsScreen(
                                engine = engine,
                                diagnostics = diagnostics,
                                useDynamicColor = useDynamicColor,
                                onDynamicColorChange = { enabled ->
                                    useDynamicColor = enabled
                                    prefs.edit().putBoolean("dynamic_color", enabled).apply()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
