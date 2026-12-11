package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LatencyTest {
    @Test fun statsBasic() {
        val s = LatencyMath.stats(listOf(10.0, 12.0, null, 8.0))
        assertEquals(8.0, s.lastMs!!, 1e-9)
        assertEquals(10.0, s.avgMs!!, 1e-9)
        assertEquals(3.0, s.jitterMs!!, 1e-9) // |12-10|=2, |8-12|=4 → 3
        assertEquals(25.0, s.lossPct!!, 1e-9)
        assertEquals(4, s.attempts)
    }

    @Test fun statsEmptyAndAllLost() {
        val e = LatencyMath.stats(emptyList())
        assertNull(e.lastMs); assertNull(e.avgMs); assertNull(e.jitterMs); assertNull(e.lossPct)
        val lost = LatencyMath.stats(listOf(null, null))
        assertNull(lost.avgMs); assertNull(lost.jitterMs); assertNull(lost.lastMs)
        assertEquals(100.0, lost.lossPct!!, 1e-9)
    }

    @Test fun singleSampleHasNoJitter() {
        val s = LatencyMath.stats(listOf(5.0))
        assertNull(s.jitterMs)
        assertEquals(0.0, s.lossPct!!, 1e-9)
    }

    @Test fun windowKeepsLastN() {
        val w = LatencyWindow(3)
        listOf(1.0, 2.0, 3.0, 4.0).forEach(w::add)
        assertEquals(3, w.stats().attempts)
        assertEquals(3.0, w.stats().avgMs!!, 1e-9)
        w.clear()
        assertEquals(0, w.stats().attempts)
    }

    private fun st(vararg v: Double?) = LatencyMath.stats(v.toList())

    @Test fun bottleneck() {
        val good = st(3.0, 4.0, 3.0, 4.0)
        val ext = st(15.0, 16.0, 15.0, 17.0)
        assertEquals(Bottleneck.DISCONNECTED, LatencyMath.judge(false, good, ext))
        assertEquals(Bottleneck.MEASURING, LatencyMath.judge(true, st(3.0), ext))
        assertEquals(Bottleneck.GOOD, LatencyMath.judge(true, good, ext))
        assertEquals(Bottleneck.WIFI, LatencyMath.judge(true, st(40.0, 60.0, 50.0), ext))
        assertEquals(Bottleneck.WIFI, LatencyMath.judge(true, st(3.0, null, 3.0, 3.0), ext))
        assertEquals(Bottleneck.UPSTREAM, LatencyMath.judge(true, good, st(150.0, 160.0, 140.0)))
        assertEquals(Bottleneck.NO_INTERNET, LatencyMath.judge(true, good, st(null, null, null)))
        assertEquals(Bottleneck.WIFI_DOWN, LatencyMath.judge(true, st(null, null, null), st(null, null, null)))
    }

    @Test fun pingParse() {
        val out = "PING 192.168.1.1 (192.168.1.1) 56(84) bytes of data.\n64 bytes from 192.168.1.1: icmp_seq=1 ttl=64 time=3.42 ms\n"
        assertEquals(3.42, LatencyMath.parsePingMs(out)!!, 1e-9)
        assertEquals(12.0, LatencyMath.parsePingMs("time=12 ms")!!, 1e-9)
        assertEquals(1.0, LatencyMath.parsePingMs("time<1 ms")!!, 1e-9)
        assertNull(LatencyMath.parsePingMs("Request timeout"))
    }

    @Test fun scanThrottle() {
        val t = ScanThrottle()
        assertEquals(0L, t.waitMs(0))
        t.record(0); t.record(10_000); t.record(20_000)
        assertEquals(0L, t.waitMs(30_000))
        t.record(30_000)
        assertEquals(4, t.countInWindow(30_000))
        assertEquals(90_000L, t.waitMs(30_000))
        assertEquals(3, t.countInWindow(120_000))
        assertEquals(0L, t.waitMs(120_000))
    }
}
