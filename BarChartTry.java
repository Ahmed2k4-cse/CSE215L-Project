import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class BarChartTry {

    static int passed = 0;
    static int failed = 0;

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    static BufferedImage render(BarChartPanel p, int w, int h) {
        p.setSize(w, h);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        p.paint(g);
        g.dispose();
        return img;
    }

    static int count(BufferedImage img, Color c) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) & 0xFFFFFF) == (c.getRGB() & 0xFFFFFF)) {
                    n++;
                }
            }
        }
        return n;
    }

    static boolean sameImage(BufferedImage a, BufferedImage b) {
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    static int nonBackground(BufferedImage img, Color bg) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) & 0xFFFFFF) != (bg.getRGB() & 0xFFFFFF)) {
                    n++;
                }
            }
        }
        return n;
    }

    static boolean throwsIAE(BarChartPanel p, String[] l, double[] v) {
        try {
            p.setData(l, v);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    public static void main(String[] args) throws Exception {
        Color c0 = ChartColors.get(0), c1 = ChartColors.get(1), c2 = ChartColors.get(2);

        // 1. The grid line spacing
        check("step for 600 is 200", BarChartPanel.niceStep(600) == 200);
        check("step for 240 is 100", BarChartPanel.niceStep(240) == 100);
        check("step for 100 is 50", BarChartPanel.niceStep(100) == 50);
        check("step for 10 is 5", BarChartPanel.niceStep(10) == 5);
        check("step for 7 is 2", BarChartPanel.niceStep(7) == 2);
        check("step for 1 is 0.5", BarChartPanel.niceStep(1) == 0.5);
        check("step for 1,000,000 is 500,000", BarChartPanel.niceStep(1000000) == 500000);

        // 2. Number formatting
        check("format 0", BarChartPanel.format(0).equals("0"));
        check("format 300", BarChartPanel.format(300).equals("300"));
        check("format 12.5", BarChartPanel.format(12.5).equals("12.50"));
        check("format 1500", BarChartPanel.format(1500).equals("1,500"));
        check("format 2,500,000", BarChartPanel.format(2500000).equals("2.5M"));
        check("format 3 billion", BarChartPanel.format(3e9).equals("3.0B"));

        // 3. Bad data is rejected
        BarChartPanel p = new BarChartPanel();
        check("null labels rejected", throwsIAE(p, null, new double[]{1}));
        check("null values rejected", throwsIAE(p, new String[]{"a"}, null));
        check("different lengths rejected", throwsIAE(p, new String[]{"a", "b"}, new double[]{1}));
        check("negative value rejected", throwsIAE(p, new String[]{"a"}, new double[]{-1}));
        check("NaN rejected", throwsIAE(p, new String[]{"a"}, new double[]{Double.NaN}));
        check("infinity rejected", throwsIAE(p, new String[]{"a"}, new double[]{Double.POSITIVE_INFINITY}));

        // 4. No data cases
        Color bg = p.getBackground();
        BufferedImage empty = render(p, 420, 260);
        check("fresh panel shows the 'No data' message", nonBackground(empty, bg) > 20);
        check("fresh panel has no bars", count(empty, c0) == 0);
        p.setData(new String[0], new double[0]);
        check("empty arrays are accepted", sameImage(empty, render(p, 420, 260)));
        p.setData(new String[]{"a", "b"}, new double[]{0, 0});
        check("all zeros looks like no data", sameImage(empty, render(p, 420, 260)));

        // 5. A bad call does not wipe good data
        p.setData(new String[]{"a", "b"}, new double[]{1, 2});
        BufferedImage good = render(p, 420, 260);
        throwsIAE(p, new String[]{"a"}, new double[]{-5});
        check("bad call leaves the old data in place", sameImage(good, render(p, 420, 260)));

        // 6. Bar heights follow the values
        p.setData(new String[]{"Income", "Expenses"}, new double[]{100, 50});
        BufferedImage img = render(p, 420, 260);
        double n0 = count(img, c0), n1 = count(img, c1);
        check("both bars are drawn", n0 > 500 && n1 > 250);
        check("100 is about twice as tall as 50", Math.abs(n0 / n1 - 2.0) < 0.1);

        p.setData(new String[]{"A", "B", "C"}, new double[]{600, 300, 150});
        BufferedImage three = render(p, 420, 260);
        double a = count(three, c0), b = count(three, c1), c = count(three, c2);
        check("600 : 300 is about 2 : 1", Math.abs(a / b - 2.0) < 0.1);
        check("300 : 150 is about 2 : 1", Math.abs(b / c - 2.0) < 0.12);

        // 7. Zero and tiny values
        p.setData(new String[]{"A", "B", "C"}, new double[]{10, 0, 10});
        BufferedImage zero = render(p, 420, 260);
        check("zero value draws no bar", count(zero, c1) == 0);
        check("neighbours still drawn", count(zero, c0) > 500 && count(zero, c2) > 500);
        p.setData(new String[]{"Big", "Tiny"}, new double[]{1e9, 1});
        check("tiny positive value is still visible", count(render(p, 420, 260), c1) > 0);

        // 8. Single bar
        p.setData(new String[]{"Only"}, new double[]{500});
        BufferedImage one = render(p, 420, 260);
        check("single bar drawn", count(one, c0) > 1000);
        check("single bar uses no other colour", count(one, c1) == 0);

        // 9. Copies, not references
        double[] vals = {1, 1};
        p.setData(new String[]{"a", "b"}, vals);
        BufferedImage before = render(p, 420, 260);
        vals[0] = 1000;
        check("changing the caller's array does not change the chart", sameImage(before, render(p, 420, 260)));

        // 10. Odd sizes and lots of data never crash
        String[] many = new String[30];
        double[] manyV = new double[30];
        for (int i = 0; i < 30; i++) {
            many[i] = "Category number " + i;
            manyV[i] = i + 1;
        }
        p.setData(many, manyV);
        boolean fine = true;
        int[][] sizes = {{420, 260}, {100, 80}, {30, 30}, {5, 5}, {1, 1}, {800, 100}, {200, 600}};
        for (int[] s : sizes) {
            try {
                render(p, s[0], s[1]);
            } catch (Exception e) {
                fine = false;
                System.out.println("  crashed at " + s[0] + "x" + s[1] + ": " + e);
            }
        }
        check("30 categories at many sizes do not crash", fine);
        p.setData(new String[]{null, "x"}, new double[]{1, 2});
        check("null label does not crash", nonBackground(render(p, 420, 260), p.getBackground()) > 0);
        p.setData(new String[]{"A very very very very long category name that cannot fit", "x"}, new double[]{1, 2});
        check("very long label does not crash", nonBackground(render(p, 300, 200), p.getBackground()) > 0);
        p.setData(new String[]{"a", "b"}, new double[]{1e12, 1e-9});
        check("huge and tiny values do not crash", nonBackground(render(p, 420, 260), p.getBackground()) > 0);
        p.setData(new String[]{"a"}, new double[]{1e-300});
        check("extremely tiny value does not crash", nonBackground(render(p, 420, 260), p.getBackground()) > 0);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}