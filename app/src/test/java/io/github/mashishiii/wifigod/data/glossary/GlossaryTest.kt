package io.github.mashishiii.wifigod.data.glossary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlossaryTest {
    @Test fun everyTermHasOneEntry() {
        assertEquals(Term.entries.toSet(), Glossary.entries.map { it.term }.toSet())
        assertEquals(Term.entries.size, Glossary.entries.size)
        Glossary.entries.forEach { assertTrue(it.term.name, it.body.length > 30) }
    }

    @Test fun rssiScale() {
        assertEquals(Level.EXCELLENT, Scales.RSSI.level(-45.0))
        assertEquals(Level.EXCELLENT, Scales.RSSI.level(-50.0))
        assertEquals(Level.GOOD, Scales.RSSI.level(-67.0))
        assertEquals(Level.FAIR, Scales.RSSI.level(-70.0))
        assertEquals(Level.POOR, Scales.RSSI.level(-75.0))
        assertEquals(Level.BAD, Scales.RSSI.level(-85.0))
    }

    @Test fun cellularScales() {
        assertEquals(Level.EXCELLENT, Scales.RSRP.level(-75.0))
        assertEquals(Level.GOOD, Scales.RSRP.level(-85.0))
        assertEquals(Level.FAIR, Scales.RSRP.level(-95.0))
        assertEquals(Level.POOR, Scales.RSRP.level(-110.0))
        assertEquals(Level.GOOD, Scales.RSRQ.level(-8.0))
        assertEquals(Level.FAIR, Scales.RSRQ.level(-12.0))
        assertEquals(Level.POOR, Scales.RSRQ.level(-17.0))
        assertEquals(Level.BAD, Scales.RSRQ.level(-22.0))
        assertEquals(Level.EXCELLENT, Scales.SINR.level(25.0))
        assertEquals(Level.GOOD, Scales.SINR.level(15.0))
        assertEquals(Level.FAIR, Scales.SINR.level(5.0))
        assertEquals(Level.BAD, Scales.SINR.level(-3.0))
    }

    @Test fun lowerIsBetterScales() {
        assertEquals(Level.EXCELLENT, Scales.UTILIZATION.level(10.0))
        assertEquals(Level.FAIR, Scales.UTILIZATION.level(45.0))
        assertEquals(Level.BAD, Scales.UTILIZATION.level(75.0))
        assertEquals(Level.EXCELLENT, Scales.LATENCY.level(12.0))
        assertEquals(Level.FAIR, Scales.LATENCY.level(80.0))
        assertEquals(Level.BAD, Scales.LATENCY.level(200.0))
        assertEquals(Level.POOR, Scales.JITTER.level(20.0))
    }

    @Test fun scalesEndWithCatchAll() {
        Glossary.entries.flatMap { it.scales }.forEach { s ->
            assertEquals(s.title, null, s.bands.last().bound)
            val bounds = s.bands.mapNotNull { it.bound }
            assertEquals(s.title, if (s.higherIsBetter) bounds.sortedDescending() else bounds.sorted(), bounds)
        }
    }
}
