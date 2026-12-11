package io.github.mashishiii.wifigod.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.LatencyMath
import io.github.mashishiii.wifigod.data.LatencyWindow
import io.github.mashishiii.wifigod.data.Sample
import io.github.mashishiii.wifigod.data.ScanThrottle
import io.github.mashishiii.wifigod.data.WifiMonitor
import io.github.mashishiii.wifigod.data.WifiUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WifiViewModel(app: Application) : AndroidViewModel(app) {
    private val monitor = WifiMonitor(app)
    private val gwWindow = LatencyWindow()
    private val extWindow = LatencyWindow()
    private val throttle = ScanThrottle()
    @Volatile private var gwLast: Pair<Long, Double?>? = null
    @Volatile private var extLast: Pair<Long, Double?>? = null
    @Volatile private var conn = ConnectionInfo()

    private val _state = MutableStateFlow(WifiUiState())
    val state: StateFlow<WifiUiState> = _state.asStateFlow()

    private var jobs: List<Job> = emptyList()
    private var rttJob: Job? = null

    fun hasPermission() = monitor.hasPermissions()

    fun start() {
        if (jobs.isNotEmpty()) return
        monitor.start { updated -> viewModelScope.launch { onScanResults(updated) } }
        _state.update { it.copy(rtt = it.rtt.copy(supported = monitor.rttSupported)) }
        onScanResults(true)
        jobs = listOf(
            viewModelScope.launch { tickLoop() },
            viewModelScope.launch { probeLoop(gateway = true) },
            viewModelScope.launch { probeLoop(gateway = false) },
        )
    }

    fun stop() {
        jobs.forEach { it.cancel() }
        jobs = emptyList()
        stopRtt()
        monitor.stop()
    }

    override fun onCleared() = stop()

    private suspend fun tickLoop() {
        while (viewModelScope.isActive) {
            val c = monitor.readConnection()
            if (c.gateway != conn.gateway || c.connected != conn.connected) { gwWindow.clear(); extWindow.clear() }
            conn = c
            val now = System.currentTimeMillis()
            val gw = gwWindow.stats()
            val ext = extWindow.stats()
            val gwMs = gwLast?.takeIf { now - it.first < 1500 }?.second
            val extMs = extLast?.takeIf { now - it.first < 1500 }?.second
            val sample = Sample(now, c.rssi, c.txMbps, c.rxMbps, gwMs, extMs)
            _state.update { s ->
                s.copy(
                    connection = c,
                    gateway = gw,
                    external = ext,
                    bottleneck = LatencyMath.judge(c.connected, gw, ext),
                    history = (s.history + sample).takeLast(HISTORY),
                    scan = s.scan.copy(scansInWindow = throttle.countInWindow(now), waitSec = ((throttle.waitMs(now) + 999) / 1000).toInt()),
                    rtt = s.rtt.copy(available = monitor.rttAvailable),
                    locationEnabled = monitor.locationEnabled(),
                )
            }
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }

    private suspend fun probeLoop(gateway: Boolean) {
        val window = if (gateway) gwWindow else extWindow
        while (viewModelScope.isActive) {
            val start = System.currentTimeMillis()
            val c = conn
            val host = if (gateway) c.gateway else EXTERNAL_HOST
            if (c.connected && host != null) {
                val ms = monitor.probe(host, if (gateway) listOf(80, 443, 53) else listOf(443, 80))
                window.add(ms)
                if (gateway) gwLast = System.currentTimeMillis() to ms else extLast = System.currentTimeMillis() to ms
            }
            delay((1000 - (System.currentTimeMillis() - start)).coerceIn(100, 1000))
        }
    }

    private fun onScanResults(updated: Boolean) {
        val aps = monitor.readAps(conn.bssid)
        _state.update { s ->
            s.copy(
                scan = s.scan.copy(
                    aps = aps,
                    lastScanAtMs = if (updated) System.currentTimeMillis() else s.scan.lastScanAtMs,
                    message = if (aps.isEmpty() && !monitor.locationEnabled()) "位置情報がオフだとスキャン結果が空になります" else s.scan.message,
                ),
            )
        }
    }

    fun scan() {
        val now = System.currentTimeMillis()
        val ok = monitor.startScan()
        if (ok) throttle.record(now)
        _state.update { s ->
            s.copy(
                scan = s.scan.copy(
                    message = if (ok) "スキャン中…" else "スキャンが受け付けられませんでした（Android の制限: 2 分間に 4 回まで）",
                    scansInWindow = throttle.countInWindow(now),
                    waitSec = ((throttle.waitMs(now) + 999) / 1000).toInt(),
                ),
            )
        }
    }

    fun selectRttTarget(bssid: String) {
        if (_state.value.rtt.targetBssid != bssid) stopRtt()
        _state.update { it.copy(rtt = it.rtt.copy(targetBssid = bssid, last = null, sessionOk = 0, sessionTotal = 0, error = null)) }
    }

    fun setRttInterval(ms: Long) = _state.update { it.copy(rtt = it.rtt.copy(intervalMs = ms)) }

    fun rangeOnce() {
        if (rttJob?.isActive == true) return
        rttJob = viewModelScope.launch {
            _state.update { it.copy(rtt = it.rtt.copy(running = true)) }
            measure()
            _state.update { it.copy(rtt = it.rtt.copy(running = false)) }
        }
    }

    fun toggleContinuous() {
        if (_state.value.rtt.continuous) { stopRtt(); return }
        rttJob?.cancel()
        rttJob = viewModelScope.launch {
            _state.update { it.copy(rtt = it.rtt.copy(running = true, continuous = true)) }
            while (isActive) {
                measure()
                delay(_state.value.rtt.intervalMs)
            }
        }
    }

    private fun stopRtt() {
        rttJob?.cancel()
        rttJob = null
        _state.update { it.copy(rtt = it.rtt.copy(running = false, continuous = false)) }
    }

    private suspend fun measure() {
        val target = _state.value.rtt.targetBssid ?: return
        val ap = _state.value.scan.aps.firstOrNull { it.bssid.equals(target, true) }
        val m = monitor.range(target, ap?.rttMethod ?: "802.11mc")
        _state.update {
            it.copy(
                rtt = it.rtt.copy(
                    last = if (m.ok) m else it.rtt.last?.takeIf { l -> l.ok } ?: m,
                    sessionOk = it.rtt.sessionOk + if (m.ok) 1 else 0,
                    sessionTotal = it.rtt.sessionTotal + 1,
                    error = if (m.ok) null else m.status,
                ),
            )
        }
    }

    companion object {
        const val HISTORY = 120
        const val EXTERNAL_HOST = "1.1.1.1"
    }
}
