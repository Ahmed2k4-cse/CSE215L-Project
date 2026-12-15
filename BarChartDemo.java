import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class BarChartDemo {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BarChartPanel bar = new BarChartPanel();
            bar.setData(new String[]{"Income", "Expenses"}, new double[]{2000, 900});

            JButton incomeExpenses = new JButton("Income vs expenses");
            incomeExpenses.addActionListener(e -> bar.setData(new String[]{"Income", "Expenses"},
                    new double[]{2000, 900}));
            JButton categories = new JButton("Categories");
            categories.addActionListener(e -> bar.setData(
                    new String[]{"Food", "Rent", "Travel", "Bills", "Shopping", "Fun"},
                    new double[]{240, 600, 60, 120, 95.5, 0}));
            JButton empty = new JButton("Empty");
            empty.addActionListener(e -> bar.setData(new String[0], new double[0]));
            JButton many = new JButton("Many values");
            many.addActionListener(e -> {
                String[] l = new String[25];
                double[] v = new double[25];
                for (int i = 0; i < 25; i++) {
                    l[i] = "Category " + (i + 1);
                    v[i] = (i + 1) * 7;
                }
                bar.setData(l, v);
            });

            JPanel buttons = new JPanel(new FlowLayout());
            buttons.add(incomeExpenses);
            buttons.add(categories);
            buttons.add(empty);
            buttons.add(many);

            JFrame f = new JFrame("Bar chart demo");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(bar, BorderLayout.CENTER);
            f.add(buttons, BorderLayout.SOUTH);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}