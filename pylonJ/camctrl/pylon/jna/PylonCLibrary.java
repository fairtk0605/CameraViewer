package camctrl.pylon.jna;

import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import java.util.Collections;
import java.util.Map;

public interface PylonCLibrary extends PylonCoreAPI, PylonParameterAPI, PylonStreamAPI {
  /**
   * Pylon Path Example
   * "C:\\Program Files\\Basler\\pylon 10\\Runtime\\x64"
   */

  String PYLON_RUNTIME_PATH = "";

  Map<String, Object> OPTIONS = Collections.singletonMap("open_flags", 0x00000008);

  PylonCLibrary INSTANCE = load();

  static PylonCLibrary load() {
    NativeLibrary.addSearchPath("PylonC_v10", PYLON_RUNTIME_PATH);
    return Native.load("PylonC_v10", PylonCLibrary.class, OPTIONS);
  }
}
