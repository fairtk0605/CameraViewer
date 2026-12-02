package camctrl.gui.engine;

import camctrl.gui.panel.AdminSettingsPanel;
import camctrl.gui.panel.ImageDisplayPanel;
import camctrl.gui.panel.LogPanel;
import camctrl.ij.AviRecorder;
import camctrl.pico.PicoTriggerClient;
import camctrl.pylon.BaslerCamera;
import camctrl.pylon.BaslerStreamGrabber;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.LongConsumer;
import javax.swing.SwingUtilities;

public class AcquisitionEngine {
  public enum CaptureMode {
    CAM_FREERUN("Cam FreeRun", "freerun"), FIXED_DELAY("Fixed Delay",
        "fixed"), SCAN_DELAY("Sawtooth Scan", "scan");

    public final String displayLabel;
    public final String fileTag;

    CaptureMode(String displayLabel, String fileTag) {
      this.displayLabel = displayLabel;
      this.fileTag = fileTag;
    }
  }

  public interface StateListener {
    void onStateChanged(boolean isRunning, boolean isRecording);
  }

  private final BaslerCamera camera;
  private final PicoTriggerClient pico;
  private final ImageDisplayPanel displayPanel;
  private final AdminSettingsPanel adminPanel;
  private final LogPanel logger;

  private volatile boolean isRunning = false;
  private volatile boolean isRecording = false;
  private volatile CaptureMode currentMode = CaptureMode.CAM_FREERUN;
  private volatile double measuredFps = 30.0;
  private volatile long activeDelayNs = 25000L;

  private long[] sweepTable = new long[0];
  private Thread workerThread;
  private StateListener stateListener;
  private LongConsumer delayUpdateListener;

  public AcquisitionEngine(BaslerCamera camera, PicoTriggerClient pico,
      ImageDisplayPanel displayPanel, AdminSettingsPanel adminPanel, LogPanel logger) {
    this.camera = camera;
    this.pico = pico;
    this.displayPanel = displayPanel;
    this.adminPanel = adminPanel;
    this.logger = logger;

    setupPicoListener();
  }

  public void setStateListener(StateListener listener) {
    this.stateListener = listener;
  }

  public void setDelayUpdateListener(LongConsumer listener) {
    this.delayUpdateListener = listener;
  }

  private void setupPicoListener() {
    pico.setMessageListener(msg -> {
      logger.log("[Pico] " + msg);
      if (msg.startsWith("FRAME_DONE:")) {
        try {
          int idx = Integer.parseInt(msg.substring("FRAME_DONE:".length()).trim());
          if (idx < sweepTable.length) {
            activeDelayNs = sweepTable[idx];
            if (delayUpdateListener != null) {
              SwingUtilities.invokeLater(() -> delayUpdateListener.accept(activeDelayNs));
            }
          }
        } catch (NumberFormatException ignored) {
        }
      } else if (msg.equals("SEQ_FINISHED")) {
        if (isRunning && currentMode == CaptureMode.SCAN_DELAY && !isRecording) {
          pico.startSequence();
        }
      }
    });
  }

  public void setFixedDelayNs(long ns) {
    this.activeDelayNs = ns;
    if (currentMode == CaptureMode.FIXED_DELAY) {
      pico.setStrobeDelayNs(ns);
    }
  }

  public void start(CaptureMode mode, long[] sweepTableNs, long fixedDelayNs,
      boolean recordImmediately) {
    if (isRunning)
      return;
    this.isRunning = true;
    this.currentMode = mode;
    this.isRecording = recordImmediately;

    // モードに応じてカメラのトリガ設定とPicoを自動構成
    if (mode == CaptureMode.CAM_FREERUN) {
      camera.io().setExternalTrigger(false, adminPanel.getTriggerLine());
      pico.stopSequence();
    } else if (mode == CaptureMode.FIXED_DELAY) {
      camera.io().setExternalTrigger(true, adminPanel.getTriggerLine());
      this.activeDelayNs = fixedDelayNs;
      pico.stopSequence();
      pico.setStrobeDelayNs(fixedDelayNs);
    } else if (mode == CaptureMode.SCAN_DELAY) {
      camera.io().setExternalTrigger(true, adminPanel.getTriggerLine());
      this.sweepTable = sweepTableNs;
      this.activeDelayNs = sweepTableNs[0];
      pico.loadSequenceNs(sweepTableNs);
    }

    notifyState();
    workerThread = new Thread(() -> runLoop(recordImmediately), "Acquisition-Engine");
    workerThread.start();
  }

