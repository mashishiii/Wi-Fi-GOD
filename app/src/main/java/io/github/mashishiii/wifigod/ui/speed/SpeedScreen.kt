package io.github.mashishiii.wifigod.ui.speed

import io.github.mashishiii.wifigod.data.glossary.Term
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.WifiMath
import io.github.mashishiii.wifigod.data.speed.DirResult
import io.github.mashishiii.wifigod.data.speed.Direction
import io.github.mashishiii.wifigod.data.speed.DirectionMode
import io.github.mashishiii.wifigod.data.speed.LanTarget
import io.github.mashishiii.wifigod.data.speed.RadioSnapshot
import io.github.mashishiii.wifigod.data.speed.SpeedMath
import io.github.mashishiii.wifigod.data.speed.SpeedRecord
import io.github.mashishiii.wifigod.data.speed.SpeedSettings
import io.github.mashishiii.wifigod.ui.theme.ActionButton
import io.github.mashishiii.wifigod.ui.theme.Badge
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.InfoRow
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.Segmented
import io.github.mashishiii.wifigod.ui.theme.rssiColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val TAG_SPEED_SETTINGS = "speed-settings"
const val TAG_SPEED_GAUGE = "speed-gauge"
const val TAG_SPEED_CHART = "speed-chart"
const val TAG_SPEED_RESULT = "speed-result"
const val TAG_SPEED_HISTORY = "speed-history"
const val TAG_SPEED_COMPARE = "speed-compare"
const val TAG_SPEED_GUIDE = "speed-guide"
const val TAG_SPEED_START = "speed-start"

private fun dirColor(d: Direction): Color = if (d == Direction.DOWN) Gc.Cyan else Gc.Magenta

@Composable
fun SpeedScreen(state: SpeedUiState, conn: ConnectionInfo, padding: PaddingValues, actions: SpeedActions = SpeedActions()) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val wide = maxWidth >= 600.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Segmented(SpeedView.entries.map { it.label }, state.view.ordinal, { actions.onView(SpeedView.entries[it]) })
                Spacer(Modifier.weight(1f))
                if (state.running) Text("● 測定中", color = Gc.Amber, fontSize = 12.sp, fontFamily = Mono)
            }
            when (state.view) {
                SpeedView.MEASURE -> TwoColumns(
                    wide,
                    left = {
                        SettingsPanel(state, conn, actions)
                        MeterPanel(state, conn)
                    },
                    right = {
                        ChartPanel(state)
                        ResultPanel(state)
                    },
                )
                SpeedView.HISTORY -> TwoColumns(
                    wide,
                    left = { HistoryPanel(state, actions) },
                    right = { ComparePanel(state, actions) },
                )
                SpeedView.GUIDE -> TwoColumns(
                    wide,
                    left = { GuidePanel(state) },
                    right = { LicensePanel() },
                )
            }
        }
    }
}

@Composable
private fun TwoColumns(wide: Boolean, left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) {
    if (wide) {
        Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = left)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = right)
        }
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            left()
            right()
        }
    }
}

