package camctrl.pylon;

import camctrl.pylon.jna.PylonCLibrary;
import camctrl.pylon.jna.PylonException;
import com.sun.jna.Native;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.DoubleByReference;
import com.sun.jna.ptr.LongByReference;
import java.util.ArrayList;
import java.util.List;

public class BaslerParameterAccessor {
  private static final PylonCLibrary pylon = PylonCLibrary.INSTANCE;
  private final long hDev;

  BaslerParameterAccessor(long hDev) {
    this.hDev = hDev;
  }

  public void executeCommand(String cmd) {
    PylonException.checkError(pylon.PylonDeviceExecuteCommandFeature(hDev, cmd), cmd + " 実行失敗");
  }

  public void setString(String name, String value) {
    PylonException.checkError(pylon.PylonDeviceFeatureFromString(hDev, name, value),
        name + " 設定失敗");
  }

  public String getString(String name) {
    byte[] buf = new byte[256];
    LongByReference len = new LongByReference(buf.length);
    return (pylon.PylonDeviceFeatureToString(hDev, name, buf, len) == 0) ? Native.toString(buf)
        : "N/A";
  }

  public void setInt(String name, long value) {
    PylonException.checkError(pylon.PylonDeviceSetIntegerFeature(hDev, name, value),
        name + " 設定失敗");
  }

  public void setIntClamped(String name, long value) {
    long clamped = Math.max(getIntMin(name), Math.min(getIntMax(name), value));
    setInt(name, clamped);
  }

  public long getInt(String name) {
    LongByReference v = new LongByReference(0);
    PylonException.checkError(pylon.PylonDeviceGetIntegerFeature(hDev, name, v), name + " 取得失敗");
    return v.getValue();
  }

  public long getIntMin(String name) {
    LongByReference v = new LongByReference(0);
    PylonException.checkError(pylon.PylonDeviceGetIntegerFeatureMin(hDev, name, v),
        name + " 最小値失敗");
    return v.getValue();
  }

  public long getIntMax(String name) {
    LongByReference v = new LongByReference(0);
    PylonException.checkError(pylon.PylonDeviceGetIntegerFeatureMax(hDev, name, v),
        name + " 最大値失敗");
    return v.getValue();
  }

  public void setFloat(String name, double value) {
    PylonException.checkError(pylon.PylonDeviceSetFloatFeature(hDev, name, value), name + " 設定失敗");
  }

  public void setFloatClamped(String name, double value) {
    double clamped = Math.max(getFloatMin(name), Math.min(getFloatMax(name), value));
    setFloat(name, clamped);
  }

  public double getFloat(String name) {
    DoubleByReference v = new DoubleByReference(0.0);
    PylonException.checkError(pylon.PylonDeviceGetFloatFeature(hDev, name, v), name + " 取得失敗");
    return v.getValue();
  }

  public double getFloatMin(String name) {
    DoubleByReference v = new DoubleByReference(0.0);
    PylonException.checkError(pylon.PylonDeviceGetFloatFeatureMin(hDev, name, v), name + " 最小値失敗");
    return v.getValue();
  }

  public double getFloatMax(String name) {
    DoubleByReference v = new DoubleByReference(0.0);
    PylonException.checkError(pylon.PylonDeviceGetFloatFeatureMax(hDev, name, v), name + " 最大値失敗");
    return v.getValue();
  }

  /** 指定したEnum機能の利用可能な選択肢名を動的に取得 */
  public List<String> getAvailableEnumEntries(String featureName) {
    List<String> result = new ArrayList<>();
    try {
      LongByReference hMap = new LongByReference(0);
      LongByReference hNode = new LongByReference(0);
      LongByReference numEntries = new LongByReference(0);

      if (pylon.PylonDeviceGetNodeMap(hDev, hMap) != 0)
        return result;
      if (pylon.GenApiNodeMapGetNode(hMap.getValue(), featureName, hNode) != 0
          || hNode.getValue() == 0)
        return result;
      if (pylon.GenApiEnumerationGetNumEntries(hNode.getValue(), numEntries) != 0)
        return result;

      String prefix = "EnumEntry_" + featureName + "_";
      for (long i = 0; i < numEntries.getValue(); i++) {
        LongByReference hEntry = new LongByReference(0);
        if (pylon.GenApiEnumerationGetEntryByIndex(hNode.getValue(), i, hEntry) == 0
            && hEntry.getValue() != 0) {
          ByteByReference avail = new ByteByReference((byte) 0);
          pylon.GenApiNodeIsAvailable(hEntry.getValue(), avail);
          if (avail.getValue() != 0) {
            byte[] buf = new byte[256];
            LongByReference len = new LongByReference(buf.length);
            if (pylon.GenApiNodeGetName(hEntry.getValue(), buf, len) == 0) {
              String raw = Native.toString(buf);
              result.add(raw.startsWith(prefix) ? raw.substring(prefix.length()) : raw);
            }
          }
        }
      }
    } catch (Exception ignored) {
    }
    return result;
  }
}
