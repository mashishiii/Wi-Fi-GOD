package io.github.mashishiii.wifigod.ui

import io.github.mashishiii.wifigod.data.cell.CellReading
import io.github.mashishiii.wifigod.data.cell.CellTech
import io.github.mashishiii.wifigod.data.cell.MobileSample
import io.github.mashishiii.wifigod.data.cell.MobileSnapshot
import io.github.mashishiii.wifigod.data.cell.PhonePermission
import io.github.mashishiii.wifigod.data.cell.Rat
import io.github.mashishiii.wifigod.data.cell.SimInfo
import io.github.mashishiii.wifigod.ui.mobile.MobileUiState
import kotlin.math.sin

/** モバイルタブの模擬データ（スクショ・レイアウトテスト用）。 */
object MobileSampleData {
    private val sims = listOf(SimInfo(1, 0, "docomo", "440-10"), SimInfo(2, 1, "Rakuten", "440-11"))
    private const val T0 = 1_797_345_947_000L

    private fun history(base: Int, pcis: List<Pair<Int, Int>>): List<MobileSample> = (0 until 120).map { i ->
        val pci = pcis.last { i >= it.first }.second
        MobileSample(T0 + i * 1000L, base + (6 * sin(i / 9.0)).toInt() - (if (i in 70..85) 8 else 0), 14 + (5 * sin(i / 13.0)).toInt(), pci)
    }

    val nsa = MobileUiState(
        sims = sims, selectedSubId = 1, running = true,
        snapshot = MobileSnapshot(
            rat = Rat.NR_NSA,
            serving = CellReading(CellTech.LTE, true, rsrp = -86, rsrq = -9, sinr = 17, pci = 241, cellId = 123_456_789, tac = 4711, arfcn = 1500, bandwidthKhz = 20000, mcc = "440", mnc = "10"),
            nrLeg = CellReading(CellTech.NR, false, rsrp = -97, rsrq = -11, sinr = 12),
            neighbours = listOf(
                CellReading(CellTech.NR, false, rsrp = -97, pci = 512, arfcn = 643334),
                CellReading(CellTech.LTE, false, rsrp = -99, pci = 88, arfcn = 300),
                CellReading(CellTech.LTE, false, rsrp = -104, pci = 302, arfcn = 6000),
                CellReading(CellTech.LTE, false, rsrp = -112, pci = 17, arfcn = 9410),
            ),
            operatorName = "NTT DOCOMO", networkPlmn = "44010",
        ),
        history = history(-88, listOf(0 to 117, 46 to 241, 92 to 302, 101 to 241)),
    )

    val sim2 = MobileUiState(
        sims = sims, selectedSubId = 2, running = true,
        snapshot = MobileSnapshot(
            rat = Rat.LTE,
            serving = CellReading(CellTech.LTE, true, rsrp = -101, rsrq = -14, sinr = 4, pci = 37, cellId = 987_654_321, tac = 210, arfcn = 1800, bandwidthKhz = 20000, mcc = "440", mnc = "11"),
            neighbours = listOf(
                CellReading(CellTech.LTE, false, rsrp = -106, pci = 211, arfcn = 1800),
                CellReading(CellTech.LTE, false, rsrp = -108, pci = 455, arfcn = 5900),
                CellReading(CellTech.NR, false, rsrp = -116, pci = 600, arfcn = 656668),
            ),
            operatorName = "Rakuten", networkPlmn = "44011",
        ),
        history = history(-102, listOf(0 to 211, 60 to 37)),
    )

    val denied = MobileUiState(phoneState = PhonePermission.DENIED, snapshot = nsa.snapshot.copy(rat = Rat.LTE, nrLeg = null))
}
