package camctrl.pico;

import com.fazecast.jSerialComm.SerialPort;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class PicoTriggerClient implements AutoCloseable {
  private SerialPort port;
  private OutputStream out;
  private Thread rxThread;
  private volatile boolean running = false;
  private Consumer<String> messageListener;

  /** 利用可能なCOMポート名の一覧を取得 */
  public static List<String> getAvailablePorts() {
    return Arrays.stream(SerialPort.getCommPorts())
        .map(SerialPort::getSystemPortName)
        .collect(Collectors.toList());
  }

  public void setMessageListener(Consumer<String> listener) {
    this.messageListener = listener;
  }

  public boolean connect(String portName) {
    disconnect();
    port = SerialPort.getCommPort(portName);
    port.setBaudRate(115200);
    // Pico USB-CDC通信にはDTR/RTSの有効化が必須
    port.setDTR();
    port.setRTS();
    port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 200, 0);

    if (!port.openPort()) {
      return false;
    }

    out = port.getOutputStream();
    running = true;
    rxThread = new Thread(this::readLoop, "Pico-UART-RX");
    rxThread.setDaemon(true);
    rxThread.start();
    return true;
  }

  private void readLoop() {
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(port.getInputStream(), StandardCharsets.UTF_8))) {
      while (running && port != null && port.isOpen()) {
        try {
          String line = reader.readLine();
          if (line != null) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && messageListener != null) {
              messageListener.accept(trimmed);
            }
          }
        } catch (Exception ignored) {
          // 読み取りタイムアウト時は継続
        }
      }
    } catch (Exception e) {
      if (running && messageListener != null) {
        messageListener.accept("[UART Error] " + e.getMessage());
      }
    }
  }

  public synchronized void sendCommand(String cmd) {
    if (!isConnected())
      return;
    try {
      byte[] bytes = (cmd + "\n").getBytes(StandardCharsets.UTF_8);
      out.write(bytes);
      out.flush();
    } catch (Exception e) {
      if (messageListener != null) {
        messageListener.accept("[Send Error] " + e.getMessage());
      }
    }
  }

  // --- Pico専用コマンドヘルパー ---
  public void setModeFreeRun(boolean freeRun) {
    sendCommand("M " + (freeRun ? 1 : 0));
  }

  public void setFrequencyHz(double hz) {
    sendCommand(String.format("F %.2f", hz));
  }

  public void setStrobeDelayNs(long ns) {
    sendCommand("D " + ns);
  }

  public void setCamPulseWidthNs(long ns) {
    sendCommand("CW " + ns);
  }

  public void setStrobePulseWidthNs(long ns) {
    sendCommand("SW " + ns);
  }

  public void requestStatus() {
    sendCommand("STATUS");
  }

  public void loadSequenceNs(long[] delaysNs) {
    String csv = Arrays.stream(delaysNs).mapToObj(String::valueOf).collect(Collectors.joining(","));
    sendCommand("LOAD " + csv);
  }

  public void startSequence() {
    sendCommand("START");
  }

  public void stopSequence() {
    sendCommand("STOP");
  }

  public boolean isConnected() {
    return port != null && port.isOpen();
  }

  public void disconnect() {
    running = false;
    if (port != null) {
      port.closePort();
      port = null;
    }
  }

  @Override
  public void close() {
    disconnect();
  }
}
