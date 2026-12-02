import camctrl.gui.MainControlFrame;
import camctrl.pylon.BaslerCamera;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class BaslerPicoControllerApp {
  public static void main(String[] args) {
    FlatLightLaf.setup();
    BaslerCamera.initializePylon();

    if (BaslerCamera.getDeviceCount() == 0) {
      JOptionPane.showMessageDialog(null, "Baslerカメラが見つかりません。", "起動エラー", JOptionPane.ERROR_MESSAGE);
      BaslerCamera.terminatePylon();
      return;
    }

    BaslerCamera camera = new BaslerCamera();
    try {
      camera.open(0);
    } catch (Exception e) {
      // オープン途中で失敗した場合も、必ずカメラとPylonを解放して次回ロックを防ぐ
      try {
        camera.close();
      } catch (Exception ignored) {
      }
      BaslerCamera.terminatePylon();
      JOptionPane.showMessageDialog(null,
          "カメラのオープンに失敗しました（他アプリで使用中か、前回終了直後の可能性があります）。\n数秒待ってから再試行してください。\n\n詳細: " + e.getMessage(),
          "起動エラー", JOptionPane.ERROR_MESSAGE);
      return;
    }

    SwingUtilities.invokeLater(() -> new MainControlFrame(camera).setVisible(true));
  }
}
