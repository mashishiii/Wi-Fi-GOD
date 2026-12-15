package io.github.mashishiii.wifigod.data

/** 接続中の Wi-Fi。 */
data class ConnectionInfo(
    val connected: Boolean = false,
    val ssid: String? = null,
    val bssid: String? = null,
    val vendor: String? = null,
    val rssi: Int? = null,
    val freqMhz: Int? = null,
    val widthCode: Int? = null,
    val standard: Int? = null,
    val txMbps: Int? = null,
    val rxMbps: Int? = null,
    val ip: String? = null,
    val gateway: String? = null,
    /** WifiInfo の最大対応リンク速度（API 30+）。端末が返さなければ null。 */
    val maxSupportedTxMbps: Int? = null,
    val maxSupportedRxMbps: Int? = null,
) {
    val band: Band? get() = freqMhz?.let { WifiMath.bandOf(it) }
    val channel: Int? get() = freqMhz?.let { WifiMath.channelOf(it) }
}

/** 周辺の AP 1 台。 */
data class ApInfo(
    val ssid: String,
    val bssid: String,
    val vendor: String,
    val rssi: Int,
    val freqMhz: Int,
    val centerFreqMhz: Int,
    val widthCode: Int?,
    val security: String,
    val standard: Int?,
    val beacon: BeaconInfo = BeaconInfo(),
    val rttMc: Boolean = false,
    val rttAz: Boolean = false,
    val connected: Boolean = false,
) {
    val band: Band get() = WifiMath.bandOf(freqMhz)
    val channel: Int? get() = WifiMath.channelOf(freqMhz)
    val rttCapable: Boolean get() = rttMc || rttAz
    val rttMethod: String get() = if (rttAz) "802.11az" else "802.11mc"
}

/** グラフ用の 1 秒ごとの記録。 */
data class Sample(
    val timeMs: Long,
    val rssi: Int?,
    val txMbps: Int?,
    val rxMbps: Int?,
    val gatewayMs: Double?,
    val externalMs: Double?,
)

enum class SortOrder(val label: String) { SIGNAL("電波強度順"), CHANNEL("チャネル順") }

enum class BandFilter(val label: String, val band: Band?) {
    ALL("すべて", null),
    B24("2.4GHz", Band.GHZ_2_4),
    B5("5GHz", Band.GHZ_5),
    B6("6GHz", Band.GHZ_6),
}

fun List<ApInfo>.filterSort(filter: BandFilter, order: SortOrder): List<ApInfo> {
    val f = if (filter.band == null) this else filter { it.band == filter.band }
    return when (order) {
        SortOrder.SIGNAL -> f.sortedByDescending { it.rssi }
        SortOrder.CHANNEL -> f.sortedWith(compareBy<ApInfo>({ it.freqMhz }, { -it.rssi }))
    }
}

data class ScanUiState(
    val aps: List<ApInfo> = emptyList(),
    val lastScanAtMs: Long? = null,
    val scansInWindow: Int = 0,
    val waitSec: Int = 0,
    val message: String? = null,
)

/** RTT 測距 1 回分の結果。 */
data class RttMeasurement(
    val ok: Boolean,
    val distanceM: Double? = null,
    val stdDevM: Double? = null,
    val rssi: Int? = null,
    val successes: Int = 0,
    val attempts: Int = 0,
    val method: String = "802.11mc",
    val status: String = "",
    val timeMs: Long = 0,
)

data class RttUiState(
    val supported: Boolean = false,
    val available: Boolean = false,
    val targetBssid: String? = null,
    val running: Boolean = false,
    val continuous: Boolean = false,
    val intervalMs: Long = 1000,
    val last: RttMeasurement? = null,
    val sessionOk: Int = 0,
    val sessionTotal: Int = 0,
    val error: String? = null,
)

data class WifiUiState(
    val connection: ConnectionInfo = ConnectionInfo(),
    val gateway: LatencyStats = LatencyStats(),
    val external: LatencyStats = LatencyStats(),
    val bottleneck: Bottleneck = Bottleneck.DISCONNECTED,
    val history: List<Sample> = emptyList(),
    val scan: ScanUiState = ScanUiState(),
    val rtt: RttUiState = RttUiState(),
    val locationEnabled: Boolean = true,
)
