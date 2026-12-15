package io.github.mashishiii.wifigod.ui.nearby

import io.github.mashishiii.wifigod.data.glossary.Term
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.ApInfo
import io.github.mashishiii.wifigod.data.Band
import io.github.mashishiii.wifigod.data.BandFilter
import io.github.mashishiii.wifigod.data.ScanUiState
import io.github.mashishiii.wifigod.data.SortOrder
import io.github.mashishiii.wifigod.data.WifiMath
import io.github.mashishiii.wifigod.data.filterSort
import io.github.mashishiii.wifigod.ui.theme.ActionButton
import io.github.mashishiii.wifigod.ui.theme.Badge
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.Segmented
import io.github.mashishiii.wifigod.ui.theme.apColor
import io.github.mashishiii.wifigod.ui.theme.rssiColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val TAG_SCAN = "scan-panel"
const val TAG_CHANNEL_GRAPH = "channel-graph"
const val TAG_AP_LIST = "ap-list"

/** 周辺タブの表示設定。 */
data class NearbyOptions(
    val filter: BandFilter = BandFilter.ALL,
    val order: SortOrder = SortOrder.SIGNAL,
    val graphBand: Band = Band.GHZ_5,
)

class NearbyActions(
    val onScan: () -> Unit = {},
    val onOptions: (NearbyOptions) -> Unit = {},
    val onRttSelect: (String) -> Unit = {},
)

private val GRAPH_BANDS = listOf(Band.GHZ_2_4, Band.GHZ_5, Band.GHZ_6)

@Composable
fun NearbyScreen(scan: ScanUiState, opts: NearbyOptions, rttTarget: String?, padding: PaddingValues, actions: NearbyActions) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val list = scan.aps.filterSort(opts.filter, opts.order)
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScanPanel(scan, actions.onScan)
                    GraphPanel(scan.aps, opts, actions.onOptions)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ApListPanel(list, opts, rttTarget, actions)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScanPanel(scan, actions.onScan)
                GraphPanel(scan.aps, opts, actions.onOptions)
                ApListPanel(list, opts, rttTarget, actions)
            }
        }
    }
}

@Composable
private fun ScanPanel(scan: ScanUiState, onScan: () -> Unit) {
    Panel(Modifier.testTag(TAG_SCAN), title = "スキャン", right = "${scan.aps.size} AP") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton("スキャン", onScan)
            Column(Modifier.weight(1f)) {
                val full = scan.scansInWindow >= 4
                Text(
                    "直近2分 ${scan.scansInWindow}/4 回" + if (full) "（上限）" else "",
                    color = if (full) Gc.Amber else Gc.Text, fontSize = 12.sp, fontFamily = Mono,
                )
                Text(
                    if (scan.waitSec > 0) "あと ${scan.waitSec} 秒で再スキャン可" else "今すぐスキャン可",
                    color = if (scan.waitSec > 0) Gc.Amber else Gc.Green, fontSize = 12.sp,
                )
                Text(
                    "最終 " + (scan.lastScanAtMs?.let { SimpleDateFormat("HH:mm:ss", Locale.JAPAN).format(Date(it)) } ?: "---"),
                    color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono,
                )
            }
        }
        scan.message?.let { Text(it, color = Gc.Amber, fontSize = 11.sp) }
        Text("※ Android はアプリのスキャンを 2 分間に 4 回までに制限しています（開発者向けオプションの「Wi-Fi スキャン スロットリング」で解除可）", color = Gc.Faint, fontSize = 10.sp)
    }
}

@Composable
private fun GraphPanel(aps: List<ApInfo>, opts: NearbyOptions, onOptions: (NearbyOptions) -> Unit) {
    val inBand = aps.filter { it.band == opts.graphBand }
    Panel(Modifier.testTag(TAG_CHANNEL_GRAPH), title = "チャネル重なり", help = listOf(Term.CHANNEL), right = "${inBand.size} AP") {
        Segmented(GRAPH_BANDS.map { it.label }, GRAPH_BANDS.indexOf(opts.graphBand), { onOptions(opts.copy(graphBand = GRAPH_BANDS[it])) })
        ChannelGraph(inBand, opts.graphBand, Modifier.fillMaxWidth().height(210.dp))
    }
}

