package io.github.mashishiii.wifigod.data

/** Wi-Fi の世代（理論速度の計算用）。 */
enum class WifiGen(val label: String, val modulation: String, val bitsPerSc: Int, val symbolUs: Double, val widths: List<Int>) {
    WIFI4("Wi-Fi 4", "64QAM 5/6", 6, 3.6, listOf(20, 40)),
    WIFI5("Wi-Fi 5", "256QAM 5/6", 8, 3.6, listOf(20, 40, 80, 160)),
    WIFI6("Wi-Fi 6", "1024QAM 5/6", 10, 13.6, listOf(20, 40, 80, 160)),
    WIFI6E("Wi-Fi 6E", "1024QAM 5/6", 10, 13.6, listOf(20, 40, 80, 160)),
    WIFI7("Wi-Fi 7", "4096QAM 5/6", 12, 13.6, listOf(20, 40, 80, 160, 320)),
}

/**
 * 理論 PHY レート。
 * Mbps = データサブキャリア数 × ビット/サブキャリア × 符号化率 × ストリーム数 ÷ シンボル時間(µs)
 */
object PhyRate {
    val WIDTHS = listOf(20, 40, 80, 160, 320)
    val STREAMS = 1..4

    /** データサブキャリア数。HT/VHT は 52/108/234/468、HE/EHT は 234/468/980/1960/3920。 */
    fun dataSubcarriers(gen: WifiGen, widthMhz: Int): Int? = when (gen) {
        WifiGen.WIFI4, WifiGen.WIFI5 -> mapOf(20 to 52, 40 to 108, 80 to 234, 160 to 468)[widthMhz]
        else -> mapOf(20 to 234, 40 to 468, 80 to 980, 160 to 1960, 320 to 3920)[widthMhz]
    }

    /** Wi-Fi 5 の 20 MHz は 1/2/4 ストリームで MCS9 が無いので MCS8（256QAM 3/4）。 */
    fun codeRate(gen: WifiGen, widthMhz: Int, nss: Int): Double =
        if (gen == WifiGen.WIFI5 && widthMhz == 20 && nss != 3) 3.0 / 4 else 5.0 / 6

    /** 規格に無い組み合わせは null。 */
    fun wifiMbps(gen: WifiGen, widthMhz: Int, nss: Int): Double? {
        if (widthMhz !in gen.widths || nss !in STREAMS) return null
        val nsd = dataSubcarriers(gen, widthMhz) ?: return null
        return nsd * gen.bitsPerSc * codeRate(gen, widthMhz, nss) * nss / gen.symbolUs
    }

    /** 30 kHz SCS の帯域幅ごとの最大 PRB 数（TS 38.101-1 表 5.3.2-1）。 */
    val NR_PRB_30K = linkedMapOf(20 to 51, 40 to 106, 50 to 133, 60 to 162, 80 to 217, 100 to 273)

    /**
     * 5G NR のピーク速度の目安（TS 38.306 4.1.2 の式、FR1・下り・TDD の下り比率は考えない）。
     * Mbps = レイヤー数 × Qm × Rmax(948/1024) × (PRB × 12) ÷ シンボル時間 × (1 − OH 0.14)
     */
    fun nrPeakMbps(bwMhz: Int, layers: Int = 4, qm: Int = 8): Double? {
        val prb = NR_PRB_30K[bwMhz] ?: return null
        val ts = 1e-3 / (14 * 2) // 30 kHz SCS のシンボル時間（秒）
        return 1e-6 * layers * qm * (948.0 / 1024) * (prb * 12) / ts * (1 - 0.14)
    }

    /** LTE の下りピーク速度の目安（Mbps）: 帯域幅 → (2×2 64QAM, 4×4 256QAM)。TBS 表からのおおよその値。 */
    val LTE_PEAK = linkedMapOf(5 to (36.7 to 97.9), 10 to (73.7 to 195.8), 15 to (110.1 to 293.8), 20 to (149.8 to 391.7))

    fun fmt(mbps: Double?): String = when {
        mbps == null -> "規格外"
        mbps >= 1000 -> "%,.0f".format(mbps)
        mbps >= 100 -> "%.0f".format(mbps)
        else -> "%.1f".format(mbps)
    }
}
