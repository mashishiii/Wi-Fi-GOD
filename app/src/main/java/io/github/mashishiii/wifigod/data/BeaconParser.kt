package io.github.mashishiii.wifigod.data

/** ビーコン / プローブ応答の Information Element 1 個。 */
class Ie(val id: Int, val data: ByteArray)

/** ビーコンから読み取れた付加情報。 */
data class BeaconInfo(
    /** QBSS Load の接続端末数。 */
    val stationCount: Int? = null,
    /** QBSS Load のチャネル使用率（0〜100%）。 */
    val channelUtilizationPct: Int? = null,
    /** 802.11k（RM Enabled Capabilities）。 */
    val dot11k: Boolean = false,
    /** 802.11v（Extended Capabilities の BSS Transition）。 */
    val dot11v: Boolean = false,
    /** 802.11r（Mobility Domain）。 */
    val dot11r: Boolean = false,
)

object BeaconParser {
    const val ID_QBSS_LOAD = 11
    const val ID_MOBILITY_DOMAIN = 54
    const val ID_RM_ENABLED_CAPS = 70
    const val ID_EXTENDED_CAPS = 127

    /** Extended Capabilities の BSS Transition は bit 19（3 バイト目の bit 3）。 */
    const val BSS_TRANSITION_BIT = 19

    fun parse(ies: List<Ie>): BeaconInfo {
        var stations: Int? = null
        var util: Int? = null
        var k = false
        var v = false
        var r = false
        for (ie in ies) {
            val d = ie.data
            when (ie.id) {
                ID_QBSS_LOAD -> if (d.size >= 3) {
                    stations = u8(d[0]) or (u8(d[1]) shl 8)
                    util = Math.round(u8(d[2]) * 100f / 255f)
                }
                ID_MOBILITY_DOMAIN -> if (d.size >= 3) r = true
                ID_RM_ENABLED_CAPS -> if (d.isNotEmpty()) k = true
                ID_EXTENDED_CAPS -> if (bit(d, BSS_TRANSITION_BIT)) v = true
            }
        }
        return BeaconInfo(stations, util, k, v, r)
    }

    /** [id][len][data]... の生バイト列を分解する。途中で切れていたらそこまで。 */
    fun split(raw: ByteArray): List<Ie> {
        val out = ArrayList<Ie>()
        var i = 0
        while (i + 2 <= raw.size) {
            val id = u8(raw[i])
            val len = u8(raw[i + 1])
            if (i + 2 + len > raw.size) break
            out += Ie(id, raw.copyOfRange(i + 2, i + 2 + len))
            i += 2 + len
        }
        return out
    }

    private fun bit(d: ByteArray, n: Int): Boolean {
        val idx = n / 8
        return idx < d.size && (u8(d[idx]) and (1 shl (n % 8))) != 0
    }

    private fun u8(b: Byte) = b.toInt() and 0xFF
}
