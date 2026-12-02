package camctrl.ij;

import ij.ImagePlus;
import ij.io.FileSaver;
import java.io.File;

public class SnapshotSaver {
  public enum ImageFormat {
    TIFF("TIFF (.tif)"), JPEG("JPEG (.jpg)");

    private final String label;

    ImageFormat(String label) {
      this.label = label;
    }

    @Override
    public String toString() {
      return label;
    }
  }

  public static File saveSnapshot(ImagePlus sourceImp, File directory, String prefix, String tag,
      ImageFormat format) {
    if (sourceImp == null)
      throw new IllegalStateException("保存する画像がありません。");
    if (!directory.exists())
      directory.mkdirs();

    // 表示中のImagePlusを複製して保存（プレビューの描画スレッドと競合させないため）
    ImagePlus copy = sourceImp.duplicate();
    FileSaver saver = new FileSaver(copy);

    String ext = (format == ImageFormat.TIFF) ? ".tif" : ".jpg";
    String fileName = String.format("%s_%s_%d%s", prefix, tag, System.currentTimeMillis(), ext);
    File outFile = new File(directory, fileName);

    boolean ok;
    if (format == ImageFormat.TIFF) {
      ok = saver.saveAsTiff(outFile.getAbsolutePath());
    } else {
      // JPEGは8bitのみ対応のため、16bit(Mono12)の場合は8bitに変換して保存
      if (copy.getBitDepth() == 16) {
        copy.getProcessor().setMinAndMax(0, 4095);
        copy.setProcessor(copy.getProcessor().convertToByte(true));
      }
      ok = saver.saveAsJpeg(outFile.getAbsolutePath());
    }

    if (!ok) {
      throw new RuntimeException("画像の保存に失敗しました: " + outFile.getAbsolutePath());
    }
    return outFile;
  }
}
