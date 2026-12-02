import camctrl.ij.ImageJConverter;
import camctrl.pylon.BaslerCamera;
import camctrl.pylon.BaslerStreamGrabber;
import ij.ImagePlus;

public class LiveViewTestApp {
  public static void main(String[] args) {
    BaslerCamera.initializePylon();
    try (BaslerCamera camera = new BaslerCamera()) {
      if (BaslerCamera.getDeviceCount() == 0) {
        System.err.println("カメラが見つかりません。");
        return;
      }

      camera.open(0);
      camera.setPixelFormat("Mono8"); // 必要に応じて "Mono12" に変更可能
      camera.setExposureTimeUs(20000.0);
      camera.setGainRaw(50);
      System.out.println(camera.getCameraInfo());

      boolean is12Bit = camera.is12Bit();
      byte[] initBuf = new byte[camera.getWidth() * camera.getHeight() * camera.getBytesPerPixel()];
      ImagePlus imp = ImageJConverter.createImage(
          "Basler Live [0.0 fps]", camera.getWidth(), camera.getHeight(), initBuf, is12Bit);
      imp.show();

      try (BaslerStreamGrabber grabber = camera.createStreamGrabber()) {
        grabber.start();
        long fpsStart = System.nanoTime();
        int frames = 0;

        while (imp.isVisible()) {
          byte[] frame = grabber.retrieveNextFrame(1000);
          if (frame == null)
            continue;

          ImageJConverter.updateImage(imp, frame, is12Bit);
          frames++;

          long now = System.nanoTime();
          double sec = (now - fpsStart) / 1_000_000_000.0;
          if (sec >= 0.5) {
            imp.setTitle(String.format("Basler Live [%.1f fps]", frames / sec));
            frames = 0;
            fpsStart = now;
          }
        }
      }
    } catch (Exception e) {
      e.printStackTrace();
    } finally {
      BaslerCamera.terminatePylon();
    }
  }
}
