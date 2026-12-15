package io.github.mashishiii.wifigod.data.cell

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.CellIdentityLte
import android.telephony.CellIdentityNr
import android.telephony.CellInfo
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellSignalStrengthNr
import android.telephony.PhoneStateListener
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** TelephonyManager からセル情報を読む。権限が無い・端末が非対応なら空で返す。 */
class CellMonitor(private val context: Context) {
    private val baseTm = context.getSystemService(TelephonyManager::class.java)
    private val subs = context.getSystemService(SubscriptionManager::class.java)
    private val executor = Executors.newSingleThreadExecutor()

    private var tm: TelephonyManager? = null
    private var subId: Int? = null
    @Volatile var overrideType: Int? = null
        private set
    private var callback: Any? = null

    fun hasLocation() = granted(Manifest.permission.ACCESS_FINE_LOCATION)
    fun hasPhoneState() = granted(Manifest.permission.READ_PHONE_STATE)
    val hasTelephony: Boolean get() = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY) && baseTm != null

    private fun granted(p: String) = context.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    /** 有効な SIM の一覧（READ_PHONE_STATE が要る）。 */
    @SuppressLint("MissingPermission")
    fun sims(): List<SimInfo> {
        if (!hasPhoneState()) return emptyList()
        return try {
            subs?.activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex }.map {
                val plmn = if (it.mccString != null && it.mncString != null) "${it.mccString}-${it.mncString}" else null
                SimInfo(it.subscriptionId, it.simSlotIndex, (it.displayName ?: it.carrierName ?: "SIM ${it.simSlotIndex + 1}").toString(), plmn)
            }
        } catch (_: Exception) { emptyList() }
    }

    /** 対象の SIM を切り替える（null = 既定のデータ SIM）。表示情報の購読もやり直す。 */
    fun select(id: Int?) {
        if (tm != null && id == subId) return
        unregister()
        subId = id
        overrideType = null
        tm = if (id == null) baseTm else try { baseTm?.createForSubscriptionId(id) } catch (_: Exception) { baseTm }
        register()
    }

    @SuppressLint("MissingPermission")
    private fun register() {
        val t = tm ?: return
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                val cb = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
                    override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) { overrideType = info.overrideNetworkType }
                }
                t.registerTelephonyCallback(executor, cb)
                callback = cb
            } else {
                @Suppress("DEPRECATION")
                val l = object : PhoneStateListener(executor) {
                    @Deprecated("API 30") override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) { overrideType = info.overrideNetworkType }
                }
                @Suppress("DEPRECATION")
                t.listen(l, PhoneStateListener.LISTEN_DISPLAY_INFO_CHANGED)
                callback = l
            }
        } catch (_: Exception) { callback = null }
    }

    private fun unregister() {
        val t = tm ?: return
        val cb = callback ?: return
        try {
            if (Build.VERSION.SDK_INT >= 31 && cb is TelephonyCallback) t.unregisterTelephonyCallback(cb)
            else if (cb is PhoneStateListener) {
                @Suppress("DEPRECATION")
                t.listen(cb, PhoneStateListener.LISTEN_NONE)
            }
        } catch (_: Exception) { }
        callback = null
    }

    fun stop() {
        unregister()
        tm = null
    }

    /** 最新のセル情報を要求して読む（モデムが返さなければ前回の値）。 */
    @SuppressLint("MissingPermission")
    suspend fun read(): MobileSnapshot {
        val t = tm ?: baseTm ?: return MobileSnapshot()
        if (!hasLocation()) return MobileSnapshot()
        val infos: List<CellInfo> = withTimeoutOrNull(2500) {
            suspendCancellableCoroutine { cont ->
                try {
                    t.requestCellInfoUpdate(executor, object : TelephonyManager.CellInfoCallback() {
                        override fun onCellInfo(cellInfo: MutableList<CellInfo>) { if (cont.isActive) cont.resume(cellInfo) }
                        override fun onError(errorCode: Int, detail: Throwable?) { if (cont.isActive) cont.resume(null) }
                    })
                } catch (_: Exception) { if (cont.isActive) cont.resume(null) }
            }
        } ?: try { t.allCellInfo } catch (_: Exception) { null } ?: emptyList()

        val cells = infos.mapNotNull(::toReading)
        var serving = cells.firstOrNull { it.registered && it.tech == CellTech.NR } ?: cells.firstOrNull { it.registered }
        // 5G SA の在圏セル（NR）には帯域幅が無いので、ServiceState の帯域幅から補う（READ_PHONE_STATE が必要）
        if (serving != null && serving.tech == CellTech.NR && serving.bandwidthKhz == null && hasPhoneState()) {
            val bw = try { CellPeak.nrBandwidthFromServiceState(t.serviceState?.cellBandwidths) } catch (_: Exception) { null }
            if (bw != null) serving = serving.copy(bandwidthKhz = bw)
        }
        val networkType = if (hasPhoneState()) try { t.dataNetworkType } catch (_: Exception) { null } else null
        val rat = CellMath.decideRat(serving, overrideType, networkType)
        val nrLeg = if (rat == Rat.NR_NSA) nrSignal(t) ?: cells.firstOrNull { it.tech == CellTech.NR && !it.registered } else null
        return MobileSnapshot(
            rat = rat,
            serving = serving,
            nrLeg = nrLeg,
            neighbours = CellMath.neighboursSorted(cells),
            operatorName = try { t.networkOperatorName?.takeIf { it.isNotBlank() } ?: t.simOperatorName } catch (_: Exception) { null },
            networkPlmn = try { t.networkOperator?.takeIf { it.length >= 5 } } catch (_: Exception) { null },
            timeMs = System.currentTimeMillis(),
        )
    }

    /** NSA の 5G 側の信号（SignalStrength に入っている CellSignalStrengthNr）。 */
    private fun nrSignal(t: TelephonyManager): CellReading? = try {
        t.signalStrength?.getCellSignalStrengths(CellSignalStrengthNr::class.java)?.firstOrNull()?.let { s ->
            nrValues(s).let { (rsrp, rsrq, sinr) ->
                if (rsrp == null && sinr == null) null else CellReading(CellTech.NR, registered = false, rsrp = rsrp, rsrq = rsrq, sinr = sinr)
            }
        }
    } catch (_: Exception) { null }

    private fun nrValues(s: CellSignalStrengthNr): Triple<Int?, Int?, Int?> = Triple(
        CellMath.rsrp(s.ssRsrp) ?: CellMath.rsrp(s.csiRsrp),
        CellMath.rsrq(s.ssRsrq) ?: CellMath.rsrq(s.csiRsrq),
        CellMath.sinr(s.ssSinr) ?: CellMath.sinr(s.csiSinr),
    )

    private fun toReading(info: CellInfo): CellReading? = when (info) {
        is CellInfoLte -> {
            val id: CellIdentityLte = info.cellIdentity
            val s = info.cellSignalStrength
            CellReading(
                tech = CellTech.LTE,
                registered = info.isRegistered,
                rsrp = CellMath.rsrp(s.rsrp),
                rsrq = CellMath.rsrq(s.rsrq),
                sinr = CellMath.sinr(s.rssnr),
                pci = CellMath.pci(id.pci),
                cellId = CellMath.cellId(id.ci.toLong()),
                tac = CellMath.tac(id.tac),
                arfcn = CellMath.arfcn(id.earfcn),
                modemBands = id.bands.toList(),
                bandwidthKhz = CellMath.bandwidth(id.bandwidth),
                mcc = id.mccString, mnc = id.mncString,
                operator = id.operatorAlphaShort?.toString(),
            )
        }
        is CellInfoNr -> {
            val id = info.cellIdentity as CellIdentityNr
            val s = info.cellSignalStrength as CellSignalStrengthNr
            val (rsrp, rsrq, sinr) = nrValues(s)
            CellReading(
                tech = CellTech.NR,
                registered = info.isRegistered,
                rsrp = rsrp, rsrq = rsrq, sinr = sinr,
                pci = CellMath.pci(id.pci),
                cellId = CellMath.cellId(id.nci),
                tac = CellMath.tac(id.tac),
                arfcn = CellMath.arfcn(id.nrarfcn),
                modemBands = id.bands.toList(),
                mcc = id.mccString, mnc = id.mncString,
                operator = id.operatorAlphaShort?.toString(),
            )
        }
        else -> null
    }
}