/** 計器っぽい 1 行入力。 */
@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
) {
    Column(modifier) {
        Text(label, color = Gc.Dim, fontSize = 11.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(color = if (enabled) Gc.Text else Gc.Dim, fontSize = 15.sp, fontFamily = Mono),
            cursorBrush = SolidColor(Gc.Cyan),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            modifier = Modifier.fillMaxWidth().testTag("field-$label"),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Gc.Bg)
                        .border(1.dp, Gc.Border, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                ) {
                    if (value.isEmpty()) Text(placeholder, color = Gc.Faint, fontSize = 15.sp, fontFamily = Mono, maxLines = 1)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun SettingsPanel(state: SpeedUiState, conn: ConnectionInfo, actions: SpeedActions) {
    val s = state.settings
    val hint = LanTarget.subnetHint(conn.gateway)
    val edit = !state.running
    var portText by remember(s.port) { mutableStateOf(s.port.toString()) }
    if (state.running) {
        // 測定中は設定を 1 行にたたんで、メーターとグラフを画面に入れる
        Panel(Modifier.testTag(TAG_SPEED_SETTINGS), title = "iperf3 サーバー（LAN 内）", right = s.place.ifBlank { null }) {
            Text(
                s.host + ":" + s.port + " · " + s.mode.label + " · " + s.durationSec + "秒 × " + s.streams,
                color = Gc.Text, fontSize = 13.sp, fontFamily = Mono, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("■ キャンセル", actions.onCancel, Modifier.testTag(TAG_SPEED_START), active = true)
                state.message?.let { Text(it, color = Gc.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f)) }
            }
        }
        return
    }
    Panel(Modifier.testTag(TAG_SPEED_SETTINGS), title = "iperf3 サーバー（LAN 内）", right = conn.gateway?.let { "GW $it" }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Field(
                "ホスト（IP / .local）", s.host, { actions.onSettings(s.copy(host = it.trim())) },
                Modifier.weight(0.7f), placeholder = (hint ?: "192.168.1.") + "xx", keyboard = KeyboardType.Uri, enabled = edit,
            )
            Field(
                "ポート", portText,
                { t -> portText = t.filter(Char::isDigit).take(5); LanTarget.parsePort(portText)?.let { actions.onSettings(s.copy(port = it)) } },
                Modifier.weight(0.3f), placeholder = "5201", keyboard = KeyboardType.Number, enabled = edit,
            )
        }
        if (hint != null && s.host.isEmpty() && edit) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ヒント:", color = Gc.Faint, fontSize = 11.sp)
                Badge("${hint}…", color = Gc.Blue, onClick = { actions.onSettings(s.copy(host = hint)) })
                Text("ゲートウェイと同じサブネット", color = Gc.Faint, fontSize = 11.sp)
            }
        }
        Field("場所（履歴に付く名前）", s.place, { actions.onSettings(s.copy(place = it.take(20))) }, placeholder = "例: リビング / 寝室", enabled = edit)
        OptionRow("方向") {
            Segmented(DirectionMode.entries.map { it.label }, s.mode.ordinal, { if (edit) actions.onSettings(s.copy(mode = DirectionMode.entries[it])) })
        }
        OptionRow("時間") {
            Segmented(SpeedSettings.DURATIONS.map { "${it}秒" }, SpeedSettings.DURATIONS.indexOf(s.durationSec), { if (edit) actions.onSettings(s.copy(durationSec = SpeedSettings.DURATIONS[it])) })
        }
        OptionRow("同時接続") {
            Segmented(SpeedSettings.STREAMS.map { "$it" }, SpeedSettings.STREAMS.indexOf(s.streams), { if (edit) actions.onSettings(s.copy(streams = SpeedSettings.STREAMS[it])) })
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.running) ActionButton("■ キャンセル", actions.onCancel, Modifier.testTag(TAG_SPEED_START), active = true)
            else ActionButton("▶ 測定開始", actions.onStart, Modifier.testTag(TAG_SPEED_START), enabled = state.binaryAvailable)
            Text(
                "下り = サーバー→スマホ（-R）／上り = スマホ→サーバー",
                color = Gc.Faint, fontSize = 10.sp, modifier = Modifier.weight(1f),
            )
        }
        if (!state.binaryAvailable) Text("この端末では同梱の iperf3（arm64-v8a）が動きません。", color = Gc.Red, fontSize = 12.sp)
        state.error?.let { Text(it, color = Gc.Red, fontSize = 12.sp) }
        state.message?.let { Text(it, color = Gc.Dim, fontSize = 12.sp) }
    }
}

@Composable
private fun OptionRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Gc.Dim, fontSize = 12.sp, modifier = Modifier.width(64.dp))
        content()
    }
}

/** 今回の結果があればそれ、無ければ最後の履歴。 */
private fun shown(state: SpeedUiState): Pair<List<DirResult>, RadioSnapshot?> =
    if (state.running || state.results.isNotEmpty()) state.results to state.radio
    else (state.last ?: state.history.firstOrNull())?.let { it.results to it.radio } ?: (emptyList<DirResult>() to null)

