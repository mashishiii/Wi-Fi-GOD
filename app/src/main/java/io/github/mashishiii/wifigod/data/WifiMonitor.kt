package io.github.mashishiii.wifigod.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.rtt.RangingRequest
import android.net.wifi.rtt.RangingResult
import android.net.wifi.rtt.RangingResultCallback
import android.net.wifi.rtt.WifiRttManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Android の Wi-Fi / 接続 / RTT API とのつなぎ。ここ以外は Android API を直接触らない。 */
class WifiMonitor(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val cm = app.getSystemService(ConnectivityManager::class.java)
    private val rttManager: WifiRttManager? =
        if (app.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)) app.getSystemService(WifiRttManager::class.java) else null

    val oui: OuiDictionary by lazy { OuiDictionary.load(app) }

    @Volatile private var wifiNetwork: Network? = null
    @Volatile private var callbackInfo: WifiInfo? = null
    @Volatile private var lastScan: List<ScanResult> = emptyList()

    private val networkCallback: ConnectivityManager.NetworkCallback =
        if (Build.VERSION.SDK_INT >= 31) {
            object : ConnectivityManager.NetworkCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) { wifiNetwork = network }
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    wifiNetwork = network
                    callbackInfo = caps.transportInfo as? WifiInfo
                }
                override fun onLost(network: Network) {
                    if (wifiNetwork == network) { wifiNetwork = null; callbackInfo = null }
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { wifiNetwork = network }
                override fun onLost(network: Network) {
                    if (wifiNetwork == network) { wifiNetwork = null; callbackInfo = null }
                }
            }
        }

    private var scanListener: ((Boolean) -> Unit)? = null
    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            val updated = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false) ?: false
            refreshScanCache()
            scanListener?.invoke(updated)
        }
    }
    private var started = false

    val rttSupported: Boolean get() = rttManager != null
    val rttAvailable: Boolean get() = rttManager?.isAvailable == true

    fun hasPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(app, it) == PackageManager.PERMISSION_GRANTED
    }

    fun locationEnabled(): Boolean = try {
        app.getSystemService(LocationManager::class.java)?.isLocationEnabled ?: true
    } catch (_: Exception) { true }

    fun start(onScan: (Boolean) -> Unit) {
        scanListener = onScan
        if (started) return
        started = true
        try {
            val req = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
            cm.registerNetworkCallback(req, networkCallback)
        } catch (_: Exception) { }
        ContextCompat.registerReceiver(
            app, scanReceiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refreshScanCache()
    }

    fun stop() {
        if (!started) return
        started = false
        try { cm.unregisterNetworkCallback(networkCallback) } catch (_: Exception) { }
        try { app.unregisterReceiver(scanReceiver) } catch (_: Exception) { }
    }

    /** 手動スキャン。false なら制限（2 分 4 回）などで受け付けられなかった。 */
    @Suppress("DEPRECATION")
    fun startScan(): Boolean = try { wifi.startScan() } catch (_: Exception) { false }

    @SuppressLint("MissingPermission")
    private fun refreshScanCache() {
        lastScan = try { wifi.scanResults ?: emptyList() } catch (_: SecurityException) { emptyList() }
    }

    fun scanResultFor(bssid: String): ScanResult? = lastScan.firstOrNull { it.BSSID.equals(bssid, ignoreCase = true) }

    /** 接続中 Wi-Fi の今の状態。 */
    @Suppress("DEPRECATION")
    fun readConnection(): ConnectionInfo {
        val network = wifiNetwork
        val polled: WifiInfo? = try { wifi.connectionInfo } catch (_: Exception) { null }
        val cb = callbackInfo
        val connected = network != null || (polled != null && polled.networkId != -1 && polled.rssi > -127)
        if (!connected) return ConnectionInfo(connected = false)
        val info = polled ?: cb ?: return ConnectionInfo(connected = true)
        val ssid = cleanSsid(cb?.ssid) ?: cleanSsid(info.ssid)
        val bssid = cleanBssid(cb?.bssid) ?: cleanBssid(info.bssid)
        val lp: LinkProperties? = network?.let { try { cm.getLinkProperties(it) } catch (_: Exception) { null } }
        val ip = lp?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress
            ?: lp?.linkAddresses?.firstOrNull()?.address?.hostAddress
        val gateway = lp?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
        val scan = bssid?.let { scanResultFor(it) }
        return ConnectionInfo(
            connected = true,
            ssid = ssid,
            bssid = bssid,
            vendor = bssid?.let { oui.label(it) },
            rssi = info.rssi.takeIf { it in -126..0 },
            freqMhz = info.frequency.takeIf { it > 0 },
            widthCode = scan?.channelWidth,
            standard = info.wifiStandard.takeIf { it > 0 },
            txMbps = info.txLinkSpeedMbps.takeIf { it > 0 },
            rxMbps = info.rxLinkSpeedMbps.takeIf { it > 0 },
            ip = ip,
            gateway = gateway,
            maxSupportedTxMbps = try { info.maxSupportedTxLinkSpeedMbps.takeIf { it > 0 } } catch (_: Exception) { null },
            maxSupportedRxMbps = try { info.maxSupportedRxLinkSpeedMbps.takeIf { it > 0 } } catch (_: Exception) { null },
        )
    }

    /** 周辺 AP の一覧（最後のスキャン結果）。 */
    @Suppress("DEPRECATION")
    fun readAps(connectedBssid: String?): List<ApInfo> = lastScan.map { r ->
        val ies = try {
            r.informationElements.map { ie ->
                val b = ie.bytes.duplicate()
                val arr = ByteArray(b.remaining())
                b.get(arr)
                Ie(ie.id, arr)
            }
        } catch (_: Exception) { emptyList() }
        ApInfo(
            ssid = r.SSID?.takeIf { it.isNotEmpty() } ?: "(非公開SSID)",
            bssid = r.BSSID ?: "",
            vendor = oui.label(r.BSSID),
            rssi = r.level,
            freqMhz = r.frequency,
            centerFreqMhz = WifiMath.drawCenter(r.frequency, r.centerFreq0, r.channelWidth),
            widthCode = r.channelWidth,
            security = WifiMath.securityOf(r.capabilities ?: ""),
            standard = r.wifiStandard,
            beacon = BeaconParser.parse(ies),
            rttMc = r.is80211mcResponder,
            rttAz = Build.VERSION.SDK_INT >= 35 && r.is80211azNtbResponder,
            connected = connectedBssid != null && r.BSSID.equals(connectedBssid, ignoreCase = true),
        )
    }

    /** 1 回の応答確認（ms）。null は無応答。まず ping（ICMP）、使えない端末なら TCP 接続時間で代用。 */
    suspend fun probe(host: String, tcpPorts: List<Int>): Double? = withContext(Dispatchers.IO) {
        if (pingUsable != false) {
            when (val p = ping(host)) {
                is PingResult.Reply -> { pingUsable = true; return@withContext p.ms }
                PingResult.NoReply -> if (pingUsable == true) return@withContext null
                PingResult.Unavailable -> if (pingUsable == null) pingUsable = false
            }
        }
        tcpProbe(host, tcpPorts)
    }

    @Volatile private var pingUsable: Boolean? = null

    private sealed interface PingResult {
        data class Reply(val ms: Double) : PingResult
        data object NoReply : PingResult
        data object Unavailable : PingResult
    }

    private fun ping(host: String): PingResult = try {
        val p = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", host).redirectErrorStream(true).start()
        val finished = p.waitFor(2, TimeUnit.SECONDS)
        if (!finished) { p.destroy(); PingResult.NoReply } else {
            val out = p.inputStream.bufferedReader().readText()
            when (p.exitValue()) {
                0 -> LatencyMath.parsePingMs(out)?.let { PingResult.Reply(it) } ?: PingResult.Unavailable
                1 -> PingResult.NoReply
                else -> PingResult.Unavailable
            }
        }
    } catch (_: Exception) { PingResult.Unavailable }

    private fun tcpProbe(host: String, ports: List<Int>): Double? {
        val factory = wifiNetwork?.socketFactory
        for (port in ports) {
            val start = System.nanoTime()
            try {
                (factory?.createSocket() ?: Socket()).use { it.connect(InetSocketAddress(host, port), 1000) }
                return (System.nanoTime() - start) / 1e6
            } catch (_: SocketTimeoutException) {
                return null
            } catch (_: java.net.ConnectException) {
                // RST が返った = 届いている。拒否までの時間を応答時間とみなす
                val ms = (System.nanoTime() - start) / 1e6
                if (ms < 1000) return ms
            } catch (_: Exception) { }
        }
        return null
    }

    /** RTT で 1 回測る。 */
    @SuppressLint("MissingPermission")
    suspend fun range(bssid: String, method: String): RttMeasurement {
        val mgr = rttManager ?: return RttMeasurement(false, status = "この端末は Wi-Fi RTT 非対応", method = method)
        val sr = scanResultFor(bssid) ?: return RttMeasurement(false, status = "AP がスキャン結果にありません。再スキャンしてください", method = method)
        if (!mgr.isAvailable) return RttMeasurement(false, status = "RTT が一時的に使えません（Wi-Fi・位置情報をオンに）", method = method)
        val req = try { RangingRequest.Builder().addAccessPoint(sr).build() } catch (e: Exception) {
            return RttMeasurement(false, status = "リクエスト作成に失敗: ${e.message}", method = method)
        }
        return suspendCancellableCoroutine { cont ->
            try {
                mgr.startRanging(req, app.mainExecutor, object : RangingResultCallback() {
                    override fun onRangingFailure(code: Int) {
                        if (cont.isActive) cont.resume(RttMeasurement(false, status = "測距失敗（コード ${code}）", method = method, timeMs = System.currentTimeMillis()))
                    }
                    override fun onRangingResults(results: List<RangingResult>) {
                        val r = results.firstOrNull()
                        val m = if (r == null) {
                            RttMeasurement(false, status = "結果なし", method = method)
                        } else if (r.status == RangingResult.STATUS_SUCCESS) {
                            RttMeasurement(
                                ok = true,
                                distanceM = r.distanceMm / 1000.0,
                                stdDevM = r.distanceStdDevMm / 1000.0,
                                rssi = r.rssi,
                                successes = r.numSuccessfulMeasurements,
                                attempts = r.numAttemptedMeasurements,
                                method = method,
                                status = "成功",
                            )
                        } else {
                            RttMeasurement(false, status = if (r.status == RangingResult.STATUS_RESPONDER_DOES_NOT_SUPPORT_IEEE80211MC) "AP が RTT に応答しません" else "測距失敗（状態 ${r.status}）", method = method)
                        }
                        if (cont.isActive) cont.resume(m.copy(timeMs = System.currentTimeMillis()))
                    }
                })
            } catch (e: SecurityException) {
                if (cont.isActive) cont.resume(RttMeasurement(false, status = "権限がありません", method = method))
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(RttMeasurement(false, status = "測距エラー: ${e.message}", method = method))
            }
        }
    }

    companion object {
        fun requiredPermissions(): Array<String> = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }.toTypedArray()

        fun cleanSsid(s: String?): String? {
            if (s == null) return null
            val t = s.removeSurrounding("\"")
            return t.takeIf { it.isNotEmpty() && it != WifiManager.UNKNOWN_SSID && it != "<unknown ssid>" }
        }

        fun cleanBssid(b: String?): String? = b?.takeIf { it.isNotEmpty() && it != "02:00:00:00:00:00" }
    }
}
