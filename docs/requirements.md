# Wi-Fi GOD 要件定義

Network Cell Info 風の「計器感」で、Wi-Fi の観測に特化した Android アプリ。

## 0. 前提

| 項目 | 内容 |
|---|---|
| アプリ名 | Wi-Fi GOD |
| パッケージ名 | `io.github.mashishiii.wifigod` |
| 対象 | Android 11（API 30）以上。テスト端末は Pixel Fold / Android 17 |
| 技術 | Kotlin + Jetpack Compose（AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.4.21 / Compose BOM 2026.11.01 / JDK 17 / targetSdk 37 / minSdk 30） |
| 配布 | GitHub Releases の署名済み APK のみ（`wifi-god-vX.Y.Z.apk`）。Google Play には出さない |
| データ | すべて端末内で処理する。外部へ送るのは遅延測定の ICMP/TCP 応答確認だけ |
| 言語 | UI と README は日本語 |

## 1. デザイン

- Network Cell Info 風のダーク系・計器デザイン（黒基調、シアン／グリーン／アンバー／レッドの計器色）。
- Pixel Fold の折りたたみ（外画面・縦）と展開（内画面・横）の両方で崩れない。展開時は 2 段組みにする。
- `Scaffold` と insets でボトムナビと中身が重ならない（回帰テストで確認する）。

## 2. 画面（4 タブ）

### 2.1 ゲージ（メイン）

- 接続中 Wi-Fi の RSSI（dBm）を大きなアナログ風メーターで 1 秒ごとに表示する。
  - 目盛りは -100〜-30 dBm。色分けは 強（-55 以上）・良（-67 以上）・中（-75 以上）・弱（それ未満）。
- 接続情報: SSID、BSSID、OUI メーカー名、周波数帯（2.4 / 5 / 6GHz）と実周波数（MHz）、チャネルと帯域幅（20/40/80/160/320MHz）、Wi-Fi 規格（Wi-Fi 4/5/6/6E/7）、リンク速度（Tx / Rx Mbps）、IP アドレス、デフォルトゲートウェイ IP。
  - 帯域幅は接続中 AP に一致するスキャン結果から取る（`WifiInfo` に帯域幅がないため）。見つからなければ `---`。
- **リアルタイム遅延モニター**
  - デフォルトゲートウェイと外部（`1.1.1.1`）に 1 秒ごとに応答確認し、応答時間（ms）、ジッター（ms）、パケットロス率（%）を並べて表示する。
  - 計算は直近 20 回の窓で行う。ジッターは連続する成功サンプルの差の絶対値の平均（RFC 3550 風の簡易版）。ロス率は失敗数 ÷ 試行数。
  - 測り方: まず `InetAddress.isReachable`（ICMP）を試し、使えない場合は TCP 接続時間（ゲートウェイは 80/443/53、外部は 443）で代用する。
  - 簡易ボトルネック判定: 「良好」「Wi-Fi 側が混雑」「外部回線側が遅い」「外部に届かない」「未接続」。
  - 未接続・タイムアウト時は `---` で安全に表示する。

### 2.2 グラフ

- 直近 120 秒の折れ線グラフ 3 枚: RSSI（dBm）、リンク速度（Tx / Rx）、遅延（ゲートウェイ / 外部 ms）。
- 失敗サンプルは線を切って表示する。

### 2.3 周辺＆チャネル

- 周辺 AP 一覧: SSID、BSSID、OUI メーカー名、RSSI、周波数・チャネル・帯域幅、暗号化方式、Wi-Fi 規格。
  - 並び替え: 電波強度順 / チャネル順。帯域フィルタ: すべて / 2.4 / 5 / 6GHz。
- **ビーコン生データ解読（`ScanResult.informationElements`）**
  - QBSS Load（Element ID 11）: 接続端末数（station count）とチャネル混雑率（channel utilization / 255 を % に換算）。
  - 802.11r: Mobility Domain IE（ID 54）があれば対応。
  - 802.11k: RM Enabled Capabilities IE（ID 70）があれば対応。
  - 802.11v: Extended Capabilities IE（ID 127）の BSS Transition（bit 19）が立っていれば対応。
  - 短すぎる・壊れた IE は無視して落ちない。
- RTT 対応バッジ: `is80211mcResponder`、API 35 以上なら `is80211azNtbResponder` も見る。タップで RTT 測距タブの対象に選べる。
- **OUI メーカー名**: 主要ルーター・端末メーカー（ASUS, TP-Link, Buffalo, NEC, Elecom, I-O DATA, Netgear, Ubiquiti, Cisco, Aruba, Ruckus, Apple, Google, Samsung, Intel, Broadcom, MediaTek, Qualcomm, Sony, Nintendo, Synology, Xiaomi, Huawei, Linksys, D-Link, Yamaha など）のオフライン辞書を内蔵する。
  - 第 1 オクテットの 0x02 ビットが立つ（ローカル管理）MAC は「ランダム/ローカルMAC」と表示する。
- **チャネル重なりグラフ**: 2.4 / 5 / 6GHz を切り替え、各 AP を中心周波数・帯域幅・RSSI で山なりカーブとして重ねる。接続中 AP は太線で強調する。
- 手動スキャンボタン。Android のスキャン制限（フォアグラウンドで 2 分間に 4 回）に合わせて、直近 2 分の実行回数と次に実行できるまでの目安秒数を表示する。制限に掛かったとき（`startScan` が false）は案内を出す。

### 2.4 RTT 測距

- `WifiRttManager` を使う。端末が `FEATURE_WIFI_RTT` 非対応、または RTT が一時的に使えないときは案内を表示する。
- 周辺スキャンで見つかった RTT 対応 AP の一覧から選び、単発測距と連続測距（1 秒 / 2 秒間隔のトグル）を実行する。
- 表示: 実測距離（m）、標準偏差（±m）、RSSI、成功回数 / 試行回数、方式（802.11mc / 802.11az）。
- 対応 AP が周囲にないときは案内を表示する。

## 3. 権限

- `ACCESS_FINE_LOCATION`、`ACCESS_WIFI_STATE`、`CHANGE_WIFI_STATE`、`ACCESS_NETWORK_STATE`、`INTERNET`、`NEARBY_WIFI_DEVICES`（API 33 以上、`neverForLocation` は付けない。RTT とスキャン結果の位置用途があるため）。
- 未許可なら、なぜ必要かの説明と権限リクエストボタンを出す。位置情報サービスがオフのときはスキャン結果が空になる旨を案内する。

## 4. テスト

- ユニットテスト: ビーコン IE パーサー（QBSS Load、11k/11v/11r、不正・短データ耐性）、OUI ルックアップとローカル MAC 判定、周波数→チャネル・帯域幅・バンド変換、遅延・ジッター・ロス率計算、ボトムナビ非重複。
- Robolectric でサンプルデータ入りの模擬スクリーンショット（ゲージ、グラフ、周辺＆チャネル、RTT 測距）を出力する。

## 5. CI・リリース

- `ci.yml`: main への push と PR でユニットテストとデバッグ APK のビルド。
- `release.yml`: `v*` タグで署名済み `wifi-god-vX.Y.Z.apk` を GitHub Releases に公開。
- 署名鍵はこのアプリ専用に新規作成し、GitHub Secrets（`KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`）に置く。リポジトリには入れない。

## 6. v0.2 以降に回すもの

- 地図上への電波強度プロット、バックグラウンド記録と CSV 書き出し
- Wi-Fi 7 MLO のリンクごとの監視
- ローミング / バンド落ちタイムライン
- 電波ガイガーカウンター（音）
