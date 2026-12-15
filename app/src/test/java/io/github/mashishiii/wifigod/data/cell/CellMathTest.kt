package io.github.mashishiii.wifigod.data.cell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CellMathTest {
    private val U = CellMath.UNAVAILABLE

    @Test fun sanitize() {
        assertEquals(-95, CellMath.rsrp(-95))
        assertNull(CellMath.rsrp(U))
        assertNull(CellMath.rsrp(-200))
        assertEquals(-11, CellMath.rsrq(-11))
        assertNull(CellMath.rsrq(U))
        assertEquals(18, CellMath.sinr(18))
        assertNull(CellMath.sinr(U))
        assertEquals(503, CellMath.pci(503))
        assertNull(CellMath.pci(1008))
        assertNull(CellMath.cellId(Long.MAX_VALUE))
        assertEquals(123456789L, CellMath.cellId(123456789L))
        assertNull(CellMath.bandwidth(U))
        assertEquals(20000, CellMath.bandwidth(20000))
    }

    @Test fun rat() {
        val lte = CellReading(CellTech.LTE, true)
        val nr = CellReading(CellTech.NR, true)
        assertEquals(Rat.LTE, CellMath.decideRat(lte, 0, 13))
        assertEquals(Rat.LTE, CellMath.decideRat(lte, 1, 13))      // LTE_CA
        assertEquals(Rat.NR_NSA, CellMath.decideRat(lte, 3, 13))   // NR_NSA
        assertEquals(Rat.NR_NSA, CellMath.decideRat(lte, 5, 13))   // NR_ADVANCED
        assertEquals(Rat.NR_SA, CellMath.decideRat(nr, null, null))
        assertEquals(Rat.NR_SA, CellMath.decideRat(lte, null, CellMath.NETWORK_TYPE_NR))
        assertEquals(Rat.UNKNOWN, CellMath.decideRat(null, null, null))
    }

    @Test fun handovers() {
        val s = listOf(101, 101, null, 101, 205, 205, 101).mapIndexed { i, p -> MobileSample(i.toLong(), -90, 10, p) }
        assertEquals(listOf(4, 6), CellMath.handovers(s))
        assertEquals(emptyList<Int>(), CellMath.handovers(emptyList()))
    }

    @Test fun neighbours() {
        val all = listOf(
            CellReading(CellTech.LTE, true, rsrp = -80, pci = 1),
            CellReading(CellTech.LTE, false, rsrp = -105, pci = 2),
            CellReading(CellTech.NR, false, rsrp = -92, pci = 3),
            CellReading(CellTech.LTE, false, rsrp = null, pci = 4),
        )
        assertEquals(listOf(3, 2, 4), CellMath.neighboursSorted(all).map { it.pci })
    }
}
