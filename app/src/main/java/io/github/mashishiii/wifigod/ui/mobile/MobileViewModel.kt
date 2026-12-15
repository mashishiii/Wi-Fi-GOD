package io.github.mashishiii.wifigod.ui.mobile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mashishiii.wifigod.data.cell.CellMonitor
import io.github.mashishiii.wifigod.data.cell.MobileSample
import io.github.mashishiii.wifigod.data.cell.MobileSnapshot
import io.github.mashishiii.wifigod.data.cell.PhonePermission
import io.github.mashishiii.wifigod.data.cell.SimInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MobileUiState(
    val telephony: Boolean = true,
    val location: Boolean = true,
    val phoneState: PhonePermission = PhonePermission.GRANTED,
    val sims: List<SimInfo> = emptyList(),
    val selectedSubId: Int? = null,
    val snapshot: MobileSnapshot = MobileSnapshot(),
    val history: List<MobileSample> = emptyList(),
    val running: Boolean = false,
)

class MobileActions(
    val onSelectSim: (Int) -> Unit = {},
    val onRequestPermission: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)

class MobileViewModel(app: Application) : AndroidViewModel(app) {
    private val monitor = CellMonitor(app)
    private val _state = MutableStateFlow(MobileUiState())
    val state: StateFlow<MobileUiState> = _state.asStateFlow()
    private var job: Job? = null

    /** 権限の結果を反映する。denied = 今回のリクエストで拒否された。 */
    fun onPermissionResult(denied: Boolean) {
        refreshPermissions(denied)
        if (job != null) { stop(); start() }
    }

    private fun refreshPermissions(denied: Boolean = false) {
        val sims = monitor.sims()
        _state.update { s ->
            val sel = s.selectedSubId?.takeIf { id -> sims.any { it.subId == id } } ?: sims.firstOrNull()?.subId
            s.copy(
                telephony = monitor.hasTelephony,
                location = monitor.hasLocation(),
                phoneState = when {
                    monitor.hasPhoneState() -> PhonePermission.GRANTED
                    denied || s.phoneState == PhonePermission.DENIED -> PhonePermission.DENIED
                    else -> PhonePermission.NEEDED
                },
                sims = sims,
                selectedSubId = sel,
            )
        }
    }

    fun start() {
        if (job != null) return
        refreshPermissions()
        monitor.select(_state.value.selectedSubId)
        job = viewModelScope.launch {
            _state.update { it.copy(running = true) }
            while (isActive) {
                val snap = monitor.read()
                val pci = snap.serving?.pci
                val rsrp = snap.serving?.rsrp
                val sample = MobileSample(snap.timeMs, rsrp, snap.serving?.sinr, pci)
                _state.update { it.copy(snapshot = snap, history = (it.history + sample).takeLast(HISTORY)) }
                delay(1000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        monitor.stop()
        _state.update { it.copy(running = false) }
    }

    fun selectSim(id: Int) {
        if (id == _state.value.selectedSubId) return
        _state.update { it.copy(selectedSubId = id, history = emptyList(), snapshot = MobileSnapshot()) }
        monitor.select(id)
    }

    override fun onCleared() = stop()

    companion object { const val HISTORY = 120 }
}
