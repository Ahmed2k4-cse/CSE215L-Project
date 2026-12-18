import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;
import javax.swing.JPanel;

public class BarChartPanel extends JPanel {

    private String[] labels = new String[0];
    private double[] values = new double[0];

    public BarChartPanel() {
        setPreferredSize(new Dimension(420, 260));
    }

    // Draws the bars and labels for the current data.
    private void draw(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        FontMetrics fm = g2.getFontMetrics();

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        if (max <= 0) {
            String msg = "No data to show";
            g2.setColor(Color.GRAY);
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h + fm.getAscent()) / 2 - fm.getDescent());
            return;
        }

        // Scale: grid lines at 0, step, 2 x step ... up to the first one at or above the biggest value.
        double step = niceStep(max);
        int ticks = (int) Math.ceil(max / step - 1e-9);
        double top = step * ticks;

        int tickLabelW = 0;
        for (int t = 0; t <= ticks; t++) {
            tickLabelW = Math.max(tickLabelW, fm.stringWidth(format(step * t)));
        }
        int left = tickLabelW + 16;
        int right = 12;
        int topMargin = fm.getHeight() + 8;
        int bottomMargin = fm.getHeight() + 12;
        int plotW = w - left - right;
        int plotH = h - topMargin - bottomMargin;
        if (plotW < 20 || plotH < 20) {
            return; // the panel is too small to draw anything useful
        }
        int baseY = topMargin + plotH;

        // Grid lines and the numbers on the left
        for (int t = 0; t <= ticks; t++) {
            int y = baseY - (int) Math.round(plotH * (step * t) / top);
            g2.setColor(new Color(205, 205, 205));
            g2.drawLine(left, y, left + plotW, y);
            String text = format(step * t);
            g2.setColor(getForeground());
            g2.drawString(text, left - 6 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }
        g2.setColor(Color.GRAY);
        g2.drawLine(left, baseY, left + plotW, baseY);

        // Bars
        int n = values.length;
        double slot = (double) plotW / n;
        int barW = Math.max(1, (int) Math.round(slot * 0.6));
        int labelStep = Math.max(1, (int) Math.ceil(36.0 / slot)); // with many bars, label only some
        int widestValue = 0;
        for (double v : values) {
            widestValue = Math.max(widestValue, fm.stringWidth(format(v)));
        }
        boolean showValues = widestValue <= slot - 2; // all value labels, or none
        for (int i = 0; i < n; i++) {
            double centre = left + slot * (i + 0.5);
            int barX = (int) Math.round(centre - barW / 2.0);
            int barH = values[i] > 0 ? Math.max(1, (int) Math.round(plotH * values[i] / top)) : 0;

            g2.setColor(ChartColors.get(i));
            g2.fillRect(barX, baseY - barH, barW, barH);

            if (showValues) {
                String valueText = format(values[i]);
                g2.setColor(getForeground());
                g2.drawString(valueText, (int) Math.round(centre - fm.stringWidth(valueText) / 2.0), baseY - barH - 4);
            }

            if (i % labelStep == 0) {
                int avail = (int) (slot * labelStep) - 4;
                if (avail >= 10) {
                    String text = clip(labels[i], fm, avail);
                    g2.setColor(getForeground());
                    g2.drawString(text, (int) Math.round(centre - fm.stringWidth(text) / 2.0), baseY + 6 + fm.getAscent());
                }
            }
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

    // A tidy gap between the grid lines: 1, 2 or 5 times a power of ten, giving about 4 lines.
    static double niceStep(double max) {
        double rough = max / 4;
        double magnitude = Math.pow(10, Math.floor(Math.log10(rough)));
        double normalised = rough / magnitude;
        double nice;
        if (normalised <= 1) {
            nice = 1;
        } else if (normalised <= 2) {
            nice = 2;
        } else if (normalised <= 5) {
            nice = 5;
        } else {
            nice = 10;
        }
        return nice * magnitude;
    }

    static String format(double v) {
        if (v >= 1e9) {
            return String.format(Locale.US, "%.1fB", v / 1e9);
        }
        if (v >= 1e6) {
            return String.format(Locale.US, "%.1fM", v / 1e6);
        }
        if (v >= 1000) {
            return String.format(Locale.US, "%,.0f", v);
        }
        if (v == Math.rint(v)) {
            return String.format(Locale.US, "%.0f", v);
        }
        return String.format(Locale.US, "%.2f", v);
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
