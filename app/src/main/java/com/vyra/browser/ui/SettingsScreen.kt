package com.vyra.browser.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vyra.browser.BuildConfig
import com.vyra.browser.browser.BrowserViewModel
import com.vyra.browser.browser.SearchEngine
import com.vyra.browser.ui.theme.Bg
import com.vyra.browser.ui.theme.Card
import com.vyra.browser.ui.theme.Cyan
import com.vyra.browser.ui.theme.Muted
import com.vyra.browser.ui.theme.TextMain

@Composable
fun SettingsScreen(vm: BrowserViewModel) {
    val adBlock by vm.adBlock.collectAsStateWithLifecycle()
    val js by vm.javaScript.collectAsStateWithLifecycle()
    val desktop by vm.desktop.collectAsStateWithLifecycle()

    var engine by remember { mutableStateOf(vm.engine()) }
    var images by remember { mutableStateOf(vm.imagesOn()) }
    var showEngine by remember { mutableStateOf(false) }
    var showHome by remember { mutableStateOf(false) }
    var homeValue by remember { mutableStateOf(vm.prefs.homepage) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("SETTINGS", color = Cyan, fontSize = 18.sp, letterSpacing = 4.sp)
        Spacer(Modifier.height(4.dp))

        SectionTitle("Search")
        SettingRow("Search engine", engine.label) { showEngine = true }
        SettingRow("Homepage", vm.prefs.homepage.take(38)) { showHome = true }

        SectionTitle("Privacy")
        ToggleRow("Ad & tracker block", adBlock) { vm.setAdBlock(it) }
        ToggleRow("JavaScript", js) { vm.setJs(it) }
        ToggleRow("Load images", images) { images = it; vm.setImages(it) }
        ToggleRow("Desktop site by default", desktop) { vm.setDesktop(it) }

        SectionTitle("Data")
        SettingRow("Clear history", "Remove all visited pages") {
            vm.clearHistory()
        }

        SectionTitle("About")
        Card2 {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Vyra Browser", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = Muted, fontSize = 11.sp)
                Text("A fast browser with a built-in file manager. No account, no tracking by us.", color = Muted, fontSize = 11.sp)
                Text("Ads keep it free. Banner ads are served by Google AdMob.", color = Muted, fontSize = 11.sp)
                Text("Ad unit: ${BuildConfig.ADMOB_BANNER_ID}", color = Muted.copy(alpha = 0.7f), fontSize = 9.sp)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showEngine) {
        AlertDialog(
            onDismissRequest = { showEngine = false },
            containerColor = Card,
            title = { Text("Search engine", color = TextMain, fontSize = 15.sp) },
            confirmButton = { TextButton(onClick = { showEngine = false }) { Text("Close", color = Cyan) } },
            text = {
                Column {
                    SearchEngine.entries.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    engine = item
                                    vm.setSearchEngine(item)
                                    vm.setHomepage(item.home)
                                    showEngine = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                item.label,
                                color = if (item == engine) Cyan else TextMain,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        )
    }

    if (showHome) {
        AlertDialog(
            onDismissRequest = { showHome = false },
            containerColor = Card,
            title = { Text("Homepage", color = TextMain, fontSize = 15.sp) },
            confirmButton = {
                TextButton(onClick = {
                    if (homeValue.isNotBlank()) vm.setHomepage(vm.resolveInput(homeValue))
                    showHome = false
                }) { Text("Save", color = Cyan) }
            },
            dismissButton = { TextButton(onClick = { showHome = false }) { Text("Cancel", color = Muted) } },
            text = {
                OutlinedTextField(
                    value = homeValue,
                    onValueChange = { homeValue = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text.uppercase(), color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
}

@Composable
private fun Card2(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
    ) { content() }
}

@Composable
private fun SettingRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Text(">", color = Cyan, fontSize = 14.sp)
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextMain, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Cyan,
                checkedTrackColor = Cyan.copy(alpha = 0.25f),
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Bg
            )
        )
    }
}
