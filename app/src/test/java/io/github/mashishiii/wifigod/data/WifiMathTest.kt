package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiMathTest {
    @Test fun bands() {
        assertEquals(Band.GHZ_2_4, WifiMath.bandOf(2412))
        assertEquals(Band.GHZ_2_4, WifiMath.bandOf(2484))
        assertEquals(Band.GHZ_5, WifiMath.bandOf(5180))
        assertEquals(Band.GHZ_5, WifiMath.bandOf(5825))
        assertEquals(Band.GHZ_6, WifiMath.bandOf(5955))
        assertEquals(Band.GHZ_6, WifiMath.bandOf(7115))
        assertEquals(Band.OTHER, WifiMath.bandOf(60480))
    }

    @Test fun channels24() {
        assertEquals(1, WifiMath.channelOf(2412))
        assertEquals(6, WifiMath.channelOf(2437))
        assertEquals(13, WifiMath.channelOf(2472))
        assertEquals(14, WifiMath.channelOf(2484))
        assertNull(WifiMath.channelOf(2413))
    }

    @Test fun channels5() {
        assertEquals(36, WifiMath.channelOf(5180))
        assertEquals(100, WifiMath.channelOf(5500))
        assertEquals(165, WifiMath.channelOf(5825))
        assertEquals(177, WifiMath.channelOf(5885))
        assertEquals(184, WifiMath.channelOf(4920))
    }

    @Test fun channels6() {
        assertEquals(1, WifiMath.channelOf(5955))
        assertEquals(2, WifiMath.channelOf(5935))
        assertEquals(37, WifiMath.channelOf(6135))
        assertEquals(233, WifiMath.channelOf(7115))
    }

    @Test fun channelRoundTrip() {
        for (ch in 1..13) assertEquals(ch, WifiMath.channelOf(WifiMath.freqOf(Band.GHZ_2_4, ch)!!))
        for (ch in listOf(36, 40, 64, 100, 144, 149, 165)) assertEquals(ch, WifiMath.channelOf(WifiMath.freqOf(Band.GHZ_5, ch)!!))
        for (ch in listOf(1, 5, 37, 93, 233)) assertEquals(ch, WifiMath.channelOf(WifiMath.freqOf(Band.GHZ_6, ch)!!))
    }

    @Test fun widths() {
        assertEquals(20, WifiMath.widthMhzOf(0))
        assertEquals(40, WifiMath.widthMhzOf(1))
        assertEquals(80, WifiMath.widthMhzOf(2))
        assertEquals(160, WifiMath.widthMhzOf(3))
        assertEquals(160, WifiMath.widthMhzOf(4))
        assertEquals(320, WifiMath.widthMhzOf(5))
        assertNull(WifiMath.widthMhzOf(-1))
        assertEquals("80+80MHz", WifiMath.widthLabel(4))
        assertEquals("320MHz", WifiMath.widthLabel(5))
        assertEquals("---", WifiMath.widthLabel(null))
    }

    @Test fun standards() {
        assertEquals("Wi-Fi 4", WifiMath.standardLabel(4, Band.GHZ_2_4))
        assertEquals("Wi-Fi 5", WifiMath.standardLabel(5, Band.GHZ_5))
        assertEquals("Wi-Fi 6", WifiMath.standardLabel(6, Band.GHZ_5))
        assertEquals("Wi-Fi 6E", WifiMath.standardLabel(6, Band.GHZ_6))
        assertEquals("Wi-Fi 7", WifiMath.standardLabel(8, Band.GHZ_6))
        assertEquals("---", WifiMath.standardLabel(0, null))
    }

    @Test fun drawCenterUsesCenterFreqForWideChannels() {
        assertEquals(5210, WifiMath.drawCenter(5180, 5210, 2))
        assertEquals(5180, WifiMath.drawCenter(5180, 0, 2))
        assertEquals(2437, WifiMath.drawCenter(2437, 2437, 0))
    }

    @Test fun levels() {
        assertEquals(SignalLevel.STRONG, WifiMath.levelOf(-45))
        assertEquals(SignalLevel.STRONG, WifiMath.levelOf(-55))
        assertEquals(SignalLevel.GOOD, WifiMath.levelOf(-60))
        assertEquals(SignalLevel.FAIR, WifiMath.levelOf(-72))
        assertEquals(SignalLevel.WEAK, WifiMath.levelOf(-80))
    }

    @Test fun security() {
        assertEquals("WPA2", WifiMath.securityOf("[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"))
        assertEquals("WPA2/WPA3", WifiMath.securityOf("[RSN-PSK+SAE-CCMP][ESS]"))
        assertEquals("WPA3", WifiMath.securityOf("[RSN-SAE-CCMP][ESS][MFPR]"))
        assertEquals("OWE", WifiMath.securityOf("[RSN-OWE-CCMP][ESS]"))
        assertEquals("WPA2-Enterprise", WifiMath.securityOf("[WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS]"))
        assertEquals("WEP", WifiMath.securityOf("[WEP][ESS]"))
        assertEquals("オープン", WifiMath.securityOf("[ESS]"))
        assertEquals("WPA", WifiMath.securityOf("[WPA-PSK-TKIP][ESS]"))
    }
}
