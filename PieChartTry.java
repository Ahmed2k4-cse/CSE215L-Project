import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class PieChartTry {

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

    static BufferedImage render(PieChartPanel p, int w, int h) {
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

    static boolean throwsIAE(PieChartPanel p, String[] l, double[] v) {
        try {
            p.setData(l, v);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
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

    public static void main(String[] args) throws Exception {
        Color c0 = ChartColors.get(0), c1 = ChartColors.get(1), c2 = ChartColors.get(2);

        // 1. Bad data is rejected
        PieChartPanel p = new PieChartPanel();
        check("null labels rejected", throwsIAE(p, null, new double[]{1}));
        check("null values rejected", throwsIAE(p, new String[]{"a"}, null));
        check("different lengths rejected", throwsIAE(p, new String[]{"a", "b"}, new double[]{1}));
        check("negative value rejected", throwsIAE(p, new String[]{"a"}, new double[]{-1}));
        check("NaN rejected", throwsIAE(p, new String[]{"a"}, new double[]{Double.NaN}));
        check("infinity rejected", throwsIAE(p, new String[]{"a"}, new double[]{Double.POSITIVE_INFINITY}));

        // 2. No data cases show something (the message), and no slice colours
        Color bg = p.getBackground();
        BufferedImage empty = render(p, 420, 260);
        check("fresh panel shows the 'No data' message", nonBackground(empty, bg) > 20);
        check("fresh panel has no slice colours", count(empty, c0) == 0);
        p.setData(new String[0], new double[0]);
        check("empty arrays are accepted", sameImage(empty, render(p, 420, 260)));
        p.setData(new String[]{"a", "b"}, new double[]{0, 0});
        check("all zeros looks like no data", sameImage(empty, render(p, 420, 260)));

        // 3. A bad call does not wipe good data
        p.setData(new String[]{"a", "b"}, new double[]{1, 1});
        BufferedImage good = render(p, 420, 260);
        throwsIAE(p, new String[]{"a"}, new double[]{-5});
        check("bad call leaves the old data in place", sameImage(good, render(p, 420, 260)));

        // 4. Slice sizes follow the values (50 / 30 / 20)
        p.setData(new String[]{"Food", "Travel", "Fun"}, new double[]{50, 30, 20});
        BufferedImage img = render(p, 420, 260);
        double n0 = count(img, c0), n1 = count(img, c1), n2 = count(img, c2);
        check("slice 1 is largest", n0 > n1 && n1 > n2);
        check("slice 1 : slice 2 is about 5 : 3", Math.abs(n0 / n1 - 5.0 / 3.0) < 0.12);
        check("slice 2 : slice 3 is about 3 : 2", Math.abs(n1 / n2 - 1.5) < 0.12);

        // 5. Single value fills the whole circle in colour 1 only
        p.setData(new String[]{"Only"}, new double[]{500});
        BufferedImage one = render(p, 420, 260);
        check("single value uses colour 1", count(one, c0) > 10000);
        check("single value uses no other colour", count(one, c1) == 0);

        // 6. A zero value is skipped but keeps its colour slot
        p.setData(new String[]{"A", "B", "C"}, new double[]{10, 0, 10});
        BufferedImage zero = render(p, 420, 260);
        check("zero entry draws nothing in its colour", count(zero, c1) == 0);
        check("neighbours keep colours 1 and 3", count(zero, c0) > 1000 && count(zero, c2) > 1000);

        // 7. Copies, not references
        double[] vals = {1, 1};
        p.setData(new String[]{"a", "b"}, vals);
        BufferedImage before = render(p, 420, 260);
        vals[0] = 1000;
        check("changing the caller's array does not change the chart", sameImage(before, render(p, 420, 260)));

        // 8. Odd sizes and lots of data never crash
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

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}