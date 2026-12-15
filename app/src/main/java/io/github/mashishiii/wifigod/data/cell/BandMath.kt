package io.github.mashishiii.wifigod.data.cell

import kotlin.math.round

/** 無線方式（セル 1 つの技術）。 */
enum class CellTech(val label: String) { LTE("LTE"), NR("NR") }

/** バンドと下り中心周波数。 */
data class BandInfo(val tech: CellTech, val band: Int, val dlMhz: Double?) {
    val name: String get() = if (tech == CellTech.LTE) "B$band" else "n$band"
}

/** EARFCN / NR-ARFCN → バンド・周波数（3GPP TS 36.101 表 5.7.3-1、TS 38.104 5.4.2）。 */
object BandMath {
    /** LTE 下り: バンド, F_DL_low (MHz), N_Offs-DL, EARFCN の範囲。 */
    private data class LteRow(val band: Int, val fLow: Double, val nOffs: Int, val range: IntRange)

    private val LTE = listOf(
        LteRow(1, 2110.0, 0, 0..599),
        LteRow(2, 1930.0, 600, 600..1199),
        LteRow(3, 1805.0, 1200, 1200..1949),
        LteRow(4, 2110.0, 1950, 1950..2399),
        LteRow(5, 869.0, 2400, 2400..2649),
        LteRow(7, 2620.0, 2750, 2750..3449),
        LteRow(8, 925.0, 3450, 3450..3799),
        LteRow(11, 1475.9, 4750, 4750..4949),
        LteRow(12, 729.0, 5010, 5010..5179),
        LteRow(13, 746.0, 5180, 5180..5279),
        LteRow(17, 734.0, 5730, 5730..5849),
        LteRow(18, 860.0, 5850, 5850..5999),
        LteRow(19, 875.0, 6000, 6000..6149),
        LteRow(20, 791.0, 6150, 6150..6449),
        LteRow(21, 1495.9, 6450, 6450..6599),
        LteRow(25, 1930.0, 8040, 8040..8689),
        LteRow(26, 859.0, 8690, 8690..9039),
        LteRow(28, 758.0, 9210, 9210..9659),
        LteRow(38, 2570.0, 37750, 37750..38249),
        LteRow(39, 1880.0, 38250, 38250..38649),
        LteRow(40, 2300.0, 38650, 38650..39649),
        LteRow(41, 2496.0, 39650, 39650..41589),
        LteRow(42, 3400.0, 41590, 41590..43589),
        LteRow(43, 3600.0, 43590, 43590..45589),
        LteRow(66, 2110.0, 66436, 66436..67335),
        LteRow(71, 617.0, 68586, 68586..68935),
    )

    /** NR の下り周波数範囲（MHz）。重なるものは先に書いた方を優先（n78 → n77）。 */
    private data class NrRow(val band: Int, val lo: Double, val hi: Double)

    private val NR = listOf(
        NrRow(1, 2110.0, 2170.0), NrRow(3, 1805.0, 1880.0), NrRow(5, 869.0, 894.0), NrRow(7, 2620.0, 2690.0),
        NrRow(8, 925.0, 960.0), NrRow(20, 791.0, 821.0), NrRow(28, 758.0, 803.0), NrRow(71, 617.0, 652.0),
        NrRow(41, 2496.0, 2690.0), NrRow(78, 3300.0, 3800.0), NrRow(77, 3300.0, 4200.0), NrRow(79, 4400.0, 5000.0),
        NrRow(257, 26500.0, 29500.0), NrRow(261, 27500.0, 28350.0), NrRow(258, 24250.0, 27500.0), NrRow(260, 37000.0, 40000.0),
    )

    private fun r2(v: Double) = round(v * 100) / 100

    /** EARFCN → 下り周波数（MHz）。範囲外は null。 */
    fun lteDlMhz(earfcn: Int): Double? = LTE.firstOrNull { earfcn in it.range }?.let { r2(it.fLow + 0.1 * (earfcn - it.nOffs)) }

    fun lteBand(earfcn: Int): Int? = LTE.firstOrNull { earfcn in it.range }?.band

    /** NR-ARFCN → 周波数（MHz）。グローバル周波数ラスター。 */
    fun nrMhz(arfcn: Int): Double? = when (arfcn) {
        in 0..599_999 -> r2(0.005 * arfcn)
        in 600_000..2_016_666 -> r2(3000.0 + 0.015 * (arfcn - 600_000))
        in 2_016_667..3_279_165 -> r2(24250.08 + 0.06 * (arfcn - 2_016_667))
        else -> null
    }

    fun nrBandOf(mhz: Double): Int? = NR.firstOrNull { mhz >= it.lo && mhz <= it.hi }?.band

    /**
     * セルのバンド。modemBands（CellIdentity.getBands()）があればそれを優先し、
     * 無ければ ARFCN から計算する。
     */
    fun bandOf(tech: CellTech, arfcn: Int?, modemBands: List<Int> = emptyList()): BandInfo? {
        val mhz = arfcn?.let { if (tech == CellTech.LTE) lteDlMhz(it) else nrMhz(it) }
        val band = modemBands.firstOrNull { it > 0 }
            ?: arfcn?.let { if (tech == CellTech.LTE) lteBand(it) else mhz?.let(::nrBandOf) }
            ?: return null
        return BandInfo(tech, band, mhz)
    }
}
