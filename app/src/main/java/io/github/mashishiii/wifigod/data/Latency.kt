package io.github.mashishiii.wifigod.data

import kotlin.math.abs

/** 遅延の集計（直近の窓）。値がないところは null（画面では ---）。 */
data class LatencyStats(
    val lastMs: Double? = null,
    val avgMs: Double? = null,
    val jitterMs: Double? = null,
    val lossPct: Double? = null,
    val attempts: Int = 0,
) {
    val hasData: Boolean get() = attempts > 0
}

/** ボトルネックの簡易判定。 */
enum class Bottleneck(val label: String, val detail: String) {
    DISCONNECTED("未接続", "Wi-Fi に接続していません"),
    MEASURING("測定中", "応答を集めています"),
    GOOD("良好", "Wi-Fi も外部回線も問題なし"),
    WIFI("Wi-Fi側が混雑", "ルーターまでの応答が遅い・欠ける"),
    WIFI_DOWN("ルーター無応答", "ゲートウェイから応答がありません"),
    UPSTREAM("外部回線側が遅い", "ルーターまでは速いが外が遅い"),
    NO_INTERNET("外部に届かない", "ルーターは応答、1.1.1.1 は無応答"),
}

object LatencyMath {
    const val WINDOW = 20

    fun stats(samples: List<Double?>): LatencyStats {
        if (samples.isEmpty()) return LatencyStats()
        val ok = samples.filterNotNull()
        val loss = (samples.size - ok.size) * 100.0 / samples.size
        val avg = if (ok.isEmpty()) null else ok.average()
        // ジッター: 連続する成功サンプルの差の絶対値の平均（RFC 3550 の考え方を単純化）
        val jitter = if (ok.size >= 2) ok.zipWithNext { a, b -> abs(b - a) }.average() else null
        return LatencyStats(samples.last(), avg, jitter, loss, samples.size)
    }

    fun judge(connected: Boolean, gw: LatencyStats, ext: LatencyStats): Bottleneck {
        if (!connected) return Bottleneck.DISCONNECTED
        if (gw.attempts < 3 || ext.attempts < 3) return Bottleneck.MEASURING
        val gwLoss = gw.lossPct ?: 0.0
        val extLoss = ext.lossPct ?: 0.0
        val gwAvg = gw.avgMs
        val extAvg = ext.avgMs
        if (gwLoss >= 100.0 && extLoss >= 100.0) return Bottleneck.WIFI_DOWN
        if (gwLoss > 10.0 || (gwAvg != null && gwAvg > 30.0) || (gw.jitterMs ?: 0.0) > 20.0) return Bottleneck.WIFI
        if (extLoss >= 100.0) return Bottleneck.NO_INTERNET
        if (extLoss > 10.0 || (extAvg != null && gwAvg != null && extAvg - gwAvg > 80.0)) return Bottleneck.UPSTREAM
        return Bottleneck.GOOD
    }

    private val PING_TIME = Regex("""time[=<]\s*([0-9]+(?:\.[0-9]+)?)\s*ms""")

    /** ping の出力から応答時間（ms）。 */
    fun parsePingMs(output: String): Double? = PING_TIME.find(output)?.groupValues?.get(1)?.toDoubleOrNull()
}

/** 直近 N 回の遅延サンプル（null = 失敗）。 */
class LatencyWindow(private val capacity: Int = LatencyMath.WINDOW) {
    private val buf = ArrayDeque<Double?>()

    @Synchronized
    fun add(ms: Double?) {
        buf.addLast(ms)
        while (buf.size > capacity) buf.removeFirst()
    }

    @Synchronized
    fun clear() = buf.clear()

    @Synchronized
    fun stats(): LatencyStats = LatencyMath.stats(buf.toList())
}

/** Android のスキャン制限（フォアグラウンドで 2 分間に 4 回）の目安。 */
class ScanThrottle(val maxScans: Int = 4, val windowMs: Long = 120_000L) {
    private val times = ArrayDeque<Long>()

    @Synchronized
    fun record(now: Long) {
        times.addLast(now)
        prune(now)
    }

    @Synchronized
    fun countInWindow(now: Long): Int {
        prune(now)
        return times.size
    }

    /** 次に制限に掛からずスキャンできるまでのミリ秒（0 なら今すぐ）。 */
    @Synchronized
    fun waitMs(now: Long): Long {
        prune(now)
        if (times.size < maxScans) return 0
        return (times.first() + windowMs - now).coerceAtLeast(0)
    }

    private fun prune(now: Long) {
        while (times.isNotEmpty() && now - times.first() >= windowMs) times.removeFirst()
    }
}