@Composable
private fun MeterPanel(state: SpeedUiState, conn: ConnectionInfo) {
    val dir = state.current
    val (results, shownRadio) = shown(state)
    val radio = shownRadio ?: RadioSnapshot.of(conn)
    val value = if (state.running) state.liveMbps else results.lastOrNull()?.avgMbps
    val link = dir?.let { radio?.linkFor(it) } ?: radio?.let { maxOf(it.rxMbps ?: 0, it.txMbps ?: 0).takeIf { v -> v > 0 } }
    val peak = (state.live.values.flatten() + results.mapNotNull { it.maxMbps }).maxOrNull()
    val max = SpeedMath.scaleMax(link?.toDouble(), peak, value)
    val color = dir?.let { dirColor(it) } ?: results.lastOrNull()?.let { dirColor(it.direction) } ?: Gc.Dim
    val right = if (state.running && dir != null) "${dir.arrow} ${dir.label}  ${state.elapsedSec.toInt()} / ${state.settings.durationSec} 秒" else "上限 ${max.toInt()} Mbps"
    Panel(Modifier.testTag(TAG_SPEED_GAUGE), title = "スループット", right = right, help = listOf(Term.LINK_SPEED)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.55f), contentAlignment = Alignment.BottomCenter) {
            MbpsMeter(value, max, link?.toDouble(), color, Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                Text(SpeedMath.fmt(value) ?: "---", color = if (value == null) Gc.Faint else color, fontSize = 46.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
                Text(
                    "Mbps" + when {
                        state.running && dir != null -> "  [${dir.label}]"
                        results.isNotEmpty() -> "  [${results.last().direction.label} 平均]"
                        else -> ""
                    },
                    color = Gc.Dim, fontSize = 13.sp, fontFamily = Mono,
                )
            }
        }
        if (state.running) {
            val p = (state.elapsedSec / state.settings.durationSec).toFloat().coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Gc.Faint)) {
                Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(color))
            }
        }
        if (link != null) Text("▲ はリンク速度 $link Mbps", color = Gc.Faint, fontSize = 10.sp, fontFamily = Mono)
    }
}

