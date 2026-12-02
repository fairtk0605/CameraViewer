package camctrl.ij;

import ij.ImagePlus;
import ij.process.ByteProcessor;
import ij.process.ShortProcessor;

public class ImageJConverter {

  public static ImagePlus createImage(String title, int width, int height, byte[] rawBytes,
      boolean is12Bit) {
    if (is12Bit) {
      short[] shorts = bytesToShorts(rawBytes);
      ShortProcessor sp = new ShortProcessor(width, height, shorts, null);
      sp.setMinAndMax(0, 4095); // 12bitのフルレンジで表示
      return new ImagePlus(title, sp);
    } else {
      return new ImagePlus(title, new ByteProcessor(width, height, rawBytes));
    }
  }

  public static void updateImage(ImagePlus imp, byte[] rawBytes, boolean is12Bit) {
    if (imp == null)
      return;
    if (is12Bit && imp.getProcessor() instanceof ShortProcessor) {
      short[] current = (short[]) imp.getProcessor().getPixels();
      int len = Math.min(current.length, rawBytes.length / 2);
      for (int i = 0; i < len; i++) {
        int lo = rawBytes[i * 2] & 0xFF;
        int hi = rawBytes[i * 2 + 1] & 0xFF;
        current[i] = (short) ((hi << 8) | lo);
      }
      imp.updateAndDraw();
    } else if (!is12Bit && imp.getProcessor() instanceof ByteProcessor) {
      byte[] current = (byte[]) imp.getProcessor().getPixels();
      if (current.length == rawBytes.length) {
        System.arraycopy(rawBytes, 0, current, 0, rawBytes.length);
        imp.updateAndDraw();
      }
    }
  }

  private static short[] bytesToShorts(byte[] rawBytes) {
    int count = rawBytes.length / 2;
    short[] shorts = new short[count];
    for (int i = 0; i < count; i++) {
      int lo = rawBytes[i * 2] & 0xFF;
      int hi = rawBytes[i * 2 + 1] & 0xFF;
      shorts[i] = (short) ((hi << 8) | lo);
    }
    return shorts;
  }
}
