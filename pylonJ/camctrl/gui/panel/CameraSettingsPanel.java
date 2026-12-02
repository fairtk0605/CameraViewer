package camctrl.gui.panel;

import camctrl.gui.component.FormSection;
import camctrl.pylon.BaslerCamera;
import java.util.List;
import javax.swing.*;

public class CameraSettingsPanel extends FormSection {
  private final BaslerCamera camera;
  private final ImageDisplayPanel displayPanel;
  private final LogPanel logger;

  private final JComboBox<String> cmbTriggerInLine = new JComboBox<>();
  private final JComboBox<String> cmbTriggerOutLine = new JComboBox<>();
  private final JComboBox<String> cmbOutLineSource = new JComboBox<>();
  private final JComboBox<String> cmbPixelFormat =
      new JComboBox<>(new String[] {"Mono8", "Mono12"});
  private final JSpinner spnExposureUs =
      new JSpinner(new SpinnerNumberModel(20000.0, 20.0, 1000000.0, 1000.0));

  public CameraSettingsPanel(BaslerCamera camera, ImageDisplayPanel displayPanel, LogPanel logger) {
    super("Camera Hardware & I/O Settings");
    this.camera = camera;
    this.displayPanel = displayPanel;
    this.logger = logger;

    detectCameraIOLines();

    addRow("Trigger Input Line:", cmbTriggerInLine);
    addRow("Trigger Out Line:", cmbTriggerOutLine);
    addRow("Out Signal Source:", cmbOutLineSource);
    addRow("Pixel Format:", cmbPixelFormat);
    addRow("Exposure (us):", spnExposureUs);

    setupListeners();
  }

  private void detectCameraIOLines() {
    camera.io().getAvailableTriggerInputLines().forEach(cmbTriggerInLine::addItem);

    List<String> outLines = camera.io().getAvailableOutputLines();
    outLines.forEach(cmbTriggerOutLine::addItem);

    if (!outLines.isEmpty()) {
      List<String> sources = camera.io().getAvailableOutputSources(outLines.get(0));
      sources.forEach(cmbOutLineSource::addItem);
      if (sources.contains("ExposureActive")) {
        cmbOutLineSource.setSelectedItem("ExposureActive");
      }
    }
  }

  private void setupListeners() {
    cmbTriggerOutLine.addActionListener(e -> applyOutputLineConfig());
    cmbOutLineSource.addActionListener(e -> applyOutputLineConfig());
    cmbPixelFormat.addActionListener(e -> onPixelFormatChanged());
    spnExposureUs.addChangeListener(
        e -> camera.setExposureTimeUs(((Number) spnExposureUs.getValue()).doubleValue()));
  }

  public void applyInitialState() {
    camera.setExposureTimeUs(((Number) spnExposureUs.getValue()).doubleValue());
    applyOutputLineConfig();
  }

  public void setPixelFormatEditable(boolean editable) {
    cmbPixelFormat.setEnabled(editable);
  }

  private void applyOutputLineConfig() {
    String outLine = (String) cmbTriggerOutLine.getSelectedItem();
    String source = (String) cmbOutLineSource.getSelectedItem();
    if (outLine == null || source == null)
      return;
    try {
      camera.io().setOutputLineSource(outLine, source);
      logger.log(String.format("Camera Output [%s] -> %s", outLine, source));
    } catch (Exception ex) {
      logger.log("[Output Config Error] " + ex.getMessage());
    }
  }

  private void onPixelFormatChanged() {
    String fmt = (String) cmbPixelFormat.getSelectedItem();
    try {
      camera.setPixelFormat(fmt);
      if (displayPanel != null) {
        displayPanel.resetImageBuffer(camera.getWidth(), camera.getHeight(), camera.is12Bit());
      }
      logger.log("PixelFormat changed -> " + fmt);
    } catch (Exception ex) {
      logger.log("[Format Error] " + ex.getMessage());
    }
  }

  public String getTriggerLine() {
    return (String) cmbTriggerInLine.getSelectedItem();
  }
}
