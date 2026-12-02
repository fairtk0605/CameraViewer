package camctrl.pylon.jna;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.win32.StdCallLibrary;

public interface PylonCoreAPI extends StdCallLibrary {
  void PylonInitialize();

  void PylonTerminate();

  int PylonEnumerateDevices(LongByReference numDevices);

  int PylonCreateDeviceByIndex(long index, LongByReference hDev);

  int PylonDeviceOpen(long hDev, int accessMode);

  int PylonDeviceClose(long hDev);

  int PylonDestroyDevice(long hDev);

  int PylonDeviceGrabSingleFrame(
      long hDev, int channel, Pointer pBuffer, long bufferSize,
      PylonGrabResult pGrabResult, ByteByReference pReady, int timeoutMs);
}
