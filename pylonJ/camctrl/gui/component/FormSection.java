package camctrl.gui.component;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class FormSection extends JPanel {
  private final GridBagConstraints g = new GridBagConstraints();
  private int row = 0;

  public FormSection(String title) {
    setLayout(new GridBagLayout());
    setBorder(new TitledBorder(title));
    g.insets = new Insets(3, 4, 3, 4);
    g.fill = GridBagConstraints.HORIZONTAL;
  }

  public void addRow(String label, JComponent comp) {
    g.gridy = row++;
    g.gridwidth = 1;
    g.gridx = 0;
    g.weightx = 0.4;
    add(new JLabel(label), g);
    g.gridx = 1;
    g.weightx = 0.6;
    add(comp, g);
  }

  public void addPairRow(JComponent left, JComponent right) {
    g.gridy = row++;
    g.gridwidth = 1;
    g.gridx = 0;
    g.weightx = 0.5;
    add(left, g);
    g.gridx = 1;
    g.weightx = 0.5;
    add(right, g);
  }

  public void addFullRow(JComponent comp) {
    g.gridy = row++;
    g.gridx = 0;
    g.gridwidth = 2;
    g.weightx = 1.0;
    add(comp, g);
  }
}
