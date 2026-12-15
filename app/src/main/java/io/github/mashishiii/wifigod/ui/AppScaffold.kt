package io.github.mashishiii.wifigod.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
    MOBILE("モバイル", "◢", "モバイル回線（5G / LTE）"),
    GLOSSARY("用語", "≣", "用語の解説"),
}

const val TAG_TAB_BAR = "tab-bar"

/** 1 タブの最小幅。これ × タブ数が入らない幅では横スクロールにする。 */
val TAB_MIN_WIDTH: Dp = 76.dp

/** タイトルバーと下のタブ。中身には Scaffold の余白（ボトムバー・システムバー分）を渡す。 */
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
        bottomBar = { TabBar(tab, onTab) },
    ) { padding -> content(padding) }
}

/** 下のタブバー。全部入る幅なら均等、入らなければ横スクロール（選んだタブが見えるように寄せる）。 */
@Composable
fun TabBar(tab: Tab, onTab: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Gc.Panel).navigationBarsPadding()) {
        HorizontalDivider(color = Gc.Border, thickness = 1.dp)
        BoxWithConstraints(Modifier.fillMaxWidth().testTag(TAG_TAB_BAR)) {
            val count = Tab.entries.size
            val fits = maxWidth >= TAB_MIN_WIDTH * count
            val scroll = rememberScrollState()
            val density = LocalDensity.current
            val viewport = with(density) { maxWidth.toPx() }
            val itemPx = with(density) { TAB_MIN_WIDTH.toPx() }
            LaunchedEffect(tab, fits) {
                if (!fits) {
                    val target = (tab.ordinal * itemPx - (viewport - itemPx) / 2f).toInt().coerceIn(0, scroll.maxValue.coerceAtLeast(0))
                    scroll.animateScrollTo(target)
                }
            }
            Row(if (fits) Modifier.fillMaxWidth() else Modifier.horizontalScroll(scroll)) {
                Tab.entries.forEach { t ->
                    TabItem(t, t == tab, { onTab(t) }, if (fits) Modifier.weight(1f) else Modifier.width(TAB_MIN_WIDTH))
                }
            }
        }
    }
}

@Composable
private fun TabItem(t: Tab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = if (selected) Gc.Cyan else Gc.Dim
    Column(
        modifier
            .testTag("nav-${t.name}")
            .semantics { role = Role.Tab; this.selected = selected }
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) Gc.PanelHi else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) { Text(t.glyph, color = c, fontSize = 20.sp) }
        Spacer(Modifier.height(2.dp))
        Text(t.label, color = c, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}