  public void triggerRecording(CaptureMode mode, long[] sweepTableNs, long fixedDelayNs) {
    if (!isRunning) {
      start(mode, sweepTableNs, fixedDelayNs, true);
      return;
    }
    if (mode == CaptureMode.SCAN_DELAY) {
      stop();
      start(CaptureMode.SCAN_DELAY, sweepTableNs, fixedDelayNs, true);
    } else {
      isRecording = true;
      notifyState();
      logger.log("Started AVI Recording (" + mode.displayLabel + ")...");
    }
  }

  public void stop() {
    isRunning = false;
    isRecording = false;
    if (workerThread != null) {
      try {
        workerThread.join(1000);
      } catch (InterruptedException ignored) {
      }
    }
  }

  private void runLoop(boolean stopAfterRecord) {
    AviRecorder recorder = null;
    long recStartNs = 0;
    int recordedFrames = 0;

    try (BaslerStreamGrabber grabber = camera.createStreamGrabber()) {
      grabber.start();
      if (currentMode == CaptureMode.SCAN_DELAY) {
        Thread.sleep(50);
        pico.startSequence();
      }

      long fpsStart = System.nanoTime();
      int fpsFrames = 0;

      while (isRunning) {
        if (isRecording && recorder == null) {
          recorder = new AviRecorder(camera.getWidth(), camera.getHeight());
          recStartNs = System.nanoTime();
          recordedFrames = 0;
        }

        byte[] frame = grabber.retrieveNextFrame(200);
        if (frame == null)
          continue;

        displayPanel.updateFrame(frame);
        fpsFrames++;

        long now = System.nanoTime();
        double sec = (now - fpsStart) / 1_000_000_000.0;
        if (sec >= 0.5) {
          measuredFps = fpsFrames / sec;
          String st = isRecording ? "RECORDING..." : currentMode.displayLabel;
          displayPanel.updateStatus(measuredFps, st);
          fpsFrames = 0;
          fpsStart = now;
        }

        if (isRecording && recorder != null) {
          String label = (currentMode == CaptureMode.CAM_FREERUN)
              ? "Frame=" + (recordedFrames + 1)
              : String.format("Delay=%.1fus", activeDelayNs / 1000.0);
          recorder.addFrame(frame, label);
          recordedFrames++;

          boolean done = (currentMode == CaptureMode.SCAN_DELAY)
              ? (recordedFrames >= sweepTable.length)
              : ((now - recStartNs) / 1_000_000_000.0 >= adminPanel.getFixedRecordSeconds());

          if (done) {
            saveAvi(recorder);
            recorder = null;
            isRecording = false;
            notifyState();
            if (stopAfterRecord)
              break;
            if (currentMode == CaptureMode.SCAN_DELAY)
              pico.startSequence();
          }
        }
      }
    } catch (Exception ex) {
      logger.log("[Engine Error] " + ex.getMessage());
    } finally {
      pico.stopSequence();
      isRunning = false;
      isRecording = false;
      displayPanel.updateStatus(0.0, "Idle");
      notifyState();
    }
  }

  private void saveAvi(AviRecorder recorder) {
    try {
      String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
      File out = new File(adminPanel.getSaveDirectory(),
          String.format("%s_%s_%s.avi", adminPanel.getFilePrefix(), currentMode.fileTag, ts));

      logger.log(String.format("Saving AVI (%d frames @ %.1f fps)...", recorder.getFrameCount(),
          measuredFps));
      recorder.saveAsAvi(out, measuredFps, adminPanel.getAviCompression());
      logger.log("Saved: " + out.getAbsolutePath());
    } catch (Exception e) {
      logger.log("[Save Error] " + e.getMessage());
    }
  }

  private void notifyState() {
    if (stateListener != null) {
      SwingUtilities.invokeLater(() -> stateListener.onStateChanged(isRunning, isRecording));
    }
  }

  public boolean isRunning() {
    return isRunning;
  }
}
