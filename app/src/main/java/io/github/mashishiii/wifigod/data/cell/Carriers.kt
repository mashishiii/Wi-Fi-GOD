package io.github.mashishiii.wifigod.data.cell

/** 日本の主要キャリアと、使っている主なバンド（おおよそ）。 */
enum class JpCarrier(val short: String, val full: String, val lte: List<Int>, val nr: List<Int>) {
    DOCOMO("ドコモ", "NTT ドコモ", listOf(1, 3, 19, 21, 28, 42), listOf(28, 78, 79, 257)),
    AU("au", "au（KDDI）", listOf(1, 3, 11, 18, 26, 28, 41, 42), listOf(3, 28, 41, 77, 78, 257)),
    SOFTBANK("ソフトバンク", "ソフトバンク", listOf(1, 3, 8, 11, 28, 41, 42), listOf(1, 3, 28, 77, 257)),
    RAKUTEN("楽天", "楽天モバイル", listOf(3, 28), listOf(77, 257)),
    ;

    fun uses(b: BandInfo): Boolean = if (b.tech == CellTech.LTE) b.band in lte else b.band in nr
}

object Carriers {
    /** MCC-MNC → キャリア。MVNO は借りている回線の PLMN になる。 */
    fun of(mcc: String?, mnc: String?): JpCarrier? {
        if (mcc != "440" && mcc != "441") return null
        val n = mnc?.toIntOrNull() ?: return null
        return when {
            mcc == "440" && n == 10 -> JpCarrier.DOCOMO
            mcc == "440" && n == 11 -> JpCarrier.RAKUTEN
            mcc == "440" && n in listOf(0, 20, 21) -> JpCarrier.SOFTBANK
            mcc == "440" && n in 50..54 -> JpCarrier.AU
            mcc == "440" && n == 70 -> JpCarrier.AU
            else -> null
        }
    }

    /** "44011" のような PLMN 文字列 → キャリア。 */
    fun ofPlmn(plmn: String?): JpCarrier? = plmn?.takeIf { it.length >= 5 }?.let { of(it.take(3), it.drop(3)) }

    /**
     * 表示名。キャリアが分かっていれば、そのキャリアの主なバンド一覧に無くても
     * 「au B3」「楽天 B3」「ドコモ n78」のようにキャリア名をつける（在圏セルと周辺セルで同じ表記にする）。
     * キャリアが分からない（海外など）ときだけ素のバンド名。
     */
    fun label(carrier: JpCarrier?, band: BandInfo?): String? {
        band ?: return null
        return if (carrier != null) "${carrier.short} ${band.name}" else band.name
    }
}
