package camctrl.gui;

import camctrl.gui.panel.*;
import camctrl.pico.PicoTriggerClient;
import camctrl.pylon.BaslerCamera;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;

public class MainControlFrame extends JFrame {
  // private final BaslerCamera camera;
  private final PicoTriggerClient pico;
  private final UserControlPanel userPanel;

  public MainControlFrame(BaslerCamera camera) {
    // this.camera = camera;
    this.pico = new PicoTriggerClient();

    setTitle("Basler & Pico Synchronization Studio");
    setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    setSize(1280, 800);
    setLocationRelativeTo(null);

    // 各パネルの生成
    LogPanel logPanel = new LogPanel();
    ImageDisplayPanel imagePanel = new ImageDisplayPanel(camera.getWidth(), camera.getHeight());
    AdminSettingsPanel adminPanel = new AdminSettingsPanel(camera, pico, imagePanel, logPanel);
    this.userPanel = new UserControlPanel(camera, pico, imagePanel, adminPanel, logPanel);

    // 左側（30%）：メイン（ユーザ操作） / 詳細設定 タブ
    JTabbedPane leftTabs = new JTabbedPane();
    leftTabs.addTab("メイン操作", userPanel);
    leftTabs.addTab("詳細設定", adminPanel);

    // 右側（70%）：上70% 画像表示 / 下30% ログ
    JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, imagePanel, logPanel);
    rightSplit.setResizeWeight(0.7);
    rightSplit.setDividerLocation(520);

    // 全体左右分割：左30% / 右70%
    JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftTabs, rightSplit);
    mainSplit.setResizeWeight(0.3);
    mainSplit.setDividerLocation(380);

    add(mainSplit, BorderLayout.CENTER);

    // 初期ハードウェア設定適用
    adminPanel.applyInitialHardwareState();
    logPanel.log("System initialized: " + camera.getCameraInfo());

    addWindowListener(new WindowAdapter() {
      @Override
      public void windowClosing(WindowEvent e) {
        userPanel.stopWorker();
        pico.close();
        camera.close();
        BaslerCamera.terminatePylon();
      }
    });
  }
}