/** 0〜max Mbps の針メーター。link の位置に印を付ける。 */
@Composable
fun MbpsMeter(value: Double?, max: Double, link: Double?, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val start = 150f
        val sweep = 240f
        fun angleOf(v: Double) = start + (v.coerceIn(0.0, max) / max).toFloat() * sweep
        val r = min(size.width / 2f, size.height / 1.5f) * 0.92f
        val center = Offset(size.width / 2f, r + 8.dp.toPx())
        val band = 10.dp.toPx()
        val tl = Offset(center.x - r, center.y - r)
        val arcSize = Size(r * 2, r * 2)
        drawArc(Gc.Faint, start, sweep, false, tl, arcSize, style = Stroke(band))
        if (value != null) drawArc(color.copy(alpha = 0.85f), start, angleOf(value) - start, false, tl, arcSize, style = Stroke(band))
        val steps = 10
        for (i in 0..steps) {
            val v = max * i / steps
            val a = Math.toRadians(angleOf(v).toDouble())
            val major = i % 2 == 0
            val inner = r - band / 2 - (if (major) 12.dp.toPx() else 6.dp.toPx())
            val outer = r - band / 2 - 2.dp.toPx()
            drawLine(
                if (major) Gc.Text else Gc.Dim,
                Offset(center.x + inner * cos(a).toFloat(), center.y + inner * sin(a).toFloat()),
                Offset(center.x + outer * cos(a).toFloat(), center.y + outer * sin(a).toFloat()),
                strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
            )
            if (major) {
                val lr = inner - 14.dp.toPx()
                val label = if (v >= 1000 && v % 1000 == 0.0) "${(v / 1000).toInt()}G" else v.toInt().toString()
                val layout = measurer.measure(label, TextStyle(color = Gc.Dim, fontSize = 10.sp, fontFamily = Mono))
                drawText(layout, topLeft = Offset(center.x + lr * cos(a).toFloat() - layout.size.width / 2f, center.y + lr * sin(a).toFloat() - layout.size.height / 2f))
            }
        }
        if (link != null && link > 0) {
            val a = Math.toRadians(angleOf(link).toDouble())
            val o = r + band / 2 + 2.dp.toPx()
            val p = Path().apply {
                moveTo(center.x + o * cos(a).toFloat(), center.y + o * sin(a).toFloat())
                val a1 = a - 0.05
                val a2 = a + 0.05
                val o2 = o + 9.dp.toPx()
                lineTo(center.x + o2 * cos(a1).toFloat(), center.y + o2 * sin(a1).toFloat())
                lineTo(center.x + o2 * cos(a2).toFloat(), center.y + o2 * sin(a2).toFloat())
                close()
            }
            drawPath(p, Gc.Amber)
        }
        if (value != null) {
            val a = Math.toRadians(angleOf(value).toDouble())
            val len = r - band
            drawLine(Gc.Amber, center, Offset(center.x + len * cos(a).toFloat(), center.y + len * sin(a).toFloat()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        drawCircle(Gc.Amber, 6.dp.toPx(), center)
        drawCircle(Color.Black, 2.5.dp.toPx(), center)
    }
}

@Composable
private fun ChartPanel(state: SpeedUiState) {
    val (results, _) = shown(state)
    val series: Map<Direction, List<Double>> =
        if (state.running || state.live.isNotEmpty()) state.live
        else results.associate { it.direction to it.intervals }
    val duration = if (state.running || state.live.isNotEmpty()) state.settings.durationSec
    else (state.last ?: state.history.firstOrNull())?.durationSec ?: state.settings.durationSec
    val max = SpeedMath.scaleMax(series.values.flatten().maxOrNull()?.times(1.1))
    val now = state.liveMbps?.let { "${SpeedMath.fmt(it)} Mbps" }
    Panel(Modifier.testTag(TAG_SPEED_CHART), title = "1 秒ごとの Mbps", right = now) {
        SpeedChart(series, duration, max, Modifier.fillMaxWidth().height(160.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Direction.entries.forEach { d -> Text("━ ${d.arrow} ${d.label}", color = if (series.containsKey(d)) dirColor(d) else Gc.Faint, fontSize = 11.sp) }
        }
    }
}

/** 横軸 0〜duration 秒。向きごとに重ねて描く。 */
@Composable
fun SpeedChart(series: Map<Direction, List<Double>>, durationSec: Int, yMax: Double, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val left = 40.dp.toPx()
        val bottom = 16.dp.toPx()
        val w = size.width - left
        val h = size.height - bottom
        fun x(sec: Double) = left + w * (sec / durationSec).toFloat().coerceIn(0f, 1f)
        fun y(v: Double) = h * (1 - (v.coerceIn(0.0, yMax) / yMax).toFloat())
        val label = TextStyle(color = Gc.Dim, fontSize = 9.sp, fontFamily = Mono)
        for (i in 0..4) {
            val v = yMax * i / 4
            drawLine(Gc.Border, Offset(left, y(v)), Offset(size.width, y(v)), 1f)
            val t = measurer.measure(v.toInt().toString(), label)
            drawText(t, topLeft = Offset(left - t.size.width - 4.dp.toPx(), (y(v) - t.size.height / 2f).coerceIn(0f, h - t.size.height)))
        }
        val tickStep = when { durationSec <= 5 -> 1; durationSec <= 10 -> 2; else -> 5 }
        for (s in 0..durationSec step tickStep) {
            val xx = x(s.toDouble())
            drawLine(Gc.Border, Offset(xx, 0f), Offset(xx, h), 1f)
            val t = measurer.measure("${s}s", label)
            drawText(t, topLeft = Offset((xx - t.size.width / 2f).coerceIn(left, size.width - t.size.width), h + 2.dp.toPx()))
        }
        for ((d, vals) in series) {
            if (vals.isEmpty()) continue
            val c = dirColor(d)
            val path = Path()
            vals.forEachIndexed { i, v ->
                val p = Offset(x(i + 1.0), y(v))
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, c, style = Stroke(2.dp.toPx()))
            vals.forEachIndexed { i, v -> drawCircle(c, 2.dp.toPx(), Offset(x(i + 1.0), y(v))) }
            drawCircle(c, 3.5.dp.toPx(), Offset(x(vals.size.toDouble()), y(vals.last())))
        }
    }
}

@Composable
private fun ResultPanel(state: SpeedUiState) {
    val (results, radio) = shown(state)
    val rec = if (state.running || state.results.isNotEmpty()) null else state.last ?: state.history.firstOrNull()
    val right = rec?.let { "前回: ${it.placeLabel} ${fmtTime(it.timeMs)}" }
    Panel(Modifier.testTag(TAG_SPEED_RESULT), title = "結果", right = right, help = listOf(Term.IPERF)) {
        if (results.isEmpty()) {
            Text(if (state.running) "測定が終わると、ここに平均・最大・最小が出ます。" else "まだ測定していません。サーバーの IP を入れて「測定開始」を押してください。", color = Gc.Dim, fontSize = 12.sp)
        }
        results.forEach { r -> DirResultBlock(r) }
        if (radio != null) {
            Spacer(Modifier.height(4.dp))
            Text("測定中の電波", color = Gc.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            RadioRows(radio)
        }
    }
}

@Composable
private fun DirResultBlock(r: DirResult) {
    val c = dirColor(r.direction)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Gc.Bg).border(1.dp, Gc.Border, RoundedCornerShape(4.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${r.direction.arrow} ${r.direction.label}", color = c, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(SpeedMath.fmt(r.avgMbps) ?: "---", color = c, fontSize = 26.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
            Text(" Mbps", color = Gc.Dim, fontSize = 12.sp, fontFamily = Mono)
        }
        Row(Modifier.fillMaxWidth()) {
            Stat("最大", SpeedMath.fmt(r.maxMbps), Modifier.weight(1f))
            Stat("最小", SpeedMath.fmt(r.minMbps), Modifier.weight(1f))
            Stat("再送", r.retransmits?.toString(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            Stat(if (r.direction == Direction.DOWN) "Rx リンク" else "Tx リンク", r.linkMbps?.toString(), Modifier.weight(1f))
            Stat("効率", r.efficiencyPct?.let { "%.0f%%".format(it) }, Modifier.weight(2f), effColor(r.efficiencyPct))
        }
        r.efficiencyPct?.let { pct ->
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Gc.Faint)) {
                Box(Modifier.fillMaxWidth((pct / 100).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(effColor(pct)))
            }
        }
    }
}

private fun effColor(pct: Double?): Color = when {
    pct == null -> Gc.Faint
    pct >= 60 -> Gc.Green
    pct >= 40 -> Gc.Lime
    pct >= 25 -> Gc.Amber
    else -> Gc.Red
}

@Composable
private fun Stat(label: String, value: String?, modifier: Modifier = Modifier, color: Color = Gc.Text) {
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(label + " ", color = Gc.Dim, fontSize = 11.sp)
        Text(value ?: "---", color = if (value == null) Gc.Faint else color, fontSize = 13.sp, fontFamily = Mono)
    }
}

@Composable
private fun RadioRows(r: RadioSnapshot) {
    InfoRow("SSID", r.ssid)
    InfoRow("RSSI", r.rssi?.let { "$it dBm" }, rssiColor(r.rssi))
    InfoRow("チャネル", r.channel?.let { "ch $it / ${WifiMath.widthLabel(r.widthCode)} (${r.band?.label ?: "?"})" })
    InfoRow("規格", r.standard?.let { WifiMath.standardLabel(it, r.band) })
    InfoRow("リンク速度", if (r.txMbps == null && r.rxMbps == null) null else "Tx ${r.txMbps ?: "-"} / Rx ${r.rxMbps ?: "-"} Mbps")
}

private fun fmtTime(ms: Long): String = SimpleDateFormat("M/d HH:mm", Locale.JAPAN).format(Date(ms))

@Composable
private fun HistoryPanel(state: SpeedUiState, actions: SpeedActions) {
    Panel(Modifier.testTag(TAG_SPEED_HISTORY), title = "履歴（新しい順）", right = "${state.history.size} 件") {
        if (state.history.isEmpty()) Text("まだ履歴がありません。測定すると自動で保存されます。", color = Gc.Dim, fontSize = 12.sp)
        else Text("☐ をタップして 2 件以上選ぶと比較できます。", color = Gc.Faint, fontSize = 11.sp)
        state.history.forEach { rec ->
            val on = rec.id in state.selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (on) Gc.PanelHi else Gc.Bg)
                    .border(1.dp, if (on) Gc.Cyan else Gc.Border, RoundedCornerShape(4.dp))
                    .clickable { actions.onToggleSelect(rec.id) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (on) "☑" else "☐", color = if (on) Gc.Cyan else Gc.Dim, fontSize = 18.sp)
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.placeLabel, color = Gc.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Text("  ${fmtTime(rec.timeMs)}", color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rec.results.forEach { r ->
                            Text("${r.direction.arrow} ${SpeedMath.fmt(r.avgMbps)} Mbps", color = dirColor(r.direction), fontSize = 13.sp, fontFamily = Mono, fontWeight = FontWeight.Bold)
                        }
                    }
                    val eff = rec.results.mapNotNull { r -> r.efficiencyPct?.let { "${r.direction.arrow}%.0f%%".format(it) } }.joinToString(" ")
                    Text(
                        listOfNotNull(
                            rec.radio?.rssi?.let { "$it dBm" },
                            rec.radio?.channel?.let { "ch $it" },
                            eff.takeIf { it.isNotEmpty() }?.let { "効率 $it" },
                            "${rec.durationSec}秒×${rec.streams}",
                        ).joinToString(" · "),
                        color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Badge("削除", color = Gc.Red, onClick = { actions.onDelete(rec.id) }, modifier = Modifier.testTag("delete-${rec.id}"))
            }
        }
    }
}

@Composable
private fun ComparePanel(state: SpeedUiState, actions: SpeedActions) {
    val picked = state.history.filter { it.id in state.selected }.sortedBy { it.timeMs }
    Panel(Modifier.testTag(TAG_SPEED_COMPARE), title = "比較", right = if (picked.isNotEmpty()) "${picked.size} 件" else null) {
        if (picked.size < 2) {
            Text("履歴から 2 件以上選ぶと、場所ごとの速度を横並びで比べます。", color = Gc.Dim, fontSize = 12.sp)
            return@Panel
        }
        val max = SpeedMath.scaleMax(picked.flatMap { it.results }.maxOfOrNull { it.avgMbps })
        picked.forEach { rec ->
            Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(rec.placeLabel, color = Gc.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(rec.radio?.rssi?.let { "$it dBm" }, rec.radio?.channel?.let { "ch $it" }).joinToString(" · "),
                        color = rssiColor(rec.radio?.rssi), fontSize = 11.sp, fontFamily = Mono,
                    )
                }
                Direction.entries.forEach { d ->
                    val r = rec.result(d)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.arrow, color = dirColor(d), fontSize = 12.sp, modifier = Modifier.width(14.dp))
                        Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(2.dp)).background(Gc.Bg)) {
                            if (r != null) Box(Modifier.fillMaxWidth((r.avgMbps / max).toFloat().coerceIn(0.01f, 1f)).fillMaxHeight().background(dirColor(d)))
                        }
                        Text(
                            (r?.let { SpeedMath.fmt(it.avgMbps) } ?: "---") + (r?.efficiencyPct?.let { " (%.0f%%)".format(it) } ?: ""),
                            color = if (r == null) Gc.Faint else Gc.Text, fontSize = 11.sp, fontFamily = Mono,
                            modifier = Modifier.width(96.dp).padding(start = 6.dp),
                        )
                    }
                }
            }
        }
        Text("バーの単位は Mbps（上限 ${max.toInt()}）。( ) は効率。", color = Gc.Faint, fontSize = 10.sp)
        ActionButton("選択を解除", actions.onClearSelection)
    }
}

