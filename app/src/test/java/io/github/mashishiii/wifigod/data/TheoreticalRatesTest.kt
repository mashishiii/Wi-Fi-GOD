package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TheoreticalRatesTest {
    private val base = ConnectionInfo(connected = true, ssid = "X", freqMhz = 6135, widthCode = WifiMath.WIDTH_160, standard = WifiMath.STD_11AX)

    @Test fun prefersLargerOfDeviceMaxSpeeds() {
        val r = TheoreticalRates.of(base.copy(maxSupportedTxMbps = 2402, maxSupportedRxMbps = 2402))!!
        assertEquals(2402, r.phyMbps)
        assertFalse(r.estimated)
        assertEquals("理論最大 2,402 Mbps", r.maxLine)
        // 2402 × 0.6 = 1441.2、× 0.7 = 1681.4
        assertEquals(1441, r.effectiveLow)
        assertEquals(1681, r.effectiveHigh)
        assertEquals("実効目安 約1,441〜1,681 Mbps", r.effectiveLine)
    }

    @Test fun showsBothWhenTxAndRxDiffer() {
        val r = TheoreticalRates.of(base.copy(maxSupportedTxMbps = 1201, maxSupportedRxMbps = 2402))!!
        assertEquals(2402, r.phyMbps)
        assertEquals("理論最大 Tx 1,201 Mbps / Rx 2,402 Mbps", r.maxLine)
    }

    @Test fun oneSidedDeviceValue() {
        val r = TheoreticalRates.of(base.copy(maxSupportedTxMbps = -1, maxSupportedRxMbps = 866))!!
        assertEquals(866, r.phyMbps)
        assertEquals("理論最大 866 Mbps", r.maxLine)
    }

    @Test fun fallsBackToTableWith2Streams() {
        // Wi-Fi 6E・160MHz・2SS = 2402
        val r = TheoreticalRates.of(base.copy(maxSupportedTxMbps = -1, maxSupportedRxMbps = null))!!
        assertTrue(r.estimated)
        assertEquals(2402, r.phyMbps)
        assertTrue(r.effectiveLine.endsWith("（2ストリーム想定）"))
        // Wi-Fi 6・80MHz・2SS = 1201
        val w6 = TheoreticalRates.of(ConnectionInfo(connected = true, freqMhz = 5180, widthCode = WifiMath.WIDTH_80, standard = WifiMath.STD_11AX))!!
        assertEquals(1201, w6.phyMbps)
        // Wi-Fi 5・80MHz・2SS = 867
        val w5 = TheoreticalRates.of(ConnectionInfo(connected = true, freqMhz = 5180, widthCode = WifiMath.WIDTH_80, standard = WifiMath.STD_11AC))!!
        assertEquals(867, w5.phyMbps)
    }

    @Test fun disconnectedOrUnknownIsNull() {
        assertNull(TheoreticalRates.of(ConnectionInfo(connected = false, maxSupportedTxMbps = 2402)))
        // 規格が分からない
        assertNull(TheoreticalRates.of(ConnectionInfo(connected = true, freqMhz = 5180, widthCode = WifiMath.WIDTH_80)))
        // 帯域幅が分からない
        assertNull(TheoreticalRates.of(ConnectionInfo(connected = true, freqMhz = 5180, standard = WifiMath.STD_11AX)))
        // レガシー（a/b/g）は表に無い
        assertNull(TheoreticalRates.of(ConnectionInfo(connected = true, freqMhz = 2412, widthCode = WifiMath.WIDTH_20, standard = WifiMath.STD_LEGACY)))
    }

    @Test fun genMapping() {
        assertEquals(WifiGen.WIFI6E, TheoreticalRates.genOf(WifiMath.STD_11AX, Band.GHZ_6))
        assertEquals(WifiGen.WIFI6, TheoreticalRates.genOf(WifiMath.STD_11AX, Band.GHZ_5))
        assertEquals(WifiGen.WIFI7, TheoreticalRates.genOf(WifiMath.STD_11BE, Band.GHZ_5))
        assertEquals(WifiGen.WIFI4, TheoreticalRates.genOf(WifiMath.STD_11N, Band.GHZ_2_4))
    }
}
