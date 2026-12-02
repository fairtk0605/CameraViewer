package camctrl.pylon;

import java.util.ArrayList;
import java.util.List;

public class BaslerIoController {
  private final BaslerParameterAccessor params;

  BaslerIoController(BaslerParameterAccessor params) {
    this.params = params;
  }

  public void setExternalTrigger(boolean enable, String lineName) {
    params.setString("TriggerSelector", "FrameStart");
    if (enable) {
      params.setString("TriggerMode", "On");
      params.setString("TriggerSource", lineName);
      params.setString("TriggerActivation", "RisingEdge");
    } else {
      params.setString("TriggerMode", "Off");
    }
  }

  public List<String> getAvailableTriggerInputLines() {
    List<String> lines = new ArrayList<>();
    for (String entry : params.getAvailableEnumEntries("TriggerSource")) {
      if (entry.startsWith("Line"))
        lines.add(entry);
    }
    if (lines.isEmpty())
      lines.add("Line1");
    return lines;
  }

  public List<String> getAvailableOutputLines() {
    List<String> outLines = new ArrayList<>();
    String prev = params.getString("LineSelector");
    for (String line : params.getAvailableEnumEntries("LineSelector")) {
      try {
        params.setString("LineSelector", line);
        String mode = params.getString("LineMode");
        if ("Output".equals(mode) || line.startsWith("Out")) {
          outLines.add(line);
        } else {
          params.setString("LineMode", "Output");
          outLines.add(line);
          params.setString("LineMode", mode);
        }
      } catch (Exception ignored) {
      }
    }
    if (!"N/A".equals(prev)) {
      try {
        params.setString("LineSelector", prev);
      } catch (Exception ignored) {
      }
    }
    if (outLines.isEmpty())
      outLines.add("Out1");
    return outLines;
  }

  public List<String> getAvailableOutputSources(String outLine) {
    params.setString("LineSelector", outLine);
    return params.getAvailableEnumEntries("LineSource");
  }

  public void setOutputLineSource(String outLine, String lineSource) {
    params.setString("LineSelector", outLine);
    try {
      params.setString("LineMode", "Output");
    } catch (Exception ignored) {
    }
    params.setString("LineSource", lineSource);
  }
}
