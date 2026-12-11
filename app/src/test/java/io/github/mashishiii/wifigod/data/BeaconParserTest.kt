package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeaconParserTest {
    private fun b(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test fun qbssLoad() {
        // 端末 0x0102 = 258 台、使用率 128/255 = 50%
        val info = BeaconParser.parse(listOf(Ie(11, b(0x02, 0x01, 128, 0x00, 0x00))))
        assertEquals(258, info.stationCount)
        assertEquals(50, info.channelUtilizationPct)
    }

    @Test fun qbssLoadExtremes() {
        assertEquals(100, BeaconParser.parse(listOf(Ie(11, b(0, 0, 255, 0, 0)))).channelUtilizationPct)
        assertEquals(0, BeaconParser.parse(listOf(Ie(11, b(0, 0, 0, 0, 0)))).channelUtilizationPct)
        assertEquals(65535, BeaconParser.parse(listOf(Ie(11, b(0xFF, 0xFF, 0, 0, 0)))).stationCount)
    }

    @Test fun roamingFlags() {
        val info = BeaconParser.parse(
            listOf(
                Ie(54, b(0x12, 0x34, 0x01)),
                Ie(70, b(0x73, 0x00, 0x00, 0x00, 0x00)),
                Ie(127, b(0x04, 0x00, 0x08, 0x00)), // bit 19 = 3 バイト目の 0x08
            ),
        )
        assertTrue(info.dot11r)
        assertTrue(info.dot11k)
        assertTrue(info.dot11v)
    }

    @Test fun extCapsWithoutBssTransition() {
        val info = BeaconParser.parse(listOf(Ie(127, b(0xFF, 0xFF, 0xF7, 0xFF))))
        assertFalse(info.dot11v)
    }

    @Test fun shortAndBrokenElementsAreIgnored() {
        val info = BeaconParser.parse(
            listOf(
                Ie(11, b(0x01, 0x00)), // QBSS が短い
                Ie(54, b(0x12)), // MDE が短い
                Ie(70, ByteArray(0)), // 中身なし
                Ie(127, b(0x04, 0x00)), // bit 19 まで届かない
                Ie(0, b(0x41, 0x42)),
            ),
        )
        assertNull(info.stationCount)
        assertNull(info.channelUtilizationPct)
        assertFalse(info.dot11r)
        assertFalse(info.dot11k)
        assertFalse(info.dot11v)
    }

    @Test fun noElements() {
        assertEquals(BeaconInfo(), BeaconParser.parse(emptyList()))
    }

    @Test fun splitRawBytes() {
        val raw = b(0, 3, 0x41, 0x42, 0x43, 11, 5, 1, 0, 51, 0, 0, 127, 10, 1)
        val ies = BeaconParser.split(raw)
        assertEquals(2, ies.size) // 最後の 127 は長さが足りないので捨てる
        assertEquals(11, ies[1].id)
        assertEquals(20, BeaconParser.parse(ies).channelUtilizationPct)
    }

    @Test fun splitTruncatedHeader() {
        assertTrue(BeaconParser.split(b(11)).isEmpty())
        assertTrue(BeaconParser.split(ByteArray(0)).isEmpty())
    }
}
