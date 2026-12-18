import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeParseException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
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

// Lets the user add, change and delete subscriptions, see what is due soon and mark a bill as paid.
public class SubscriptionScreen extends Screen {

// Reads and checks the form. With "existing" it builds a copy that keeps its id; otherwise a new one.

// A category typed with Custom... joins the saved list of expense categories

    private static final String[] COLUMNS =
            {"Name", "Price", "Category", "Billing", "Next due", "Yearly cost", "Status"};
    private static final int STATUS_COLUMN = 6;
    private static final String[] PAYMENT_METHODS = {"Cash", "Card", "Bank transfer", "Mobile banking"};

    private final String username;
    private final SubscriptionManager subscriptions;
    private final TransactionManager transactions;
    private final CategoryManager categories;
    private final PaymentService payments;
    private final Runnable onDataChanged;

    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField nameField = new JTextField();
    private final JTextField priceField = new JTextField();
    private final ChoiceField categoryBox = new ChoiceField();
    private final JComboBox<BillingCycle> cycleBox = new JComboBox<>(BillingCycle.values());
    private final DateField dueField = new DateField(false);
    private final JLabel totalLabel = new JLabel(" ");

    // The subscriptions shown in the table, in the same order as its rows
    private List<Subscription> rows = new ArrayList<>();
    private boolean loading = false;
    private final JPanel formPanel = new JPanel(new BorderLayout(0, 6));
    private final JButton openButton = new JButton("Add subscription");
    private final JButton addButton = new JButton("Add");
    private final JButton updateButton = new JButton("Update");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton payButton = new JButton("Mark as paid");
    private final JButton cancelButton = new JButton("Cancel");
    private boolean editing = false;

    // Run this callback after a successful change so the app can save.
    public SubscriptionScreen(String username, SubscriptionManager subscriptions,
                              TransactionManager transactions, CategoryManager categories,
                              Runnable onDataChanged) {
        super("Subscriptions");
        this.username = username;
        this.subscriptions = subscriptions;
        this.transactions = transactions;
        this.categories = categories;
        this.payments = new PaymentService(transactions);
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Table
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
        top.add(new JLabel("Subscriptions - " + username), BorderLayout.WEST);
        top.add(totalLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // Form and buttons
        JPanel form = new JPanel(new GridLayout(2, 5, 8, 4));
        form.add(new JLabel("Name"));
        form.add(new JLabel("Price"));
        form.add(new JLabel("Category"));
        form.add(new JLabel("Billing cycle"));
        form.add(new JLabel("Next due (click to pick)"));
        form.add(nameField);
        form.add(priceField);
        form.add(categoryBox);
        form.add(cycleBox);
        form.add(dueField);

        openButton.addActionListener(e -> onNew());
        addButton.addActionListener(e -> onAdd());
        updateButton.addActionListener(e -> onUpdate());
        deleteButton.addActionListener(e -> onDelete());
        payButton.addActionListener(e -> onPay());
        cancelButton.addActionListener(e -> closeForm());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(payButton);
        buttons.add(cancelButton);
        formPanel.add(form, BorderLayout.CENTER);
        formPanel.add(buttons, BorderLayout.SOUTH);
        formPanel.setVisible(false);

        JPanel openRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        openRow.add(openButton);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(openRow, BorderLayout.NORTH);
        bottom.add(formPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        refresh();
        closeForm();
    }

    // Chooses the status text shown for a subscription.
    private static String statusOf(Subscription s, LocalDate today) {
        if (s.isPaid()) {
            return "Paid";
        }
        if (s.isOverdue(today)) {
            return "Overdue";
        }
        if (s.isDueSoon(today, SubscriptionManager.DUE_SOON_DAYS)) {
            return "Due soon";
        }
        return "Due";
    }

    // Copies the selected subscription into the form.
    private void fillFormFromSelection() {
        Subscription s = selected();
        if (s == null) {
            if (editing) {
                closeForm();
            }
            return;
        }
        boolean adding = formPanel.isVisible() && !editing;
        nameField.setText(s.getName());
        priceField.setText(String.valueOf(s.getPrice()));
        categoryBox.setValue(s.getCategory());
        cycleBox.setSelectedItem(s.getCycle());
        dueField.setText(s.getNextDueDate().toString());
        editing = !adding;
        showForm();
    }

    // Returns the subscription selected in the table.
    private Subscription selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            return null;
        }
        return rows.get(row);
    }

    // Clears the form and restores its default values.
    private void resetFields() {
        nameField.setText("");
        priceField.setText("");
        categoryBox.clear();
        cycleBox.setSelectedItem(BillingCycle.MONTHLY);
        dueField.setText(LocalDate.now().toString());
    }

    // Shows the buttons for adding or editing.
    private void showForm() {
        openButton.setVisible(false);
        addButton.setVisible(!editing);
        updateButton.setVisible(editing);
        deleteButton.setVisible(editing);
        Subscription selectedSubscription = selected();
        payButton.setVisible(editing && selectedSubscription != null && !selectedSubscription.isPaid());
        cancelButton.setVisible(true);
        formPanel.setVisible(true);
        revalidate();
        repaint();
    }

