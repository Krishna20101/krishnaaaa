package com.vyra.browser.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vyra.browser.MainActivity
import com.vyra.browser.browser.BrowserViewModel
import com.vyra.browser.ui.theme.Bg
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.Surface

private enum class Screen(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Browser("Browser", Icons.Rounded.Public),
    Files("Files", Icons.Rounded.Folder),
    Settings("Settings", Icons.Rounded.Settings)
}

@Composable
fun Root() {
    val vm: BrowserViewModel = viewModel()
    var screen by remember { mutableStateOf(Screen.Home) }
    var showDownloads by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MainActivity.pendingUrl?.let { url ->
            MainActivity.pendingUrl = null
            vm.newTab(url)
            screen = Screen.Browser
        }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar(containerColor = Surface, tonalElevation = 0.dp) {
                Screen.entries.forEach { item ->
                    NavigationBarItem(
                        selected = screen == item,
                        onClick = { screen = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = {
                            Text(item.label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Cyan,
                            selectedTextColor = Cyan,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                            indicatorColor = Cyan.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    vm = vm,
                    onOpen = { url ->
                        vm.newTab(url)
                        screen = Screen.Browser
                    },
                    onOpenDownloads = { showDownloads = true }
                )

                Screen.Browser -> BrowserScreen(
                    vm = vm,
                    onOpenDownloads = { showDownloads = true }
                )

                Screen.Files -> FilesScreen()

                Screen.Settings -> SettingsScreen(vm)
            }
        }
    }

    if (showDownloads) {
        DownloadsDialog(onDismiss = { showDownloads = false })
    }
}
