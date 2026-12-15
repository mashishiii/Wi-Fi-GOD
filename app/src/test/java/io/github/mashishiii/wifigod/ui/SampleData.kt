package io.github.mashishiii.wifigod.ui

import io.github.mashishiii.wifigod.data.ApInfo
import io.github.mashishiii.wifigod.data.BeaconInfo
import io.github.mashishiii.wifigod.data.Bottleneck
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.LatencyMath
import io.github.mashishiii.wifigod.data.RttMeasurement
import io.github.mashishiii.wifigod.data.RttUiState
import io.github.mashishiii.wifigod.data.Sample
import io.github.mashishiii.wifigod.data.ScanUiState
import io.github.mashishiii.wifigod.data.WifiUiState
import kotlin.math.sin

/** スクショ・テスト用のサンプル（実在しない値）。 */
object SampleData {
    private const val T0 = 1_797_000_000_000L

    val connection = ConnectionInfo(
        connected = true, ssid = "GOD-NET-6E", bssid = "f0:9f:c2:6e:12:34", vendor = "Ubiquiti", rssi = -52, freqMhz = 6135,
        widthCode = 3, standard = 6, txMbps = 1921, rxMbps = 1729, maxSupportedTxMbps = 2402, maxSupportedRxMbps = 2402, ip = "192.168.10.23", gateway = "192.168.10.1",
    )

    val history: List<Sample> = (0 until 120).map { i ->
        val lost = i % 37 == 36
        Sample(
            T0 + i * 1000L,
            rssi = (-55 + 6 * sin(i / 9.0) + (i % 5) - 2).toInt(),
            txMbps = (1700 + 200 * sin(i / 13.0)).toInt(),
            rxMbps = (1500 + 250 * sin(i / 11.0 + 1)).toInt(),
            gatewayMs = if (lost) null else 2.5 + (i % 7) * 0.6 + if (i in 70..78) 25.0 else 0.0,
            externalMs = if (lost) null else 9.0 + (i % 5) * 1.5 + if (i in 70..78) 30.0 else 0.0,
        )
    }

    private fun ap(
        ssid: String, bssid: String, vendor: String, rssi: Int, freq: Int, center: Int, width: Int, sec: String, std: Int,
        beacon: BeaconInfo = BeaconInfo(), mc: Boolean = false, az: Boolean = false, connected: Boolean = false,
    ) = ApInfo(ssid, bssid, vendor, rssi, freq, center, width, sec, std, beacon, mc, az, connected)

    val aps = listOf(
        ap("GOD-NET-6E", "f0:9f:c2:6e:12:34", "Ubiquiti", -52, 6135, 6185, 3, "WPA3", 6, BeaconInfo(4, 12, true, true, true), mc = true, az = true, connected = true),
        ap("GOD-NET", "f0:9f:c2:6e:12:35", "Ubiquiti", -48, 5180, 5210, 2, "WPA2/WPA3", 6, BeaconInfo(9, 23, true, true, true), mc = true),
        ap("GOD-NET", "f0:9f:c2:6e:12:36", "Ubiquiti", -41, 2437, 2437, 0, "WPA2/WPA3", 6, BeaconInfo(3, 48, true, true, false)),
        ap("Buffalo-G-1A2B", "84:af:ec:1a:2b:3c", "Buffalo", -67, 2412, 2422, 1, "WPA2", 4, BeaconInfo(null, null, false, false, false)),
        ap("aterm-5f3c-a", "c0:25:a2:5f:3c:01", "Aterm (NEC)", -71, 5500, 5530, 2, "WPA2", 5, BeaconInfo(2, 7, true, true, false)),
        ap("TP-Link_Deco", "3c:52:a1:00:aa:01", "TP-Link", -63, 5745, 5775, 2, "WPA2/WPA3", 6, BeaconInfo(6, 31, true, true, true)),
        ap("Pixel_7712", "da:a1:19:77:12:aa", "ランダム/ローカルMAC", -58, 5240, 5250, 1, "WPA3", 6, mc = true),
        ap("0000docomo", "02:1a:11:f0:00:01", "ランダム/ローカルMAC（推定 Google）", -78, 2462, 2462, 0, "WPA2-Enterprise", 4, BeaconInfo(31, 81, true, false, false)),
        ap("(非公開SSID)", "aa:bb:cc:00:00:01", "不明", -84, 2437, 2447, 1, "WPA2", 4),
        ap("Wi-Fi7-LAB", "04:42:1a:01:02:03", "ASUS", -60, 6455, 6585, 5, "WPA3", 8, BeaconInfo(1, 5, true, true, true), az = true),
    )

    val state = WifiUiState(
        connection = connection,
        gateway = LatencyMath.stats(listOf(2.8, 3.1, 2.6, 3.4, 2.9, null, 3.0, 2.7, 3.3, 2.9, 3.1, 2.8, 2.6, 3.2, 3.0, 2.9, 3.1, 2.7, 3.0, 2.9)),
        external = LatencyMath.stats(listOf(10.2, 11.5, 9.8, 12.1, 10.4, 10.9, 11.2, 9.9, 10.6, 13.0, 10.1, 10.8, 11.4, 10.3, 9.7, 10.5, 11.0, 10.2, 10.9, 10.4)),
        bottleneck = Bottleneck.GOOD,
        history = history,
        scan = ScanUiState(aps, lastScanAtMs = T0 + 119_000, scansInWindow = 3, waitSec = 0),
        rtt = RttUiState(
            supported = true, available = true, targetBssid = "f0:9f:c2:6e:12:34", running = true, continuous = true, intervalMs = 1000,
            last = RttMeasurement(true, 3.42, 0.31, -52, 7, 8, "802.11az", "成功"), sessionOk = 41, sessionTotal = 43,
        ),
    )

    val disconnected = WifiUiState()
}
