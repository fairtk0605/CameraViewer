#include <Arduino.h>
#include "hardware/pio.h"
#include "hardware/pwm.h"

// ピン定義
#define PIN_MODE_SEL 6    // ADG419 制御 (0:外部トリガ S1, 1:フリーラン S2)
#define PIN_FREERUN_PWM 5 // ハードウェアPWM フリーラン出力
#define PIN_TRIG_IN 8     // トリガ入力 (負論理: Lowで発火)
#define PIN_STROBE_OUT 10 // ストロボ遅延パルス出力 (pio0 SM1)
#define PIN_CAM_OUT 12    // カメラ即時パルス出力 (pio0 SM0)
#define PIN_OPTO_MON 14   // カメラ Opto Out 監視 (立ち上がり＝露光終了)
#define MAX_SEQ_LEN 1024

// 設定・状態変数
PIO pio = pio0;
uint8_t cur_mode = 0;
float cur_hz = 30.0f;
uint64_t cur_d_ns = 25000, cur_cw_ns = 50000, cur_sw_ns = 10000;
uint64_t seq_ns[MAX_SEQ_LEN];
volatile uint32_t seq_len = 0, seq_idx = 0;
volatile bool seq_run = false, frame_done = false;

// 時間(ns) -> PIOカウント変換 ＆ FIFO送信
inline uint32_t cam_cyc(uint64_t ns) { return (ns < 24) ? 1 : (uint32_t)((ns - 16) / 8); }
inline uint16_t str_cyc(uint64_t ns, uint32_t ov)
{
  uint64_t c = (ns > ov + 16) ? (ns - ov) / 16 : 1;
  return (c > 65535) ? 65535 : (uint16_t)c;
}
inline void push_strobe(uint64_t d, uint64_t w)
{
  pio_sm_put(pio, 1, ((uint32_t)str_cyc(w, 16) << 16) | str_cyc(d, 32));
}

// Opto Out 露光完了割り込み
void on_opto_rise()
{
  if (!seq_run)
    return;
  if (++seq_idx < seq_len)
    push_strobe(cur_d_ns = seq_ns[seq_idx], cur_sw_ns);
  else
    seq_run = false;
  frame_done = true;
}

// PWM & PIO 初期化
void set_pwm(float hz)
{
  cur_hz = constrain(hz, 0.1f, 10000.0f);
  gpio_set_function(PIN_FREERUN_PWM, GPIO_FUNC_PWM);
  uint sl = pwm_gpio_to_slice_num(PIN_FREERUN_PWM);
  uint32_t wrap = min((uint32_t)(500000.0f / cur_hz) - 1, 65535UL);
  pwm_set_clkdiv(sl, 250.0f);
  pwm_set_wrap(sl, wrap);
  pwm_set_chan_level(sl, pwm_gpio_to_channel(PIN_FREERUN_PWM), min(25UL, wrap / 2));
  pwm_set_enabled(sl, true);
}

void init_sm_common(uint sm, uint off, uint len, uint out_pin)
{
  pio_sm_config c = pio_get_default_sm_config();
  sm_config_set_wrap(&c, off, off + len - 1);
  sm_config_set_in_pins(&c, PIN_TRIG_IN);
  sm_config_set_set_pins(&c, out_pin, 1);
  pio_gpio_init(pio, out_pin);
  pio_sm_set_consecutive_pindirs(pio, sm, out_pin, 1, true);
  pio_sm_init(pio, sm, off, &c);
  pio_sm_set_enabled(pio, sm, true);
}

// ============================================================================
// PIO プログラム生成（125MHz動作時: 1クロック = 8ns / ロード先オフセット自動対応）
// ============================================================================
void setup_pio()
{
  uint16_t dummy[10] = {0};

  // SM0: カメラ即時ワンショット（8命令 / 1周 = 8ns）
  pio_program_t prog_cam = {dummy, 8, -1};
  uint off_c = pio_add_program(pio, &prog_cam);
  pio->instr_mem[off_c + 0] = pio_encode_pull(false, false);   // 0: pull noblock : 新データ取得(なければXをOSRへ)
  pio->instr_mem[off_c + 1] = pio_encode_mov(pio_x, pio_osr);  // 1: mov x, osr   : Xレジスタに元値をバックアップ
  pio->instr_mem[off_c + 2] = pio_encode_mov(pio_y, pio_osr);  // 2: mov y, osr   : カウントダウン用にYへコピー
  pio->instr_mem[off_c + 3] = pio_encode_wait_pin(false, 0);   // 3: wait 0 pin, 0: トリガ入力の立下り(0)待機
  pio->instr_mem[off_c + 4] = pio_encode_set(pio_pins, 1);     // 4: set pins, 1  : カメラ出力 HIGH
  pio->instr_mem[off_c + 5] = pio_encode_jmp_y_dec(off_c + 5); // 5: jmp y--, +5  : Yを減算待機 (1周 = 8ns)
  pio->instr_mem[off_c + 6] = pio_encode_set(pio_pins, 0);     // 6: set pins, 0  : カメラ出力 LOW
  pio->instr_mem[off_c + 7] = pio_encode_wait_pin(true, 0);    // 7: wait 1 pin, 0: トリガがHIGHに戻るまで待機
  init_sm_common(0, off_c, 8, PIN_CAM_OUT);

  // SM1: ストロボ精密ディレイ＆動的パルス幅（10命令 / 1周 = 16ns）
  // データ形式: [上位16bit: パルス幅カウント] | [下位16bit: ディレイカウント]
  pio_program_t prog_str = {dummy, 10, -1};
  uint off_s = pio_add_program(pio, &prog_str);
  pio->instr_mem[off_s + 0] = pio_encode_pull(false, false);                         // 0: pull noblock : 新データ取得(なければXをOSRへ)
  pio->instr_mem[off_s + 1] = pio_encode_mov(pio_x, pio_osr);                        // 1: mov x, osr   : 32bit設定値全体をXにバックアップ
  pio->instr_mem[off_s + 2] = pio_encode_out(pio_y, 16);                             // 2: out y, 16    : 下位16bit(ディレイ値)をYへ取り出し
  pio->instr_mem[off_s + 3] = pio_encode_wait_pin(false, 0);                         // 3: wait 0 pin, 0: トリガ入力の立下り(0)待機
  pio->instr_mem[off_s + 4] = pio_encode_jmp_y_dec(off_s + 4) | pio_encode_delay(1); // 4: jmp y--, +4 (1周=16ns)
  pio->instr_mem[off_s + 5] = pio_encode_out(pio_y, 16);                             // 5: out y, 16    : 上位16bit(パルス幅)をYへ取り出し
  pio->instr_mem[off_s + 6] = pio_encode_set(pio_pins, 1);                           // 6: set pins, 1  : ストロボ出力 HIGH
  pio->instr_mem[off_s + 7] = pio_encode_jmp_y_dec(off_s + 7) | pio_encode_delay(1); // 7: jmp y--, +7 (1周=16ns)
  pio->instr_mem[off_s + 8] = pio_encode_set(pio_pins, 0);                           // 8: set pins, 0  : ストロボ出力 LOW
  pio->instr_mem[off_s + 9] = pio_encode_wait_pin(true, 0);                          // 9: wait 1 pin, 0: トリガがHIGHに戻るまで待機
  init_sm_common(1, off_s, 10, PIN_STROBE_OUT);
}

