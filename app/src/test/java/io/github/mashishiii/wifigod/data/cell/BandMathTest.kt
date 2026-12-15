package io.github.mashishiii.wifigod.data.cell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BandMathTest {
    @Test fun lteEarfcn() {
        assertEquals(2140.0, BandMath.lteDlMhz(300)!!, 1e-9)       // B1
        assertEquals(1, BandMath.lteBand(300))
        assertEquals(1835.0, BandMath.lteDlMhz(1500)!!, 1e-9)      // B3
        assertEquals(3, BandMath.lteBand(1500))
        assertEquals(942.5, BandMath.lteDlMhz(3625)!!, 1e-9)       // B8
        assertEquals(1485.9, BandMath.lteDlMhz(4850)!!, 1e-9)      // B11
        assertEquals(865.0, BandMath.lteDlMhz(5900)!!, 1e-9)       // B18
        assertEquals(875.0, BandMath.lteDlMhz(6000)!!, 1e-9)       // B19
        assertEquals(1505.9, BandMath.lteDlMhz(6550)!!, 1e-9)      // B21
        assertEquals(870.0, BandMath.lteDlMhz(8800)!!, 1e-9)       // B26
        assertEquals(778.0, BandMath.lteDlMhz(9410)!!, 1e-9)       // B28
        assertEquals(2531.0, BandMath.lteDlMhz(40000)!!, 1e-9)     // B41
        assertEquals(3441.0, BandMath.lteDlMhz(42000)!!, 1e-9)     // B42
        assertEquals(42, BandMath.lteBand(42000))
        assertNull(BandMath.lteDlMhz(70000))
        assertNull(BandMath.lteBand(9700))
    }

    @Test fun nrArfcn() {
        assertEquals(763.0, BandMath.nrMhz(152600)!!, 1e-9)            // 5 kHz ラスター
        assertEquals(3489.42, BandMath.nrMhz(632628)!!, 1e-9)          // 15 kHz ラスター
        assertEquals(3600.0, BandMath.nrMhz(640000)!!, 1e-9)
        assertEquals(4800.0, BandMath.nrMhz(720000)!!, 1e-9)
        assertEquals(28000.08, BandMath.nrMhz(2079167)!!, 1e-9)        // 60 kHz ラスター（ミリ波）
        assertNull(BandMath.nrMhz(-1))
        assertNull(BandMath.nrMhz(4_000_000))
    }

    @Test fun nrBandFromFrequency() {
        assertEquals(78, BandMath.nrBandOf(3650.0))   // ドコモ / au の n78
        assertEquals(77, BandMath.nrBandOf(3850.0))   // 楽天の n77
        assertEquals(77, BandMath.nrBandOf(4050.0))   // au の n77
        assertEquals(79, BandMath.nrBandOf(4550.0))   // ドコモの n79
        assertEquals(28, BandMath.nrBandOf(763.0))
        assertEquals(257, BandMath.nrBandOf(28000.0))   // 日本のミリ波は n257 として扱う
        assertEquals(257, BandMath.nrBandOf(29200.0))
        assertNull(BandMath.nrBandOf(5800.0))
    }

    @Test fun bandOfPrefersModemBands() {
        val fromArfcn = BandMath.bandOf(CellTech.NR, 665334)!!        // 3980.01 MHz → n77
        assertEquals("n77", fromArfcn.name)
        assertEquals(3980.01, fromArfcn.dlMhz!!, 1e-9)
        assertEquals("n78", BandMath.bandOf(CellTech.NR, 665334, listOf(78))!!.name)
        assertEquals("B3", BandMath.bandOf(CellTech.LTE, 1500)!!.name)
        assertEquals("B3", BandMath.bandOf(CellTech.LTE, null, listOf(3))!!.name)
        assertNull(BandMath.bandOf(CellTech.LTE, null))
        assertNull(BandMath.bandOf(CellTech.LTE, 9700))
    }
}
