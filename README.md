# Wi-Fi GOD

Network Cell Info 風の「計器感」で、**Wi-Fi の観測に特化**した Android アプリです。
接続中 Wi-Fi の電波強度・遅延から、周辺 AP のビーコン生データ、Wi-Fi RTT による実測距離まで、ガジェオタ向けに全部見せます。v0.3 からは **5G / LTE のモバイル回線**の電波と、数値の意味が分かる**用語の解説**も同じアプリで見られます。

- 対応: Android 11（API 30）以上。開発・確認は Pixel Fold（Android 17）
- 配布: [GitHub Releases](https://github.com/mashishiii/Wi-Fi-GOD/releases) の APK のみ（Google Play にはありません）
- データはすべて端末内で処理します。外部に出るのは遅延測定（ゲートウェイと `1.1.1.1` への応答確認）と、自分で指定した LAN 内 iperf3 サーバーへの速度測定だけです

| ゲージ | グラフ | 周辺＆チャネル | RTT 測距 |
|---|---|---|---|
| ![](docs/screenshots/v0.1-gauge-folded.png) | ![](docs/screenshots/v0.1-graph-folded.png) | ![](docs/screenshots/v0.1-nearby-folded.png) | ![](docs/screenshots/v0.1-rtt-folded.png) |

| スピード（待機） | スピード（測定中） | スピード（履歴・比較） | サーバーの立て方 |
|---|---|---|---|
| ![](docs/screenshots/v0.2-speed-idle-folded.png) | ![](docs/screenshots/v0.2-speed-running-folded.png) | ![](docs/screenshots/v0.2-speed-history-folded.png) | ![](docs/screenshots/v0.2-speed-guide-folded-full.png) |

| モバイル（5G NSA） | モバイル（SIM 2） | 用語の解説（展開時） | 理論速度の表 |
|---|---|---|---|
| ![](docs/screenshots/v0.3-mobile-nsa-folded-full.png) | ![](docs/screenshots/v0.3-mobile-sim2-folded-full.png) | ![](docs/screenshots/v0.3-glossary-unfolded.png) | ![](docs/screenshots/v0.3-glossary-phy-folded.png) |

| モバイル（展開時） | 権限が拒否されたとき | ？ マークと横スクロールのタブ |
|---|---|---|
| ![](docs/screenshots/v0.3-mobile-nsa-unfolded.png) | ![](docs/screenshots/v0.3-mobile-permission-folded.png) | ![](docs/screenshots/v0.3-gauge-help-tabbar-folded.png) |

| ゲージ（理論速度・v0.3.1） | モバイル（au B3・v0.3.1） | 理論速度（表からの推定・v0.3.1） |
|---|---|---|
| ![](docs/screenshots/v0.3.1-gauge-theoretical-folded-full.png) | ![](docs/screenshots/v0.3.1-mobile-au-b3-folded-full.png) | ![](docs/screenshots/v0.3.1-gauge-theoretical-estimated-folded-full.png) |

※ 画像はサンプルデータで描いた模擬画面です（実機のキャプチャではありません）。

## 機能

タブは「ゲージ / グラフ / 周辺 / RTT / スピード / モバイル / 用語」の 7 つ。折りたたみ時（画面幅が狭いとき）はタブバーを横にスクロールでき、選んだタブは自動で見える位置に来ます。広げたとき（Pixel Fold の内側画面）は 7 つ全部が並び、各画面は 2 段組みになります。

### ゲージ
- 接続中 Wi-Fi の RSSI（-100〜-30 dBm）を 1 秒ごとにアナログメーターで表示（強・良・中・弱で色分け）
- 接続情報の「チャネル」行（帯域幅つき）のすぐ下に **理論速度**（v0.3.1〜）: 「理論最大 X Mbps」と「実効目安 約A〜B Mbps」（理論最大の 60〜70%）
  - 理論最大は端末が報告する最大対応リンク速度（Tx / Rx の大きい方。違えば両方）を使い、端末が返さないときは理論速度の表（規格 + 帯域幅、2 ストリーム想定）で計算して「2ストリーム想定」と添える
  - ？ で用語タブの「理論速度」へ。未接続のときは ---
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

### スピード（v0.2〜）
- LAN 内の **iperf3 サーバーまでの TCP スループット**を測ります。サーバーをルーターに**有線**でつないでおけば、結果はほぼ「スマホ〜ルーター間の Wi-Fi 区間の実力」です
- 方向: 下り（サーバー → スマホ、iperf3 の `-R`）/ 上り（スマホ → サーバー）/ 両方（下り → 上りの順）。時間 5 / 10 / 30 秒、同時接続 1 / 4 / 8
- 測定中は 1 秒ごとの Mbps の折れ線グラフと針メーター（▲ はリンク速度）。キャンセル可
- 結果: 平均・最大・最小 Mbps と TCP 再送回数。測定中の電波（SSID / RSSI / チャネル・帯域幅 / Wi-Fi 規格 / Tx・Rx リンク速度）も記録し、**効率 = 実測 ÷ リンク速度**（下りは Rx、上りは Tx と比較）を % で表示
- 履歴に「リビング」「寝室」などの場所名を付けて保存（端末内、最新 200 件）。2 件以上選んで横並びで比較、1 件ずつ削除
- サーバーに届かない（接続拒否・タイムアウト）ときは「サーバーの立て方」ガイドを表示
- 相手は LAN 内のアドレス（192.168.x.x / 10.x.x.x / 172.16〜31.x.x / 169.254.x.x / fe80:: / fc00::/7、または LAN 内に解決される `.local` 名）だけ。入力欄にはゲートウェイのサブネットをヒントで出します

### モバイル（v0.3〜）
- 在圏セル（いまつながっている基地局）の **方式**（LTE / 5G NSA / 5G SA）、**RSRP / RSRQ / SINR**、PCI、CI（5G は NCI）、TAC、EARFCN / NR-ARFCN、**バンドと中心周波数**、帯域幅、PLMN
- バンドは「ドコモ B3」「楽天 B3」「au n78」のように**キャリア名つき**で表示（日本 4 キャリアのバンド表を内蔵。v0.3.1 から、キャリアの主なバンド一覧にないバンドでもキャリア名をつける。キャリアが分からないときだけバンド名だけ）
- RSRP の**アナログメーター**（-140〜-44 dBm、色分け）。5G NSA のときは 5G 側の SS-RSRP / SS-SINR も表示
- 直近 120 秒の **RSRP / SINR グラフ**。在圏 PCI が変わった時刻（ハンドオーバー）に縦の点線と新しい PCI を表示
- **周辺セル**一覧（方式・PCI・バンド・RSRP）
- **デュアル SIM 切り替え**: SIM 1 / SIM 2 のボタンで、SIM ごとの在圏セルを表示
- 5G NSA は Android の表示情報（`TelephonyDisplayInfo` の NR NSA / NR Advanced）で判定します
- 在圏セルの帯域幅が分かるときは **理論ピーク目安**（v0.3.1〜）: LTE は 2×2 64QAM 〜 4×4 256QAM の範囲、5G SA の NR は 30kHz・256QAM・4 レイヤーの目安。帯域幅が分からなければ表示しない
- このタブを開いている間だけ 1 秒ごとに更新します

### 用語（v0.3〜）
- RSSI / SNR / チャネルと帯域幅 / QBSS / 11k/v/r / RTT / 遅延とジッター / リンク速度 / iperf3（再送・効率）/ 理論速度 / RSRP / RSRQ / SINR / PCI / ARFCN とバンド / NSA と SA / CA を、やさしい日本語で解説
- 「この数値以上なら快適」「この数値だと混雑」が分かる**色分けの目安表**（例: RSSI は -50 以上で非常に良い、-67 以上で快適 … -80 未満で切れやすい。RSRP は -80 以上で非常に良い … -100 未満で弱い）
- **理論速度（PHY レート）の計算表**: Wi-Fi 4 / 5 / 6 / 6E / 7 × 帯域幅 20〜320MHz × ストリーム数 1〜4 を式で計算（例: Wi-Fi 6・80MHz・2 ストリームで 1,201 Mbps、Wi-Fi 5・80MHz・2 ストリームで 867 Mbps、Wi-Fi 7・320MHz・2 ストリームで 5,765 Mbps）
- LTE / 5G の帯域幅ごとのピーク速度の目安
- 他のタブの数値の横にある **？** をタップすると、その用語の説明まで飛びます

## iperf3 サーバーの立て方

スピードテストの相手として、**ルーターに LAN ケーブルでつないだ** PC か NAS で iperf3 をサーバーモードで動かします（相手も Wi-Fi だと、Wi-Fi 区間を 2 回測ることになります）。

### Windows PC

1. iperf3 の Windows 版を入手して、好きなフォルダに展開します（例: [ar51an/iperf3-win-builds](https://github.com/ar51an/iperf3-win-builds/releases)）
2. そのフォルダで PowerShell を開いて、サーバーを起動します
   ```powershell
   .\iperf3.exe -s
   ```
3. **ファイアウォール**: 初回に出る「Windows セキュリティの重要な警告」で「プライベート ネットワーク」を許可します。出なかった・拒否してしまった場合は、管理者の PowerShell で TCP 5201 の受信を許可します
   ```powershell
   New-NetFirewallRule -DisplayName iperf3 -Direction Inbound -Protocol TCP -LocalPort 5201 -Action Allow -Profile Private
   ```
   （有線の接続が「パブリック ネットワーク」になっていると届きません。設定 → ネットワークとインターネット → イーサネット で「プライベート」にしてください）
4. `ipconfig` を実行して、「イーサネット アダプター」の **IPv4 アドレス**（例: `192.168.10.20`）をアプリに入れます

### NAS

- **Docker**（Synology の Container Manager、QNAP の Container Station なども同じイメージで OK）
  ```sh
  docker run -d --name iperf3 --restart unless-stopped -p 5201:5201 networkstatic/iperf3 -s
  ```
- **パッケージ**（Debian / Ubuntu 系）
  ```sh
  sudo apt install iperf3
  iperf3 -s -D   # デーモンとして起動
  ```
- NAS の IP アドレスは NAS の管理画面かルーターの接続機器一覧で確認できます

### アプリ側

「スピード」タブでサーバーの IP（または `nas.local` のような名前）とポート `5201` を入れて「測定開始」。iperf3 サーバーは同時に 1 つの測定しか受けないので、「両方」は下り → 上りの順に続けて測ります。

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
| インターネット / ネットワーク状態 | 遅延測定・ゲートウェイ取得・LAN 内 iperf3 サーバーへの速度測定 |
| 電話（v0.3〜） | モバイルタブの SIM 切り替えと 5G NSA の判定・データ通信方式の取得。通話や電話番号は読みません。許可しなくても既定 SIM の LTE / 5G の値は表示します |

モバイルタブの基地局情報（在圏セル・周辺セル）にも、Android の仕様で「位置情報（正確）」が必要です。

## 知っておきたい制限

- **スキャン回数**: Android はアプリの Wi-Fi スキャンを 2 分間に 4 回までに制限しています。開発者向けオプションの「Wi-Fi スキャン スロットリング」をオフにすると外れます
- **位置情報がオフ**だとスキャン結果が空になり、SSID も取れません
- **帯域幅**は接続情報からは取れないため、接続中 AP に一致するスキャン結果から表示します（スキャン前は `---`）
- **遅延測定**は ping（ICMP）を使い、使えない端末では TCP 接続時間で代用します
- **RTT** は端末と AP の両方が 802.11mc / az に対応している必要があります
- **スピードテスト**は同梱の iperf3（arm64-v8a 用）を使うため、arm64 端末でだけ動きます。結果はサーバー側の性能（CPU・有線 LAN が 1GbE かどうか）にも左右されます。1GbE のサーバーなら上限はおよそ 940 Mbps です
- **モバイルタブ**
  - キャリアアグリゲーション（CA）で束ねている**全バンドの一覧と、基地局の位置**は通常のアプリには取れません。表示するのは在圏セル（代表の 1 つ）と周辺セルです
  - 更新間隔は**モデム次第**です。1 秒ごとに要求していますが、端末によっては数秒〜十数秒おきにしか新しい値が来ません
  - 5G NSA では 4G のアンカーセルが「在圏セル」になり、5G 側は信号強度だけが取れます。周辺セルを返さないモデムもあります
  - **理論ピーク目安**は在圏セル 1 つの帯域幅から出した目安で、CA で束ねた分は含みません。5G SA の NR の帯域幅は ServiceState から推定するため、電話の権限が無いと出ないことがあり、CA 中は最大の幅を使います。5G NSA のときは 4G のアンカーセルの帯域幅で計算します
  - 日本のキャリアのバンド表は公開情報をもとにした目安です（MVNO・ローミングでは実際と違うことがあります）。28GHz 帯は n257 と表示します
- **リンク速度**（Tx / Rx）は Android が報告する値で、アイドル時は低めに出ることがあります。効率は測定中に読んだ値（中央値）で計算します

## ビルド

```sh
./gradlew testDebugUnitTest assembleDebug
# 模擬スクリーンショットを書き出す
./gradlew testDebugUnitTest -PshotsDir=/tmp/shots --tests '*ScreenshotTest*'
```

- Kotlin / Jetpack Compose、AGP 9.5.3、Gradle 9.6.0、JDK 17、minSdk 30、targetSdk 37
- iperf3 は `third_party/iperf3/build-android.sh` で NDK r29 を使って arm64-v8a 向けにビルドし、`app/src/main/jniLibs/arm64-v8a/libiperf3.so` として同梱しています（`useLegacyPackaging = true` で `nativeLibraryDir` に展開して子プロセスとして実行）
- `v*` タグを push すると GitHub Actions が署名済み APK を作って Releases に公開します

## クレジット

- **iperf3** 3.22.1（[esnet/iperf](https://github.com/esnet/iperf)）を同梱しています。Copyright (c) 2014-2026, The Regents of the University of California, through Lawrence Berkeley National Laboratory。BSD 系ライセンスで、cJSON（MIT）などのコードを含みます。全文は [third_party/iperf3/LICENSE](third_party/iperf3/LICENSE) と、アプリの「スピード → サーバーの立て方 → ライセンス全文を表示」にあります

- OUI 辞書（`app/src/main/assets/oui.txt`）は IEEE の公開データをまとめた [Wireshark の manuf](https://www.wireshark.org/download/automated/data/manuf) から、主要メーカー分を抜き出したものです

## 要件定義

[docs/requirements.md](docs/requirements.md)
