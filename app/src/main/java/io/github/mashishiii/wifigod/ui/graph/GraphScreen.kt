package io.github.mashishiii.wifigod.ui.graph

import io.github.mashishiii.wifigod.data.glossary.Term
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.Sample
import io.github.mashishiii.wifigod.ui.WifiViewModel
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import kotlin.math.ceil

const val TAG_GRAPH_RSSI = "graph-rssi"
const val TAG_GRAPH_LINK = "graph-link"
const val TAG_GRAPH_LATENCY = "graph-latency"

class Series(val label: String, val color: Color, val values: List<Float?>)

@Composable
fun GraphScreen(history: List<Sample>, padding: PaddingValues) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val rssi = listOf(Series("RSSI", Gc.Green, history.map { it.rssi?.toFloat() }))
        val link = listOf(
            Series("Tx", Gc.Cyan, history.map { it.txMbps?.toFloat() }),
            Series("Rx", Gc.Magenta, history.map { it.rxMbps?.toFloat() }),
        )
        val lat = listOf(
            Series("ゲートウェイ", Gc.Amber, history.map { it.gatewayMs?.toFloat() }),
            Series("外部", Gc.Blue, history.map { it.externalMs?.toFloat() }),
        )
        val linkMax = niceMax(link.flatMap { it.values }.filterNotNull().maxOrNull(), 100f, 400f)
        val latMax = niceMax(lat.flatMap { it.values }.filterNotNull().maxOrNull(), 50f, 10f)
        val last = history.lastOrNull()
        val rssiPanel = @Composable { m: Modifier ->
            ChartPanel(m.testTag(TAG_GRAPH_RSSI), Term.RSSI, "RSSI (dBm)", last?.rssi?.let { "${it} dBm" }, rssi, -100f, -30f, 10f)
        }
        val linkPanel = @Composable { m: Modifier ->
            ChartPanel(m.testTag(TAG_GRAPH_LINK), Term.LINK_SPEED, "リンク速度 (Mbps)", last?.let { "Tx ${it.txMbps ?: "-"} / Rx ${it.rxMbps ?: "-"}" }, link, 0f, linkMax, linkMax / 4)
        }
        val latPanel = @Composable { m: Modifier ->
            ChartPanel(m.testTag(TAG_GRAPH_LATENCY), Term.LATENCY, "遅延 (ms)", last?.let { "GW ${it.gatewayMs?.let { v -> "%.0f".format(v) } ?: "-"} / 外 ${it.externalMs?.let { v -> "%.0f".format(v) } ?: "-"}" }, lat, 0f, latMax, latMax / 5)
        }
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rssiPanel(Modifier)
                    linkPanel(Modifier)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    latPanel(Modifier)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rssiPanel(Modifier)
                linkPanel(Modifier)
                latPanel(Modifier)
            }
        }
    }
}

fun niceMax(v: Float?, floor: Float, step: Float): Float = maxOf(floor, ceil(((v ?: 0f) * 1.1f) / step) * step)

@Composable
private fun ChartPanel(modifier: Modifier, help: Term, title: String, now: String?, series: List<Series>, yMin: Float, yMax: Float, yStep: Float) {
    Panel(modifier, title = title, right = now, help = listOf(help)) {
        LineChart(series, yMin, yMax, yStep, Modifier.fillMaxWidth().height(150.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            series.forEach { Text("━ ${it.label}", color = it.color, fontSize = 11.sp) }
        }
    }
}

/** 直近 120 秒の折れ線。null のところは線を切る。 */
@Composable
fun LineChart(series: List<Series>, yMin: Float, yMax: Float, yStep: Float, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val left = 34.dp.toPx()
        val bottom = 16.dp.toPx()
        val w = size.width - left
        val h = size.height - bottom
        val n = WifiViewModel.HISTORY
        fun x(i: Int, count: Int) = left + w * (n - count + i) / (n - 1).toFloat()
        fun y(v: Float) = h * (1 - (v.coerceIn(yMin, yMax) - yMin) / (yMax - yMin))
        val label = TextStyle(color = Gc.Dim, fontSize = 9.sp, fontFamily = Mono)
        var g = yMin
        while (g <= yMax + 0.01f) {
            drawLine(Gc.Border, Offset(left, y(g)), Offset(size.width, y(g)), 1f)
            val t = measurer.measure(g.toInt().toString(), label)
            drawText(t, topLeft = Offset(left - t.size.width - 4.dp.toPx(), (y(g) - t.size.height / 2f).coerceIn(0f, h - t.size.height)))
            g += yStep
        }
        for ((sec, frac) in listOf(120 to 0f, 90 to 0.25f, 60 to 0.5f, 30 to 0.75f, 0 to 1f)) {
            val xx = left + w * frac
            drawLine(Gc.Border, Offset(xx, 0f), Offset(xx, h), 1f)
            val t = measurer.measure(if (sec == 0) "今" else "-${sec}s", label)
            drawText(t, topLeft = Offset((xx - t.size.width / 2f).coerceIn(left, size.width - t.size.width), h + 2.dp.toPx()))
        }
        for (s in series) {
            val vals = s.values.takeLast(n)
            val path = Path()
            var pen = false
            vals.forEachIndexed { i, v ->
                if (v == null) { pen = false; return@forEachIndexed }
                val p = Offset(x(i, vals.size), y(v))
                if (pen) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
                pen = true
            }
            drawPath(path, s.color, style = Stroke(2.dp.toPx()))
            vals.lastOrNull()?.let { drawCircle(s.color, 3.dp.toPx(), Offset(x(vals.size - 1, vals.size), y(it))) }
        }
    }
}
