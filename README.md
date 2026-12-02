# CameraViewer — High-Speed Strobe Imaging & Trigger Control System

Basler 産業用カメラ（Pylon SDK）の制御・画像収録を行う **Java Swing / ImageJ アプリケーション**、ナノ秒オーダーの低ジッタ遅延制御を行う **Raspberry Pi Pico トリガージェネレータ**、および高速パルス発光用の **アバランシェ LED パルサー回路** を統合した高速ストロボ撮像システムです。

---

## システム構成概要

本システムは、以下の3つのサブシステムで構成されています。

```text
[ PC (Java 8 Swing / ImageJ) ]
       │  ▲
       │  │ USB-Serial (UART: ディレイ設定 / シーケンス制御)
       ▼  │
[ TriggerGenerator (Raspberry Pi Pico / RP2040) ]
   ├──► Camera Trigger ──► [ Basler Camera ] ──► Image Data (GigE / USB3) ──► [ PC ]
   │                              │
   │                              ▼ (Opto Out: 露光完了通知)
   │                       [ TriggerGenerator ] (次フレームのディレイ自動更新)
   │
   └──► Strobe Trigger (高精度ディレイ) ──► [ AvarancheLedPulser ] ──► 超短パルスLED発光
```

---

## ディレクトリ構成

各サブシステムの詳細な仕様・セットアップ手順・回路情報は、それぞれのディレクトリ内の `README.md` を参照してください。

| ディレクトリ | 概要 | 主な使用技術・デバイス |
| :--- | :--- | :--- |
| **[`pylonJ/`](./pylonJ/README.md)** | カメラ映像のリアルタイム表示、ディレイ制御、スキャン撮像、AVI/TIFF/JPEG保存を行うPC側GUIアプリ | Java 8 (Swing / FlatLaf), JNA (Pylon C API), ImageJ, jSerialComm |
| **[`TrigerGenerator/`](./TrigerGenerator/README.md)** | 外部トリガーまたは内蔵PWMを基準に、カメラおよびストロボへ低ジッタパルスを出力する制御基板＆ファームウェア | Raspberry Pi Pico (RP2040 PIO / PWM), ADG419, 74HC14, KiCad |
| **[`AvarancheLedPulser/`](./AvarancheLedPulser/README.md)** | トリガー入力を受けて高速大電流パルスを駆動するLEDパルサー基板の回路図・PCBレイアウト | KiCad (MAX1771 昇圧回路, FAN3111E ゲートドライバ, アバランシェ駆動) |

---

## 主な機能

* **超低ジッタ・ナノ秒遅延制御**: RP2040 の PIO（Programmable I/O）ステートマシンを利用し、100 ns 未満のジッタでカメラ露光とストロボ発光のタイミングを制御します。
* **3つの撮像モード**:
  1. **Cam FreeRun**: カメラ単体での連続ライブビュー・録画
  2. **Fixed Delay**: 0.1 µs（100 ns）ステップで任意のディレイを固定したストロボ撮像
  3. **Sawtooth Scan**: 指定した開始・ステップ・終了ディレイ（µs）でディレイ値を自動スイープしながら連続撮像（カメラの `Opto Out` 露光完了信号に同期して次フレームのディレイを自動更新）
* **ImageJ 連携**: 取得した 8-bit / 12-bit モノクロ画像をリアルタイム表示し、スナップショット（TIFF / JPEG）やラベル付き AVI 動画として保存可能です。

---

## クイックスタート

1. **ハードウェアの準備**:
   * `TrigerGenerator` と `AvarancheLedPulser` を配線し、Basler カメラの Opto In / Opto Out と接続します。
   * Raspberry Pi Pico に `TrigerGenerator/Arduino/TrigerMaker.ino` を書き込みます。
2. **PC アプリケーションの起動**:
   * Basler Pylon SDK をインストールし、`pylonJ/camctrl/pylon/jna/PylonCLibrary.java` 内の `PYLON_RUNTIME_PATH` にランタイムディレクトリを設定します（詳細は [`pylonJ/README.md`](./pylonJ/README.md) を参照）。
   * 必要な JAR ライブラリをクラスパスに配置し、`BaslerPicoControllerApp` をビルド・実行します。

---

## ライセンス・サードパーティ製ソフトウェアについて

* 本リポジトリのソースコードおよびハードウェア設計データは **[MIT License](./LICENSE)** の下で公開されています。
* 本システムは以下の外部 SDK およびオープンソースライブラリを利用しています。これらは本リポジトリには同梱されていないため、各提供元のライセンスに従って別途導入してください。
  * **Basler Pylon Camera Software Suite**: Proprietary (Basler AG)
  * **ImageJ (`ij.jar`)**: Public Domain
  * **JNA (`jna.jar`)**: Apache License 2.0 / LGPL 2.1
  * **jSerialComm**: Apache License 2.0 / LGPL 3.0
  * **FlatLaf**: Apache License 2.0
  * **Arduino-Pico (RP2040 Core)**: LGPL 2.1