// シリアルコマンド処理
void process_command(String cmd)
{
  cmd.trim();
  if (!cmd.length())
    return;
  const char *arg = cmd.c_str() + 2;

  if (cmd.startsWith("M "))
  {
    digitalWrite(PIN_MODE_SEL, cur_mode = (atoi(arg) ? 1 : 0));
    Serial.printf("OK_MODE:%s\n", cur_mode ? "FREERUN" : "EXT_TRIG");
  }
  else if (cmd.startsWith("F "))
  {
    set_pwm(atof(arg));
    Serial.printf("OK_FREQ:%.2f\n", cur_hz);
  }
  else if (cmd.startsWith("D "))
  {
    seq_run = false;
    push_strobe(cur_d_ns = strtoull(arg, NULL, 10), cur_sw_ns);
    Serial.printf("OK_DELAY_NS:%llu\n", cur_d_ns);
  }
  else if (cmd.startsWith("CW "))
  {
    pio_sm_put(pio, 0, cam_cyc(cur_cw_ns = strtoull(arg + 1, NULL, 10)));
    Serial.printf("OK_CAM_WIDTH_NS:%llu\n", cur_cw_ns);
  }
  else if (cmd.startsWith("SW "))
  {
    push_strobe(cur_d_ns, cur_sw_ns = strtoull(arg + 1, NULL, 10));
    Serial.printf("OK_STROBE_WIDTH_NS:%llu\n", cur_sw_ns);
  }
  else if (cmd == "STATUS")
  {
    Serial.printf("STATUS M=%u F=%.2f D=%llu CW=%llu SW=%llu SEQ=%lu/%lu RUN=%u\n",
                  cur_mode, cur_hz, cur_d_ns, cur_cw_ns, cur_sw_ns, seq_idx, seq_len, seq_run);
  }
  else if (cmd.startsWith("LOAD "))
  {
    seq_run = false;
    seq_len = 0;
    char *p = (char *)cmd.c_str() + 5;
    while (*p && seq_len < MAX_SEQ_LEN)
    {
      seq_ns[seq_len++] = strtoull(p, &p, 10);
      if (*p == ',')
        p++;
    }
    Serial.printf("OK_LOADED:%lu\n", seq_len);
  }
  else if (cmd == "START" && seq_len > 0)
  {
    seq_idx = 0;
    push_strobe(cur_d_ns = seq_ns[0], cur_sw_ns);
    seq_run = true;
    Serial.println("OK_SEQ_STARTED");
  }
  else if (cmd == "STOP")
  {
    seq_run = false;
    Serial.println("OK_STOPPED");
  }
}

void setup()
{
  Serial.begin(115200);
  pinMode(PIN_MODE_SEL, OUTPUT);
  digitalWrite(PIN_MODE_SEL, LOW);
  pinMode(PIN_TRIG_IN, INPUT);
  pinMode(PIN_OPTO_MON, INPUT);

  set_pwm(cur_hz);
  setup_pio();

  pio_sm_put_blocking(pio, 0, cam_cyc(cur_cw_ns));
  push_strobe(cur_d_ns, cur_sw_ns);
  attachInterrupt(digitalPinToInterrupt(PIN_OPTO_MON), on_opto_rise, RISING);
}

void loop()
{
  if (frame_done)
  {
    frame_done = false;
    Serial.printf("FRAME_DONE:%lu\n", seq_idx);
    if (!seq_run)
      Serial.println("SEQ_FINISHED");
  }
  static String rx_buf;
  while (Serial.available())
  {
    char c = (char)Serial.read();
    Serial.write(c); // デバッグ用エコーバック（不要なら削除）
    if (c == '\n' || c == '\r')
    {
      Serial.println();
      if (rx_buf.length())
      {
        process_command(rx_buf);
        rx_buf = "";
      }
    }
    else
      rx_buf += c;
  }
}
