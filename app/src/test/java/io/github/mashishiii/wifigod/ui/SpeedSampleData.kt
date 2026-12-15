package io.github.mashishiii.wifigod.ui

import io.github.mashishiii.wifigod.data.speed.DirResult
import io.github.mashishiii.wifigod.data.speed.Direction
import io.github.mashishiii.wifigod.data.speed.ErrorKind
import io.github.mashishiii.wifigod.data.speed.RadioSnapshot
import io.github.mashishiii.wifigod.data.speed.SpeedRecord
import io.github.mashishiii.wifigod.data.speed.SpeedSettings
import io.github.mashishiii.wifigod.ui.speed.GuideReason
import io.github.mashishiii.wifigod.ui.speed.SpeedUiState
import io.github.mashishiii.wifigod.ui.speed.SpeedView

/** スピードタブの模擬データ（スクショ・レイアウトテスト用）。 */
object SpeedSampleData {
    private val radio = RadioSnapshot("GOD-NET-6E", "f0:9f:c2:6e:12:34", -52, 6135, 3, 6, 1921, 1729)
    private val down = listOf(842.1, 911.4, 897.3, 925.8, 903.2, 918.6, 887.9, 931.0, 909.4, 915.2)
    private val up = listOf(702.3, 741.8, 755.1, 738.6, 760.2, 749.9, 731.4, 752.8, 744.0, 758.3)
    private val downResult = DirResult(Direction.DOWN, 904.6, 931.0, 842.1, 0, 1729, down)
    private val upResult = DirResult(Direction.UP, 743.4, 760.2, 702.3, 27, 1921, up)
    private val settings = SpeedSettings(host = "192.168.10.20", place = "リビング", durationSec = 10, streams = 4)
    private const val T0 = 1_797_345_947_000L

    val idle = SpeedUiState(settings = settings.copy(host = ""), message = null)

    val running = SpeedUiState(
        settings = settings, running = true, current = Direction.UP, elapsedSec = 6.0, liveMbps = up[5],
        live = mapOf(Direction.DOWN to down, Direction.UP to up.take(6)), results = listOf(downResult), radio = radio,
        message = "上りを測定中（iperf 3.22.1）",
    )

    private val record = SpeedRecord(T0, T0, "リビング", "192.168.10.20", 5201, 10, 4, listOf(downResult, upResult), radio)

    val result = SpeedUiState(
        settings = settings, live = mapOf(Direction.DOWN to down, Direction.UP to up), results = listOf(downResult, upResult),
        radio = radio, last = record, message = "測定が終わりました。履歴に保存しました",
    )

    private fun rec(id: Long, place: String, d: Double, u: Double, rssi: Int, freq: Int, tx: Int, rx: Int) = SpeedRecord(
        id, T0 - id * 3_600_000L, place, "192.168.10.20", 5201, 10, 4,
        listOf(DirResult(Direction.DOWN, d, d * 1.05, d * 0.9, 2, rx), DirResult(Direction.UP, u, u * 1.04, u * 0.88, 31, tx)),
        RadioSnapshot("GOD-NET-6E", "f0:9f:c2:6e:12:34", rssi, freq, 3, 6, tx, rx),
    )

    private val history = listOf(
        record,
        rec(1, "寝室", 412.7, 288.4, -66, 5500, 864, 720),
        rec(2, "キッチン", 655.0, 512.9, -58, 6135, 1441, 1297),
        rec(3, "玄関", 96.3, 41.8, -79, 2437, 144, 130),
    )

    val historyState = SpeedUiState(settings = settings, view = SpeedView.HISTORY, history = history, selected = setOf(T0, 1L, 3L), last = record)

    val guide = SpeedUiState(
        settings = settings, view = SpeedView.GUIDE,
        error = "接続を拒否されました（サーバーが起動していない／ポート違い）",
        guide = GuideReason(
            ErrorKind.REFUSED,
            "unable to connect to server - server may have stopped running or use a different port, firewall issue, etc.: Connection refused",
            "192.168.10.20:5201",
        ),
    )
}
