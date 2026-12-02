package camctrl.gui.panel;

import camctrl.gui.component.FormSection;
import camctrl.pico.PicoTriggerClient;
import java.awt.*;
import javax.swing.*;

public class PicoSettingsPanel extends FormSection {
  private final PicoTriggerClient pico;
  private final LogPanel logger;

  private final JComboBox<String> cmbComPort = new JComboBox<>();
  private final JButton btnConnect = new JButton("Connect");
  private final JRadioButton rbPicoExt = new JRadioButton("Ext Trig (M 0)", false);
  private final JRadioButton rbPicoFreeRun = new JRadioButton("PWM FreeRun (M 1)", true);
  private final JSpinner spnPicoFreq =
      new JSpinner(new SpinnerNumberModel(30.0, 0.1, 10000.0, 1.0));
  private final JSpinner spnCamWidthNs =
      new JSpinner(new SpinnerNumberModel(50000L, 100L, 1000000L, 1000L));
  private final JSpinner spnStrobeWidthNs =
      new JSpinner(new SpinnerNumberModel(10000L, 100L, 1000000L, 500L));

  public PicoSettingsPanel(PicoTriggerClient pico, LogPanel logger) {
    super("Pico Timing Circuit (UART)");
    this.pico = pico;
    this.logger = logger;

    JButton btnRefresh = new JButton("↻");
    btnRefresh.addActionListener(e -> refreshPorts());
    JPanel portBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
    portBox.add(cmbComPort);
    portBox.add(btnRefresh);
    portBox.add(btnConnect);
    addFullRow(portBox);

    ButtonGroup bg = new ButtonGroup();
    bg.add(rbPicoExt);
    bg.add(rbPicoFreeRun);
    addPairRow(rbPicoExt, rbPicoFreeRun);

    addRow("PWM Freq (Hz):", spnPicoFreq);
    addRow("Cam Pulse (ns):", spnCamWidthNs);
    addRow("Strobe Pulse (ns):", spnStrobeWidthNs);

    refreshPorts();
    setupListeners();
  }

  private void setupListeners() {
    btnConnect.addActionListener(e -> toggleConnection());
    rbPicoExt.addActionListener(e -> pico.setModeFreeRun(false));
    rbPicoFreeRun.addActionListener(e -> pico.setModeFreeRun(true));
    spnPicoFreq.addChangeListener(
        e -> pico.setFrequencyHz(((Number) spnPicoFreq.getValue()).doubleValue()));
    spnCamWidthNs.addChangeListener(
        e -> pico.setCamPulseWidthNs(((Number) spnCamWidthNs.getValue()).longValue()));
    spnStrobeWidthNs.addChangeListener(
        e -> pico.setStrobePulseWidthNs(((Number) spnStrobeWidthNs.getValue()).longValue()));
  }

  private void toggleConnection() {
    if (pico.isConnected()) {
      pico.disconnect();
      btnConnect.setText("Connect");
      logger.log("Pico disconnected.");
      return;
    }
    String port = (String) cmbComPort.getSelectedItem();
    if (port != null && pico.connect(port)) {
      btnConnect.setText("Disconnect");
      logger.log("Pico connected: " + port);
      pico.setModeFreeRun(rbPicoFreeRun.isSelected());
      pico.setFrequencyHz(((Number) spnPicoFreq.getValue()).doubleValue());
      pico.setCamPulseWidthNs(((Number) spnCamWidthNs.getValue()).longValue());
      pico.setStrobePulseWidthNs(((Number) spnStrobeWidthNs.getValue()).longValue());
    } else {
      logger.log("Failed to connect Pico: " + port);
    }
  }

  private void refreshPorts() {
    cmbComPort.removeAllItems();
    PicoTriggerClient.getAvailablePorts().forEach(cmbComPort::addItem);
  }
}
