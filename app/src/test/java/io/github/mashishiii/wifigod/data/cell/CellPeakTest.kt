package io.github.mashishiii.wifigod.data.cell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CellPeakTest {
    @Test fun lteTable() {
        assertEquals("約 150〜392 Mbps（目安）", CellPeak.estimate(CellTech.LTE, 20000))
        assertEquals("約 73.7〜196 Mbps（目安）", CellPeak.estimate(CellTech.LTE, 10000))
    }

    @Test fun nrTableAndScaling() {
        val s = CellPeak.estimate(CellTech.NR, 100000)!!
        assertEquals("約 2,337 Mbps（目安）", s)
        // 表に無い 30 MHz は 100 MHz から按分
        assertEquals(CellPeak.nrMbps(100000)!! * 0.3, CellPeak.nrMbps(30000)!!, 0.01)
    }

    @Test fun unknownBandwidthOmitsRow() {
        assertNull(CellPeak.estimate(CellTech.LTE, null))
        assertNull(CellPeak.estimate(CellTech.NR, null))
        assertNull(CellPeak.estimate(CellTech.LTE, 3000))
        assertNull(CellPeak.estimate(CellTech.NR, 200000))
    }

    @Test fun nrBandwidthFromServiceState() {
        assertEquals(100000, CellPeak.nrBandwidthFromServiceState(intArrayOf(20000, 100000)))
        assertEquals(80000, CellPeak.nrBandwidthFromServiceState(intArrayOf(80000)))
        assertNull(CellPeak.nrBandwidthFromServiceState(intArrayOf()))
        assertNull(CellPeak.nrBandwidthFromServiceState(null))
    }
}
