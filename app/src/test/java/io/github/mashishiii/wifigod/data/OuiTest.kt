package io.github.mashishiii.wifigod.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OuiTest {
    private val dict = OuiDictionary.parse(sequenceOf("# comment", "F09FC2\tUbiquiti", "3C7C3F\tASUS", "bad", "", "001DAA\tTestCo"))

    @Test fun prefixNormalizes() {
        assertEquals("AABBCC", Oui.prefix("aa:bb:cc:dd:ee:ff"))
        assertEquals("AABBCC", Oui.prefix("AA-BB-CC-DD-EE-FF"))
        assertEquals("AABBCC", Oui.prefix("aabb.ccdd.eeff"))
        assertNull(Oui.prefix("aa:bb"))
        assertNull(Oui.prefix("zz:bb:cc:dd:ee:ff"))
        assertNull(Oui.prefix(null))
    }

    @Test fun lookup() {
        assertEquals("Ubiquiti", dict.label("f0:9f:c2:11:22:33"))
        assertEquals("ASUS", dict.label("3C:7C:3F:00:00:01"))
        assertEquals("不明", dict.label("00:11:22:33:44:55"))
        assertEquals("---", dict.label(null))
        assertEquals(3, dict.size)
    }

    @Test fun localBit() {
        assertTrue(Oui.isLocallyAdministered("02:00:00:00:00:00"))
        assertTrue(Oui.isLocallyAdministered("da:a1:19:00:00:00"))
        assertTrue(Oui.isLocallyAdministered("7a:00:00:00:00:00"))
        assertFalse(Oui.isLocallyAdministered("f0:9f:c2:00:00:00"))
        assertFalse(Oui.isLocallyAdministered("01:00:5e:00:00:01")) // マルチキャストだがグローバル
    }

    @Test fun localMacLabel() {
        assertEquals("ランダム/ローカルMAC", dict.label("da:a1:19:12:34:56"))
        // F2:9F:C2 は Ubiquiti の F0:9F:C2 にローカルビットを立てたもの（マルチ SSID の仮想 BSSID によくある）
        assertEquals("ランダム/ローカルMAC（推定 Ubiquiti）", dict.label("f2:9f:c2:12:34:56"))
        assertEquals("F09FC2", Oui.withoutLocalBit("F29FC2"))
    }

    @Test fun bundledDictionaryCoversMajorVendors() {
        val file = File("src/main/assets/oui.txt")
        val real = file.bufferedReader().useLines { OuiDictionary.parse(it) }
        assertTrue(real.size > 5000)
        val vendors = file.readLines().filter { !it.startsWith("#") }.map { it.substringAfter('\t') }.toSet()
        for (v in listOf(
            "ASUS", "TP-Link", "Buffalo", "NEC", "Elecom", "I-O DATA", "Netgear", "Ubiquiti", "Cisco", "HPE/Aruba", "Ruckus",
            "Apple", "Google", "Samsung", "Intel", "Broadcom", "MediaTek", "Qualcomm", "Sony", "Nintendo", "Synology",
            "Xiaomi", "Huawei", "Linksys", "D-Link", "Yamaha",
        )) assertTrue("${v} が辞書にない", v in vendors)
        assertEquals("Ubiquiti", real.lookup("F0:9F:C2:00:00:00"))
        assertEquals("Raspberry Pi", real.lookup("DC:A6:32:00:00:00"))
    }
}
