package io.github.mashishiii.wifigod.ui.speed

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mashishiii.wifigod.data.ConnectionInfo
import io.github.mashishiii.wifigod.data.speed.DirResult
import io.github.mashishiii.wifigod.data.speed.IperfEvent
import io.github.mashishiii.wifigod.data.speed.IperfParser
import io.github.mashishiii.wifigod.data.speed.IperfRunner
import io.github.mashishiii.wifigod.data.speed.LanTarget
import io.github.mashishiii.wifigod.data.speed.RadioSnapshot
import io.github.mashishiii.wifigod.data.speed.SpeedMath
import io.github.mashishiii.wifigod.data.speed.SpeedRecord
import io.github.mashishiii.wifigod.data.speed.SpeedSettings
import io.github.mashishiii.wifigod.data.speed.SpeedStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SpeedViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SpeedStore(app)
    private val runner = IperfRunner(File(app.applicationInfo.nativeLibraryDir, "libiperf3.so"), app.cacheDir)
    private val _state = MutableStateFlow(SpeedUiState(binaryAvailable = runner.available))
    val state: StateFlow<SpeedUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val s = store.settings.first()
            _state.update { it.copy(settings = s) }
        }
        viewModelScope.launch {
            store.history.collect { h -> _state.update { s -> s.copy(history = h, selected = s.selected.filter { id -> h.any { it.id == id } }.toSet()) } }
        }
    }

    fun setSettings(s: SpeedSettings) {
        _state.update { it.copy(settings = s, error = null) }
        viewModelScope.launch { store.saveSettings(s) }
    }

    fun setView(v: SpeedView) = _state.update { it.copy(view = v) }

    fun toggleSelect(id: Long) = _state.update { s -> s.copy(selected = if (id in s.selected) s.selected - id else s.selected + id) }

    fun clearSelection() = _state.update { it.copy(selected = emptySet()) }

    fun delete(id: Long) {
        _state.update { it.copy(selected = it.selected - id) }
        viewModelScope.launch { store.delete(setOf(id)) }
    }

    fun cancel() {
        runner.cancel()
        job?.cancel()
        job = null
        _state.update { it.copy(running = false, current = null, liveMbps = null, message = "キャンセルしました（履歴には残しません）") }
    }

    /** connection は測定中に何度か呼んで、電波の状態とリンク速度を記録する。 */
    fun start(connection: () -> ConnectionInfo) {
        if (job?.isActive == true) return
        val settings = _state.value.settings
        job = viewModelScope.launch {
            val v = withContext(Dispatchers.IO) { LanTarget.validate(settings.host) }
            if (v is LanTarget.Result.Invalid) {
                _state.update { it.copy(error = v.reason) }
                return@launch
            }
            val address = (v as LanTarget.Result.Ok).address
            store.saveSettings(settings)
            _state.update {
                it.copy(
                    running = true, view = SpeedView.MEASURE, live = emptyMap(), results = emptyList(), radio = RadioSnapshot.of(connection()),
                    liveMbps = null, elapsedSec = 0.0, error = null, guide = null, message = "$address:${settings.port} に接続中…",
                )
            }
            val results = mutableListOf<DirResult>()
            var radio: RadioSnapshot? = null
            try {
                for ((i, dir) in settings.mode.directions.withIndex()) {
                    if (i > 0) delay(1500) // サーバー側の後片付けを待つ
                    _state.update { it.copy(current = dir, elapsedSec = 0.0, liveMbps = null) }
                    val intervals = mutableListOf<IperfEvent.Interval>()
                    val links = mutableListOf<Int?>()
                    var end: IperfEvent.End? = null
                    var error: String? = null
                    runner.run(address, settings.port, dir, settings.durationSec, settings.streams).collect { ev ->
                        when (ev) {
                            is IperfEvent.Start -> _state.update { it.copy(message = "${dir.label}を測定中（${ev.version ?: "iperf3"}）") }
                            is IperfEvent.Interval -> {
                                val snap = RadioSnapshot.of(connection())
                                if (snap != null) { links += snap.linkFor(dir); radio = snap }
                                if (!ev.omitted) intervals += ev
                                _state.update { s ->
                                    s.copy(
                                        elapsedSec = ev.endSec, liveMbps = ev.mbps,
                                        live = s.live + (dir to (s.live[dir].orEmpty() + ev.mbps)),
                                        radio = radio ?: s.radio,
                                    )
                                }
                            }
                            is IperfEvent.End -> end = ev
                            is IperfEvent.Error -> error = ev.message
                        }
                    }
                    if (error != null || end == null) {
                        fail(error ?: "iperf3 から結果が返りませんでした", address, settings.port)
                        return@launch
                    }
                    val sum = SpeedMath.summarize(intervals, end!!.mbps)
                    results += DirResult(
                        direction = dir,
                        avgMbps = sum.avgMbps ?: 0.0,
                        maxMbps = sum.maxMbps,
                        minMbps = sum.minMbps,
                        retransmits = end!!.retransmits,
                        linkMbps = SpeedMath.medianLink(links) ?: radio?.linkFor(dir),
                        intervals = intervals.map { it.mbps },
                    )
                    _state.update { it.copy(results = results.toList()) }
                }
                val record = SpeedRecord(
                    id = System.currentTimeMillis(), timeMs = System.currentTimeMillis(), place = settings.place.trim(),
                    host = settings.host.trim(), port = settings.port, durationSec = settings.durationSec, streams = settings.streams,
                    results = results.toList(), radio = radio ?: _state.value.radio,
                )
                store.add(record)
                _state.update { it.copy(running = false, current = null, liveMbps = null, last = record, message = "測定が終わりました。履歴に保存しました") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e.message ?: e.toString(), address, settings.port)
            }
        }
    }

    private fun fail(message: String, address: String, port: Int) {
        val kind = IperfParser.classify(message)
        _state.update {
            it.copy(
                running = false, current = null, liveMbps = null,
                error = "${kind.label}\n$message",
                message = null,
                guide = if (kind.showGuide) GuideReason(kind, message, "$address:$port") else null,
                view = if (kind.showGuide) SpeedView.GUIDE else it.view,
            )
        }
    }

    override fun onCleared() {
        runner.cancel()
    }
}
