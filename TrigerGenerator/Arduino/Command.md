# コマンド一覧（シリアルモニタ ＆ Java Swing 連携用）

| コマンド例 | 機能 | Pi Pico からの応答例 |
| :--- | :--- | :--- |
| `M 0` / `M 1` | トリガー切替（`0`:外部 / `1`:フリーラン） | `OK_MODE:EXT_TRIG` / `OK_MODE:FREERUN` |
| `F 30` | フリーラン周波数を `30.00 Hz` に変更 | `OK_FREQ:30.00` |
| `D 25000` | ストロボディレイを `25,000 ns` に変更 | `OK_DELAY_NS:25000` |
| `CW 50000` | カメラパルス幅を `50,000 ns` に変更 | `OK_CAM_WIDTH_NS:50000` |
| `SW 10000` | ストロボパルス幅を `10,000 ns` に変更 | `OK_STROBE_WIDTH_NS:10000` |
| `STATUS` | 現在の全設定値とシーケンス状態を返却 | `STATUS M=0 F=30.00 D=25000 CW=50000 SW=10000 SEQ=0/0 RUN=0` |
| `LOAD 10000,20000` | オートディレイ配列（ns）の事前ロード | `OK_LOADED:2` |
| `START` / `STOP` | オートディレイ撮影の開始 / 停止 | `OK_SEQ_STARTED` / `OK_STOPPED` |
