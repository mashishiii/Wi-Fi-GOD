package io.github.mashishiii.wifigod.ui.gauge

import io.github.mashishiii.wifigod.data.glossary.Term
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.Bottleneck
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.LatencyStats
import io.github.mashishiii.wifigod.data.WifiMath
import io.github.mashishiii.wifigod.data.TheoreticalRates
import io.github.mashishiii.wifigod.data.WifiUiState
import io.github.mashishiii.wifigod.ui.theme.HelpMark
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.InfoRow
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.fmtMs
import io.github.mashishiii.wifigod.ui.theme.levelColor
import io.github.mashishiii.wifigod.ui.theme.rssiColor
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val TAG_METER = "meter"
const val TAG_LATENCY = "latency"
const val TAG_CONNECTION = "connection"

@Composable
fun GaugeScreen(state: WifiUiState, padding: PaddingValues) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val c = state.connection
        val rssis = state.history.mapNotNull { it.rssi }
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MeterPanel(c, rssis.minOrNull(), rssis.maxOrNull())
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LatencyPanel(state.gateway, state.external, state.bottleneck, c.gateway)
                    ConnectionPanel(c)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MeterPanel(c, rssis.minOrNull(), rssis.maxOrNull())
                LatencyPanel(state.gateway, state.external, state.bottleneck, c.gateway)
                ConnectionPanel(c)
            }
        }
    }
}

@Composable
private fun MeterPanel(c: ConnectionInfo, min: Int?, max: Int?) {
    Panel(Modifier.testTag(TAG_METER), title = "RSSI メーター", help = listOf(Term.RSSI), right = if (min != null && max != null) "最小 ${min} / 最大 ${max}" else null) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.55f), contentAlignment = Alignment.BottomCenter) {
            RssiMeter(c.rssi, Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    c.rssi?.toString() ?: "---",
                    color = rssiColor(c.rssi), fontSize = 46.sp, fontWeight = FontWeight.Black, fontFamily = Mono,
                )
                val level = c.rssi?.let { WifiMath.levelOf(it) }
                Text(
                    "dBm" + (level?.let { "  [${it.label}]" } ?: ""),
                    color = level?.let { levelColor(it) } ?: Gc.Dim, fontSize = 13.sp, fontFamily = Mono,
                )
            }
        }
        Text(
            if (c.connected) c.ssid ?: "(SSID 取得不可)" else "Wi-Fi 未接続",
            color = if (c.connected) Gc.Text else Gc.Amber, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/** -100〜-30 dBm のアナログ風メーター。 */
@Composable
fun RssiMeter(rssi: Int?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val start = 150f
        val sweep = 240f
        val range = (WifiMath.RSSI_MAX - WifiMath.RSSI_MIN).toFloat()
        fun angleOf(v: Float) = start + (v.coerceIn(WifiMath.RSSI_MIN.toFloat(), WifiMath.RSSI_MAX.toFloat()) - WifiMath.RSSI_MIN) / range * sweep
        val r = min(size.width / 2f, size.height / 1.5f) * 0.92f
        val center = Offset(size.width / 2f, r + 8.dp.toPx())
        val band = 10.dp.toPx()
        val tl = Offset(center.x - r, center.y - r)
        val arcSize = Size(r * 2, r * 2)
        // 色帯（弱・中・良・強）
        val zones = listOf(-100f to -75f to Gc.Red, -75f to -67f to Gc.Amber, -67f to -55f to Gc.Lime, -55f to -30f to Gc.Green)
        for ((span, color) in zones) {
            val a0 = angleOf(span.first)
            val a1 = angleOf(span.second)
            drawArc(color.copy(alpha = 0.85f), a0, a1 - a0, false, tl, arcSize, style = Stroke(band))
        }
        // 目盛り
        for (v in WifiMath.RSSI_MIN..WifiMath.RSSI_MAX step 5) {
            val a = Math.toRadians(angleOf(v.toFloat()).toDouble())
            val major = v % 10 == 0
            val inner = r - band / 2 - (if (major) 12.dp.toPx() else 6.dp.toPx())
            val outer = r - band / 2 - 2.dp.toPx()
            drawLine(
                if (major) Gc.Text else Gc.Dim,
                Offset(center.x + inner * cos(a).toFloat(), center.y + inner * sin(a).toFloat()),
                Offset(center.x + outer * cos(a).toFloat(), center.y + outer * sin(a).toFloat()),
                strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
            )
            if (major) {
                val lr = inner - 12.dp.toPx()
                val layout = measurer.measure(v.toString(), TextStyle(color = Gc.Dim, fontSize = 10.sp, fontFamily = Mono))
                drawText(
                    layout,
                    topLeft = Offset(
                        center.x + lr * cos(a).toFloat() - layout.size.width / 2f,
                        center.y + lr * sin(a).toFloat() - layout.size.height / 2f,
                    ),
                )
            }
        }
        // 針
        if (rssi != null) {
            val a = Math.toRadians(angleOf(rssi.toFloat()).toDouble())
            val len = r - band
            drawLine(
                Gc.Amber, center,
                Offset(center.x + len * cos(a).toFloat(), center.y + len * sin(a).toFloat()),
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
            )
        }
        drawCircle(Gc.Amber, 6.dp.toPx(), center)
        drawCircle(Color.Black, 2.5.dp.toPx(), center)
    }
}

