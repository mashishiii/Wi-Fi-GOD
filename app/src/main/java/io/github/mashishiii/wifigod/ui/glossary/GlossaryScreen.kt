package io.github.mashishiii.wifigod.ui.glossary

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.first
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashishiii.wifigod.data.PhyRate
import io.github.mashishiii.wifigod.data.WifiGen
import io.github.mashishiii.wifigod.data.glossary.Entry
import io.github.mashishiii.wifigod.data.glossary.Glossary
import io.github.mashishiii.wifigod.data.glossary.Scale
import io.github.mashishiii.wifigod.data.glossary.Term
import io.github.mashishiii.wifigod.ui.theme.Badge
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.Mono
import io.github.mashishiii.wifigod.ui.theme.Panel
import io.github.mashishiii.wifigod.ui.theme.Segmented
import io.github.mashishiii.wifigod.ui.theme.levelColor

const val TAG_GLOSSARY_INDEX = "glossary-index"
const val TAG_PHY = "glossary-phy"
const val TAG_CELL_PEAK = "glossary-cell-peak"
fun glossaryTag(t: Term) = "glossary-" + t.name

/** ？ から飛んできた先。nonce は同じ項目をもう一度押したときも反応させるため。 */
data class GlossaryTarget(val term: Term, val nonce: Int = 0)

private val WIFI_TERMS = listOf(Term.RSSI, Term.SNR, Term.CHANNEL, Term.QBSS, Term.KVR, Term.RTT, Term.LATENCY, Term.LINK_SPEED, Term.IPERF, Term.PHY_RATE)
private val CELL_TERMS = listOf(Term.RSRP, Term.RSRQ, Term.SINR, Term.PCI, Term.ARFCN, Term.NSA_SA, Term.CA)