@Composable
private fun GuidePanel(state: SpeedUiState) {
    Panel(Modifier.testTag(TAG_SPEED_GUIDE), title = "iperf3 サーバーの立て方") {
        state.guide?.let { g ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Gc.Red.copy(alpha = 0.12f)).border(1.dp, Gc.Red, RoundedCornerShape(4.dp)).padding(8.dp),
            ) {
                Text("サーバーに接続できませんでした", color = Gc.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(g.kind.label, color = Gc.Text, fontSize = 12.sp)
                Text("${g.target}  ${g.detail.substringAfterLast(": ")}", color = Gc.Dim, fontSize = 11.sp, fontFamily = Mono)
            }
        }
        Step("0", "サーバーはルーターに有線でつなぐ", "PC か NAS を LAN ケーブルでルーターにつなぎます。相手も Wi-Fi だと Wi-Fi 区間を 2 回測ることになり、スマホ〜ルーター間の実力が分かりません。")
        Step("1", "Windows PC の場合", null)
        Code("1) iperf3 の Windows 版（iperf3.exe）を入手して好きなフォルダに展開\n   例: github.com/ar51an/iperf3-win-builds の Releases")
        Code("2) そのフォルダで PowerShell を開いて実行\n   .\\iperf3.exe -s")
        Code("3) ファイアウォールの許可（初回の警告で「プライベート ネットワーク」を許可）\n   出なければ管理者 PowerShell で:\n   New-NetFirewallRule -DisplayName iperf3 -Direction Inbound -Protocol TCP -LocalPort 5201 -Action Allow -Profile Private")
        Code("4) IP を調べる: ipconfig →「イーサネット」の IPv4 アドレス")
        Step("2", "NAS の場合", null)
        Code("Docker（Synology の Container Manager なども同じイメージ）\n   docker run -d --name iperf3 --restart unless-stopped -p 5201:5201 networkstatic/iperf3 -s")
        Code("パッケージで入れる場合（Debian 系）\n   sudo apt install iperf3\n   iperf3 -s -D")
        Step("3", "アプリで測る", "「測定」に戻って、サーバーの IP（例: 192.168.10.20）とポート 5201 を入れて「測定開始」。LAN 内のアドレス（192.168.x.x / 10.x.x.x / 172.16〜31.x.x / .local）だけ指定できます。")
    }
}

