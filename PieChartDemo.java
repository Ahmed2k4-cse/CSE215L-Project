import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class PieChartDemo {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            PieChartPanel pie = new PieChartPanel();
            pie.setData(new String[]{"Food", "Rent", "Travel", "Bills", "Shopping", "Entertainment"},
                    new double[]{240, 600, 60, 120, 95.5, 45});

            JButton normal = new JButton("Normal");
            normal.addActionListener(e -> pie.setData(new String[]{"Food", "Rent", "Travel", "Bills"},
                    new double[]{240, 600, 60, 120}));
            JButton empty = new JButton("Empty");
            empty.addActionListener(e -> pie.setData(new String[0], new double[0]));
            JButton one = new JButton("One value");
            one.addActionListener(e -> pie.setData(new String[]{"Rent"}, new double[]{600}));
            JButton many = new JButton("Many values");
            many.addActionListener(e -> {
                String[] l = new String[14];
                double[] v = new double[14];
                for (int i = 0; i < 14; i++) {
                    l[i] = "Category " + (i + 1);
                    v[i] = (i + 1) * 10;
                }
                pie.setData(l, v);
            });

            JPanel buttons = new JPanel(new FlowLayout());
            buttons.add(normal);
            buttons.add(empty);
            buttons.add(one);
            buttons.add(many);

            JFrame f = new JFrame("Pie chart demo");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(pie, BorderLayout.CENTER);
            f.add(buttons, BorderLayout.SOUTH);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}