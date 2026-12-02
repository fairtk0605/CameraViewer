# TrigerGenerator — Ultra-Low Jitter Trigger & Delay Generator

**Raspberry Pi Pico (RP2040)** の PIO（Programmable I/O）とハードウェア PWM を活用し、外部トリガーまたは内蔵フリーラン PWM に同期して、**カメラ露光トリガー**と**ナノ秒精度の遅延ストロボトリガー**を生成するハードウェア＆ファームウェア一式です。

---

## 主な特徴

* **100 ns 未満の超低ジッタ制御（RP2040 PIO）**:
  * **PIO0 SM0（カメラ即時出力）**: トリガー立ち下がり検知から最小遅延でカメラパルスを出力（時間分解能 8 ns / 1クロック @ 125 MHz）。
  * **PIO0 SM1（ストロボ遅延出力）**: 32-bit ワードにパックされたディレイ値とパルス幅を受け取り、高精度ディレイ後にストロボパルスを出力（時間分解能 16 ns / 2クロック @ 125 MHz）。
* **ハードウェア PWM フリーラン生成**: CPU 負荷ゼロで 0.1 Hz ～ 10,000 Hz の周期パルスを生成（`clkdiv = 250.0f`、パルス幅 50 µs 固定）。
* **露光完了割り込みによる自動シーケンス進行**: カメラの `Opto Out` 立ち上がりエッジを監視し、1フレームの露光完了ごとに次のディレイ値を PIO FIFO へ自動投入（最大 1,024 フレームのスイープに対応）。
* **ノンブロッキング USB-CDC シリアル通信**: 115200 bps で PC 側 Java アプリケーション（`pylonJ`）からの設定変更・シーケンス実行コマンドに即時応答します。

---

## ファイル構成

```text
TrigerGenerator/
├── README.md
├── Arduino/
│   ├── TrigerMaker.ino              # Raspberry Pi Pico 用メインスケッチ（Arduino-Pico）
│   ├── Command.md                   # USBシリアルコマンドリファレンス
│   └── Prompt.md                    # ファームウェア設計仕様書
└── kiCad/
    ├── TrigerGenerator.kicad_pro    # KiCad プロジェクトファイル
    ├── TrigerGenerator.kicad_sch    # 回路図ファイル
    └── TrigerGenerator.kicad_pcb    # PCB レイアウトファイル
```

---

## ハードウェア仕様・ピン割り当て

### 回路構成（KiCad 設計）

* **マイコンモジュール**: Raspberry Pi Pico (`A1`)
* **電源回路**: DC +12V 入力（バレルジャック `J1`・スイッチ `SW1`）から三端子レギュレータ `U2`（`L78L05`）で +5V を生成し、ダイオード `D1` 経由で `VSYS` へ供給
* **トリガーソース切替**: SPDT アナログスイッチ `U3`（`ADG419BN`）により、外部トリガー入力（BNC `J2`）と Pi Pico 生成のフリーラン PWM を切り替え
* **波形整形・レベル変換**: シュミットトリガインバータ `U1`（`74HC14`）および分圧抵抗（`R3` 330 Ω / `R4` 560 Ω）による 5V ⇔ 3.3V レベル変換と出力バッファリング

### Raspberry Pi Pico GPIO 割り当て（`TrigerMaker.ino` 準拠）

| GPIO | ピン番号 | ネット名 / 定数名 | 方向 | 機能・備考 |
| :--- | :---: | :--- | :---: | :--- |
| **GP5** | Pin 7 | `PIN_FREERUN_PWM` | OUT | ハードウェア PWM フリーラン信号出力（`ADG419BN` Pin 8 へ接続） |
| **GP6** | Pin 9 | `PIN_STROBE_OUT` | OUT | ストロボ遅延パルス出力（PIO0 SM1、BNC `J4` へ出力） |
| **GP8** | Pin 11 | `PIN_TRIG_IN` | IN | トリガー検知入力（負論理：立ち下がりエッジで発火） |
| **GP10** | Pin 14 | `PIN_MODE_SEL` | OUT | `ADG419BN` 切替制御（`0`: 外部トリガ / `1`: フリーラン） |
| **GP12** | Pin 16 | `PIN_CAM_OUT` | OUT | カメラ即時トリガー出力（PIO0 SM0、カメラ接続ヘッダ `J3` Pin 4 へ） |
| **GP14** | Pin 19 | `PIN_OPTO_MON` | IN | カメラ `Opto Out` 監視（3.3V プルアップ、立ち上がりエッジ割り込み） |

### 外部コネクタ仕様

* **`J1`**: DC +12V 電源入力ジャック
* **`J2`**: 外部トリガー入力用 BNC コネクタ（1 kΩ プルダウン `R8` 付き）
* **`J4`**: ストロボトリガー出力用 BNC コネクタ（`AvarancheLedPulser` の `J3` と接続）
* **`J3` (5ピンヘッダ)**: Basler カメラ I/O 接続用（1: `+12V`, 2: `GND`, 3: `GND`, 4: カメラトリガー出力, 5: カメラ `Opto Out` 入力）

---

## ファームウェアのビルド・書き込み方法

1. Arduino IDE にボードマネージャから **Raspberry Pi Pico/RP2040 (Earle Philhower版 Arduino-Pico)** をインストールします。
2. ボードに **Raspberry Pi Pico**、CPU Speed に **125 MHz**（デフォルト）を選択します。
3. `Arduino/TrigerMaker.ino` を開き、Pi Pico へ書き込みます。

---

## シリアルコマンド仕様（115200 bps / 改行コード `\n` または `\r`）

詳細は [`Arduino/Command.md`](./Arduino/Command.md) を参照してください。

| コマンド | 説明 | 応答例 |
| :--- | :--- | :--- |
| `M 0` / `M 1` | トリガーモード切替（`0`: 外部トリガ, `1`: フリーラン） | `OK_MODE:EXT_TRIG` / `OK_MODE:FREERUN` |
| `F <Hz>` | フリーラン PWM 周波数の変更（0.1 ～ 10000.0 Hz） | `OK_FREQ:30.00` |
| `D <ns>` | ストロボディレイの設定（ナノ秒単位） | `OK_DELAY_NS:25000` |
| `CW <ns>` | カメラトリガーパルス幅の設定（ナノ秒単位） | `OK_CAM_WIDTH_NS:50000` |
| `SW <ns>` | ストロボトリガーパルス幅の設定（ナノ秒単位） | `OK_STROBE_WIDTH_NS:10000` |
| `LOAD <ns0>,<ns1>,...` | スキャン用ディレイ配列のロード（最大 1024 件） | `OK_LOADED:2` |
| `START` / `STOP` | シーケンス撮像の開始 / 停止 | `OK_SEQ_STARTED` / `OK_STOPPED` |
| `STATUS` | 現在の全パラメータおよびシーケンス状態の取得 | `STATUS M=0 F=30.00 D=25000 CW=50000 SW=10000 SEQ=0/0 RUN=0` |
