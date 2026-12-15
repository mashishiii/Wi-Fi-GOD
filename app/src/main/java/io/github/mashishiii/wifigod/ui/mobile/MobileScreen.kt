package io.github.mashishiii.wifigod.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.cell.CellMath
import io.github.mashishiii.wifigod.data.cell.CellPeak
import io.github.mashishiii.wifigod.data.cell.CellReading
import io.github.mashishiii.wifigod.data.cell.CellTech
import io.github.mashishiii.wifigod.data.cell.MobileSample
import io.github.mashishiii.wifigod.data.cell.MobileSnapshot
import io.github.mashishiii.wifigod.data.cell.PhonePermission
import io.github.mashishiii.wifigod.data.cell.Rat
import io.github.mashishiii.wifigod.data.glossary.Scales
import io.github.mashishiii.wifigod.data.glossary.Term
import io.github.mashishiii.wifigod.ui.theme.ActionButton
import io.github.mashishiii.wifigod.ui.theme.Badge
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.InfoRow
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.Segmented
import io.github.mashishiii.wifigod.ui.theme.levelColor
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val TAG_MOBILE_SIM = "mobile-sim"
const val TAG_MOBILE_METER = "mobile-meter"
const val TAG_MOBILE_SERVING = "mobile-serving"
const val TAG_MOBILE_GRAPH = "mobile-graph"
const val TAG_MOBILE_NEIGHBORS = "mobile-neighbors"
const val TAG_MOBILE_NOTE = "mobile-note"
const val TAG_MOBILE_PERMISSION = "mobile-permission"

fun rsrpColor(v: Int?): Color = if (v == null) Gc.Dim else levelColor(Scales.RSRP.level(v.toDouble()))
fun rsrqColor(v: Int?): Color = if (v == null) Gc.Dim else levelColor(Scales.RSRQ.level(v.toDouble()))
fun sinrColor(v: Int?): Color = if (v == null) Gc.Dim else levelColor(Scales.SINR.level(v.toDouble()))

private fun ratColor(r: Rat) = when (r) {
    Rat.NR_SA -> Gc.Magenta
    Rat.NR_NSA -> Gc.Cyan
    Rat.LTE -> Gc.Blue
    Rat.UNKNOWN -> Gc.Dim
}

@Composable
fun MobileScreen(state: MobileUiState, padding: PaddingValues, actions: MobileActions = MobileActions()) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val left: @Composable ColumnScope.() -> Unit = {
            if (state.phoneState != PhonePermission.GRANTED || !state.location || !state.telephony) PermissionPanel(state, actions)
            SimPanel(state, actions)
            MeterPanel(state.snapshot)
            ServingPanel(state.snapshot)
        }
        val right: @Composable ColumnScope.() -> Unit = {
            GraphPanel(state.history)
            NeighboursPanel(state.snapshot)
            NotePanel()
        }
        if (maxWidth >= 600.dp) {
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
}

