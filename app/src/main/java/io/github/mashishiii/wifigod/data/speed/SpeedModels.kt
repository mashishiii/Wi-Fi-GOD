package io.github.mashishiii.wifigod.data.speed

import io.github.mashishiii.wifigod.data.Band
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.WifiMath
import kotlinx.serialization.Serializable

/** 測る向き。DOWN はサーバー → スマホ（iperf3 の -R）。 */
@Serializable
enum class Direction(val label: String, val arrow: String) {
    DOWN("下り", "↓"),
    UP("上り", "↑"),
}

/** 画面で選ぶ方向。BOTH は下り → 上りの順に続けて測る。 */
@Serializable
enum class DirectionMode(val label: String, val directions: List<Direction>) {
    DOWN("下り", listOf(Direction.DOWN)),
    UP("上り", listOf(Direction.UP)),
    BOTH("両方", listOf(Direction.DOWN, Direction.UP)),
}

/** 保存しておく測定設定。 */
@Serializable
data class SpeedSettings(
    val host: String = "",
    val port: Int = DEFAULT_PORT,
    val mode: DirectionMode = DirectionMode.BOTH,
    val durationSec: Int = 10,
    val streams: Int = 1,
    val place: String = "",
) {
    companion object {
        const val DEFAULT_PORT = 5201
        val DURATIONS = listOf(5, 10, 30)
        val STREAMS = listOf(1, 4, 8)
    }
}

/** 測定時の電波の状態。 */
@Serializable
data class RadioSnapshot(
    val ssid: String? = null,
    val bssid: String? = null,
    val rssi: Int? = null,
    val freqMhz: Int? = null,
    val widthCode: Int? = null,
    val standard: Int? = null,
    val txMbps: Int? = null,
    val rxMbps: Int? = null,
) {
    val band: Band? get() = freqMhz?.let { WifiMath.bandOf(it) }
    val channel: Int? get() = freqMhz?.let { WifiMath.channelOf(it) }

    /** その向きの比較に使うリンク速度（下り = Rx、上り = Tx）。 */
    fun linkFor(direction: Direction): Int? = when (direction) {
        Direction.DOWN -> rxMbps
        Direction.UP -> txMbps
    }

    companion object {
        fun of(c: ConnectionInfo): RadioSnapshot? = if (!c.connected) null else RadioSnapshot(
            ssid = c.ssid, bssid = c.bssid, rssi = c.rssi, freqMhz = c.freqMhz, widthCode = c.widthCode,
            standard = c.standard, txMbps = c.txMbps, rxMbps = c.rxMbps,
        )
    }
}

/** 1 方向ぶんの結果。linkMbps は測定中に読んだリンク速度（中央値）。 */
@Serializable
data class DirResult(
    val direction: Direction,
    val avgMbps: Double,
    val maxMbps: Double? = null,
    val minMbps: Double? = null,
    val retransmits: Int? = null,
    val linkMbps: Int? = null,
    val intervals: List<Double> = emptyList(),
) {
    val efficiencyPct: Double? get() = SpeedMath.efficiencyPct(avgMbps, linkMbps)
}

/** 履歴 1 件。 */
@Serializable
data class SpeedRecord(
    val id: Long,
    val timeMs: Long,
    val place: String = "",
    val host: String = "",
    val port: Int = SpeedSettings.DEFAULT_PORT,
    val durationSec: Int = 10,
    val streams: Int = 1,
    val results: List<DirResult> = emptyList(),
    val radio: RadioSnapshot? = null,
) {
    fun result(direction: Direction): DirResult? = results.firstOrNull { it.direction == direction }
    val placeLabel: String get() = place.ifBlank { "（場所なし）" }
}
