package io.github.mashishiii.wifigod.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.Mono

enum class Tab(val label: String, val glyph: String, val title: String) {
    GAUGE("ゲージ", "◔", "接続中の Wi-Fi"),
    GRAPH("グラフ", "∿", "リアルタイムグラフ"),
    NEARBY("周辺", "▦", "周辺 AP ＆ チャネル"),
    RTT("RTT", "⌖", "RTT 測距"),
    SPEED("スピード", "⇅", "スピードテスト（iperf3）"),
}

/** タイトルバーと下のタブ。中身には Scaffold の余白（ボトムナビ・システムバー分）を渡す。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(tab: Tab, onTab: (Tab) -> Unit, status: String? = null, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        containerColor = Gc.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Wi-Fi GOD", color = Gc.Cyan, fontWeight = FontWeight.Black, fontSize = 18.sp, fontFamily = Mono)
                        Spacer(Modifier.width(10.dp))
                        Text(tab.title, color = Gc.Dim, fontSize = 13.sp)
                    }
                },
                actions = { if (status != null) Text(status, color = if (status == "未接続") Gc.Amber else Gc.Green, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.testTag("status")) ; Spacer(Modifier.width(12.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Gc.Bg),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Gc.Panel, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { onTab(t) },
                        icon = { Text(t.glyph, fontSize = 20.sp) },
                        label = { Text(t.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("nav-${t.name}"),
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gc.Cyan,
                            selectedTextColor = Gc.Cyan,
                            indicatorColor = Gc.PanelHi,
                            unselectedIconColor = Gc.Dim,
                            unselectedTextColor = Gc.Dim,
                        ),
                    )
                }
            }
        },
    ) { padding -> content(padding) }
}