@Composable
private fun LatencyPanel(gw: LatencyStats, ext: LatencyStats, b: Bottleneck, gatewayIp: String?) {
    val color = when (b) {
        Bottleneck.GOOD -> Gc.Green
        Bottleneck.MEASURING, Bottleneck.DISCONNECTED -> Gc.Dim
        Bottleneck.UPSTREAM, Bottleneck.WIFI -> Gc.Amber
        Bottleneck.WIFI_DOWN, Bottleneck.NO_INTERNET -> Gc.Red
    }
    Panel(Modifier.testTag(TAG_LATENCY), title = "遅延モニター", help = listOf(Term.LATENCY), right = "直近 ${maxOf(gw.attempts, ext.attempts)} 回") {
        Row(Modifier.fillMaxWidth()) {
            Text("", modifier = Modifier.weight(0.3f))
            Text("ゲートウェイ", color = Gc.Dim, fontSize = 11.sp, modifier = Modifier.weight(0.35f))
            Text("外部 1.1.1.1", color = Gc.Dim, fontSize = 11.sp, modifier = Modifier.weight(0.35f))
        }
        LatRow("応答", fmtMs(gw.lastMs), fmtMs(ext.lastMs), "ms", big = true)
        LatRow("平均", fmtMs(gw.avgMs), fmtMs(ext.avgMs), "ms")
        LatRow("ジッター", fmtMs(gw.jitterMs), fmtMs(ext.jitterMs), "ms")
        LatRow("ロス", gw.lossPct?.let { "%.0f".format(it) }, ext.lossPct?.let { "%.0f".format(it) }, "%")
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("判定", color = Gc.Dim, fontSize = 12.sp, modifier = Modifier.weight(0.3f))
            Column(Modifier.weight(0.7f)) {
                Text(b.label, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(b.detail, color = Gc.Dim, fontSize = 11.sp)
            }
        }
        Text("GW: ${gatewayIp ?: "---"}", color = Gc.Faint, fontSize = 10.sp, fontFamily = Mono)
    }
}

@Composable
private fun LatRow(label: String, a: String?, b: String?, unit: String, big: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(label, color = Gc.Dim, fontSize = 12.sp, modifier = Modifier.weight(0.3f))
        for (v in listOf(a, b)) {
            Text(
                (v ?: "---") + if (v != null) " ${unit}" else "",
                color = if (v == null) Gc.Faint else if (big) Gc.Cyan else Gc.Text,
                fontSize = if (big) 18.sp else 13.sp, fontFamily = Mono, fontWeight = if (big) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(0.35f),
            )
        }
    }
}

@Composable
private fun ConnectionPanel(c: ConnectionInfo) {
    Panel(Modifier.testTag(TAG_CONNECTION), title = "接続情報") {
        InfoRow("SSID", c.ssid)
        InfoRow("BSSID", c.bssid)
        InfoRow("メーカー", c.vendor)
        InfoRow("周波数帯", c.band?.let { b -> "${b.label} / ${c.freqMhz} MHz" })
        InfoRow("チャネル", c.channel?.let { "ch ${it} / ${WifiMath.widthLabel(c.widthCode)}" }, help = Term.CHANNEL)
        TheoreticalRateRow(c)
        InfoRow("規格", c.standard?.let { WifiMath.standardLabel(it, c.band) }, help = Term.PHY_RATE)
        InfoRow("リンク速度", if (c.txMbps == null && c.rxMbps == null) null else "Tx ${c.txMbps ?: "-"} / Rx ${c.rxMbps ?: "-"} Mbps", help = Term.LINK_SPEED)
        InfoRow("IP アドレス", c.ip)
        InfoRow("ゲートウェイ", c.gateway)
    }
}

const val TAG_THEORETICAL = "gauge-theoretical"

/** 「チャネル」行（帯域幅つき）のすぐ下。理論最大（PHY）と実効目安（6〜7 割）。未接続・不明なら ---。 */
@Composable
private fun TheoreticalRateRow(c: ConnectionInfo) {
    val r = TheoreticalRates.of(c)
    Row(Modifier.fillMaxWidth().testTag(TAG_THEORETICAL), verticalAlignment = Alignment.Top) {
        Row(Modifier.weight(0.38f), verticalAlignment = Alignment.CenterVertically) {
            Text("理論速度", color = Gc.Dim, fontSize = 12.sp)
            HelpMark(Term.PHY_RATE, Modifier.padding(start = 4.dp))
        }
        Column(Modifier.weight(0.62f)) {
            if (r == null) {
                Text("---", color = Gc.Faint, fontSize = 13.sp, fontFamily = Mono)
            } else {
                Text(r.maxLine, color = Gc.Cyan, fontSize = 13.sp, fontFamily = Mono)
                Text(r.effectiveLine, color = Gc.Text, fontSize = 12.sp, fontFamily = Mono)
            }
        }
    }
}
