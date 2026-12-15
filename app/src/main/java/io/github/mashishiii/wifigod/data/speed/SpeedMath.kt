package io.github.mashishiii.wifigod.data.speed

import kotlin.math.ceil

/** 平均・最大・最小。 */
data class SpeedSummary(val avgMbps: Double?, val maxMbps: Double?, val minMbps: Double?)

object SpeedMath {
    /** これより短い区間（最後の端数など）は最大・最小に使わない。 */
    const val MIN_INTERVAL_SEC = 0.5

    /** 最大・最小に使える 1 秒ごとの値。 */
    fun usable(intervals: List<IperfEvent.Interval>): List<IperfEvent.Interval> =
        intervals.filter { !it.omitted && it.seconds >= MIN_INTERVAL_SEC }

    /**
     * 平均は iperf3 の最終集計（endMbps）を優先し、無ければ区間の時間加重平均。
     * 最大・最小は usable() の区間から。
     */
    fun summarize(intervals: List<IperfEvent.Interval>, endMbps: Double?): SpeedSummary {
        val u = usable(intervals)
        val all = intervals.filter { !it.omitted && it.seconds > 0 }
        val avg = endMbps ?: if (all.isEmpty()) null else all.sumOf { it.mbps * it.seconds } / all.sumOf { it.seconds }
        return SpeedSummary(avg, u.maxOfOrNull { it.mbps }, u.minOfOrNull { it.mbps })
    }

    /** 効率（%）= 実測 ÷ リンク速度 × 100。リンク速度が無い・0 以下なら null。 */
    fun efficiencyPct(mbps: Double?, linkMbps: Int?): Double? {
        if (mbps == null || linkMbps == null || linkMbps <= 0 || mbps < 0) return null
        return mbps / linkMbps * 100.0
    }

    /** 測定中に何度か読んだリンク速度の代表値（中央値）。 */
    fun medianLink(samples: List<Int?>): Int? {
        val s = samples.filterNotNull().filter { it > 0 }.sorted()
        if (s.isEmpty()) return null
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    private val SCALES = listOf(50.0, 100.0, 200.0, 300.0, 500.0, 1000.0, 1500.0, 2000.0, 3000.0, 5000.0, 10000.0)

    /** メーターとグラフの上限。リンク速度と実測値の大きい方が収まる、切りのいい値。 */
    fun scaleMax(vararg values: Double?): Double {
        val v = values.filterNotNull().maxOrNull() ?: 0.0
        return SCALES.firstOrNull { it >= v } ?: (ceil(v / 1000.0) * 1000.0)
    }

    /** 表示用: 100 以上は整数、それ未満は小数 1 桁。 */
    fun fmt(mbps: Double?): String? = mbps?.let { if (it >= 100) "%.0f".format(it) else "%.1f".format(it) }
}
