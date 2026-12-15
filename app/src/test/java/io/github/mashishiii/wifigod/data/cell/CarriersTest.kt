package io.github.mashishiii.wifigod.data.cell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarriersTest {
    @Test fun plmnToCarrier() {
        assertEquals(JpCarrier.DOCOMO, Carriers.of("440", "10"))
        assertEquals(JpCarrier.RAKUTEN, Carriers.of("440", "11"))
        assertEquals(JpCarrier.SOFTBANK, Carriers.of("440", "20"))
        assertEquals(JpCarrier.SOFTBANK, Carriers.of("440", "00"))
        assertEquals(JpCarrier.AU, Carriers.of("440", "51"))
        assertEquals(JpCarrier.RAKUTEN, Carriers.ofPlmn("44011"))
        assertNull(Carriers.of("310", "260"))
        assertNull(Carriers.ofPlmn("4401"))
        assertNull(Carriers.of(null, null))
    }

    @Test fun labels() {
        val b3 = BandMath.bandOf(CellTech.LTE, 1500)
        val n78 = BandMath.bandOf(CellTech.NR, 640000)
        assertEquals("楽天 B3", Carriers.label(JpCarrier.RAKUTEN, b3))
        assertEquals("ドコモ n78", Carriers.label(JpCarrier.DOCOMO, n78))
        assertEquals("ソフトバンク B3", Carriers.label(JpCarrier.SOFTBANK, b3))
        assertEquals("au B18", Carriers.label(JpCarrier.AU, BandMath.bandOf(CellTech.LTE, 5900)))
        // 楽天の割り当てに無い B18（au ローミング）は素のバンド名
        assertEquals("B18", Carriers.label(JpCarrier.RAKUTEN, BandMath.bandOf(CellTech.LTE, 5900)))
        assertEquals("n78", Carriers.label(null, n78))
        assertNull(Carriers.label(JpCarrier.DOCOMO, null))
    }

    @Test fun snapshotLabelUsesNetworkPlmn() {
        val serving = CellReading(CellTech.LTE, registered = true, arfcn = 1500, mcc = "440", mnc = "11")
        assertEquals("楽天 B3", MobileSnapshot(serving = serving).servingLabel)
        assertEquals("楽天 B3", MobileSnapshot(serving = serving.copy(mcc = null, mnc = null), networkPlmn = "44011").servingLabel)
        assertEquals("440-11", serving.plmn)
    }
}
