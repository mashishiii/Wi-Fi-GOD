package io.github.mashishiii.wifigod.data.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IperfParserTest {
    private fun res(name: String): String =
        javaClass.classLoader!!.getResource("iperf/" + name)!!.readText()

    private fun stream(name: String) = res(name).lines().mapNotNull { IperfParser.parseLine(it) }

    @Test fun downStreamHasStartIntervalsAndEnd() {
        val ev = stream("down-stream.ndjson")
        val start = ev.first() as IperfEvent.Start
        assertEquals(true, start.reverse)
        assertEquals(1, start.numStreams)
        assertEquals(2, start.durationSec)
        assertEquals("iperf 3.22.1", start.version)
        val iv = ev.filterIsInstance<IperfEvent.Interval>()
        assertEquals(2, iv.size)
        assertEquals(51767.898, iv[0].mbps, 0.01)
        assertEquals(1.001059, iv[0].seconds, 1e-6)
        assertNull(iv[0].retransmits) // 受信側の区間には retransmits が無い
        val end = ev.last() as IperfEvent.End
        assertEquals(50478.927, end.receivedMbps!!, 0.01)
        assertEquals(50478.320, end.sentMbps!!, 0.01)
        assertEquals(0, end.retransmits)
        assertEquals(end.receivedMbps, end.mbps)
    }

    @Test fun uploadWithParallelStreamsUsesSum() {
        val ev = stream("up-p2-stream.ndjson")
        assertEquals(2, (ev.first() as IperfEvent.Start).numStreams)
        assertEquals(false, (ev.first() as IperfEvent.Start).reverse)
        val iv = ev.filterIsInstance<IperfEvent.Interval>()
        assertTrue(iv.size >= 2)
        assertTrue(iv.all { it.retransmits != null && !it.omitted })
        val end = ev.filterIsInstance<IperfEvent.End>().single()
        assertTrue(end.receivedMbps!! > 0)
        assertTrue(end.retransmits!! >= 0)
    }

    @Test fun nonStreamDocumentIsParsed() {
        val ev = IperfParser.parseDocument(res("up-p2-document.json"))
        assertTrue(ev.first() is IperfEvent.Start)
        assertEquals(3, ev.filterIsInstance<IperfEvent.Interval>().size)
        assertEquals(1, ev.filterIsInstance<IperfEvent.End>().size)
    }

    @Test fun refusedDocumentGivesError() {
        val ev = IperfParser.parseDocument(res("refused.json"))
        val err = ev.filterIsInstance<IperfEvent.Error>().single()
        assertEquals(ErrorKind.REFUSED, IperfParser.classify(err.message))
        assertTrue(ev.none { it is IperfEvent.End }) // 空の end は結果にしない
    }

    @Test fun streamErrorLine() {
        val e = IperfParser.parseLine("""{"event":"error","data":"unable to connect to server - server may have stopped running or use a different port, firewall issue, etc.: Connection timed out"}""")
        assertTrue(e is IperfEvent.Error)
        assertEquals(ErrorKind.TIMEOUT, IperfParser.classify((e as IperfEvent.Error).message))
        assertNull(IperfParser.parseLine("""{"event":"end","data":{}}"""))
    }

    @Test fun omittedIntervalFlag() {
        val e = IperfParser.parseLine("""{"event":"interval","data":{"streams":[],"sum":{"start":0,"end":1,"seconds":1,"bytes":1,"bits_per_second":8000000,"omitted":true,"sender":true}}}""") as IperfEvent.Interval
        assertTrue(e.omitted)
        assertEquals(8.0, e.mbps, 1e-9)
    }

    @Test fun garbageIsIgnored() {
        assertNull(IperfParser.parseLine(""))
        assertNull(IperfParser.parseLine("iperf3: error - something"))
        assertNull(IperfParser.parseLine("{not json"))
        assertNull(IperfParser.parseLine("""{"event":"server_output_text","data":"x"}"""))
        assertNull(IperfParser.parseLine("""{"event":"interval","data":{"streams":[]}}"""))
        assertTrue(IperfParser.parseDocument("garbage").isEmpty())
    }

    @Test fun classifyErrors() {
        assertEquals(ErrorKind.UNREACHABLE, IperfParser.classify("unable to connect to server: No route to host"))
        assertEquals(ErrorKind.UNREACHABLE, IperfParser.classify("unable to connect to server: Network is unreachable"))
        assertEquals(ErrorKind.BUSY, IperfParser.classify("the server is busy running a test. try again later"))
        assertEquals(ErrorKind.OTHER, IperfParser.classify("parameter error"))
        assertTrue(ErrorKind.REFUSED.showGuide && ErrorKind.TIMEOUT.showGuide && ErrorKind.UNREACHABLE.showGuide)
        assertFalse(ErrorKind.BUSY.showGuide || ErrorKind.OTHER.showGuide)
    }

    @Test fun runnerArgs() {
        assertEquals(
            listOf("-c", "192.168.10.20", "-p", "5201", "-t", "10", "-P", "4", "-i", "1", "-R", "-J", "--json-stream", "--forceflush", "--connect-timeout", "3000"),
            IperfRunner.args("192.168.10.20", 5201, Direction.DOWN, 10, 4),
        )
        assertFalse("-R" in IperfRunner.args("192.168.10.20", 5201, Direction.UP, 5, 1))
    }
}
