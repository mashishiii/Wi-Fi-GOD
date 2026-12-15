package io.github.mashishiii.wifigod.data.glossary

/** 用語タブの項目。他タブの ？ から飛ぶ先。 */
enum class Term(val short: String) {
    RSSI("RSSI"), SNR("SNR"), CHANNEL("チャネル/帯域幅"), QBSS("QBSS"), KVR("11k/v/r"), RTT("RTT"),
    LATENCY("遅延/ジッター"), LINK_SPEED("リンク速度"), IPERF("iperf3"), PHY_RATE("理論速度"),
    RSRP("RSRP"), RSRQ("RSRQ"), SINR("SINR"), PCI("PCI"), ARFCN("ARFCN/バンド"), NSA_SA("NSA/SA"), CA("CA"),
}

/** 良し悪しの段階（色分け用）。 */
enum class Level(val label: String) { EXCELLENT("非常に良い"), GOOD("良い"), FAIR("普通"), POOR("弱い"), BAD("悪い") }

/** しきい値表の 1 行。bound は higherIsBetter なら「この値以上」、そうでなければ「この値未満」。null は残り全部。 */
data class Band(val bound: Double?, val range: String, val verdict: String, val level: Level)

/** しきい値の物差し。 */
data class Scale(val title: String, val unit: String, val higherIsBetter: Boolean, val bands: List<Band>) {
    fun classify(v: Double): Band = bands.first { b ->
        val bound = b.bound ?: return@first true
        if (higherIsBetter) v >= bound else v < bound
    }
    fun level(v: Double?): Level? = v?.let { classify(it).level }
}

data class Entry(val term: Term, val title: String, val body: String, val scales: List<Scale> = emptyList())

object Scales {
    val RSSI = Scale("Wi-Fi の RSSI", "dBm", true, listOf(
        Band(-50.0, "-50 以上", "非常に良い（すぐ近く）", Level.EXCELLENT),
        Band(-67.0, "-67 以上", "快適（通話・動画も OK）", Level.GOOD),
        Band(-70.0, "-70 以上", "普通（Web・メールは OK）", Level.FAIR),
        Band(-80.0, "-80 以上", "弱い（遅くなりがち）", Level.POOR),
        Band(null, "-80 未満", "切れやすい", Level.BAD),
    ))
    val SNR = Scale("Wi-Fi の SNR", "dB", true, listOf(
        Band(40.0, "40 以上", "非常に良い", Level.EXCELLENT),
        Band(25.0, "25〜40", "良い", Level.GOOD),
        Band(15.0, "15〜25", "普通（速度が落ち始める）", Level.FAIR),
        Band(null, "15 未満", "悪い（不安定）", Level.BAD),
    ))
    val UTILIZATION = Scale("チャネル使用率（QBSS）", "%", false, listOf(
        Band(30.0, "30% 未満", "空いている", Level.EXCELLENT),
        Band(60.0, "30〜60%", "やや混雑", Level.FAIR),
        Band(null, "60% 超", "混雑（別チャネル推奨）", Level.BAD),
    ))
    val LATENCY = Scale("遅延（応答時間）", "ms", false, listOf(
        Band(20.0, "20 未満", "対戦ゲームも快適", Level.EXCELLENT),
        Band(50.0, "20〜50", "ゲーム・通話とも OK", Level.GOOD),
        Band(100.0, "50〜100", "ビデオ通話は OK、FPS は厳しい", Level.FAIR),
        Band(150.0, "100〜150", "通話の限界（会話がずれる）", Level.POOR),
        Band(null, "150 以上", "遅い", Level.BAD),
    ))
    val JITTER = Scale("ジッター（遅延のゆらぎ）", "ms", false, listOf(
        Band(5.0, "5 未満", "安定", Level.EXCELLENT),
        Band(15.0, "5〜15", "普通", Level.GOOD),
        Band(30.0, "15〜30", "通話・ゲームが乱れる", Level.POOR),
        Band(null, "30 以上", "不安定", Level.BAD),
    ))
    val EFFICIENCY = Scale("iperf3 の効率（実測 ÷ リンク速度）", "%", true, listOf(
        Band(60.0, "60% 以上", "とても良い（理想に近い）", Level.EXCELLENT),
        Band(40.0, "40〜60%", "普通の Wi-Fi の実力", Level.GOOD),
        Band(25.0, "25〜40%", "混雑・干渉・サーバー側が遅い", Level.FAIR),
        Band(null, "25% 未満", "どこかにボトルネック", Level.BAD),
    ))
    val RSRP = Scale("RSRP", "dBm", true, listOf(
        Band(-80.0, "-80 以上", "非常に良い", Level.EXCELLENT),
        Band(-90.0, "-80〜-90", "良い", Level.GOOD),
        Band(-100.0, "-90〜-100", "普通（建物の奥など）", Level.FAIR),
        Band(null, "-100 未満", "弱い（遅い・切れやすい）", Level.POOR),
    ))
    val RSRQ = Scale("RSRQ", "dB", true, listOf(
        Band(-10.0, "-10 以上", "良い", Level.GOOD),
        Band(-15.0, "-10〜-15", "普通", Level.FAIR),
        Band(-20.0, "-15〜-20", "弱い（混雑・干渉）", Level.POOR),
        Band(null, "-20 未満", "悪い", Level.BAD),
    ))
    val SINR = Scale("SINR", "dB", true, listOf(
        Band(20.0, "20 以上", "非常に良い", Level.EXCELLENT),
        Band(13.0, "13〜20", "良い", Level.GOOD),
        Band(0.0, "0〜13", "普通", Level.FAIR),
        Band(null, "0 未満", "悪い（雑音の方が強い）", Level.BAD),
    ))
}

