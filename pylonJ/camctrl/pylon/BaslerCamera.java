package camctrl.pylon;

import camctrl.pylon.jna.PylonCLibrary;
import camctrl.pylon.jna.PylonException;
import camctrl.pylon.jna.PylonGrabResult;
import com.sun.jna.Memory;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.LongByReference;

public class BaslerCamera implements AutoCloseable {
  private static final PylonCLibrary pylon = PylonCLibrary.INSTANCE;
  private static final int ACCESS_CONTROL_STREAM = 1 | 2;

  private long hDev = 0;
  private boolean isOpen = false;
  private BaslerParameterAccessor params;
  private BaslerIoController io;

  private Memory singleBuffer;
  private int width;
  private int height;
  private String pixelFormat = "Mono8";

  public static void initializePylon() {
    pylon.PylonInitialize();
  }

  public static void terminatePylon() {
    pylon.PylonTerminate();
  }

  public static long getDeviceCount() {
    LongByReference num = new LongByReference(0);
    PylonException.checkError(pylon.PylonEnumerateDevices(num), "カメラ台数取得失敗");
    return num.getValue();
  }

  public void open(long deviceIndex) {
    LongByReference hDevRef = new LongByReference(0);
    PylonException.checkError(pylon.PylonCreateDeviceByIndex(deviceIndex, hDevRef), "デバイス作成失敗");
    this.hDev = hDevRef.getValue();

    PylonException.checkError(pylon.PylonDeviceOpen(hDev, ACCESS_CONTROL_STREAM), "デバイスオープン失敗");
    this.isOpen = true;
    this.params = new BaslerParameterAccessor(hDev);
    this.io = new BaslerIoController(params);

    this.width = (int) params.getInt("Width");
    this.height = (int) params.getInt("Height");

    setPixelFormat("Mono8");
    configureDefaults();
  }

  private void configureDefaults() {
    io.setExternalTrigger(false, "Line1");
    params.setString("ExposureAuto", "Off");
    params.setString("ExposureMode", "Timed");
    params.setString("GainAuto", "Off");
    params.setString("GainSelector", "All");

    try {
      params.setString("AcquisitionFrameRateEnable", "False");
    } catch (Exception ignored) {
    }
    try {
      params.setInt("GevSCPSPacketSize", 3900);
      params.setInt("GevSCPD", 300);
      params.setInt("GevHeartbeatTimeout", 3000);
    } catch (Exception ignored) {
    }
  }

  // --- サブコントローラ取得 ---
  public BaslerParameterAccessor params() {
    ensureOpen();
    return params;
  }

  public BaslerIoController io() {
    ensureOpen();
    return io;
  }

  public BaslerStreamGrabber createStreamGrabber() {
    ensureOpen();
    return new BaslerStreamGrabber(this);
  }

  // --- 撮像フォーマット・基本パラメータ ---
  public void setPixelFormat(String format) {
    params.setString("PixelFormat", format);
    this.pixelFormat = params.getString("PixelFormat");
    if (singleBuffer != null)
      singleBuffer.close();
    this.singleBuffer = new Memory((long) width * height * getBytesPerPixel());
  }

  public void setExposureTimeUs(double us) {
    params.setFloatClamped("ExposureTimeAbs", us);
  }

  public double getExposureTimeUs() {
    return params.getFloat("ExposureTimeAbs");
  }

  public void setGainRaw(long gain) {
    params.setIntClamped("GainRaw", gain);
  }

  public long getGainRaw() {
    return params.getInt("GainRaw");
  }

  public long getGainMin() {
    return params.getIntMin("GainRaw");
  }

  public long getGainMax() {
    return params.getIntMax("GainRaw");
  }

  public String getCameraInfo() {
    return String.format("Model: %s | Size: %dx%d (%s) | Exp: %.1f us | Gain: %d (%d-%d)",
        params.getString("DeviceModelName"), width, height, pixelFormat,
        getExposureTimeUs(), getGainRaw(), getGainMin(), getGainMax());
  }

  // --- 1枚撮影 ---
  public byte[] grabSingleFrame(int timeoutMs) {
    ensureOpen();
    int bufferSize = width * height * getBytesPerPixel();
    PylonGrabResult result = new PylonGrabResult();
    ByteByReference ready = new ByteByReference((byte) 0);

    PylonException.checkError(
        pylon.PylonDeviceGrabSingleFrame(hDev, 0, singleBuffer, bufferSize, result, ready,
            timeoutMs),
        "フレーム取得エラー");

    if (ready.getValue() == 0 || result.Status != PylonGrabResult.STATUS_GRABBED) {
      throw new PylonException("フレーム取得未完了", result.ErrorCode);
    }

    byte[] data = new byte[bufferSize];
    singleBuffer.read(0, data, 0, bufferSize);
    return data;
  }

  private void ensureOpen() {
    if (!isOpen)
      throw new IllegalStateException("カメラが開かれていません");
  }

  long getDeviceHandle() {
    return hDev;
  }

  public int getWidth() {
    return width;
  }

  public int getHeight() {
    return height;
  }

  public String getPixelFormat() {
    return pixelFormat;
  }

  public boolean is12Bit() {
    return "Mono12".equals(pixelFormat);
  }

  public int getBytesPerPixel() {
    return is12Bit() ? 2 : 1;
  }

  @Override
  public void close() {
    if (isOpen && hDev != 0) {
      pylon.PylonDeviceClose(hDev);
      isOpen = false;
    }
    if (hDev != 0) {
      pylon.PylonDestroyDevice(hDev);
      hDev = 0;
    }
    if (singleBuffer != null) {
      singleBuffer.close();
      singleBuffer = null;
    }
  }
}
