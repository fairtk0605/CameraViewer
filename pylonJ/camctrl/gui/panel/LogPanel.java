package camctrl.gui.panel;

import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class LogPanel extends JPanel {
  private final JTextArea txtLog;
  private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

  public LogPanel() {
    setLayout(new BorderLayout());
    setBorder(new TitledBorder("System & UART Log"));

    txtLog = new JTextArea();
    txtLog.setEditable(false);
    txtLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    txtLog.setBackground(new Color(30, 30, 30));
    txtLog.setForeground(new Color(220, 220, 220));

    JButton btnClear = new JButton("Clear");
    btnClear.setMargin(new Insets(1, 6, 1, 6));
    btnClear.addActionListener(e -> txtLog.setText(""));

    JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
    topBar.add(btnClear);

    add(topBar, BorderLayout.NORTH);
    add(new JScrollPane(txtLog), BorderLayout.CENTER);
  }

  public void log(String message) {
    String line = String.format("[%s] %s%n", LocalTime.now().format(TIME_FMT), message);
    SwingUtilities.invokeLater(() -> {
      txtLog.append(line);
      txtLog.setCaretPosition(txtLog.getDocument().getLength());
    });
  }
}
