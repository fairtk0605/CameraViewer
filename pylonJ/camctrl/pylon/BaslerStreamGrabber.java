package camctrl.pylon;

import camctrl.pylon.jna.PylonCLibrary;
import camctrl.pylon.jna.PylonException;
import camctrl.pylon.jna.PylonGrabResult;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;

public class BaslerStreamGrabber implements AutoCloseable {
  private static final PylonCLibrary pylon = PylonCLibrary.INSTANCE;
  private static final int NUM_BUFFERS = 3; // 遅延防止のため最小限のリングバッファ数

  private final BaslerCamera camera;
  private long hGrabber = 0;
  private long hWait = 0;
  private boolean isRunning = false;
  private Memory[] buffers;
  private Pointer[] bufferHandles;
  private int fifoIndex = 0;

  BaslerStreamGrabber(BaslerCamera camera) {
    this.camera = camera;
  }

  public void start() {
    if (isRunning)
      return;
    long hDev = camera.getDeviceHandle();
    int payloadSize = camera.getWidth() * camera.getHeight() * camera.getBytesPerPixel();

    LongByReference grabberRef = new LongByReference(0);
    PylonException.checkError(pylon.PylonDeviceGetStreamGrabber(hDev, 0, grabberRef),
        "StreamGrabber取得失敗");
    this.hGrabber = grabberRef.getValue();
    PylonException.checkError(pylon.PylonStreamGrabberOpen(hGrabber), "StreamGrabberオープン失敗");

    LongByReference waitRef = new LongByReference(0);
    PylonException.checkError(pylon.PylonStreamGrabberGetWaitObject(hGrabber, waitRef),
        "WaitObject取得失敗");
    this.hWait = waitRef.getValue();

    PylonException.checkError(pylon.PylonStreamGrabberSetMaxNumBuffer(hGrabber, NUM_BUFFERS),
        "MaxNumBuffer設定失敗");
    PylonException.checkError(pylon.PylonStreamGrabberSetMaxBufferSize(hGrabber, payloadSize),
        "MaxBufferSize設定失敗");
    PylonException.checkError(pylon.PylonStreamGrabberPrepareGrab(hGrabber), "PrepareGrab失敗");

    buffers = new Memory[NUM_BUFFERS];
    bufferHandles = new Pointer[NUM_BUFFERS];
    for (int i = 0; i < NUM_BUFFERS; i++) {
      buffers[i] = new Memory(payloadSize);
      PointerByReference hBufRef = new PointerByReference();
      PylonException.checkError(
          pylon.PylonStreamGrabberRegisterBuffer(hGrabber, buffers[i], payloadSize, hBufRef),
          "バッファ登録失敗");
      bufferHandles[i] = hBufRef.getValue();
      PylonException.checkError(
          pylon.PylonStreamGrabberQueueBuffer(hGrabber, bufferHandles[i], null), "バッファ投入失敗");
    }
    fifoIndex = 0;

    camera.params().setString("AcquisitionMode", "Continuous");
    camera.params().executeCommand("AcquisitionStart");
    this.isRunning = true;
  }

  /** キューに溜まったフレームを消化し、最新の1フレームのみ返す（タイムアウト時はnull） */
  public byte[] retrieveNextFrame(int timeoutMs) {
    if (!isRunning)
      throw new IllegalStateException("ストリーミング未開始");

    ByteByReference waitResult = new ByteByReference((byte) 0);
    PylonException.checkError(pylon.PylonWaitObjectWait(hWait, timeoutMs, waitResult), "待機エラー");
    if (waitResult.getValue() == 0)
      return null;

    PylonGrabResult result = new PylonGrabResult();
    ByteByReference ready = new ByteByReference((byte) 0);
    byte[] latestImage = null;
    int bufferSize = camera.getWidth() * camera.getHeight() * camera.getBytesPerPixel();

    while (true) {
      PylonException.checkError(pylon.PylonStreamGrabberRetrieveResult(hGrabber, result, ready),
          "結果取得エラー");
      if (ready.getValue() == 0)
        break;

      int idx = fifoIndex;
      fifoIndex = (fifoIndex + 1) % NUM_BUFFERS;

      if (latestImage == null) {
        latestImage = new byte[bufferSize];
      }
      buffers[idx].read(0, latestImage, 0, bufferSize);

      PylonException.checkError(
          pylon.PylonStreamGrabberQueueBuffer(hGrabber, bufferHandles[idx], null), "バッファ再投入失敗");
    }

    return latestImage;
  }

  public void stop() {
    if (!isRunning)
      return;
    try {
      pylon.PylonStreamGrabberFinishGrab(hGrabber);
      try {
        camera.params().executeCommand("AcquisitionStop");
      } catch (Exception ignored) {
      }
      pylon.PylonStreamGrabberFlushBuffersToOutput(hGrabber);

      PylonGrabResult dummy = new PylonGrabResult();
      ByteByReference ready = new ByteByReference((byte) 0);
      do {
        pylon.PylonStreamGrabberRetrieveResult(hGrabber, dummy, ready);
      } while (ready.getValue() != 0);

      if (bufferHandles != null) {
        for (int i = 0; i < NUM_BUFFERS; i++) {
          if (bufferHandles[i] != null)
            pylon.PylonStreamGrabberDeregisterBuffer(hGrabber, bufferHandles[i]);
          if (buffers[i] != null)
            buffers[i].close();
        }
      }
      pylon.PylonStreamGrabberClose(hGrabber);
    } finally {
      isRunning = false;
      hGrabber = 0;
      hWait = 0;
    }
  }

  @Override
  public void close() {
    stop();
  }
}
