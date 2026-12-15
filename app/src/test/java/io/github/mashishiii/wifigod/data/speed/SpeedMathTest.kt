package io.github.mashishiii.wifigod.data.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedMathTest {
    private fun iv(s: Double, e: Double, mbps: Double, omitted: Boolean = false) = IperfEvent.Interval(s, e, mbps, null, omitted)

    @Test fun summaryUsesEndForAverageAndSkipsShortAndOmitted() {
        val list = listOf(iv(0.0, 1.0, 400.0, omitted = true), iv(1.0, 2.0, 500.0), iv(2.0, 3.0, 300.0), iv(3.0, 3.2, 50.0))
        val s = SpeedMath.summarize(list, 420.0)
        assertEquals(420.0, s.avgMbps!!, 1e-9)
        assertEquals(500.0, s.maxMbps!!, 1e-9)
        assertEquals(300.0, s.minMbps!!, 1e-9) // 0.2 秒の端数 50 は最小に使わない
    }

    @Test fun summaryFallsBackToTimeWeightedMean() {
        val s = SpeedMath.summarize(listOf(iv(0.0, 1.0, 100.0), iv(1.0, 2.0, 300.0), iv(2.0, 2.5, 600.0)), null)
        assertEquals((100.0 + 300.0 + 300.0) / 2.5, s.avgMbps!!, 1e-9)
        assertEquals(600.0, s.maxMbps!!, 1e-9)
    }

    @Test fun summaryEmpty() {
        val s = SpeedMath.summarize(emptyList(), null)
        assertNull(s.avgMbps); assertNull(s.maxMbps); assertNull(s.minMbps)
    }

    @Test fun efficiency() {
        assertEquals(50.0, SpeedMath.efficiencyPct(600.0, 1200)!!, 1e-9)
        assertEquals(125.0, SpeedMath.efficiencyPct(250.0, 200)!!, 1e-9)
        assertNull(SpeedMath.efficiencyPct(600.0, null))
        assertNull(SpeedMath.efficiencyPct(600.0, 0))
        assertNull(SpeedMath.efficiencyPct(null, 1200))
    }

    @Test fun efficiencyUsesRxForDownAndTxForUp() {
        val radio = RadioSnapshot(txMbps = 1000, rxMbps = 2000)
        assertEquals(2000, radio.linkFor(Direction.DOWN))
        assertEquals(1000, radio.linkFor(Direction.UP))
        val r = DirResult(Direction.DOWN, avgMbps = 900.0, linkMbps = radio.linkFor(Direction.DOWN))
        assertEquals(45.0, r.efficiencyPct!!, 1e-9)
    }

    @Test fun medianLink() {
        assertEquals(1200, SpeedMath.medianLink(listOf(1200, null, 866, 1441)))
        assertEquals(1033, SpeedMath.medianLink(listOf(866, 1200)))
        assertNull(SpeedMath.medianLink(listOf(null, 0, -1)))
    }

    @Test fun scaleMax() {
        assertEquals(50.0, SpeedMath.scaleMax(null), 0.0)
        assertEquals(1000.0, SpeedMath.scaleMax(866.0, 400.0), 0.0)
        assertEquals(2000.0, SpeedMath.scaleMax(1921.0), 0.0)
        assertEquals(12000.0, SpeedMath.scaleMax(11500.0), 0.0)
    }

    @Test fun format() {
        assertEquals("612", SpeedMath.fmt(612.4))
        assertEquals("48.3", SpeedMath.fmt(48.26))
        assertNull(SpeedMath.fmt(null))
    }
}
