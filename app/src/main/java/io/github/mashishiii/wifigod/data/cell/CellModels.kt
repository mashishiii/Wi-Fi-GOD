package io.github.mashishiii.wifigod.data.cell

/** 画面に出す方式。 */
enum class Rat(val label: String) { LTE("LTE"), NR_NSA("5G NSA"), NR_SA("5G SA"), UNKNOWN("---") }

/** セル 1 つの読み取り値（範囲外・不明は null）。 */
data class CellReading(
    val tech: CellTech,
    val registered: Boolean,
    val rsrp: Int? = null,
    val rsrq: Int? = null,
    val sinr: Int? = null,
    val pci: Int? = null,
    val cellId: Long? = null,
    val tac: Int? = null,
    val arfcn: Int? = null,
    val modemBands: List<Int> = emptyList(),
    val bandwidthKhz: Int? = null,
    val mcc: String? = null,
    val mnc: String? = null,
    val operator: String? = null,
) {
    val band: BandInfo? get() = BandMath.bandOf(tech, arfcn, modemBands)
    val plmn: String? get() = if (mcc != null && mnc != null) "$mcc-$mnc" else null
}

/** SIM 1 枚。 */
data class SimInfo(val subId: Int, val slot: Int, val name: String, val plmn: String? = null) {
    val carrier: JpCarrier? get() = Carriers.ofPlmn(plmn?.replace("-", ""))
}

/** ある時点のモバイル回線の状態。 */
data class MobileSnapshot(
    val rat: Rat = Rat.UNKNOWN,
    val serving: CellReading? = null,
    /** NSA のときの 5G 側の信号（SignalStrength から）。 */
    val nrLeg: CellReading? = null,
    val neighbours: List<CellReading> = emptyList(),
    val operatorName: String? = null,
    /** "44011" 形式。 */
    val networkPlmn: String? = null,
    val timeMs: Long = 0,
) {
    val carrier: JpCarrier? get() = Carriers.ofPlmn(networkPlmn) ?: Carriers.of(serving?.mcc, serving?.mnc)
    val servingLabel: String? get() = Carriers.label(carrier, serving?.band)
    fun labelOf(c: CellReading): String? = Carriers.label(carrier, c.band)
}

/** グラフ用の 1 秒ごとの記録。 */
data class MobileSample(val timeMs: Long, val rsrp: Int?, val sinr: Int?, val pci: Int?)

enum class PhonePermission { GRANTED, NEEDED, DENIED }

object CellMath {
    const val UNAVAILABLE = Int.MAX_VALUE
    const val RSRP_MIN = -140
    const val RSRP_MAX = -44

    private fun Int.within(r: IntRange): Int? = takeIf { it != UNAVAILABLE && it in r }

    fun rsrp(v: Int): Int? = v.within(-156..-31)
    fun rsrq(v: Int): Int? = v.within(-43..20)
    fun sinr(v: Int): Int? = v.within(-23..40)
    fun pci(v: Int): Int? = v.within(0..1007)
    fun tac(v: Int): Int? = v.within(0..16_777_215)
    fun arfcn(v: Int): Int? = v.within(0..3_279_165)
    fun bandwidth(v: Int): Int? = v.within(1..400_000)
    fun cellId(v: Long): Long? = v.takeIf { it != Long.MAX_VALUE && it != UNAVAILABLE.toLong() && it >= 0 }

    /** TelephonyDisplayInfo の override 値（3 = NR_NSA、4 = NR_NSA_MMWAVE、5 = NR_ADVANCED）。 */
    private val NSA_OVERRIDES = setOf(3, 4, 5)

    /** NETWORK_TYPE_NR = 20 */
    const val NETWORK_TYPE_NR = 20

    /** 方式の判定。在圏 NR セル（または dataNetworkType が NR）なら SA、LTE で override が NR なら NSA。 */
    fun decideRat(serving: CellReading?, overrideType: Int?, networkType: Int?): Rat = when {
        serving?.tech == CellTech.NR || networkType == NETWORK_TYPE_NR -> Rat.NR_SA
        overrideType in NSA_OVERRIDES -> Rat.NR_NSA
        serving?.tech == CellTech.LTE -> Rat.LTE
        else -> Rat.UNKNOWN
    }

    /** 在圏 PCI が直前の値から変わったサンプルの位置（ハンドオーバー）。 */
    fun handovers(samples: List<MobileSample>): List<Int> {
        val out = mutableListOf<Int>()
        var last: Int? = null
        samples.forEachIndexed { i, s ->
            val p = s.pci ?: return@forEachIndexed
            if (last != null && p != last) out += i
            last = p
        }
        return out
    }

    /** 周辺セルを RSRP の強い順に。在圏セルは除く。 */
    fun neighboursSorted(all: List<CellReading>): List<CellReading> =
        all.filter { !it.registered }.sortedWith(compareByDescending<CellReading> { it.rsrp ?: Int.MIN_VALUE })
}
