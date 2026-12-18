import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// Lets the user set a monthly spending limit for a category and see how much of it is used.
public class BudgetScreen extends Screen {

    private static final String[] COLUMNS =
            {"Category", "Limit", "Spent this month", "Remaining", "Used", "Status"};
    private static final int STATUS_COLUMN = 5;

    private final String username;
    private final BudgetManager budgets;
    private final TransactionManager transactions;
    private final CategoryManager categories;
    private final Runnable onDataChanged;

    private final DefaultTableModel model;
    private final JTable table;
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JTextField limitField = new JTextField();
    private final JLabel monthLabel = new JLabel(" ");

    // The budgets shown in the table, in the same order as its rows
    private List<Budget> rows = new ArrayList<>();
    private boolean loading = false;

    // onDataChanged is called after every change so the program can save (it may be null)
    public BudgetScreen(String username, BudgetManager budgets, TransactionManager transactions,
                        CategoryManager categories, Runnable onDataChanged) {
        super("Budgets");
        this.username = username;
        this.budgets = budgets;
        this.transactions = transactions;
        this.categories = categories;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new StatusRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loading) {
                fillFormFromSelection();
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout());
        top.add(new JLabel("Budgets - " + username), BorderLayout.WEST);
        top.add(monthLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 4));
        form.add(new JLabel("Category"));
        form.add(new JLabel("Monthly limit"));
        categoryBox.setEditable(true);
        form.add(categoryBox);
        form.add(limitField);

        JButton setButton = new JButton("Set budget");
        setButton.addActionListener(e -> onSet());
        JButton removeButton = new JButton("Remove selected");
        removeButton.addActionListener(e -> onRemove());
        JButton clearButton = new JButton("Clear form");
        clearButton.addActionListener(e -> onClear());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(setButton);
        buttons.add(removeButton);
        buttons.add(clearButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        refresh();
        onClear();
    }

    // ---------- showing the data ----------

    @Override
    public void refresh() {
        loading = true;
        try {
            YearMonth month = YearMonth.now();
            Map<String, Double> spending = transactions.getTotalsByCategory(username, month);

            // Budgets with the highest use first, so the most urgent is at the top
            rows = new ArrayList<>(budgets.getBudgetsFor(username));
            rows.sort(Comparator.comparingDouble((Budget b) -> percentOf(b, spending)).reversed());

            model.setRowCount(0);
            for (Budget b : rows) {
                double spent = spentIn(spending, b.getCategory());
                model.addRow(new Object[]{
                        b.getCategory(),
                        String.format("%.2f", b.getLimit()),
                        String.format("%.2f", spent),
                        String.format("%.2f", budgets.getRemaining(spent, b.getLimit())),
                        String.format("%.1f%%", budgets.getPercentUsed(spent, b.getLimit())),
                        statusText(budgets.getStatus(spent, b.getLimit()))});
            }
            monthLabel.setText("Spending for " + month + "  (warning at "
                    + (int) budgets.getWarningPercent() + "%)");

            // The category list follows the expense categories, keeping what is typed
            Object typed = categoryBox.getEditor().getItem();
            categoryBox.removeAllItems();
            for (String c : categories.getCategories(username, true)) {
                categoryBox.addItem(c);
            }
            categoryBox.setSelectedItem(typed == null ? "" : typed);
        } finally {
            loading = false;
        }
    }

    private double percentOf(Budget b, Map<String, Double> spending) {
        return budgets.getPercentUsed(spentIn(spending, b.getCategory()), b.getLimit());
    }

    // "Food" and "food" are the same category
    private static double spentIn(Map<String, Double> spending, String category) {
        double sum = 0;
        for (Map.Entry<String, Double> e : spending.entrySet()) {
            if (e.getKey().equalsIgnoreCase(category)) {
                sum += e.getValue();
            }
        }
        return sum;
    }

    private static String statusText(BudgetStatus status) {
        switch (status) {
            case EXCEEDED:
                return "Exceeded";
            case NEARLY_USED:
                return "Nearly used";
            default:
                return "Safe";
        }
    }

    private void fillFormFromSelection() {
        Budget b = selected();
        if (b == null) {
            return;
        }
        categoryBox.setSelectedItem(b.getCategory());
        limitField.setText(String.valueOf(b.getLimit()));
    }

    private Budget selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            return null;
        }
        return rows.get(row);
    }

    // ---------- buttons ----------

    // Adds a new budget, or changes the limit when this category already has one
    void onSet() {
        Object cat = categoryBox.getEditor().getItem();
        String category = cat == null ? "" : cat.toString().trim();
        if (category.isEmpty()) {
            showError("Choose or type a category.");
            return;
        }
        double limit;
        try {
            limit = Double.parseDouble(limitField.getText().trim());
        } catch (NumberFormatException e) {
            showError("The limit must be a number above zero.");
            return;
        }
        try {
            boolean existed = hasBudget(category);
            budgets.setBudget(username, category, limit);
            changed();
            onClear();
            showMessage((existed ? "Updated the budget for " : "Set a budget for ") + category + ".");
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onRemove() {
        Budget b = selected();
        if (b == null) {
            showError("Select a budget in the table first.");
            return;
        }
        if (!confirm("Remove the budget for " + b.getCategory() + "?")) {
            return;
        }
        budgets.removeBudget(username, b.getCategory());
        changed();
        onClear();
    }

    void onClear() {
        table.clearSelection();
        categoryBox.setSelectedItem("");
        limitField.setText("");
    }

    // ---------- helpers ----------

    private boolean hasBudget(String category) {
        for (Budget b : budgets.getBudgetsFor(username)) {
            if (b.getCategory().equalsIgnoreCase(category)) {
                return true;
            }
        }
        return false;
    }

    private void changed() {
        refresh();
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    // This can be replaced in a test, so no popup window is needed
    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, getTitle(),
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // Colours exceeded rows red and nearly-used rows orange
    private class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                Object status = model.getValueAt(row, STATUS_COLUMN);
                if ("Exceeded".equals(status)) {
                    c.setForeground(new Color(190, 30, 30));
                } else if ("Nearly used".equals(status)) {
                    c.setForeground(new Color(200, 110, 0));
                } else {
                    c.setForeground(Color.BLACK);
                }
            }
            return c;
        }
    }
}
