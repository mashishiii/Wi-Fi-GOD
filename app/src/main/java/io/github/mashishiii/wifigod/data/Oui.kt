package io.github.mashishiii.wifigod.data

import android.content.Context

/** BSSID / MAC の先頭 3 バイト（OUI）からメーカー名を引く。辞書は assets/oui.txt（オフライン）。 */
class OuiDictionary(private val map: Map<String, String>) {
    val size: Int get() = map.size

    /** 表示用のメーカー名。ローカル管理 MAC は「ランダム/ローカルMAC」。 */
    fun label(mac: String?): String {
        val oui = Oui.prefix(mac) ?: return "---"
        if (Oui.isLocallyAdministered(mac)) {
            // マルチ SSID の AP は本体 MAC のローカルビットを立てた BSSID を使うことが多いので、外したときの候補も出す
            val guess = map[Oui.withoutLocalBit(oui)]
            return if (guess != null) "ランダム/ローカルMAC（推定 ${guess}）" else "ランダム/ローカルMAC"
        }
        return map[oui] ?: "不明"
    }

    fun lookup(mac: String?): String? = Oui.prefix(mac)?.let { map[it] }

    companion object {
        const val ASSET = "oui.txt"

        fun parse(lines: Sequence<String>): OuiDictionary {
            val m = HashMap<String, String>()
            for (line in lines) {
                if (line.isBlank() || line.startsWith("#")) continue
                val tab = line.indexOf('\t')
                if (tab <= 0) continue
                val key = Oui.prefix(line.substring(0, tab)) ?: continue
                m[key] = line.substring(tab + 1).trim()
            }
            return OuiDictionary(m)
        }

        fun load(context: Context): OuiDictionary = try {
            context.assets.open(ASSET).bufferedReader().useLines { parse(it) }
        } catch (_: Exception) {
            OuiDictionary(emptyMap())
        }
    }
}

object Oui {
    /** "aa:bb:cc:dd:ee:ff" や "AABBCC" から "AABBCC"。16 進 6 桁に満たなければ null。 */
    fun prefix(mac: String?): String? {
        if (mac == null) return null
        val hex = StringBuilder(6)
        for (ch in mac) {
            if (ch.isDigit() || ch.uppercaseChar() in 'A'..'F') hex.append(ch.uppercaseChar())
            else if (ch != ':' && ch != '-' && ch != '.') return null
            if (hex.length == 6) return hex.toString()
        }
        return null
    }

    /** 第 1 オクテットの 0x02 ビット（U/L ビット）が立っていればローカル管理（ランダム MAC など）。 */
    fun isLocallyAdministered(mac: String?): Boolean {
        val p = prefix(mac) ?: return false
        return (p.substring(0, 2).toInt(16) and 0x02) != 0
    }

    fun withoutLocalBit(prefix: String): String {
        val first = prefix.substring(0, 2).toInt(16) and 0x02.inv()
        return "%02X".format(first) + prefix.substring(2)
    }
}