/** 各 AP を「中心周波数・帯域幅・RSSI」の山で重ねるチャネルグラフ。 */
@Composable
fun ChannelGraph(aps: List<ApInfo>, band: Band, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val left = 30.dp.toPx()
        val bottom = 16.dp.toPx()
        val w = size.width - left
        val h = size.height - bottom
        val range = WifiMath.graphRange(band)
        val fMin = range.first.toFloat()
        val fMax = range.last.toFloat()
        fun x(f: Float) = left + (f - fMin) / (fMax - fMin) * w
        fun y(rssi: Float) = h * (1 - (rssi.coerceIn(-100f, -30f) + 100f) / 70f)
        val small = TextStyle(color = Gc.Dim, fontSize = 9.sp, fontFamily = Mono)
        for (g in -90..-40 step 10) {
            drawLine(Gc.Border, Offset(left, y(g.toFloat())), Offset(size.width, y(g.toFloat())), 1f)
            val t = measurer.measure(g.toString(), small)
            drawText(t, topLeft = Offset(left - t.size.width - 3.dp.toPx(), y(g.toFloat()) - t.size.height / 2f))
        }
        for (ch in WifiMath.graphTicks(band)) {
            val f = WifiMath.freqOf(band, ch) ?: continue
            val xx = x(f.toFloat())
            drawLine(Gc.Border, Offset(xx, h), Offset(xx, h - 4.dp.toPx()), 1f)
            val t = measurer.measure(ch.toString(), small)
            drawText(t, topLeft = Offset((xx - t.size.width / 2f).coerceIn(left, size.width - t.size.width), h + 2.dp.toPx()))
        }
        val sorted = aps.sortedBy { it.rssi }
        val labelled = aps.sortedByDescending { it.rssi }.take(12).map { it.bssid }.toSet()
        for (ap in sorted) {
            val width = (WifiMath.widthMhzOf(ap.widthCode) ?: 20).toFloat()
            val c = ap.centerFreqMhz.toFloat()
            val xl = x(c - width / 2)
            val xr = x(c + width / 2)
            val top = y(ap.rssi.toFloat())
            val ctrlY = h - (h - top) / 0.75f
            val path = Path().apply {
                moveTo(xl, h)
                cubicTo(xl + (xr - xl) * 0.12f, ctrlY, xr - (xr - xl) * 0.12f, ctrlY, xr, h)
            }
            val color = apColor(ap.bssid)
            drawPath(path, color.copy(alpha = if (ap.connected) 0.25f else 0.10f))
            drawPath(path, color, style = Stroke(if (ap.connected) 3.dp.toPx() else 1.3.dp.toPx()))
            if (ap.bssid in labelled) {
                val t = measurer.measure(
                    (if (ap.connected) "★" else "") + ap.ssid.take(12),
                    TextStyle(color = color, fontSize = 9.sp, fontWeight = if (ap.connected) FontWeight.Bold else FontWeight.Normal),
                )
                drawText(t, topLeft = Offset(((xl + xr) / 2 - t.size.width / 2f).coerceIn(left, size.width - t.size.width), (top - t.size.height).coerceAtLeast(0f)))
            }
        }
        if (aps.isEmpty()) {
            val t = measurer.measure("この帯域の AP はありません", TextStyle(color = Gc.Faint, fontSize = 12.sp))
            drawText(t, topLeft = Offset(left + (w - t.size.width) / 2, (h - t.size.height) / 2))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApListPanel(list: List<ApInfo>, opts: NearbyOptions, rttTarget: String?, actions: NearbyActions) {
    Panel(Modifier.testTag(TAG_AP_LIST), title = "周辺 AP", help = listOf(Term.QBSS, Term.KVR), right = "${list.size} 件") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Segmented(BandFilter.entries.map { it.label }, opts.filter.ordinal, { actions.onOptions(opts.copy(filter = BandFilter.entries[it])) })
            Segmented(SortOrder.entries.map { it.label }, opts.order.ordinal, { actions.onOptions(opts.copy(order = SortOrder.entries[it])) })
        }
        if (list.isEmpty()) {
            Text("AP が見つかりません。「スキャン」を押すか、位置情報がオンか確認してください。", color = Gc.Dim, fontSize = 12.sp)
        }
        list.forEach { ApCard(it, it.bssid.equals(rttTarget, true), actions.onRttSelect) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApCard(ap: ApInfo, rttSelected: Boolean, onRtt: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (ap.connected) Gc.PanelHi else Gc.Bg)
            .border(1.dp, if (ap.connected) Gc.Cyan else Gc.Border, RoundedCornerShape(4.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("█ ", color = apColor(ap.bssid), fontSize = 12.sp)
            Text(
                (if (ap.connected) "★ " else "") + ap.ssid, color = Gc.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text("${ap.rssi} dBm", color = rssiColor(ap.rssi), fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Mono)
        }
        Text("${ap.bssid}  ${ap.vendor}", color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "ch ${ap.channel ?: "?"} (${ap.freqMhz}MHz) · ${WifiMath.widthLabel(ap.widthCode)} · ${ap.security} · ${WifiMath.standardLabel(ap.standard, ap.band)}",
            color = Gc.Text, fontSize = 11.sp, fontFamily = Mono,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 2.dp)) {
            val b = ap.beacon
            b.stationCount?.let { Badge("端末 ${it}台", color = Gc.Blue) }
            b.channelUtilizationPct?.let {
                Badge("混雑 ${it}%", color = when { it >= 70 -> Gc.Red; it >= 40 -> Gc.Amber; else -> Gc.Green })
            }
            Badge("11k", b.dot11k)
            Badge("11v", b.dot11v)
            Badge("11r", b.dot11r)
            if (ap.rttCapable) {
                Badge(
                    (if (rttSelected) "◉ " else "") + "RTT " + if (ap.rttAz) "az" else "mc",
                    color = Gc.Magenta,
                    modifier = Modifier.testTag("rtt-${ap.bssid}"),
                    onClick = { onRtt(ap.bssid) },
                )
            }
        }
    }
}
