package io.github.mashishiii.wifigod.ui.rtt

import io.github.mashishiii.wifigod.data.glossary.Term
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.ApInfo
import io.github.mashishiii.wifigod.data.RttUiState
import io.github.mashishiii.wifigod.ui.theme.ActionButton
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.InfoRow
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.Segmented
import io.github.mashishiii.wifigod.ui.theme.rssiColor

const val TAG_RTT_RESULT = "rtt-result"
const val TAG_RTT_TARGETS = "rtt-targets"

class RttActions(
    val onSelect: (String) -> Unit = {},
    val onOnce: () -> Unit = {},
    val onToggleContinuous: () -> Unit = {},
    val onInterval: (Long) -> Unit = {},
)

@Composable
fun RttScreen(rtt: RttUiState, aps: List<ApInfo>, padding: PaddingValues, actions: RttActions) {
    val targets = aps.filter { it.rttCapable }.sortedByDescending { it.rssi }
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        if (!rtt.supported) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
                Panel(Modifier.testTag(TAG_RTT_RESULT), title = "RTT 非対応") {
                    Text("この端末は Wi-Fi RTT（802.11mc / 802.11az）に対応していません。", color = Gc.Amber, fontSize = 14.sp)
                    Text("RTT は AP との電波の往復時間から距離を実測する機能です。対応端末（Pixel など）と対応 AP の両方が必要です。", color = Gc.Dim, fontSize = 12.sp)
                }
            }
            return@BoxWithConstraints
        }
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResultPanel(rtt, targets.firstOrNull { it.bssid.equals(rtt.targetBssid, true) }, actions)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TargetsPanel(targets, rtt.targetBssid, actions.onSelect)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ResultPanel(rtt, targets.firstOrNull { it.bssid.equals(rtt.targetBssid, true) }, actions)
                TargetsPanel(targets, rtt.targetBssid, actions.onSelect)
            }
        }
    }
}

@Composable
private fun ResultPanel(rtt: RttUiState, target: ApInfo?, actions: RttActions) {
    val m = rtt.last
    Panel(Modifier.testTag(TAG_RTT_RESULT), title = "測距結果", help = listOf(Term.RTT), right = if (rtt.continuous) "連続測距中" else null) {
        if (!rtt.available) Text("RTT が今は使えません。Wi-Fi と位置情報をオンにしてください。", color = Gc.Amber, fontSize = 12.sp)
        Text(target?.let { "対象: ${it.ssid}  (${it.bssid})" } ?: "対象: 下の一覧から AP を選んでください", color = Gc.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp)) {
            Text(m?.distanceM?.let { "%.2f".format(it) } ?: "---", color = if (m?.ok == true) Gc.Cyan else Gc.Faint, fontSize = 52.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
            Text(" m", color = Gc.Dim, fontSize = 18.sp, fontFamily = Mono, modifier = Modifier.padding(bottom = 10.dp))
        }
        Text(
            m?.stdDevM?.let { "± %.2f m".format(it) } ?: "± --- m",
            color = Gc.Amber, fontSize = 18.sp, fontFamily = Mono, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        InfoRow("RSSI", m?.rssi?.let { "${it} dBm" }, rssiColor(m?.rssi), help = Term.RSSI)
        InfoRow("成功 / 試行", m?.takeIf { it.ok }?.let { "${it.successes} / ${it.attempts} 回（1 バースト）" })
        InfoRow("セッション", if (rtt.sessionTotal > 0) "${rtt.sessionOk} / ${rtt.sessionTotal} 回成功" else null)
        InfoRow("方式", target?.rttMethod ?: m?.method)
        rtt.error?.let { Text(it, color = Gc.Red, fontSize = 12.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            ActionButton("単発測距", actions.onOnce, enabled = target != null && !rtt.continuous)
            ActionButton(if (rtt.continuous) "停止" else "連続測距", actions.onToggleContinuous, enabled = target != null, active = rtt.continuous)
            Segmented(listOf("1秒", "2秒"), if (rtt.intervalMs <= 1000) 0 else 1, { actions.onInterval(if (it == 0) 1000L else 2000L) })
        }
    }
}

@Composable
private fun TargetsPanel(targets: List<ApInfo>, selected: String?, onSelect: (String) -> Unit) {
    Panel(Modifier.testTag(TAG_RTT_TARGETS), title = "RTT 対応 AP", right = "${targets.size} 台") {
        if (targets.isEmpty()) {
            Text("周囲に RTT（802.11mc / az）対応の AP が見つかりません。", color = Gc.Amber, fontSize = 13.sp)
            Text("「周辺」タブでスキャンしてから戻ってください。対応 AP は Google Nest Wifi / Pixel のテザリング、一部の Wi-Fi 6/7 ルーターや業務用 AP などです。", color = Gc.Dim, fontSize = 12.sp)
        }
        targets.forEach { ap ->
            val on = ap.bssid.equals(selected, true)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (on) Gc.PanelHi else Gc.Bg)
                    .border(1.dp, if (on) Gc.Magenta else Gc.Border, RoundedCornerShape(4.dp))
                    .clickable { onSelect(ap.bssid) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (on) "◉" else "○", color = if (on) Gc.Magenta else Gc.Dim, fontSize = 16.sp)
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(ap.ssid, color = Gc.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${ap.bssid} · ${ap.vendor}", color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("ch ${ap.channel ?: "?"} · ${ap.rttMethod}", color = Gc.Magenta, fontSize = 11.sp, fontFamily = Mono)
                }
                Text("${ap.rssi} dBm", color = rssiColor(ap.rssi), fontSize = 13.sp, fontFamily = Mono)
            }
        }
    }
}
