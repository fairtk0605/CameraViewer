package camctrl.gui.panel;

import camctrl.ij.ImageJConverter;
import ij.ImagePlus;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class ImageDisplayPanel extends JPanel {
  private ImagePlus imp;
  private final ZoomableImageView imageView;
  private final JPanel centerWrapper;
  private final JScrollPane scrollPane;
  private final JLabel lblInfoBar;

  private boolean is12Bit = false;
  private boolean autoFit = true;
  private double magnification = 1.0;

  public ImageDisplayPanel(int width, int height) {
    setLayout(new BorderLayout(4, 4));
    setBorder(
        new TitledBorder("Camera Live / Preview (Left-Click: Zoom In, Right-Click: Zoom Out)"));
    setMinimumSize(new Dimension(200, 200));

    // ズーム操作用ツールバー
    JPanel toolBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
    JButton btnZoomIn = new JButton("🔍 +");
    JButton btnZoomOut = new JButton("🔍 -");
    JButton btnFit = new JButton("Fit");
    JButton btn100 = new JButton("100%");

    btnZoomIn.addActionListener(e -> zoomAroundViewportCenter(1.25));
    btnZoomOut.addActionListener(e -> zoomAroundViewportCenter(0.8));
    btnFit.addActionListener(e -> {
      autoFit = true;
      fitToViewport();
    });
    btn100.addActionListener(e -> {
      autoFit = false;
      setZoom(1.0);
    });

    toolBar.add(btnZoomIn);
    toolBar.add(btnZoomOut);
    toolBar.add(btnFit);
    toolBar.add(btn100);
    add(toolBar, BorderLayout.NORTH);

    // 軽量Swingコンポーネントによる画像ビューア
    imageView = new ZoomableImageView();
    imageView.addMouseListener(new MouseAdapter() {
      @Override
      public void mousePressed(MouseEvent e) {
        if (SwingUtilities.isLeftMouseButton(e)) {
          zoomAt(1.25, e.getPoint());
        } else if (SwingUtilities.isRightMouseButton(e)) {
          zoomAt(0.8, e.getPoint());
        }
      }
    });

    // 常に中央配置するためのラッパーパネル
    centerWrapper = new JPanel(new GridBagLayout());
    centerWrapper.setBackground(new Color(45, 45, 48));
    centerWrapper.add(imageView);

    scrollPane = new JScrollPane(centerWrapper);
    scrollPane.setBorder(null);
    scrollPane.setMinimumSize(new Dimension(100, 100));
    scrollPane.getVerticalScrollBar().setUnitIncrement(16);
    scrollPane.getHorizontalScrollBar().setUnitIncrement(16);
    add(scrollPane, BorderLayout.CENTER);

    lblInfoBar = new JLabel("Ready");
    lblInfoBar.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
    add(lblInfoBar, BorderLayout.SOUTH);

    resetImageBuffer(width, height, false);

    scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
      @Override
      public void componentResized(ComponentEvent e) {
        if (autoFit)
          fitToViewport();
      }
    });
  }

  public void resetImageBuffer(int width, int height, boolean is12Bit) {
    this.is12Bit = is12Bit;
    byte[] initBytes = new byte[width * height * (is12Bit ? 2 : 1)];
    this.imp = ImageJConverter.createImage("Preview", width, height, initBytes, is12Bit);
    autoFit = true;
    SwingUtilities.invokeLater(this::fitToViewport);
  }

  public void updateFrame(byte[] rawBytes) {
    ImageJConverter.updateImage(imp, rawBytes, is12Bit);
    imageView.repaint();
  }

  public void updateStatus(double fps, String stateText) {
    String bitStr = is12Bit ? "12-bit" : "8-bit";
    double zoomPct = magnification * 100.0;
    SwingUtilities.invokeLater(() -> lblInfoBar.setText(
        String.format("Size: %dx%d (%s) | Zoom: %.0f%% | FPS: %.1f | %s",
            imp.getWidth(), imp.getHeight(), bitStr, zoomPct, fps, stateText)));
  }

  private void zoomAt(double factor, Point clickOnView) {
    if (imp == null)
      return;
    autoFit = false;

    double oldMag = magnification;
    double newMag = Math.max(0.1, Math.min(8.0, oldMag * factor));
    if (Math.abs(newMag - oldMag) < 1e-6)
      return;

    double imgX = clickOnView.x / oldMag;
    double imgY = clickOnView.y / oldMag;

    setZoom(newMag);

    SwingUtilities.invokeLater(() -> {
      JViewport viewport = scrollPane.getViewport();
      Dimension viewSize = viewport.getExtentSize();
      Point origin = imageView.getLocation();

      int targetX = origin.x + (int) Math.round(imgX * newMag) - (viewSize.width / 2);
      int targetY = origin.y + (int) Math.round(imgY * newMag) - (viewSize.height / 2);

      int maxScrollX = Math.max(0, centerWrapper.getWidth() - viewSize.width);
      int maxScrollY = Math.max(0, centerWrapper.getHeight() - viewSize.height);

      viewport.setViewPosition(new Point(
          Math.max(0, Math.min(maxScrollX, targetX)),
          Math.max(0, Math.min(maxScrollY, targetY))));
    });
  }

  private void zoomAroundViewportCenter(double factor) {
    JViewport viewport = scrollPane.getViewport();
    Rectangle viewRect = viewport.getViewRect();
    Point origin = imageView.getLocation();

    int cx = (viewRect.x + viewRect.width / 2) - origin.x;
    int cy = (viewRect.y + viewRect.height / 2) - origin.y;
    zoomAt(factor, new Point(cx, cy));
  }

  private void setZoom(double mag) {
    if (imp == null)
      return;
    this.magnification = mag;

    int drawW = Math.max(1, (int) Math.round(imp.getWidth() * mag));
    int drawH = Math.max(1, (int) Math.round(imp.getHeight() * mag));
    Dimension dim = new Dimension(drawW, drawH);

    imageView.setPreferredSize(dim);
    imageView.setMinimumSize(dim);
    imageView.setMaximumSize(dim);
    imageView.setSize(dim);

    centerWrapper.revalidate();
    centerWrapper.repaint();
  }

  private void fitToViewport() {
    if (imp == null)
      return;
    int vw = scrollPane.getViewport().getWidth() - 16;
    int vh = scrollPane.getViewport().getHeight() - 16;
    if (vw <= 0 || vh <= 0)
      return;

    double mag = Math.min((double) vw / imp.getWidth(), (double) vh / imp.getHeight());
    setZoom(mag);
  }

  public ImagePlus getImagePlus() {
    return imp;
  }

  /** 純粋なSwing軽量コンポーネントによる画像描画ビュー（AWTはみ出し問題を完全に解消） */
  private class ZoomableImageView extends JComponent {
    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      if (imp == null)
        return;
      Image img = imp.getImage();
      if (img != null) {
        Graphics2D g2 = (Graphics2D) g;
        // 拡大時にピクセルの輪郭がぼやけないようニアレストネイバー補間を使用
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(img, 0, 0, getWidth(), getHeight(), null);
      }
    }
  }
}