object Glossary {
    val entries: List<Entry> = listOf(
        Entry(Term.RSSI, "RSSI（受信信号強度）",
            "スマホに届いている Wi-Fi の電波の強さ。単位は dBm で、0 に近いほど強い（-50 は -80 より強い）。3 dB 下がるごとに電力は半分になります。壁 1 枚でおよそ 3〜10 dB 落ちます。",
            listOf(Scales.RSSI)),
        Entry(Term.SNR, "SNR（信号対雑音比）",
            "電波の強さと、周りの雑音（ノイズ）の差。RSSI が強くても雑音が多いと速度が出ません。Android はアプリに Wi-Fi の SNR を出さないので、このアプリでは参考の目安だけ載せています。",
            listOf(Scales.SNR)),
        Entry(Term.CHANNEL, "チャネル / 帯域幅",
            "チャネルは使う周波数の場所、帯域幅は道路の幅。幅が 2 倍になると理論速度もほぼ 2 倍ですが、周りとぶつかりやすくなります。2.4GHz は重ならないのが 1/6/11 の 3 つだけで混みがち。5GHz は 80MHz、6GHz（Wi-Fi 6E/7）は 160〜320MHz が使いやすいです。"),
        Entry(Term.QBSS, "QBSS Load（接続端末数・チャネル使用率）",
            "対応ルーターがビーコンで知らせている混み具合。「端末」はその AP につながっている台数、「混雑」はそのチャネルが電波で埋まっている時間の割合です。使用率が高いと、電波が強くても待たされて遅くなります。",
            listOf(Scales.UTILIZATION)),
        Entry(Term.KVR, "11k / 11v / 11r（ローミング支援）",
            "メッシュ Wi-Fi などで AP を乗り換えるときの手助け。11k は近くの AP の一覧を教える、11v は「あっちの AP に移って」と促す、11r は乗り換え時の認証を速くする機能です。3 つそろうと、家の中を歩いても途切れにくくなります。"),
        Entry(Term.RTT, "RTT 測距（Wi-Fi RTT / 802.11mc・az）",
            "電波が AP まで往復する時間から距離を測る機能。対応ルーターと対応スマホの組み合わせで、1〜2m くらいの精度が出ます。壁越しや反射が多いと誤差が増えます。"),
        Entry(Term.LATENCY, "遅延（レイテンシー）とジッター",
            "遅延は相手に届いて返ってくるまでの時間（ms）。ジッターはその時間のばらつきで、大きいと通話の声が途切れたりゲームでカクついたりします。ゲートウェイ（ルーター）までが遅ければ Wi-Fi 側、外部だけ遅ければ回線側の問題です。",
            listOf(Scales.LATENCY, Scales.JITTER)),
        Entry(Term.LINK_SPEED, "リンク速度（Tx / Rx）",
            "スマホとルーターがいま決めている通信のスピード（PHY レート）。実際に出る速度はその 5〜7 割くらいが普通です。Tx は送信（上り）、Rx は受信（下り）。電波が弱いと自動で下がり、何もしていないときは低めに表示されることがあります。"),
        Entry(Term.IPERF, "iperf3（再送・効率）",
            "iperf3 は 2 台の間で実際にデータを流して速度を測る定番ツール。「再送」は届かなかったため送り直した TCP パケットの数で、多いと電波が不安定か混雑しています。「効率」は実測 ÷ リンク速度で、Wi-Fi の仕組み上 100% にはなりません。",
            listOf(Scales.EFFICIENCY)),
        Entry(Term.PHY_RATE, "理論速度（PHY レート）",
            "規格・帯域幅・ストリーム数（アンテナの本数）で決まる最大のリンク速度。下の表は最大の変調（MCS）とショート GI での理論値で、実効速度（実際に出るスループット）は理論値の 6〜7 割が目安で、ゲージの「理論速度」行はこの割合で「実効目安」を出しています。スマホは 2 ストリームが多いです。"),
        Entry(Term.RSRP, "RSRP（基準信号受信電力）",
            "4G/5G の基地局の電波の強さ。Wi-Fi の RSSI にあたる値で、0 に近いほど強い。5G は周波数が高いので、同じ場所でも LTE より低めに出がちです。",
            listOf(Scales.RSRP)),
        Entry(Term.RSRQ, "RSRQ（基準信号受信品質）",
            "電波の「質」。強さ（RSRP）に対して、周りの電波や混雑がどれくらい混じっているか。強いのに RSRQ が悪いときは、人が多い・基地局が混んでいることが多いです。",
            listOf(Scales.RSRQ)),
        Entry(Term.SINR, "SINR（信号対干渉雑音比）",
            "欲しい電波と、干渉＋雑音の差。速度に一番効く値で、高いほど高い変調（256QAM など）が使えて速くなります。LTE では RSSNR として報告されます。",
            listOf(Scales.SINR)),
        Entry(Term.PCI, "PCI（物理セル ID）",
            "基地局のアンテナ（セル）を見分ける番号（LTE は 0〜503、5G は 0〜1007）。移動中に PCI が変わったらハンドオーバー（基地局の乗り換え）です。セル ID（CI / NCI）は世界でひとつの番号です。"),
        Entry(Term.ARFCN, "ARFCN / バンド",
            "EARFCN（LTE）と NR-ARFCN（5G）は周波数の番号。ここからバンド（B1、B3、n78 など）と中心周波数が分かります。低い周波数（B8・B18・B19・B26・B28 = プラチナバンド）は遠くまで届き屋内に強く、高い周波数（n77/n78/n79、ミリ波 n257）は速いけれど届く範囲が狭いです。"),
        Entry(Term.NSA_SA, "5G NSA / SA",
            "NSA（ノンスタンドアロン）は 4G の基地局を土台にして 5G の電波を足す方式で、いまの日本の 5G はほとんどこれ。表示は 4G のセル（アンカー）が中心になります。SA（スタンドアロン）は 5G だけでつながる方式で、遅延が小さく、5G の機能をフルに使えます。"),
        Entry(Term.CA, "CA（キャリアアグリゲーション）",
            "複数のバンドを束ねて速くする仕組み（例: B3 + B1 + B42）。Android は普通のアプリに束ねているバンドの全部を教えないので、このアプリに出るのは主に代表の 1 つ（在圏セル）です。基地局の正確な位置も普通のアプリには取れません。"),
    )

    fun entry(t: Term): Entry = entries.first { it.term == t }
}
