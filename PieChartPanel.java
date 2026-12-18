import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;
import javax.swing.JPanel;

public class PieChartPanel extends JPanel {

    private static final int MARGIN = 12;
    private static final int BOX = 12;

    private String[] labels = new String[0];
    private double[] values = new double[0];

    public PieChartPanel() {
        setPreferredSize(new Dimension(420, 260));
    }

    // Draws the pie slices, labels, and legend.
    private void draw(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        FontMetrics fm = g2.getFontMetrics();

        double total = 0;
        int slices = 0;
        for (double v : values) {
            total += v;
            if (v > 0) {
                slices++;
            }
        }

        if (total <= 0) {
            String msg = "No data to show";
            g2.setColor(Color.GRAY);
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h + fm.getAscent()) / 2 - fm.getDescent());
            return;
        }

        int legendW = Math.min(190, (int) (w * 0.45));
        int d = Math.min(w - legendW - 3 * MARGIN, h - 2 * MARGIN);
        if (d < 10) {
            return; // the panel is too small to draw anything useful
        }
        double px = MARGIN;
        double py = (h - d) / 2.0;

        // Slices: start at 12 o'clock and go clockwise.
        double cumulative = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0) {
                continue;
            }
            g2.setColor(ChartColors.get(i));
            if (slices == 1) {
                g2.fill(new Ellipse2D.Double(px, py, d, d));
            } else {
                double start = 90 - 360 * cumulative / total;
                double extent = -360 * values[i] / total;
                g2.fill(new Arc2D.Double(px, py, d, d, start, extent, Arc2D.PIE));
                g2.setColor(getBackground());
                g2.draw(new Arc2D.Double(px, py, d, d, start, extent, Arc2D.PIE));
            }
            cumulative += values[i];
        }

        // Legend
        int lx = 2 * MARGIN + d;
        int lw = w - lx - MARGIN;
        int rowH = Math.max(20, fm.getHeight() + 4);
        int maxRows = (h - 2 * MARGIN) / rowH;
        if (maxRows < 1 || lw < 40) {
            return;
        }
        boolean tooMany = slices > maxRows;
        int rowsToDraw = tooMany ? maxRows - 1 : slices;
        int totalHeight = (tooMany ? maxRows : slices) * rowH;
        int y = (h - totalHeight) / 2;
        int drawn = 0;
        for (int i = 0; i < values.length && drawn < rowsToDraw; i++) {
            if (values[i] <= 0) {
                continue;
            }
            String pct = String.format(Locale.US, "%.1f%%", values[i] / total * 100);
            int pw = fm.stringWidth(pct);
            int textBase = y + (rowH + fm.getAscent()) / 2 - fm.getDescent();

            g2.setColor(ChartColors.get(i));
            g2.fillRect(lx, y + (rowH - BOX) / 2, BOX, BOX);

            g2.setColor(getForeground());
            int labelW = lw - BOX - 6 - pw - 8;
            if (labelW >= 10) {
                g2.drawString(clip(labels[i], fm, labelW), lx + BOX + 6, textBase);
            }
            g2.drawString(pct, lx + lw - pw, textBase);
            y += rowH;
            drawn++;
        }
        if (tooMany) {
            g2.setColor(Color.GRAY);
            int textBase = y + (rowH + fm.getAscent()) / 2 - fm.getDescent();
            g2.drawString("+" + (slices - rowsToDraw) + " more", lx + BOX + 6, textBase);
        }
    }

    // Shortens text so it fits within the chart.
    private static String clip(String text, FontMetrics fm, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

// Stores copies of the arrays, so the caller changing their arrays later does not change the chart.
    public void setData(String[] labels, double[] values) {
        if (labels == null || values == null) {
            throw new IllegalArgumentException("Labels and values are required.");
        }
        if (labels.length != values.length) {
            throw new IllegalArgumentException("Labels and values must be the same length.");
        }
        for (double v : values) {
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 0) {
                throw new IllegalArgumentException("Values must be finite numbers that are not negative.");
            }
        }
        this.labels = labels.clone();
        this.values = values.clone();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            draw(g2);
        } finally {
            g2.dispose();
        }
    }

}
