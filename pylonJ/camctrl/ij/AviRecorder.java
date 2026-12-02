package camctrl.ij;

import ij.ImagePlus;
import ij.ImageStack;
import ij.plugin.filter.AVI_Writer;
import ij.process.ByteProcessor;
import java.io.File;
import java.io.IOException;

public class AviRecorder {
  public enum CompressionType {
    UNCOMPRESSED(AVI_Writer.NO_COMPRESSION, "Uncompressed"), JPEG(AVI_Writer.JPEG_COMPRESSION,
        "JPEG");

    private final int ijCompressionCode;
    private final String label;

    CompressionType(int code, String label) {
      this.ijCompressionCode = code;
      this.label = label;
    }

    public int getCode() {
      return ijCompressionCode;
    }

    @Override
    public String toString() {
      return label;
    }
  }

  private final int width;
  private final int height;
  private final ImageStack stack;

  public AviRecorder(int width, int height) {
    this.width = width;
    this.height = height;
    this.stack = new ImageStack(width, height);
  }

  public synchronized void addFrame(byte[] pixels, String sliceLabel) {
    if (pixels == null || pixels.length != width * height)
      return;
    byte[] copy = new byte[pixels.length];
    System.arraycopy(pixels, 0, copy, 0, pixels.length);
    stack.addSlice(sliceLabel, new ByteProcessor(width, height, copy));
  }

  public synchronized int getFrameCount() {
    return stack.getSize();
  }

  public synchronized void saveAsAvi(File outputFile, double fps, CompressionType compression)
      throws IOException {
    if (stack.getSize() == 0) {
      throw new IllegalStateException("保存するフレームがありません。");
    }
    File parent = outputFile.getParentFile();
    if (parent != null && !parent.exists()) {
      parent.mkdirs();
    }

    ImagePlus imp = new ImagePlus(outputFile.getName(), stack);
    imp.getCalibration().fps = (fps > 0.1) ? fps : 30.0;

    AVI_Writer writer = new AVI_Writer();
    writer.writeImage(imp, outputFile.getAbsolutePath(), compression.getCode(), 90);
  }
}
