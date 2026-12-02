import camctrl.ij.ImageJConverter;
import camctrl.pylon.BaslerCamera;
import ij.ImagePlus;

public class SingleGrabTestApp {
  public static void main(String[] args) {
    System.out.println("=== Basler + ImageJ 1枚撮影テスト ===");

    try {
      BaslerCamera.initializePylon();

      if (BaslerCamera.getDeviceCount() == 0) {
        System.err.println("カメラが見つかりません。");
        return;
      }

      try (BaslerCamera camera = new BaslerCamera()) {
        camera.open(0);

        System.out.println("【変更前】 " + camera.getCameraInfo());

        // テスト用パラメータ設定（必要に応じて "Mono12" も指定可能）
        camera.setPixelFormat("Mono8");
        camera.setExposureTimeUs(20000.0);
        camera.setGainRaw(50);

        System.out.println("【変更後】 " + camera.getCameraInfo());

        // 1画像取得
        byte[] frameData = camera.grabSingleFrame(3000);
        printPixelStats(frameData, camera.is12Bit());

        // ImagePlusとして表示
        String title = String.format("Basler [%s] (Exp: %.1fms, Gain: %d)",
            camera.getPixelFormat(), camera.getExposureTimeUs() / 1000.0, camera.getGainRaw());
        ImagePlus imp = ImageJConverter.createImage(
            title, camera.getWidth(), camera.getHeight(), frameData, camera.is12Bit());
        imp.show();
      }

    } catch (Exception e) {
      e.printStackTrace();
    } finally {
      BaslerCamera.terminatePylon();
      System.out.println("Pylon終了処理完了。");
    }
  }

  /** 8bit / 12bit 画像データの最小・最大・平均輝度を表示 */
  private static void printPixelStats(byte[] data, boolean is12Bit) {
    int maxLimit = is12Bit ? 4095 : 255;
    int min = maxLimit;
    int max = 0;
    long sum = 0;
    int pixelCount = is12Bit ? data.length / 2 : data.length;

    for (int i = 0; i < pixelCount; i++) {
      int val = is12Bit
          ? ((data[i * 2] & 0xFF) | ((data[i * 2 + 1] & 0xFF) << 8))
          : (data[i] & 0xFF);
      if (val < min)
        min = val;
      if (val > max)
        max = val;
      sum += val;
    }
    double avg = (double) sum / pixelCount;
    System.out.printf("画像統計 -> Min: %d, Max: %d, Avg: %.2f (Range: 0-%d)%n", min, max, avg,
        maxLimit);
  }
}
