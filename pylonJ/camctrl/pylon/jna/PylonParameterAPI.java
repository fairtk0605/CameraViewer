package camctrl.pylon.jna;

import com.sun.jna.ptr.DoubleByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.ByteByReference;

import com.sun.jna.win32.StdCallLibrary;

public interface PylonParameterAPI extends StdCallLibrary {
  int PylonDeviceExecuteCommandFeature(long hDev, String featureName);

  int PylonDeviceFeatureFromString(long hDev, String featureName, String value);

  int PylonDeviceFeatureToString(long hDev, String featureName, byte[] pBuf,
      LongByReference pBufLen);

  int PylonDeviceGetIntegerFeature(long hDev, String featureName, LongByReference value);

  int PylonDeviceSetIntegerFeature(long hDev, String featureName, long value);

  int PylonDeviceGetIntegerFeatureMin(long hDev, String featureName, LongByReference value);

  int PylonDeviceGetIntegerFeatureMax(long hDev, String featureName, LongByReference value);

  int PylonDeviceGetFloatFeature(long hDev, String featureName, DoubleByReference value);

  int PylonDeviceSetFloatFeature(long hDev, String featureName, double value);

  int PylonDeviceGetFloatFeatureMin(long hDev, String featureName, DoubleByReference value);

  int PylonDeviceGetFloatFeatureMax(long hDev, String featureName, DoubleByReference value);

  int PylonDeviceGetNodeMap(long hDev, LongByReference hNodeMap);

  int GenApiNodeMapGetNode(long hNodeMap, String pName, LongByReference hNode);

  int GenApiEnumerationGetNumEntries(long hNode, LongByReference pNumEntries);

  int GenApiEnumerationGetEntryByIndex(long hNode, long index, LongByReference hEntry);

  int GenApiNodeGetName(long hNode, byte[] pBuf, LongByReference pBufLen);

  int GenApiNodeIsAvailable(long hNode, ByteByReference pAvailable);
}
