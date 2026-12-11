package io.github.mashishiii.wifigod.data

/** 周波数帯。 */
enum class Band(val label: String) {
    GHZ_2_4("2.4GHz"),
    GHZ_5("5GHz"),
    GHZ_6("6GHz"),
    OTHER("その他"),
}

/** 電波強度の 4 段階（計器の色分け）。 */
enum class SignalLevel(val label: String) {
    STRONG("強"),
    GOOD("良"),
    FAIR("中"),
    WEAK("弱"),
}

/** 周波数・チャネル・帯域幅・規格の変換。Android の定数値に依存する部分もここで数値として持つ（テストしやすくするため）。 */
object WifiMath {
    const val RSSI_MIN = -100
    const val RSSI_MAX = -30

    // ScanResult.CHANNEL_WIDTH_* の値
    const val WIDTH_20 = 0
    const val WIDTH_40 = 1
    const val WIDTH_80 = 2
    const val WIDTH_160 = 3
    const val WIDTH_80P80 = 4
    const val WIDTH_320 = 5

    // ScanResult.WIFI_STANDARD_* の値
    const val STD_LEGACY = 1
    const val STD_11N = 4
    const val STD_11AC = 5
    const val STD_11AX = 6
    const val STD_11AD = 7
    const val STD_11BE = 8

    fun bandOf(freqMhz: Int): Band = when (freqMhz) {
        in 2400..2500 -> Band.GHZ_2_4
        in 4900..5924 -> Band.GHZ_5
        in 5925..7125 -> Band.GHZ_6
        else -> Band.OTHER
    }

    /** 中心周波数（MHz）からチャネル番号。対応しない周波数は null。 */
    fun channelOf(freqMhz: Int): Int? = when {
        freqMhz == 2484 -> 14
        freqMhz in 2412..2472 && (freqMhz - 2407) % 5 == 0 -> (freqMhz - 2407) / 5
        freqMhz == 5935 -> 2
        freqMhz in 5955..7115 && (freqMhz - 5950) % 5 == 0 -> (freqMhz - 5950) / 5
        freqMhz in 4910..4995 && freqMhz % 5 == 0 -> (freqMhz - 4000) / 5 // 日本の 4.9GHz 帯（183〜199）
        freqMhz in 5000..5895 && freqMhz % 5 == 0 -> (freqMhz - 5000) / 5
        else -> null
    }

    /** チャネル番号から中心周波数（MHz）。 */
    fun freqOf(band: Band, channel: Int): Int? = when (band) {
        Band.GHZ_2_4 -> when (channel) {
            14 -> 2484
            in 1..13 -> 2407 + channel * 5
            else -> null
        }
        Band.GHZ_5 -> if (channel in 1..179) 5000 + channel * 5 else null
        Band.GHZ_6 -> when (channel) {
            2 -> 5935
            in 1..233 -> 5950 + channel * 5
            else -> null
        }
        Band.OTHER -> null
    }

    /** ScanResult.channelWidth の値から帯域幅（MHz）。80+80 は合計 160 として扱う。 */
    fun widthMhzOf(code: Int?): Int? = when (code) {
        WIDTH_20 -> 20
        WIDTH_40 -> 40
        WIDTH_80 -> 80
        WIDTH_160, WIDTH_80P80 -> 160
        WIDTH_320 -> 320
        else -> null
    }

    fun widthLabel(code: Int?): String = when (code) {
        WIDTH_80P80 -> "80+80MHz"
        else -> widthMhzOf(code)?.let { "${it}MHz" } ?: "---"
    }

    /** Wi-Fi 規格の表示名。11ax は 6GHz なら 6E。 */
    fun standardLabel(standard: Int?, band: Band?): String = when (standard) {
        STD_LEGACY -> "レガシー(a/b/g)"
        STD_11N -> "Wi-Fi 4"
        STD_11AC -> "Wi-Fi 5"
        STD_11AX -> if (band == Band.GHZ_6) "Wi-Fi 6E" else "Wi-Fi 6"
        STD_11AD -> "WiGig(11ad)"
        STD_11BE -> "Wi-Fi 7"
        else -> "---"
    }

    fun levelOf(rssi: Int): SignalLevel = when {
        rssi >= -55 -> SignalLevel.STRONG
        rssi >= -67 -> SignalLevel.GOOD
        rssi >= -75 -> SignalLevel.FAIR
        else -> SignalLevel.WEAK
    }

    /** ScanResult.capabilities 文字列（例: [RSN-PSK+SAE-CCMP][ESS]）から暗号化方式の表示名。 */
    fun securityOf(capabilities: String): String {
        val c = capabilities.uppercase()
        val sae = "SAE" in c
        val psk = "PSK" in c
        val rsn = "WPA2" in c || "RSN" in c
        return when {
            "EAP_SUITE_B_192" in c || "SUITE_B_192" in c -> "WPA3-Enterprise"
            "EAP" in c -> if (rsn) "WPA2-Enterprise" else "WPA-Enterprise"
            sae && psk -> "WPA2/WPA3"
            sae -> "WPA3"
            "OWE" in c -> "OWE"
            psk -> if (rsn) "WPA2" else "WPA"
            "WEP" in c -> "WEP"
            else -> "オープン"
        }
    }

    /** チャネル重なりグラフで描く範囲（MHz）。 */
    fun graphRange(band: Band): IntRange = when (band) {
        Band.GHZ_2_4 -> 2400..2497
        Band.GHZ_5 -> 5150..5895
        Band.GHZ_6 -> 5925..7125
        Band.OTHER -> 0..1
    }

    /** グラフの横軸に出すチャネル。 */
    fun graphTicks(band: Band): List<Int> = when (band) {
        Band.GHZ_2_4 -> (1..14).toList()
        Band.GHZ_5 -> listOf(36, 52, 64, 100, 116, 132, 149, 165, 177)
        Band.GHZ_6 -> listOf(1, 33, 65, 97, 129, 161, 193, 225)
        Band.OTHER -> emptyList()
    }

    /** 描画用の中心周波数。40MHz 以上は centerFreq0（全体の中心）を使う。 */
    fun drawCenter(freqMhz: Int, centerFreq0: Int, widthCode: Int?): Int {
        val w = widthMhzOf(widthCode) ?: 20
        return if (w > 20 && centerFreq0 > 0 && widthCode != WIDTH_80P80) centerFreq0 else freqMhz
    }
}
