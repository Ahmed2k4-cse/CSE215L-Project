import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class DashboardScreen extends Screen {

    private String username;

    private TransactionManager transactions;
    private BudgetManager budgets;
    private SubscriptionManager subscriptions;

    private Runnable onLogout;

    private JLabel incomeLabel;
    private JLabel expenseLabel;
    private JLabel balanceLabel;

    private JTextArea warningArea;
    private JTextArea subscriptionArea;

    private PieChartPanel pieChart;
    private BarChartPanel barChart;

    public DashboardScreen(
            String username,
            TransactionManager transactions,
            BudgetManager budgets,
            SubscriptionManager subscriptions,
            Runnable onLogout) {

        super("Dashboard");

        this.username = username;
        this.transactions = transactions;
        this.budgets = budgets;
        this.subscriptions = subscriptions;
        this.onLogout = onLogout;

        setLayout(new BorderLayout(10, 10));

        // Top section: dashboard title and buttons
        JPanel topPanel = new JPanel(new BorderLayout());

        JLabel titleLabel = new JLabel("Personal Finance Dashboard - " + username);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh());

        JButton logoutButton = new JButton("Log Out");
        logoutButton.addActionListener(e -> onLogout.run());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(refreshButton);
        buttonPanel.add(logoutButton);

        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(buttonPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Summary section: income, expenses and balance
        JPanel summaryPanel = new JPanel(new GridLayout(1, 3, 10, 10));

        incomeLabel = new JLabel("Income: 0.00");
        expenseLabel = new JLabel("Expenses: 0.00");
        balanceLabel = new JLabel("Balance: 0.00");

        summaryPanel.add(incomeLabel);
        summaryPanel.add(expenseLabel);
        summaryPanel.add(balanceLabel);

        // Center section: charts
        JPanel chartPanel = new JPanel(new GridLayout(1, 2, 10, 10));

        pieChart = new PieChartPanel();
        barChart = new BarChartPanel();

        chartPanel.add(pieChart);
        chartPanel.add(barChart);

        // Bottom section: warnings and upcoming subscriptions
        JPanel informationPanel = new JPanel(new GridLayout(1, 2, 10, 10));

        warningArea = new JTextArea();
        warningArea.setEditable(false);
        warningArea.setBorder(
                BorderFactory.createTitledBorder("Budget Warnings"));

        subscriptionArea = new JTextArea();
        subscriptionArea.setEditable(false);
        subscriptionArea.setBorder(
                BorderFactory.createTitledBorder("Upcoming Subscriptions"));

        informationPanel.add(new JScrollPane(warningArea));
        informationPanel.add(new JScrollPane(subscriptionArea));

        // Put summary and charts in the center
        JPanel middlePanel = new JPanel(new BorderLayout(10, 10));
        middlePanel.add(summaryPanel, BorderLayout.NORTH);
        middlePanel.add(chartPanel, BorderLayout.CENTER);

        add(middlePanel, BorderLayout.CENTER);
        add(informationPanel, BorderLayout.SOUTH);

        refresh();
    }

    @Override
    public void refresh() {

        YearMonth currentMonth = YearMonth.now();

        // Get this month's totals from TransactionManager
        double income =
                transactions.getTotalIncome(username, currentMonth);

        double expenses =
                transactions.getTotalExpenses(username, currentMonth);

        double balance =
                transactions.getBalance(username, currentMonth);

        incomeLabel.setText(String.format("Income: %.2f", income));
        expenseLabel.setText(String.format("Expenses: %.2f", expenses));
        balanceLabel.setText(String.format("Balance: %.2f", balance));

        // Update bar chart
        barChart.setData(
                new String[]{"Income", "Expenses"},
                new double[]{income, expenses}
        );

        // Get spending totals by category for the pie chart
        Map<String, Double> categoryTotals =
                transactions.getTotalsByCategory(username, currentMonth);

        String[] categoryNames =
                categoryTotals.keySet().toArray(new String[0]);

        double[] categoryValues = new double[categoryNames.length];

        for (int i = 0; i < categoryNames.length; i++) {
            categoryValues[i] = categoryTotals.get(categoryNames[i]);
        }

        pieChart.setData(categoryNames, categoryValues);

        // Show budget warnings
        StringBuilder budgetText = new StringBuilder();

        for (Budget budget : budgets.getBudgetsFor(username)) {

            double spent = categoryTotals.getOrDefault(
                    budget.getCategory(), 0.0);

            double percentage =
                    budgets.getPercentUsed(spent, budget.getLimit());

            BudgetStatus status =
                    budgets.getStatus(spent, budget.getLimit());

            budgetText.append(budget.getCategory())
                    .append(": ")
                    .append(String.format("%.1f%% used", percentage))
                    .append(" | Remaining: ")
                    .append(String.format("%.2f",
                            budgets.getRemaining(spent, budget.getLimit())))
                    .append(" | ")
                    .append(status)
                    .append("\n");
        }

        if (budgetText.length() == 0) {
            budgetText.append("No budgets have been created yet.");
        }

        warningArea.setText(budgetText.toString());

        // Show overdue subscriptions and subscriptions due soon
        StringBuilder subscriptionText = new StringBuilder();

        for (Subscription subscription :
                subscriptions.getDueSoon(username, LocalDate.now())) {

            subscriptionText.append(subscription.getName())
                    .append(" | ")
                    .append(subscription.getNextDueDate())
                    .append(" | ")
                    .append(String.format("%.2f", subscription.getPrice()))
                    .append("\n");
        }

        if (subscriptionText.length() == 0) {
            subscriptionText.append(
                    "No overdue or upcoming subscriptions.");
        }

        subscriptionArea.setText(subscriptionText.toString());

        // Show a message if there are no transactions this month
        if (income == 0 && expenses == 0) {
            setToolTipText("No entries yet for this month.");
        } else {
            setToolTipText(null);
        }
    }
}