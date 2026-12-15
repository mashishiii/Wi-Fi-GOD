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
        // v0.3.1: キャリアの主なバンド一覧に無くても、キャリアが分かっていればキャリア名をつける
        assertEquals("楽天 B18", Carriers.label(JpCarrier.RAKUTEN, BandMath.bandOf(CellTech.LTE, 5900)))
        assertEquals("au B3", Carriers.label(JpCarrier.AU, b3))
        assertEquals("n78", Carriers.label(null, n78))
        assertNull(Carriers.label(JpCarrier.DOCOMO, null))
    }

    @Test fun snapshotLabelUsesNetworkPlmn() {
        val serving = CellReading(CellTech.LTE, registered = true, arfcn = 1500, mcc = "440", mnc = "11")
        assertEquals("楽天 B3", MobileSnapshot(serving = serving).servingLabel)
        assertEquals("楽天 B3", MobileSnapshot(serving = serving.copy(mcc = null, mnc = null), networkPlmn = "44011").servingLabel)
        assertEquals("440-11", serving.plmn)
    }

    /** v0.3.0 の不具合: au（440-51）の在圏 LTE B3 が「B3」とだけ出ていた（周辺セルは「au B18」）。 */
    @Test fun auServingB3HasCarrierPrefix() {
        val serving = CellReading(CellTech.LTE, registered = true, arfcn = 1500, bandwidthKhz = 20000)
        val neighbours = listOf(
            CellReading(CellTech.LTE, registered = false, arfcn = 5900),
            CellReading(CellTech.LTE, registered = false, arfcn = 300),
        )
        val snap = MobileSnapshot(rat = Rat.NR_NSA, serving = serving, neighbours = neighbours, networkPlmn = "44051")
        assertEquals(JpCarrier.AU, snap.carrier)
        assertEquals("au B3", snap.servingLabel)
        assertEquals(listOf("au B18", "au B1"), neighbours.map { snap.labelOf(it) })
        // セル自身の PLMN から分かるときも同じ
        assertEquals("au B3", MobileSnapshot(serving = serving.copy(mcc = "440", mnc = "51")).servingLabel)
    }
}
