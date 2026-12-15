package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhyRateTest {
    @Test fun knownWifiRates() {
        assertEquals(1201.0, PhyRate.wifiMbps(WifiGen.WIFI6, 80, 2)!!, 0.5)
        assertEquals(867.0, PhyRate.wifiMbps(WifiGen.WIFI5, 80, 2)!!, 0.5)
        assertEquals(5765.0, PhyRate.wifiMbps(WifiGen.WIFI7, 320, 2)!!, 0.5)
    }

    @Test fun moreReferenceValues() {
        assertEquals(72.2, PhyRate.wifiMbps(WifiGen.WIFI4, 20, 1)!!, 0.1)
        assertEquals(150.0, PhyRate.wifiMbps(WifiGen.WIFI4, 40, 1)!!, 0.1)
        assertEquals(600.0, PhyRate.wifiMbps(WifiGen.WIFI4, 40, 4)!!, 0.1)
        assertEquals(1733.3, PhyRate.wifiMbps(WifiGen.WIFI5, 160, 2)!!, 0.1)
        assertEquals(86.7, PhyRate.wifiMbps(WifiGen.WIFI5, 20, 1)!!, 0.1)     // MCS8
        assertEquals(288.9, PhyRate.wifiMbps(WifiGen.WIFI5, 20, 3)!!, 0.1)    // MCS9
        assertEquals(143.4, PhyRate.wifiMbps(WifiGen.WIFI6, 20, 1)!!, 0.1)
        assertEquals(2401.96, PhyRate.wifiMbps(WifiGen.WIFI6E, 160, 2)!!, 0.1)
        assertEquals(11529.4, PhyRate.wifiMbps(WifiGen.WIFI7, 320, 4)!!, 0.1)
    }

    @Test fun outOfStandard() {
        assertNull(PhyRate.wifiMbps(WifiGen.WIFI4, 80, 2))
        assertNull(PhyRate.wifiMbps(WifiGen.WIFI6, 320, 2))
        assertNull(PhyRate.wifiMbps(WifiGen.WIFI7, 80, 5))
        assertEquals("規格外", PhyRate.fmt(null))
        assertEquals("5,765", PhyRate.fmt(5764.7))
    }

    @Test fun nrAndLteGuidance() {
        assertEquals(2337.0, PhyRate.nrPeakMbps(100)!!, 1.0)
        assertEquals(1168.0, PhyRate.nrPeakMbps(100, layers = 2)!!, 1.0)
        assertEquals(436.6, PhyRate.nrPeakMbps(20)!!, 1.0)
        assertNull(PhyRate.nrPeakMbps(30))
        assertEquals(149.8, PhyRate.LTE_PEAK[20]!!.first, 0.01)
        assertEquals(listOf(5, 10, 15, 20), PhyRate.LTE_PEAK.keys.toList())
    }
}
