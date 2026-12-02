package camctrl.gui.component;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class ScanRangePanel extends JPanel {
  private final JSpinner spnStartUs;
  private final JSpinner spnStepUs;
  private final JSpinner spnEndUs;

  public ScanRangePanel() {
    setLayout(new GridBagLayout());
    setBorder(new TitledBorder("3. Scan Parameters (us)"));

    spnStartUs = createUsSpinner(10.0, 0.0, 9999.9, 1.0);
    spnStepUs = createUsSpinner(2.0, 0.1, 1000.0, 0.5);
    spnEndUs = createUsSpinner(50.0, 0.0, 9999.9, 1.0);

    GridBagConstraints g = new GridBagConstraints();
    g.insets = new Insets(3, 4, 3, 4);
    g.fill = GridBagConstraints.HORIZONTAL;

    addRow(g, 0, "Start (us):", spnStartUs);
    addRow(g, 1, "Step (us):", spnStepUs);
    addRow(g, 2, "End (us):", spnEndUs);
  }

  private JSpinner createUsSpinner(double val, double min, double max, double step) {
    JSpinner spn = new JSpinner(new SpinnerNumberModel(val, min, max, step));
    spn.setEditor(new JSpinner.NumberEditor(spn, "0.0"));
    return spn;
  }

  private void addRow(GridBagConstraints g, int row, String label, JSpinner spinner) {
    g.gridy = row;
    g.gridx = 0;
    g.weightx = 0.35;
    add(new JLabel(label), g);
    g.gridx = 1;
    g.weightx = 0.65;
    add(spinner, g);
  }

  /** スイープテーブルをナノ秒(ns)配列として生成 */
  public long[] buildSweepTableNs() {
    long startNs = Math.round(((Number) spnStartUs.getValue()).doubleValue() * 1000.0);
    long stepNs =
        Math.max(100L, Math.round(((Number) spnStepUs.getValue()).doubleValue() * 1000.0));
    long endNs = Math.round(((Number) spnEndUs.getValue()).doubleValue() * 1000.0);

    List<Long> list = new ArrayList<>();
    if (startNs <= endNs) {
      for (long d = startNs; d <= endNs; d += stepNs)
        list.add(d);
    } else {
      for (long d = startNs; d >= endNs; d -= stepNs)
        list.add(d);
    }
    if (list.isEmpty())
      list.add(startNs);
    return list.stream().mapToLong(Long::longValue).toArray();
  }

  @Override
  public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    spnStartUs.setEnabled(enabled);
    spnStepUs.setEnabled(enabled);
    spnEndUs.setEnabled(enabled);
  }
}
