import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class MainWindow extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel mainPanel;

    private final FileStorage fileStorage;

    private final AccountManager accountManager;

    private final TransactionManager transactionManager;
    private final CategoryManager categoryManager;
    private final TransactionStorage transactionStorage;
    private final ReportManager reportManager;

    private final BudgetManager budgetManager;
    private final SubscriptionManager subscriptionManager;
    private final BudgetStorage budgetStorage;

    private final LoginScreen loginScreen;
    private RegisterScreen registerScreen;
    private JTabbedPane tabs;
    private JPanel dashboardPage;
    private DashboardScreen dashboardScreen;
    private BudgetScreen budgetScreen;
    private SubscriptionScreen subscriptionScreen;
    private TransactionScreen transactionScreen;
    private ReportScreen reportScreen;

    public MainWindow() throws DataFileException {

        setTitle("Personal Finance Tracker");
        setSize(900, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        // Create file storage
        fileStorage = new FileStorage("data");

        // Create account manager
        accountManager = new AccountManager(fileStorage);

        // Set up transaction and report services.
        transactionManager = new TransactionManager();
        categoryManager = new CategoryManager();
        transactionStorage = new TransactionStorage(fileStorage);
        reportManager = new ReportManager(transactionManager, fileStorage);

        // Load saved transactions and categories
        transactionManager.setTransactions(
                transactionStorage.loadTransactions());

        transactionStorage.loadCategories(categoryManager);

        // Set up budget and subscription services.
        budgetManager = new BudgetManager();
        subscriptionManager = new SubscriptionManager();
        budgetStorage = new BudgetStorage(fileStorage);

        // Load saved budgets and subscriptions
        budgetManager.setBudgets(budgetStorage.loadBudgets());

        subscriptionManager.setSubscriptions(
                budgetStorage.loadSubscriptions());

        // Set up the screen container
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        add(mainPanel);

        // Create login screen
        loginScreen = new LoginScreen(
                accountManager,
                this::showDashboard,
                this::showRegister
        );

        mainPanel.add(loginScreen, "login");

        // Start with login screen
        showLogin();

        // Save information when the window closes
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveAllData();
                dispose();
                System.exit(0);
            }
        });
    }

    // Display login screen
    private void showLogin() {

        loginScreen.refresh();
        cardLayout.show(mainPanel, "login");
    }

    // Display registration screen
    private void showRegister() {

        if (registerScreen == null) {

            registerScreen = new RegisterScreen(
                    accountManager,
                    this::showLogin
            );

            mainPanel.add(registerScreen, "register");
        }

        registerScreen.refresh();
        cardLayout.show(mainPanel, "register");
    }

    // Display dashboard after successful login
    private void showDashboard() {

        User currentUser = accountManager.getCurrentUser();

        if (currentUser == null) {
            showLogin();
            return;
        }

        // Remove the previous set of screens, if there is one
        if (dashboardPage != null) {
            mainPanel.remove(dashboardPage);
        }

        dashboardScreen = new DashboardScreen(
                currentUser.getUsername(),
                transactionManager,
                budgetManager,
                subscriptionManager
        );

        transactionScreen = new TransactionScreen(
                currentUser.getUsername(),
                transactionManager,
                categoryManager,
                this::saveAllData
        );

        reportScreen = new ReportScreen(
                currentUser.getUsername(),
                reportManager
        );

        budgetScreen = new BudgetScreen(
                currentUser.getUsername(),
                budgetManager,
                transactionManager,
                categoryManager,
                this::saveAllData
        );

        subscriptionScreen = new SubscriptionScreen(
                currentUser.getUsername(),
                subscriptionManager,
                transactionManager,
                categoryManager,
                this::saveAllData
        );

        // One tab for each screen. A tab shows fresh information when it is opened.
        tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardScreen);
        tabs.addTab("Transactions", transactionScreen);
        tabs.addTab("Budgets", budgetScreen);
        tabs.addTab("Subscriptions", subscriptionScreen);
        tabs.addTab("Reports", reportScreen);
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Screen) {
                ((Screen) selected).refresh();
            }
        });

        JPanel navigationBar = new JPanel(new BorderLayout());
        navigationBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        navigationBar.add(new JLabel("Personal Finance Tracker - "
                + currentUser.getUsername()), BorderLayout.WEST);
        JButton logoutButton = new JButton("Log Out");
        logoutButton.addActionListener(e -> logout());
        navigationBar.add(logoutButton, BorderLayout.EAST);

        dashboardPage = new JPanel(new BorderLayout());
        dashboardPage.add(navigationBar, BorderLayout.NORTH);
        dashboardPage.add(tabs, BorderLayout.CENTER);
        mainPanel.add(dashboardPage, "dashboard");

        cardLayout.show(mainPanel, "dashboard");

        mainPanel.revalidate();
        mainPanel.repaint();
    }

    // Log out and return to login
    private void logout() {

        accountManager.logout();

        // Remove the old screens so the next user does not get the previous user's screens
        if (dashboardPage != null) {
            mainPanel.remove(dashboardPage);
            dashboardPage = null;
            tabs = null;
            dashboardScreen = null;
            budgetScreen = null;
            subscriptionScreen = null;
            transactionScreen = null;
            reportScreen = null;
        }

        // Save now, so nothing is lost if the program is stopped without closing the window
        saveAllData();

        showLogin();
    }

    // Save all project information
    private void saveAllData() {

        // Each part is saved on its own, so one failure does not stop the others
        StringBuilder problems = new StringBuilder();

        // Save transactions and categories.
        try {
            transactionStorage.saveTransactions(
                    transactionManager.getAll());
        } catch (DataFileException e) {
            problems.append("Transactions: ").append(e.getMessage()).append("\n");
        }

        try {
            transactionStorage.saveCategories(categoryManager);
        } catch (DataFileException e) {
            problems.append("Categories: ").append(e.getMessage()).append("\n");
        }

        // Save budgets and subscriptions.
        try {
            budgetStorage.saveBudgets(budgetManager.getAll());
        } catch (DataFileException e) {
            problems.append("Budgets: ").append(e.getMessage()).append("\n");
        }

        try {
            budgetStorage.saveSubscriptions(
                    subscriptionManager.getAll());
        } catch (DataFileException e) {
            problems.append("Subscriptions: ").append(e.getMessage()).append("\n");
        }

        if (problems.length() > 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Could not save some data:\n" + problems,
                    "File Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Program starts here
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {

                MainWindow window = new MainWindow();
                window.setVisible(true);

            } catch (DataFileException e) {

                JOptionPane.showMessageDialog(
                        null,
                        "Could not load project data: " + e.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
