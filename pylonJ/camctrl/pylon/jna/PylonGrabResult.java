package camctrl.pylon.jna;

import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import java.util.Arrays;
import java.util.List;

public class PylonGrabResult extends Structure {
  public static final int STATUS_GRABBED = 2;

  public Pointer hBuffer;
  public Pointer Context;
  public Pointer pBuffer;
  public int Status;
  public long FrameNr;
  public int PayloadType;
  public int PixelType;
  public long TimeStamp;
  public int SizeX;
  public int SizeY;
  public int OffsetX;
  public int OffsetY;
  public int PaddingX;
  public int PaddingY;
  public long PayloadSize;
  public int ErrorCode;
  public long BlockID;
  public byte[] reservedPadding = new byte[128]; // ネイティブ構造体サイズ超過によるメモリ破壊防止

  @Override
  protected List<String> getFieldOrder() {
    return Arrays.asList(
        "hBuffer", "Context", "pBuffer", "Status", "FrameNr",
        "PayloadType", "PixelType", "TimeStamp",
        "SizeX", "SizeY", "OffsetX", "OffsetY", "PaddingX", "PaddingY",
        "PayloadSize", "ErrorCode", "BlockID", "reservedPadding");
  }
}