@Composable
private fun PermissionPanel(state: MobileUiState, actions: MobileActions) {
    Panel(Modifier.testTag(TAG_MOBILE_PERMISSION), title = "権限・端末") {
        when {
            !state.telephony -> Text("この端末にはモバイル通信機能がありません。", color = Gc.Amber, fontSize = 13.sp)
            !state.location -> Text("セル情報の取得には位置情報（正確）の権限が必要です。", color = Gc.Amber, fontSize = 13.sp)
        }
        if (state.phoneState != PhonePermission.GRANTED) {
            Text("「電話」の権限（READ_PHONE_STATE）を許可すると、次のことができるようになります。", color = Gc.Text, fontSize = 13.sp)
            Text("・デュアル SIM の切り替え（SIM ごとのセル表示）\n・5G NSA の判定と、データ通信の方式の取得\n\n通話の発着信や電話番号を読むことはありません。許可しなくても、既定の SIM の LTE / 5G の値は表示します。", color = Gc.Dim, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("権限を許可する", actions.onRequestPermission)
                if (state.phoneState == PhonePermission.DENIED) ActionButton("アプリの設定を開く", actions.onOpenSettings)
            }
            if (state.phoneState == PhonePermission.DENIED) Text("拒否されました。もう一度出ない場合は「アプリの設定を開く」→ 権限 → 電話 から許可してください。", color = Gc.Faint, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SimPanel(state: MobileUiState, actions: MobileActions) {
    val snap = state.snapshot
    val c = snap.carrier
    Panel(Modifier.testTag(TAG_MOBILE_SIM), title = "回線", right = snap.networkPlmn?.let { it.take(3) + "-" + it.drop(3) }) {
        if (state.sims.size >= 2) {
            Segmented(
                state.sims.map { "SIM${it.slot + 1} ${it.name}".take(14) },
                state.sims.indexOfFirst { it.subId == state.selectedSubId }.coerceAtLeast(0),
                { actions.onSelectSim(state.sims[it].subId) },
            )
        } else if (state.sims.size == 1) {
            Text("SIM${state.sims[0].slot + 1}: ${state.sims[0].name}", color = Gc.Dim, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(snap.operatorName ?: c?.full ?: "---", color = Gc.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Badge(snap.rat.label, color = ratColor(snap.rat), lit = snap.rat != Rat.UNKNOWN)
        }
    }
}

@Composable
private fun MeterPanel(snap: MobileSnapshot) {
    val s = snap.serving
    val rsrp = s?.rsrp
    val level = rsrp?.let { Scales.RSRP.classify(it.toDouble()) }
    Panel(Modifier.testTag(TAG_MOBILE_METER), title = "RSRP メーター", right = snap.servingLabel, help = listOf(Term.RSRP)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.55f), contentAlignment = Alignment.BottomCenter) {
            RsrpMeter(rsrp, Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 4.dp)) {
                Text(rsrp?.toString() ?: "---", color = rsrpColor(rsrp), fontSize = 46.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
                Text("dBm" + (level?.let { "  [${it.level.label}]" } ?: ""), color = rsrpColor(rsrp), fontSize = 13.sp, fontFamily = Mono)
            }
        }
        if (snap.rat == Rat.NR_NSA) {
            val nr = snap.nrLeg
            Text(
                "5G 側: " + (nr?.let { "SS-RSRP ${it.rsrp ?: "---"} dBm / SS-SINR ${it.sinr ?: "---"} dB" } ?: "値なし（モデムが返していません）"),
                color = if (nr != null) Gc.Cyan else Gc.Faint, fontSize = 12.sp, fontFamily = Mono,
            )
        }
    }
}

/** -140〜-44 dBm の RSRP メーター。 */
@Composable
fun RsrpMeter(rsrp: Int?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val start = 150f
        val sweep = 240f
        val lo = CellMath.RSRP_MIN.toFloat()
        val hi = CellMath.RSRP_MAX.toFloat()
        fun angleOf(v: Float) = start + (v.coerceIn(lo, hi) - lo) / (hi - lo) * sweep
        val r = min(size.width / 2f, size.height / 1.5f) * 0.92f
        val center = Offset(size.width / 2f, r + 8.dp.toPx())
        val band = 10.dp.toPx()
        val tl = Offset(center.x - r, center.y - r)
        val arcSize = Size(r * 2, r * 2)
        val zones = listOf(-140f to -100f to Gc.Orange, -100f to -90f to Gc.Amber, -90f to -80f to Gc.Lime, -80f to -44f to Gc.Green)
        for ((span, color) in zones) {
            val a0 = angleOf(span.first)
            drawArc(color.copy(alpha = 0.85f), a0, angleOf(span.second) - a0, false, tl, arcSize, style = Stroke(band))
        }
        for (v in -140..-50 step 5) {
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
            if (v % 20 == 0) {
                val lr = inner - 13.dp.toPx()
                val layout = measurer.measure(v.toString(), TextStyle(color = Gc.Dim, fontSize = 10.sp, fontFamily = Mono))
                drawText(layout, topLeft = Offset(center.x + lr * cos(a).toFloat() - layout.size.width / 2f, center.y + lr * sin(a).toFloat() - layout.size.height / 2f))
            }
        }
        if (rsrp != null) {
            val a = Math.toRadians(angleOf(rsrp.toFloat()).toDouble())
            val len = r - band
            drawLine(Gc.Amber, center, Offset(center.x + len * cos(a).toFloat(), center.y + len * sin(a).toFloat()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        drawCircle(Gc.Amber, 6.dp.toPx(), center)
        drawCircle(Color.Black, 2.5.dp.toPx(), center)
    }
}

private fun fmtMhz(v: Double?) = v?.let { if (it >= 10000) "%.2f GHz".format(it / 1000) else "%.1f MHz".format(it) }

@Composable
private fun ServingPanel(snap: MobileSnapshot) {
    val s = snap.serving
    Panel(Modifier.testTag(TAG_MOBILE_SERVING), title = "在圏セル", right = s?.tech?.label) {
        if (s == null) Text("在圏セルの情報がありません（圏外・機内モード・モデムが未報告）。", color = Gc.Amber, fontSize = 12.sp)
        InfoRow("方式", snap.rat.label.takeIf { snap.rat != Rat.UNKNOWN }, ratColor(snap.rat), help = Term.NSA_SA)
        InfoRow("バンド", snap.servingLabel, Gc.Cyan, help = Term.ARFCN)
        InfoRow("RSRP", s?.rsrp?.let { "$it dBm" }, rsrpColor(s?.rsrp), help = Term.RSRP)
        InfoRow("RSRQ", s?.rsrq?.let { "$it dB" }, rsrqColor(s?.rsrq), help = Term.RSRQ)
        InfoRow("SINR", s?.sinr?.let { "$it dB" }, sinrColor(s?.sinr), help = Term.SINR)
        InfoRow("PCI", s?.pci?.toString(), help = Term.PCI)
        InfoRow(if (s?.tech == CellTech.NR) "NCI" else "CI", s?.cellId?.toString())
        InfoRow("TAC", s?.tac?.toString())
        InfoRow(if (s?.tech == CellTech.NR) "NR-ARFCN" else "EARFCN", s?.arfcn?.toString(), help = Term.ARFCN)
        InfoRow("下り周波数", fmtMhz(s?.band?.dlMhz))
        InfoRow("帯域幅", s?.bandwidthKhz?.let { "${it / 1000} MHz" })
        val peak = s?.let { CellPeak.estimate(it.tech, it.bandwidthKhz) }
        if (peak != null) InfoRow("理論ピーク目安", peak, Gc.Cyan)
        InfoRow("PLMN", s?.plmn ?: snap.networkPlmn?.let { it.take(3) + "-" + it.drop(3) })
    }
}

@Composable
private fun GraphPanel(history: List<MobileSample>) {
    val ho = CellMath.handovers(history)
    val last = history.lastOrNull()
    Panel(Modifier.testTag(TAG_MOBILE_GRAPH), title = "RSRP / SINR（120 秒）", right = if (ho.isNotEmpty()) "ハンドオーバー ${ho.size} 回" else null, help = listOf(Term.RSRP, Term.SINR)) {
        MobileChart(history, ho, Modifier.fillMaxWidth().height(170.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("━ RSRP ${last?.rsrp ?: "-"} dBm（左軸）", color = Gc.Green, fontSize = 11.sp)
            Text("━ SINR ${last?.sinr ?: "-"} dB（右軸）", color = Gc.Magenta, fontSize = 11.sp)
        }
        Text("┊ は在圏 PCI が変わった時刻（ハンドオーバー）", color = Gc.Amber, fontSize = 10.sp)
    }
}

/** 左軸 RSRP（-140〜-44）、右軸 SINR（-20〜40）、ハンドオーバーに縦線。 */
@Composable
fun MobileChart(history: List<MobileSample>, handovers: List<Int>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val left = 34.dp.toPx()
        val right = 28.dp.toPx()
        val bottom = 16.dp.toPx()
        val w = size.width - left - right
        val h = size.height - bottom
        val n = MobileViewModel.HISTORY
        fun x(i: Int) = left + w * (n - history.size + i) / (n - 1).toFloat()
        fun yR(v: Float) = h * (1 - (v.coerceIn(-140f, -44f) + 140f) / 96f)
        fun yS(v: Float) = h * (1 - (v.coerceIn(-20f, 40f) + 20f) / 60f)
        val label = TextStyle(color = Gc.Dim, fontSize = 9.sp, fontFamily = Mono)
        for (k in 0..4) {
            val yy = h * k / 4f
            drawLine(Gc.Border, Offset(left, yy), Offset(left + w, yy), 1f)
            val rv = (-44 - 24 * k).toString()
            val sv = (40 - 15 * k).toString()
            val t1 = measurer.measure(rv, label)
            drawText(t1, topLeft = Offset(left - t1.size.width - 3.dp.toPx(), (yy - t1.size.height / 2f).coerceIn(0f, h - t1.size.height)))
            val t2 = measurer.measure(sv, label.copy(color = Gc.Magenta))
            drawText(t2, topLeft = Offset(left + w + 3.dp.toPx(), (yy - t2.size.height / 2f).coerceIn(0f, h - t2.size.height)))
        }
        for ((sec, frac) in listOf(120 to 0f, 60 to 0.5f, 0 to 1f)) {
            val t = measurer.measure(if (sec == 0) "今" else "-${sec}s", label)
            drawText(t, topLeft = Offset((left + w * frac - t.size.width / 2f).coerceIn(left, left + w - t.size.width), h + 2.dp.toPx()))
        }
        // ラベルが重なるときは 2 段目へずらし、それでも重なるなら省く
        val rowEnd = floatArrayOf(-1f, -1f)
        for (i in handovers) {
            val xx = x(i)
            drawLine(Gc.Amber, Offset(xx, 0f), Offset(xx, h), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            history[i].pci?.let { p ->
                val t = measurer.measure("PCI $p", label.copy(color = Gc.Amber))
                val lx = (xx + 2.dp.toPx()).coerceAtMost(left + w - t.size.width)
                val row = (0..1).firstOrNull { lx > rowEnd[it] + 2f }
                if (row != null) {
                    drawText(t, topLeft = Offset(lx, row * t.size.height.toFloat()))
                    rowEnd[row] = lx + t.size.width
                }
            }
        }
        fun line(values: List<Int?>, y: (Float) -> Float, color: Color) {
            val path = Path()
            var pen = false
            values.forEachIndexed { i, v ->
                if (v == null) { pen = false; return@forEachIndexed }
                val p = Offset(x(i), y(v.toFloat()))
                if (pen) path.lineTo(p.x, p.y) else path.moveTo(p.x, p.y)
                pen = true
            }
            drawPath(path, color, style = Stroke(2.dp.toPx()))
        }
        line(history.map { it.rsrp }, ::yR, Gc.Green)
        line(history.map { it.sinr }, ::yS, Gc.Magenta)
    }
}

@Composable
private fun NeighboursPanel(snap: MobileSnapshot) {
    val list = snap.neighbours
    Panel(Modifier.testTag(TAG_MOBILE_NEIGHBORS), title = "周辺セル", right = "${list.size} 件", help = listOf(Term.PCI)) {
        if (list.isEmpty()) Text("周辺セルの報告がありません（モデムによっては在圏セルだけ返します）。", color = Gc.Dim, fontSize = 12.sp)
        else Row(Modifier.fillMaxWidth()) {
            for ((t, wgt) in listOf("方式" to 0.18f, "PCI" to 0.18f, "バンド" to 0.38f, "RSRP" to 0.26f)) Text(t, color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(wgt))
        }
        list.take(12).forEach { c -> NeighbourRow(c, snap.labelOf(c)) }
        if (list.size > 12) Text("ほか ${list.size - 12} 件", color = Gc.Faint, fontSize = 11.sp)
    }
}

@Composable
private fun NeighbourRow(c: CellReading, label: String?) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(Gc.Bg).border(1.dp, Gc.Border, RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (c.tech == CellTech.NR) "5G" else "LTE", color = if (c.tech == CellTech.NR) Gc.Magenta else Gc.Blue, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(0.18f))
        Text(c.pci?.toString() ?: "---", color = Gc.Text, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(0.18f))
        Text(label ?: "---", color = Gc.Cyan, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
        Text(c.rsrp?.let { "$it dBm" } ?: "---", color = rsrpColor(c.rsrp), fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(0.26f))
    }
}

@Composable
private fun NotePanel() {
    Panel(Modifier.testTag(TAG_MOBILE_NOTE), title = "知っておきたいこと", help = listOf(Term.CA)) {
        Text(
            "・キャリアアグリゲーション（CA）で束ねているバンドの全部と、基地局の位置は、普通のアプリには取れません。出ているのは在圏セル（代表の 1 つ）です。\n" +
                "・更新間隔はモデム次第です（1 秒ごとに要求していますが、数秒〜十数秒止まることがあります）。\n" +
                "・5G NSA では 4G のアンカーセルが在圏セルとして表示され、5G 側は信号の値だけが届きます。",
            color = Gc.Dim, fontSize = 12.sp,
        )
    }
}
