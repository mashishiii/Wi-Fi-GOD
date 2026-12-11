# Wi-Fi GOD

Network Cell Info 風の「計器感」で、**Wi-Fi の観測に特化**した Android アプリです。
接続中 Wi-Fi の電波強度・遅延から、周辺 AP のビーコン生データ、Wi-Fi RTT による実測距離まで、ガジェオタ向けに全部見せます。

- 対応: Android 11（API 30）以上。開発・確認は Pixel Fold（Android 17）
- 配布: [GitHub Releases](https://github.com/mashishiii/Wi-Fi-GOD/releases) の APK のみ（Google Play にはありません）
- データはすべて端末内で処理します。外部に出るのは遅延測定（ゲートウェイと `1.1.1.1` への応答確認）だけです

| ゲージ | グラフ | 周辺＆チャネル | RTT 測距 |
|---|---|---|---|
| ![](docs/screenshots/v0.1-gauge-folded.png) | ![](docs/screenshots/v0.1-graph-folded.png) | ![](docs/screenshots/v0.1-nearby-folded.png) | ![](docs/screenshots/v0.1-rtt-folded.png) |

※ 画像はサンプルデータで描いた模擬画面です。

## 機能（v0.1）

### ゲージ
- 接続中 Wi-Fi の RSSI（-100〜-30 dBm）を 1 秒ごとにアナログメーターで表示（強・良・中・弱で色分け）
- SSID / BSSID / OUI メーカー名 / 周波数帯と実周波数 / チャネルと帯域幅（20〜320MHz）/ Wi-Fi 規格（4〜7、6E）/ リンク速度 Tx・Rx / IP / ゲートウェイ
- **遅延モニター**: ゲートウェイと `1.1.1.1` への応答時間・ジッター・ロス率（直近 20 回）を並べて表示し、「Wi-Fi 側が混雑」「外部回線側が遅い」などを簡易判定

### グラフ
- 直近 120 秒の RSSI、リンク速度（Tx / Rx）、遅延（ゲートウェイ / 外部）の折れ線グラフ

### 周辺＆チャネル
- 周辺 AP 一覧（電波強度順 / チャネル順、2.4 / 5 / 6GHz で絞り込み）
- **ビーコン生データ解読**（`ScanResult.informationElements`）
  - QBSS Load（ID 11）→ 接続端末数・チャネル混雑率
  - 802.11k（ID 70）/ 802.11v（ID 127 の BSS Transition）/ 802.11r（ID 54）の対応バッジ
- **OUI メーカー名**（オフライン辞書）。ランダム / ローカル MAC はそれと分かるように表示し、マルチ SSID の仮想 BSSID なら元のメーカーも推定
- **チャネル重なりグラフ**（2.4 / 5 / 6GHz 切り替え、接続中 AP は太線）
- 手動スキャンと、Android のスキャン制限（2 分間に 4 回）の残り目安

### RTT 測距
- 802.11mc / 802.11az 対応 AP までの距離を `WifiRttManager` で実測（距離・標準偏差・RSSI・成功 / 試行回数・方式）
- 単発 / 連続（1 秒・2 秒間隔）。周辺タブの「RTT」バッジから対象を選べます

## インストール

1. [Releases](https://github.com/mashishiii/Wi-Fi-GOD/releases) から `wifi-god-vX.Y.Z.apk` をダウンロード
2. 「提供元不明のアプリ」のインストールを許可して開く
3. 初回起動で「位置情報（正確）」と「付近のデバイス」を許可

## 権限について

| 権限 | 理由 |
|---|---|
| 位置情報（正確） | Android の仕様で、SSID・BSSID・スキャン結果・RTT に必要 |
| 付近のデバイス（Android 13+） | Wi-Fi スキャンと RTT に必要 |
| Wi-Fi 状態の取得・変更 | 接続情報の取得と手動スキャン |
| インターネット / ネットワーク状態 | 遅延測定とゲートウェイ取得 |

## 知っておきたい制限

- **スキャン回数**: Android はアプリの Wi-Fi スキャンを 2 分間に 4 回までに制限しています。開発者向けオプションの「Wi-Fi スキャン スロットリング」をオフにすると外れます
- **位置情報がオフ**だとスキャン結果が空になり、SSID も取れません
- **帯域幅**は接続情報からは取れないため、接続中 AP に一致するスキャン結果から表示します（スキャン前は `---`）
- **遅延測定**は ping（ICMP）を使い、使えない端末では TCP 接続時間で代用します
- **RTT** は端末と AP の両方が 802.11mc / az に対応している必要があります

## ビルド

```sh
./gradlew testDebugUnitTest assembleDebug
# 模擬スクリーンショットを書き出す
./gradlew testDebugUnitTest -PshotsDir=/tmp/shots --tests '*ScreenshotTest*'
```

- Kotlin / Jetpack Compose、AGP 9.5.3、Gradle 9.6.0、JDK 17、minSdk 30、targetSdk 37
- `v*` タグを push すると GitHub Actions が署名済み APK を作って Releases に公開します

## クレジット

- OUI 辞書（`app/src/main/assets/oui.txt`）は IEEE の公開データをまとめた [Wireshark の manuf](https://www.wireshark.org/download/automated/data/manuf) から、主要メーカー分を抜き出したものです

## 要件定義

[docs/requirements.md](docs/requirements.md)