@Composable
private fun Step(no: String, title: String, body: String?) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
        Text(no, color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = Mono,
            modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(Gc.Cyan).padding(horizontal = 6.dp, vertical = 1.dp))
        Column(Modifier.padding(start = 8.dp)) {
            Text(title, color = Gc.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (body != null) Text(body, color = Gc.Dim, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Code(text: String) {
    Text(
        text, color = Gc.Lime, fontSize = 11.sp, fontFamily = Mono,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Gc.Bg).border(1.dp, Gc.Border, RoundedCornerShape(4.dp)).padding(8.dp),
    )
}

@Composable
private fun LicensePanel() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val text = remember(open) {
        if (!open) "" else try { context.assets.open("licenses/iperf3.txt").bufferedReader().use { it.readText() } } catch (_: Exception) { "（ライセンス文を読めませんでした）" }
    }
    Panel(title = "同梱ソフトウェア", right = "iperf 3.22.1") {
        Text(
            "このアプリは iperf3（ESnet / Lawrence Berkeley National Laboratory）を arm64 向けにビルドして同梱しています。BSD 系ライセンスで、cJSON などのコードを含みます。",
            color = Gc.Dim, fontSize = 12.sp,
        )
        ActionButton(if (open) "ライセンス全文を閉じる" else "ライセンス全文を表示", { open = !open })
        if (open) Text(text, color = Gc.Dim, fontSize = 10.sp, fontFamily = Mono)
    }
}
