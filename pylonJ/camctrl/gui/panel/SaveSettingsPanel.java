package camctrl.gui.panel;

import camctrl.gui.component.FormSection;
import camctrl.ij.AviRecorder.CompressionType;
import camctrl.ij.SnapshotSaver.ImageFormat;
import java.awt.*;
import java.io.File;
import javax.swing.*;

public class SaveSettingsPanel extends FormSection {
  private final JTextField txtSaveDir = new JTextField(
      System.getProperty("user.home") + File.separator + "Desktop" + File.separator
          + "BaslerCaptures");
  private final JTextField txtFilePrefix = new JTextField("capture");
  private final JComboBox<CompressionType> cmbAviFormat = new JComboBox<>(CompressionType.values());
  private final JComboBox<ImageFormat> cmbSnapFormat = new JComboBox<>(ImageFormat.values());
  private final JSpinner spnFixedRecordSec =
      new JSpinner(new SpinnerNumberModel(3.0, 0.5, 60.0, 0.5));

  public SaveSettingsPanel() {
    super("Recording & Snapshot Settings");

    JButton btnBrowse = new JButton("...");
    btnBrowse.addActionListener(e -> chooseDirectory());
    JPanel dirBox = new JPanel(new BorderLayout(2, 0));
    dirBox.add(txtSaveDir, BorderLayout.CENTER);
    dirBox.add(btnBrowse, BorderLayout.EAST);

    addRow("Save Folder:", dirBox);
    addRow("File Prefix:", txtFilePrefix);
    addRow("AVI Codec:", cmbAviFormat);
    addRow("Snapshot Format:", cmbSnapFormat);
    addRow("Fixed Rec Sec:", spnFixedRecordSec);
  }

  private void chooseDirectory() {
    JFileChooser fc = new JFileChooser(txtSaveDir.getText());
    fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
    if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
      txtSaveDir.setText(fc.getSelectedFile().getAbsolutePath());
    }
  }

  public File getSaveDirectory() {
    return new File(txtSaveDir.getText());
  }

  public String getFilePrefix() {
    return txtFilePrefix.getText().trim();
  }

  public CompressionType getAviCompression() {
    return (CompressionType) cmbAviFormat.getSelectedItem();
  }

  public ImageFormat getSnapshotFormat() {
    return (ImageFormat) cmbSnapFormat.getSelectedItem();
  }

  public double getFixedRecordSeconds() {
    return ((Number) spnFixedRecordSec.getValue()).doubleValue();
  }
}