@Composable
fun GlossaryScreen(target: GlossaryTarget?, padding: PaddingValues, phyInit: Triple<WifiGen, Int, Int> = Triple(WifiGen.WIFI6, 80, 2)) {
    val leftScroll = rememberScrollState()
    val rightScroll = rememberScrollState()
    val pos = remember { mutableStateMapOf<Term, Int>() }
    var jump by remember { mutableStateOf(target) }
    LaunchedEffect(target) { if (target != null) jump = target }
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
        val wide = maxWidth >= 600.dp
        // ？ や目次から来たら、その項目までスクロールする
        LaunchedEffect(jump, wide) {
            val t = jump?.term ?: return@LaunchedEffect
            // 項目の位置が測られるまで待ってからスクロール（delay ではなくフレーム単位で待つ）
            val y = androidx.compose.runtime.snapshotFlow { pos[t] }.first { it != null } ?: return@LaunchedEffect
            androidx.compose.runtime.withFrameNanos { }
            val sc = if (wide && t in CELL_TERMS) rightScroll else leftScroll
            sc.animateScrollTo(pos[t] ?: y)
        }
        var nonce by remember { mutableIntStateOf(1000) }
        val onIndex: (Term) -> Unit = { jump = GlossaryTarget(it, nonce++) }
        val highlight = jump?.term
        val entry: @Composable (Term) -> Unit = { t ->
            EntryCard(Glossary.entry(t), t == highlight, Modifier.onGloballyPositioned { pos[t] = it.positionInParent().y.toInt() }, phyInit)
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).verticalScroll(leftScroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IndexPanel(onIndex)
                    Section("Wi-Fi")
                    WIFI_TERMS.forEach { entry(it) }
                }
                Column(Modifier.weight(1f).verticalScroll(rightScroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Section("モバイル（4G / 5G）")
                    CELL_TERMS.forEach { entry(it) }
                    CellPeakPanel()
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(leftScroll).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IndexPanel(onIndex)
                Section("Wi-Fi")
                WIFI_TERMS.forEach { entry(it) }
                Section("モバイル（4G / 5G）")
                CELL_TERMS.forEach { entry(it) }
                CellPeakPanel()
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, color = Gc.Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndexPanel(onIndex: (Term) -> Unit) {
    Panel(Modifier.testTag(TAG_GLOSSARY_INDEX), title = "用語の目次", right = "${Term.entries.size} 項目") {
        Text("数値の横の ？ をタップすると、ここの説明に飛びます。色は「緑 = 良い → 赤 = 悪い」です。", color = Gc.Dim, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Term.entries.forEach { t -> Badge(t.short, color = if (t in CELL_TERMS) Gc.Magenta else Gc.Cyan, onClick = { onIndex(t) }) }
        }
    }
}

@Composable
private fun EntryCard(e: Entry, highlight: Boolean, modifier: Modifier, phyInit: Triple<WifiGen, Int, Int>) {
    Column(
        modifier
            .fillMaxWidth()
            .testTag(glossaryTag(e.term))
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlight) Gc.PanelHi else Gc.Panel)
            .border(if (highlight) 2.dp else 1.dp, if (highlight) Gc.Amber else Gc.Border, RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(e.title, color = Gc.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(e.body, color = Gc.Text, fontSize = 13.sp)
        e.scales.forEach { ScaleTable(it) }
        if (e.term == Term.PHY_RATE) PhyCalculator(phyInit)
    }
}

@Composable
private fun ScaleTable(s: Scale) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Gc.Bg).border(1.dp, Gc.Border, RoundedCornerShape(4.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text("${s.title}（${s.unit}）", color = Gc.Dim, fontSize = 11.sp)
        s.bands.forEach { b ->
            val c = levelColor(b.level)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c))
                Text(b.range, color = c, fontSize = 13.sp, fontFamily = Mono, fontWeight = FontWeight.Bold, modifier = Modifier.width(104.dp).padding(start = 8.dp))
                Text(b.verdict, color = Gc.Text, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PhyCalculator(init: Triple<WifiGen, Int, Int>) {
    var gen by remember { mutableStateOf(init.first) }
    var width by remember { mutableIntStateOf(init.second) }
    var nss by remember { mutableIntStateOf(init.third) }
    val rate = PhyRate.wifiMbps(gen, width, nss)
    Column(
        Modifier.fillMaxWidth().testTag(TAG_PHY).clip(RoundedCornerShape(4.dp)).background(Gc.Bg).border(1.dp, Gc.Border, RoundedCornerShape(4.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("理論速度の計算（最大 MCS・ショート GI）", color = Gc.Dim, fontSize = 11.sp)
        Segmented(WifiGen.entries.map { it.label.removePrefix("Wi-Fi ") }, gen.ordinal, { gen = WifiGen.entries[it] })
        Segmented(PhyRate.WIDTHS.map { "$it" }, PhyRate.WIDTHS.indexOf(width), { width = PhyRate.WIDTHS[it] })
        Segmented(PhyRate.STREAMS.map { "${it}SS" }, nss - 1, { nss = it + 1 })
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${gen.label} · ${width}MHz · ${nss}SS", color = Gc.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(PhyRate.fmt(rate), color = if (rate == null) Gc.Faint else Gc.Cyan, fontSize = 26.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
            if (rate != null) Text(" Mbps", color = Gc.Dim, fontSize = 12.sp, fontFamily = Mono)
        }
        Text("${gen.modulation}・シンボル ${gen.symbolUs} µs" + if (gen == WifiGen.WIFI5 && width == 20 && nss != 3) "（20MHz は MCS8 = 256QAM 3/4）" else "", color = Gc.Faint, fontSize = 10.sp)
        // 表: 帯域幅 × ストリーム数
        Row(Modifier.fillMaxWidth()) {
            Text("MHz", color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(0.8f))
            PhyRate.STREAMS.forEach { Text("${it}SS", color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(1f)) }
        }
        gen.widths.forEach { w ->
            Row(Modifier.fillMaxWidth()) {
                Text("$w", color = Gc.Dim, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(0.8f))
                PhyRate.STREAMS.forEach { n ->
                    val on = w == width && n == nss
                    Text(
                        PhyRate.fmt(PhyRate.wifiMbps(gen, w, n)),
                        color = if (on) Color.Black else Gc.Text, fontSize = 12.sp, fontFamily = Mono,
                        modifier = Modifier.weight(1f).background(if (on) Gc.Cyan else Color.Transparent).padding(horizontal = 2.dp),
                    )
                }
            }
        }
        Text("実際に出る速度は理論値の 5〜7 割が目安。スマホは 2 ストリームが多いです。", color = Gc.Faint, fontSize = 10.sp)
    }
}

@Composable
private fun CellPeakPanel() {
    Panel(Modifier.testTag(TAG_CELL_PEAK), title = "4G / 5G のピーク速度の目安（おおよそ）") {
        Text("LTE（下り・1 キャリアあたり）", color = Gc.Dim, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth()) {
            Text("帯域幅", color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("2×2 64QAM", color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("4×4 256QAM", color = Gc.Faint, fontSize = 11.sp, modifier = Modifier.weight(1f))
        }
        PhyRate.LTE_PEAK.forEach { (bw, v) ->
            Row(Modifier.fillMaxWidth()) {
                Text("$bw MHz", color = Gc.Dim, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(1f))
                Text("約 ${PhyRate.fmt(v.first)} Mbps", color = Gc.Text, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(1f))
                Text("約 ${PhyRate.fmt(v.second)} Mbps", color = Gc.Text, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(1f))
            }
        }
        Text("5G NR（下り・30kHz・256QAM・4 レイヤー）", color = Gc.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        PhyRate.NR_PRB_30K.keys.forEach { bw ->
            Row(Modifier.fillMaxWidth()) {
                Text("$bw MHz", color = Gc.Dim, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(1f))
                Text("約 ${PhyRate.fmt(PhyRate.nrPeakMbps(bw))} Mbps", color = Gc.Magenta, fontSize = 12.sp, fontFamily = Mono, modifier = Modifier.weight(2f))
            }
        }
        Text(
            "どれも 1 台が基地局を独占したときの理論上の上限です。TDD（n77/n78/n79 など）は下りの時間の割合（7〜8 割程度）がさらにかかります。CA でバンドを束ねると足し算で速くなります。",
            color = Gc.Faint, fontSize = 10.sp,
        )
    }
}

@Suppress("unused") private fun ScrollState.dummy() = Unit
