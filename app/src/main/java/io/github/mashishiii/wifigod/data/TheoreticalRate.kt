package io.github.mashishiii.wifigod.data

/** ゲージの「理論速度」行に出す値。 */
data class TheoreticalRate(
    /** 理論最大（PHY の最大リンク速度）。 */
    val phyMbps: Int,
    /** Tx と Rx の最大値が違うときだけ入る。 */
    val txMbps: Int? = null,
    val rxMbps: Int? = null,
    /** 端末の値ではなく、理論速度の表（2 ストリーム想定）から出した。 */
    val estimated: Boolean = false,
) {
    val effectiveLow: Int get() = Math.round(phyMbps * TheoreticalRates.EFF_LOW).toInt()
    val effectiveHigh: Int get() = Math.round(phyMbps * TheoreticalRates.EFF_HIGH).toInt()

    /** 1 行目。 */
    val maxLine: String get() =
        if (txMbps != null && rxMbps != null) "理論最大 Tx @T Mbps / Rx @R Mbps".replace("@T", TheoreticalRates.num(txMbps)).replace("@R", TheoreticalRates.num(rxMbps))
        else "理論最大 @P Mbps".replace("@P", TheoreticalRates.num(phyMbps))

    /** 2 行目。 */
    val effectiveLine: String get() {
        val range = "実効目安 約@L〜@H Mbps".replace("@L", TheoreticalRates.num(effectiveLow)).replace("@H", TheoreticalRates.num(effectiveHigh))
        return if (estimated) range + "（2ストリーム想定）" else range
    }
}

object TheoreticalRates {
    const val EFF_LOW = 0.6
    const val EFF_HIGH = 0.7

    fun num(v: Int): String = if (v >= 1000) "%,d".format(v) else v.toString()

    /** 端末が返す最大リンク速度。不明は -1 など 0 以下で来る。 */
    private fun valid(v: Int?): Int? = v?.takeIf { it in 1..100_000 }

    /** 規格コードと帯域から、表の Wi-Fi 世代を決める。 */
    fun genOf(standard: Int?, band: Band?): WifiGen? = when (standard) {
        WifiMath.STD_11N -> WifiGen.WIFI4
        WifiMath.STD_11AC -> WifiGen.WIFI5
        WifiMath.STD_11AX -> if (band == Band.GHZ_6) WifiGen.WIFI6E else WifiGen.WIFI6
        WifiMath.STD_11BE -> WifiGen.WIFI7
        else -> null
    }

    /** 未接続なら null（画面では ---）。 */
    fun of(c: ConnectionInfo): TheoreticalRate? {
        if (!c.connected) return null
        val tx = valid(c.maxSupportedTxMbps)
        val rx = valid(c.maxSupportedRxMbps)
        val best = listOfNotNull(tx, rx).maxOrNull()
        if (best != null) {
            val differ = tx != null && rx != null && tx != rx
            return TheoreticalRate(best, txMbps = if (differ) tx else null, rxMbps = if (differ) rx else null)
        }
        val gen = genOf(c.standard, c.band) ?: return null
        val width = WifiMath.widthMhzOf(c.widthCode) ?: return null
        val phy = PhyRate.wifiMbps(gen, width, 2) ?: return null
        return TheoreticalRate(Math.round(phy).toInt(), estimated = true)
    }
}
