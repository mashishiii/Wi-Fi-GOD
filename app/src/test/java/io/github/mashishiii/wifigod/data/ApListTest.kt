package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ApListTest {
    private fun ap(ssid: String, rssi: Int, freq: Int) = ApInfo(ssid, ssid, "", rssi, freq, freq, 0, "WPA2", 6)
    private val aps = listOf(ap("a", -70, 5180), ap("b", -40, 2437), ap("c", -55, 5955), ap("d", -60, 2412))

    @Test fun sortBySignal() = assertEquals(listOf("b", "c", "d", "a"), aps.filterSort(BandFilter.ALL, SortOrder.SIGNAL).map { it.ssid })

    @Test fun sortByChannel() = assertEquals(listOf("d", "b", "a", "c"), aps.filterSort(BandFilter.ALL, SortOrder.CHANNEL).map { it.ssid })

    @Test fun filterBand() {
        assertEquals(listOf("b", "d"), aps.filterSort(BandFilter.B24, SortOrder.SIGNAL).map { it.ssid })
        assertEquals(listOf("a"), aps.filterSort(BandFilter.B5, SortOrder.SIGNAL).map { it.ssid })
        assertEquals(listOf("c"), aps.filterSort(BandFilter.B6, SortOrder.SIGNAL).map { it.ssid })
    }
}
