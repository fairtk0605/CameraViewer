package camctrl.gui.panel;

import camctrl.gui.component.DigitCounterPanel;
import camctrl.gui.component.ScanRangePanel;
import camctrl.gui.engine.AcquisitionEngine;
import camctrl.gui.engine.AcquisitionEngine.CaptureMode;
import camctrl.ij.SnapshotSaver;
import camctrl.pico.PicoTriggerClient;
import camctrl.pylon.BaslerCamera;
import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class UserControlPanel extends JPanel {
  private final BaslerCamera camera;
  private final ImageDisplayPanel displayPanel;
  private final AdminSettingsPanel adminPanel;
  private final LogPanel logger;
  private final AcquisitionEngine engine;

  // モード選択
  private final JRadioButton rbCamFreeRun = new JRadioButton("カメラフリーラン (Cam FreeRun)", true);
  private final JRadioButton rbFixedMode = new JRadioButton("外部トリガ：ディレイ固定 (Fixed)");
  private final JRadioButton rbScanMode = new JRadioButton("外部トリガ：スキャン (Sawtooth)");

  // パラメータ操作
  private final DigitCounterPanel delayCounter = new DigitCounterPanel(5, "us"); // 0000.0 〜 9999.9
                                                                                 // us
  private final ScanRangePanel scanRangePanel = new ScanRangePanel();
  private JSlider sldGain;
  private JLabel lblGain;

  // アクションボタン
  private final JButton btnObserveToggle = createActionButton("▶ 観察開始 (Live Observe)");
  private final JButton btnRecordSave = createActionButton("● 動画・AVI保存 (Record AVI)");
  private final JButton btnSnapshot = createActionButton("📸 スナップショット保存 (Snapshot)");

  public UserControlPanel(BaslerCamera camera, PicoTriggerClient pico,
      ImageDisplayPanel displayPanel, AdminSettingsPanel adminPanel, LogPanel logger) {
    this.camera = camera;
    this.displayPanel = displayPanel;
    this.adminPanel = adminPanel;
    this.logger = logger;
    this.engine = new AcquisitionEngine(camera, pico, displayPanel, adminPanel, logger);

    setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

    add(buildModeSection());
    add(Box.createVerticalStrut(6));
    add(buildDelaySection());
    add(Box.createVerticalStrut(6));
    add(scanRangePanel);
    add(Box.createVerticalStrut(6));
    add(buildBrightnessSection());
    add(Box.createVerticalStrut(10));
    add(buildActionSection());
    add(Box.createVerticalGlue());

    setupListeners();
    updateUIState(false, false);
  }

  private JPanel buildModeSection() {
    JPanel p = new JPanel(new GridLayout(3, 1, 2, 2));
    p.setBorder(new TitledBorder("1. Trigger & Delay Mode"));

    ButtonGroup bg = new ButtonGroup();
    for (JRadioButton rb : new JRadioButton[] {rbCamFreeRun, rbFixedMode, rbScanMode}) {
      bg.add(rb);
      p.add(rb);
    }
    return p;
  }

  private JPanel buildDelaySection() {
    JPanel p = new JPanel(new BorderLayout());
    p.setBorder(new TitledBorder("2. Strobe Delay (0.1 us step)"));
    delayCounter.setDelayNs(25000L); // 初期値 25.0 us
    p.add(delayCounter, BorderLayout.CENTER);
    return p;
  }

  private JPanel buildBrightnessSection() {
    JPanel p = new JPanel(new BorderLayout(6, 4));
    p.setBorder(new TitledBorder("4. Brightness (Gain)"));

    int min = (int) camera.getGainMin();
    int max = (int) camera.getGainMax();
    int init = Math.min(max, Math.max(min, 50));
    camera.setGainRaw(init);

    lblGain = new JLabel("Gain: " + init);
    sldGain = new JSlider(min, max, init);
    p.add(lblGain, BorderLayout.WEST);
    p.add(sldGain, BorderLayout.CENTER);
    return p;
  }

  private JPanel buildActionSection() {
    JPanel p = new JPanel(new GridLayout(3, 1, 6, 6));
    p.setBorder(new TitledBorder("5. Observation & Capture"));
    p.add(btnObserveToggle);
    p.add(btnRecordSave);
    p.add(btnSnapshot);
    return p;
  }

  private void setupListeners() {
    for (JRadioButton rb : new JRadioButton[] {rbCamFreeRun, rbFixedMode, rbScanMode}) {
      rb.addActionListener(e -> onModeChanged());
    }

    delayCounter.setOnDelayNsChanged(ns -> {
      if (getSelectedMode() == CaptureMode.FIXED_DELAY) {
        engine.setFixedDelayNs(ns);
      }
    });

    sldGain.addChangeListener(e -> {
      int val = sldGain.getValue();
      lblGain.setText("Gain: " + val);
      camera.setGainRaw(val);
    });

    engine.setDelayUpdateListener(delayCounter::setDelayNs);
    engine.setStateListener(this::updateUIState);

    btnObserveToggle.addActionListener(e -> toggleObservation());
    btnRecordSave.addActionListener(e -> engine.triggerRecording(
        getSelectedMode(), scanRangePanel.buildSweepTableNs(), delayCounter.getDelayNs()));
    btnSnapshot.addActionListener(e -> saveSnapshot());
  }

  private void toggleObservation() {
    if (engine.isRunning()) {
      engine.stop();
    } else {
      engine.start(getSelectedMode(), scanRangePanel.buildSweepTableNs(), delayCounter.getDelayNs(),
          false);
    }
  }

  private void saveSnapshot() {
    try {
      String tag =
          String.format("%s_%.1fus", getSelectedMode().fileTag, delayCounter.getDelayNs() / 1000.0);
      File saved = SnapshotSaver.saveSnapshot(
          displayPanel.getImagePlus(),
          adminPanel.getSaveDirectory(),
          adminPanel.getFilePrefix(),
          tag,
          adminPanel.getSnapshotFormat());
      logger.log("Snapshot saved: " + saved.getAbsolutePath());
    } catch (Exception ex) {
      logger.log("[Snapshot Error] " + ex.getMessage());
    }
  }

  private void onModeChanged() {
    boolean wasRunning = engine.isRunning();
    if (wasRunning)
      engine.stop();
    updateUIState(false, false);
    if (wasRunning) {
      engine.start(getSelectedMode(), scanRangePanel.buildSweepTableNs(), delayCounter.getDelayNs(),
          false);
    }
  }

  private void updateUIState(boolean isRunning, boolean isRecording) {
    CaptureMode mode = getSelectedMode();
    delayCounter.setEditable(mode == CaptureMode.FIXED_DELAY);
    scanRangePanel.setEnabled(mode == CaptureMode.SCAN_DELAY && !isRunning);
    adminPanel.setPixelFormatEditable(!isRunning);

    rbCamFreeRun.setEnabled(!isRecording);
    rbFixedMode.setEnabled(!isRecording);
    rbScanMode.setEnabled(!isRecording);

    btnObserveToggle.setText(isRunning ? "■ 停止 (Stop)" : "▶ 観察開始 (Live Observe)");
    btnRecordSave.setEnabled(!isRecording);
  }

  private CaptureMode getSelectedMode() {
    if (rbFixedMode.isSelected())
      return CaptureMode.FIXED_DELAY;
    if (rbScanMode.isSelected())
      return CaptureMode.SCAN_DELAY;
    return CaptureMode.CAM_FREERUN;
  }

  private static JButton createActionButton(String text) {
    JButton btn = new JButton(text);
    btn.setFont(btn.getFont().deriveFont(Font.BOLD, 13f));
    btn.setPreferredSize(new Dimension(0, 38));
    return btn;
  }

  public void stopWorker() {
    engine.stop();
  }
}
