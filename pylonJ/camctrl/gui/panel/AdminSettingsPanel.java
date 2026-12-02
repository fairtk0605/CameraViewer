package camctrl.gui.panel;

import camctrl.ij.AviRecorder.CompressionType;
import camctrl.ij.SnapshotSaver.ImageFormat;
import camctrl.pico.PicoTriggerClient;
import camctrl.pylon.BaslerCamera;
import java.io.File;
import javax.swing.*;

public class AdminSettingsPanel extends JPanel {
  private final CameraSettingsPanel cameraPanel;
  private final PicoSettingsPanel picoPanel;
  private final SaveSettingsPanel savePanel;

  public AdminSettingsPanel(BaslerCamera camera, PicoTriggerClient pico,
      ImageDisplayPanel displayPanel, LogPanel logger) {
    this.cameraPanel = new CameraSettingsPanel(camera, displayPanel, logger);
    this.picoPanel = new PicoSettingsPanel(pico, logger);
    this.savePanel = new SaveSettingsPanel();

    setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

    add(cameraPanel);
    add(Box.createVerticalStrut(6));
    add(picoPanel);
    add(Box.createVerticalStrut(6));
    add(savePanel);
    add(Box.createVerticalGlue());
  }

  public void applyInitialHardwareState() {
    cameraPanel.applyInitialState();
  }

  public void setPixelFormatEditable(boolean editable) {
    cameraPanel.setPixelFormatEditable(editable);
  }

  // --- 各サブパネルへの委譲Getter ---
  public String getTriggerLine() {
    return cameraPanel.getTriggerLine();
  }

  public File getSaveDirectory() {
    return savePanel.getSaveDirectory();
  }

  public String getFilePrefix() {
    return savePanel.getFilePrefix();
  }

  public CompressionType getAviCompression() {
    return savePanel.getAviCompression();
  }

  public ImageFormat getSnapshotFormat() {
    return savePanel.getSnapshotFormat();
  }

  public double getFixedRecordSeconds() {
    return savePanel.getFixedRecordSeconds();
  }
}
