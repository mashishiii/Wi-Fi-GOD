package io.github.mashishiii.wifigod.data.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class LanTargetTest {
    private fun ip(s: String) = LanTarget.parseLiteral(s)!!

    @Test fun privateRanges() {
        listOf("10.0.0.1", "10.255.255.254", "172.16.0.1", "172.31.255.1", "192.168.0.1", "192.168.10.20", "169.254.1.2", "fe80::1", "fd12:3456::1", "fc00::1")
            .forEach { assertTrue(it, LanTarget.isPrivate(ip(it))) }
    }

    @Test fun nonPrivateRanges() {
        listOf("1.1.1.1", "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1", "100.64.0.1", "127.0.0.1", "0.0.0.0", "255.255.255.255", "2001:db8::1", "::1")
            .forEach { assertFalse(it, LanTarget.isPrivate(ip(it))) }
    }

    @Test fun validateLiterals() {
        assertEquals(LanTarget.Result.Ok("192.168.10.20"), LanTarget.validate(" 192.168.10.20 "))
        assertEquals(LanTarget.Result.Ok("fe80::1"), LanTarget.validate("[fe80::1]"))
        assertTrue(LanTarget.validate("1.1.1.1") is LanTarget.Result.Invalid)
        assertTrue(LanTarget.validate("192.168.1.300") is LanTarget.Result.Invalid)
        assertTrue(LanTarget.validate("") is LanTarget.Result.Invalid)
    }

    @Test fun hostnamesOtherThanLocalAreRejectedWithoutLookup() {
        var called = false
        val r = LanTarget.validate("speedtest.example.com") { called = true; emptyList() }
        assertTrue(r is LanTarget.Result.Invalid)
        assertFalse(called)
        assertTrue(LanTarget.validate(".local") { called = true; emptyList() } is LanTarget.Result.Invalid)
        assertFalse(called)
    }

    @Test fun mdnsNamesMustResolvePrivate() {
        val v6 = ByteArray(16).also { it[0] = 0xfe.toByte(); it[1] = 0x80.toByte(); it[15] = 1 }
        val nas = listOf(
            InetAddress.getByAddress("nas.local", v6),
            InetAddress.getByAddress("nas.local", byteArrayOf(192.toByte(), 168.toByte(), 10, 5)),
        )
        assertEquals(LanTarget.Result.Ok("192.168.10.5"), LanTarget.validate("NAS.local") { nas })
        val mixed = nas + InetAddress.getByAddress("nas.local", byteArrayOf(8, 8, 8, 8))
        assertTrue(LanTarget.validate("nas.local") { mixed } is LanTarget.Result.Invalid)
        assertTrue(LanTarget.validate("nas.local") { emptyList() } is LanTarget.Result.Invalid)
        assertTrue(LanTarget.validate("nas.local") { throw java.net.UnknownHostException() } is LanTarget.Result.Invalid)
    }

    @Test fun port() {
        assertEquals(5201, LanTarget.parsePort("5201"))
        assertEquals(1, LanTarget.parsePort(" 1 "))
        assertNull(LanTarget.parsePort("0"))
        assertNull(LanTarget.parsePort("65536"))
        assertNull(LanTarget.parsePort("abc"))
    }

    @Test fun subnetHint() {
        assertEquals("192.168.10.", LanTarget.subnetHint("192.168.10.1"))
        assertEquals("10.0.0.", LanTarget.subnetHint("10.0.0.1"))
        assertNull(LanTarget.subnetHint("100.64.0.1"))
        assertNull(LanTarget.subnetHint(null))
        assertNull(LanTarget.subnetHint("fe80::1"))
    }
}
