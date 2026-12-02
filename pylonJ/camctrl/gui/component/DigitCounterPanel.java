package camctrl.gui.component;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.LongConsumer;
import javax.swing.*;

public class DigitCounterPanel extends JPanel {
  private final int totalDigits; // 例: 5桁なら 0000.0 us (最大 9999.9 us)
  private final long maxTenthsUs;
  private final JButton[] digitButtons;
  private long valueTenthsUs = 0; // 1 = 0.1 us = 100 ns
  private boolean editable = true;
  private LongConsumer onDelayNsChanged;

  public DigitCounterPanel(int totalDigits, String unitLabel) {
    this.totalDigits = totalDigits;
    this.maxTenthsUs = (long) Math.pow(10, totalDigits) - 1;
    this.digitButtons = new JButton[totalDigits];

    setLayout(new FlowLayout(FlowLayout.LEFT, 2, 2));

    for (int i = 0; i < totalDigits; i++) {
      // 右から1桁目の手前に小数点を配置
      if (i == totalDigits - 1) {
        JLabel dot = new JLabel(".");
        dot.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        add(dot);
      }

      final int power = totalDigits - 1 - i;
      final long step = (long) Math.pow(10, power);

      JButton btn = new JButton("0");
      btn.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
      btn.setMargin(new Insets(4, 7, 4, 7));
      btn.setFocusPainted(false);
      btn.setToolTipText("左クリック: +1 / 右クリック: -1");

      btn.addMouseListener(new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
          if (!editable)
            return;
          if (SwingUtilities.isLeftMouseButton(e)) {
            addTenths(step);
          } else if (SwingUtilities.isRightMouseButton(e)) {
            addTenths(-step);
          }
        }
      });

      digitButtons[i] = btn;
      add(btn);
    }

    if (unitLabel != null && !unitLabel.isEmpty()) {
      JLabel unit = new JLabel(" " + unitLabel);
      unit.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
      add(unit);
    }

    updateDisplay();
  }

  public void setOnDelayNsChanged(LongConsumer listener) {
    this.onDelayNsChanged = listener;
  }

  /** ナノ秒(ns)指定で表示を更新（0.1us = 100ns単位に丸め） */
  public void setDelayNs(long ns) {
    long tenths = Math.round(ns / 100.0);
    long clamped = Math.max(0, Math.min(maxTenthsUs, tenths));
    if (this.valueTenthsUs != clamped) {
      this.valueTenthsUs = clamped;
      updateDisplay();
    }
  }

  /** 現在の設定値をナノ秒(ns)で取得 */
  public long getDelayNs() {
    return valueTenthsUs * 100L;
  }

  private void addTenths(long delta) {
    long next = Math.max(0, Math.min(maxTenthsUs, this.valueTenthsUs + delta));
    if (this.valueTenthsUs != next) {
      this.valueTenthsUs = next;
      updateDisplay();
      if (onDelayNsChanged != null) {
        onDelayNsChanged.accept(getDelayNs());
      }
    }
  }

  public void setEditable(boolean editable) {
    this.editable = editable;
    for (JButton btn : digitButtons) {
      btn.setEnabled(editable);
    }
  }

  private void updateDisplay() {
    String fmt = String.format("%0" + totalDigits + "d", valueTenthsUs);
    for (int i = 0; i < totalDigits; i++) {
      digitButtons[i].setText(String.valueOf(fmt.charAt(i)));
    }
  }
}
