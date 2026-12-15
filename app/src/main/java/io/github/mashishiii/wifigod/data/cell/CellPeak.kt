package io.github.mashishiii.wifigod.data.cell

import io.github.mashishiii.wifigod.data.PhyRate

/** 在圏セルの「理論ピーク目安」。 */
object CellPeak {
    /** NR で表に無い帯域幅は、100 MHz の値から按分する（5〜100 MHz）。 */
    private val NR_SCALABLE = 5..100

    /**
     * 目安の文字列。帯域幅が分からない・表に無いときは null（行を出さない）。
     * LTE は 2×2 64QAM 〜 4×4 256QAM、NR は 30kHz・256QAM・4 レイヤー。
     */
    fun estimate(tech: CellTech, bandwidthKhz: Int?): String? {
        val khz = bandwidthKhz ?: return null
        if (khz <= 0) return null
        return when (tech) {
            CellTech.LTE -> {
                if (khz % 1000 != 0) return null
                val v = PhyRate.LTE_PEAK[khz / 1000] ?: return null
                "約 " + PhyRate.fmt(v.first) + "〜" + PhyRate.fmt(v.second) + " Mbps（目安）"
            }
            CellTech.NR -> nrMbps(khz)?.let { "約 " + PhyRate.fmt(it) + " Mbps（目安）" }
        }
    }

    fun nrMbps(khz: Int): Double? {
        if (khz % 1000 != 0) return null
        val bw = khz / 1000
        PhyRate.nrPeakMbps(bw)?.let { return it }
        if (bw !in NR_SCALABLE) return null
        return PhyRate.nrPeakMbps(100)?.let { it * bw / 100.0 }
    }

    /**
     * ServiceState.getCellBandwidths() から NR の下り帯域幅（kHz）を推定する。
     * 配列は在圏セル（CA を含む）の帯域幅で、どれが NR かは分からないので、NR で計算できる幅のうち最大のものを使う。
     */
    fun nrBandwidthFromServiceState(bandwidthsKhz: IntArray?): Int? =
        bandwidthsKhz?.toList()?.mapNotNull { CellMath.bandwidth(it) }?.filter { nrMbps(it) != null }?.maxOrNull()
}
