# pylonJ — Basler Camera & Pico Synchronization Studio (Java GUI)

Basler 産業用カメラ（Pylon C API v10）の直接制御、ImageJ ベースの画像処理・保存、および Raspberry Pi Pico トリガージェネレータとのシリアル連携を行う **Java Swing デスクトップアプリケーション**です。

---

## 主な特徴

* **Pylon C API の直接制御（JNA）**: `PylonC_v10.dll` を JNA（Java Native Access）経由で直接呼び出し、低遅延なリングバッファ（3フレーム）によるライブビューとハードウェアトリガー制御を実現しています。
* **8-bit / 12-bit モノクロ対応**: `Mono8` および `Mono12` フォーマットの動的切り替えに対応しています。
* **3つの撮像・同期モード**:
  * **Cam FreeRun**: カメラ単体での連続ライブビューおよび指定秒数の AVI 録画
  * **Fixed Delay**: 0.1 µs（100 ns）単位のデジットカウンタでストロボディレイをリアルタイム変更しながらの同期観察・録画
  * **Sawtooth Scan**: Start / Step / End（µs）を指定したディレイ自動スイープ撮像（Pico からの `FRAME_DONE:<idx>` 通知に同期して各フレームにディレイ値をラベル記録）
* **高機能プレビュー＆保存**: クリック位置中心のズームイン／アウト、Fit / 100% 表示、TIFF / JPEG スナップショット保存、無圧縮 / JPEG 圧縮 AVI 動画保存に対応しています。

---

## 依存環境・ライブラリ

* **JDK**: Java 8 以上
* **ネイティブ SDK**: Basler Pylon Camera Software Suite（`PylonC_v10` ランタイム）
* **Java ライブラリ（Classpath に追加が必要）**:
  * `jna.jar` / `jna-platform.jar`（JNA）
  * `ij.jar`（ImageJ）
  * `jSerialComm.jar`（シリアル通信）
  * `flatlaf.jar`（FlatLaf モダンUIテーマ）

---

## パッケージ・ファイル構成

```text
pylonJ/
├── README.md
├── BaslerPicoControllerApp.java      # メイン GUI アプリケーション（エントリポイント）
├── LiveViewTestApp.java              # カメラ単体 ライブビュー動作確認用
├── SingleGrabTestApp.java            # カメラ単体 1枚撮影・輝度統計テスト用
├── PylonCleanPathTest.java           # Pylon DLL ロード・デバイス認識テスト用
└── camctrl/
    ├── gui/
    │   ├── MainControlFrame.java     # メインウィンドウ構成（左右分割・終了処理）
    │   ├── component/                # カスタムUI部品（DigitCounterPanel, ScanRangePanel 等）
    │   ├── engine/
    │   │   └── AcquisitionEngine.java # 画像取得ループ・Pico同期・AVI録画エンジン
    │   └── panel/                    # 操作・設定・画像表示・ログの各パネル
    ├── ij/                           # ImageJ 変換・保存（ImageJConverter, SnapshotSaver, AviRecorder）
    ├── pico/
    │   └── PicoTriggerClient.java    # Pi Pico との USB-CDC シリアル通信クライアント
    └── pylon/                        # Basler カメラ制御ラッパー（BaslerCamera, StreamGrabber, IoController）
        └── jna/                      # Pylon C API の JNA インターフェース定義
```

---

## セットアップと実行方法

### 1. Pylon ランタイムパスの設定

`camctrl/pylon/jna/PylonCLibrary.java`（および単体テスト用の `PylonCleanPathTest.java`）内の定数 `PYLON_RUNTIME_PATH` に、ご自身の環境における `PylonC_v10.dll` のディレクトリパスを設定してください。

```java
// 設定例 (Windows)
String PYLON_RUNTIME_PATH = "C:\\Program Files\\Basler\\pylon 10\\Runtime\\x64";
```

### 2. ビルドと起動

必要な JAR ファイルをクラスパスに含めてコンパイル・実行します。

```bash
# コンパイル（Windows の場合はクラスパス区切りを ; に変更）
javac -encoding UTF-8 -cp ".;lib/*" BaslerPicoControllerApp.java LiveViewTestApp.java SingleGrabTestApp.java PylonCleanPathTest.java camctrl/**/*.java

# メイン GUI アプリの起動
java -cp ".;lib/*" BaslerPicoControllerApp
```

---

## 操作手順（メイン GUI）

1. **ハードウェア設定（「詳細設定」タブ）**:
   * **Camera Hardware & I/O**: カメラの `Trigger Input Line`（例: `Line1`）、`Trigger Out Line`（例: `Out1`、`ExposureActive`）、`Pixel Format`、`Exposure (us)` を設定します。
   * **Pico Timing Circuit (UART)**: Pi Pico の COM ポートを選択して `Connect` を押し、トリガーソース（外部トリガー `M 0` / フリーラン `M 1`）やパルス幅を設定します。
   * **Recording & Snapshot**: 保存先フォルダ、ファイル名プレフィックス、AVI 圧縮方式（Uncompressed / JPEG）、スナップショット形式（TIFF / JPEG）を設定します。
2. **観察・撮影（「メイン操作」タブ）**:
   * **1. Trigger & Delay Mode** で撮像モードを選択します。
   * **2. Strobe Delay**（左クリックで +1、右クリックで -1）または **3. Scan Parameters** を設定します。
   * `▶ 観察開始 (Live Observe)` でライブプレビューを開始し、`● 動画・AVI保存` や `📸 スナップショット保存` でデータを記録します。