    // Validates the fields and builds a subscription object.
    private Subscription readForm(Subscription existing) throws InvalidAmountException {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        double price;
        try {
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidAmountException("Price must be a number above zero.");
        }
        String category = categoryBox.getValue();
        if (category.isEmpty()) {
            throw new IllegalArgumentException("Choose a category, or pick Custom... and type one.");
        }
        BillingCycle cycle = (BillingCycle) cycleBox.getSelectedItem();
        LocalDate due;
        try {
            due = LocalDate.parse(dueField.getText().trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter the date as yyyy-mm-dd, for example 2026-03-15.");
        }
        return new Subscription(username, name, price, category, cycle, due);
    }

    // Saves a newly typed category for later use.
    private void rememberCustomCategory() {
        if (categoryBox.isCustom()) {
            categories.addCategory(username, categoryBox.getValue(), true);
        }
    }

    // Refreshes the screen and saves after a subscription change.
    private void changed() {
        refresh();
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

// ---------- showing the data ----------

    @Override
    public void refresh() {
        boolean datesAdvanced = false;
        loading = true;
        try {
            LocalDate today = LocalDate.now();
            datesAdvanced = subscriptions.advancePaidSubscriptions(username, today);
            rows = new ArrayList<>(subscriptions.getByUser(username));
            rows.sort(Comparator.comparing(Subscription::getNextDueDate));

            model.setRowCount(0);
            for (Subscription s : rows) {
                model.addRow(new Object[]{
                        s.getName(),
                        String.format("%.2f", s.getPrice()),
                        s.getCategory(),
                        s.getCycle(),
                        s.getNextDueDate(),
                        String.format("%.2f", s.getYearlyCost()),
                        statusOf(s, today)});
            }
            totalLabel.setText(String.format("%d subscription(s), about %.2f a year",
                    rows.size(), subscriptions.getTotalYearlyCost(username)));

            // The category list follows the expense categories, keeping what is chosen or typed
            categoryBox.setOptions(categories.getCategories(username, true));
        } finally {
            loading = false;
        }
        if (datesAdvanced && onDataChanged != null) {
            onDataChanged.run();
        }
    }

// ---------- buttons ----------

    void onAdd() {
        try {
            Subscription s = readForm(null);
            subscriptions.add(s);
            rememberCustomCategory();
            changed();
            closeForm();
            showMessage("Added " + s.getName() + ".");
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onUpdate() {
        Subscription s = selected();
        if (s == null) {
            showError("Select a subscription in the table first.");
            return;
        }
        try {
            // Everything is checked on a copy first, so a mistake changes nothing
            Subscription checked = readForm(s);
            s.setName(checked.getName());
            s.setPrice(checked.getPrice());
            s.setCategory(checked.getCategory());
            s.setCycle(checked.getCycle());
            s.setNextDueDate(checked.getNextDueDate());
            subscriptions.update(s);
            rememberCustomCategory();
            changed();
            closeForm();
            showMessage("Updated " + s.getName() + ".");
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onDelete() {
        Subscription s = selected();
        if (s == null) {
            showError("Select a subscription in the table first.");
            return;
        }
        if (!confirm("Delete " + s.getName() + "?")) {
            return;
        }
        subscriptions.remove(s.getId());
        changed();
        closeForm();
    }

    void onPay() {
        Subscription s = selected();
        if (s == null) {
            showError("Select a subscription in the table first.");
            return;
        }
        String method = askPaymentMethod(s);
        if (method == null) {
            return;   // cancelled
        }
        try {
            Expense e = payments.markAsPaid(s, method);
            changed();
            closeForm();
            showMessage(String.format("Paid %.2f for %s. Billing date: %s.",
                    e.getAmount(), s.getName(), s.getNextDueDate()));
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onNew() {
        editing = false;
        table.clearSelection();
        resetFields();
        showForm();
    }

    void onClear() {
        closeForm();
    }

    void closeForm() {
        editing = false;
        table.clearSelection();
        resetFields();
        formPanel.setVisible(false);
        openButton.setVisible(true);
        revalidate();
        repaint();
    }

// ---------- helpers ----------

// These prompts are overridable so screen tests can run without dialogs.

    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, getTitle(),
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // A dropdown of payment methods; Custom... lets the user type another one. Null if cancelled.
    protected String askPaymentMethod(Subscription s) {
        ChoiceField methodField = new ChoiceField();
        // The standard methods, then every payment method this user has typed before
        List<String> methods = new ArrayList<>(Arrays.asList(PAYMENT_METHODS));
        for (Transaction t : transactions.getByUser(username)) {
            if (t instanceof Expense) {
                methods.add(((Expense) t).getPaymentMethod());
            }
        }
        methodField.setOptions(methods);
        methodField.setValue(PAYMENT_METHODS[0]);

        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 6));
        panel.add(new JLabel(String.format("Pay %.2f for %s. How are you paying?", s.getPrice(), s.getName())));
        panel.add(methodField);

        int answer = JOptionPane.showConfirmDialog(this, panel, getTitle(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return null;
        }
        String method = methodField.getValue();
        if (method.isEmpty()) {
            showError("Choose a payment method, or pick Custom... and type one.");
            return null;
        }
        return method;
    }

    // Colours overdue rows red and due-soon rows orange
    private class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                Object status = model.getValueAt(row, STATUS_COLUMN);
                if ("Paid".equals(status)) {
                    c.setForeground(new Color(0, 120, 0));
                } else if ("Overdue".equals(status)) {
                    c.setForeground(new Color(190, 30, 30));
                } else if ("Due soon".equals(status)) {
                    c.setForeground(new Color(200, 110, 0));
                } else {
                    c.setForeground(Color.BLACK);
                }
            }
            return c;
        }
    }
}
