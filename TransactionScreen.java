import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeParseException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

// Lets the user add, change, delete, filter and categorise their income and expenses.
// The entry form is hidden until Add transaction is pressed or a table row is selected.
// Category and Source / Payment method are dropdowns; Custom... turns one into a typeable field.
public class TransactionScreen extends Screen {

    // The category and detail lists follow the chosen type. What is chosen or typed stays.

// A category typed with Custom... joins the saved list of categories for this type

// The filter offers the income and the expense categories together

// Shows the form: Add for a new entry, Update and Delete for a selected one

// Checks the form in order (amount, date, category) and makes an Income or an Expense

// A real number above zero

// A real number, zero or more (used for the filter)

    private static final String[] COLUMNS =
            {"Date", "Type", "Category", "Amount", "Source / Payment", "Note"};
    private static final int TYPE_COLUMN = 1;
    private static final String INCOME = "Income";
    private static final String EXPENSE = "Expense";
    private static final String[] INCOME_SOURCES = {"Employer", "Client", "Bank", "Cash"};
    private static final String[] PAYMENT_METHODS = {"Cash", "Card", "Bank transfer", "Mobile banking"};

    private final String username;
    private final TransactionManager manager;
    private final CategoryManager categories;
    private final Runnable onDataChanged;

    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel summaryLabel = new JLabel(" ");
    private final JLabel countLabel = new JLabel(" ");

    // The entry form
    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{INCOME, EXPENSE});
    private final JTextField amountField = new JTextField();
    private final DateField dateField = new DateField(false);
    private final ChoiceField categoryBox = new ChoiceField();
    private final JLabel detailLabel = new JLabel("Payment method");
    private final ChoiceField detailBox = new ChoiceField();
    private final JTextField noteField = new JTextField();

    // The filter row
    private final ChoiceField filterCategory = new ChoiceField(false);
    private final DateField fromField = new DateField(true);
    private final DateField toField = new DateField(true);
    private final NumberField minField = new NumberField();
    private final NumberField maxField = new NumberField();
    private final JButton clearFilterButton = new JButton("Clear filter");

    // The entries shown in the table, in the same order as its rows
    private List<Transaction> rows = new ArrayList<>();
    private Filter filter = null;
    private boolean loading = false;

    // The form is hidden until the user adds an entry or selects one in the table
    private final JPanel formPanel = new JPanel(new BorderLayout(0, 6));
    private final JButton addSubmitButton = new JButton("Add");
    private final JButton updateButton = new JButton("Update");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton openButton = new JButton("Add transaction");
    private boolean editing = false;

    // Run this callback after a successful change so the app can save.
    public TransactionScreen(String username, TransactionManager manager,
                             CategoryManager categories, Runnable onDataChanged) {
        super("Transactions");
        this.username = username;
        this.manager = manager;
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
        table.setDefaultRenderer(Object.class, new TypeRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loading) {
                fillFormFromSelection();
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ----- top: this month's line and the filter row -----
        JPanel top = new JPanel(new BorderLayout());
        top.add(summaryLabel, BorderLayout.WEST);
        top.add(countLabel, BorderLayout.EAST);

        JPanel filterGrid = new JPanel(new GridLayout(2, 5, 8, 4));
        filterGrid.add(new JLabel("Category"));
        filterGrid.add(new JLabel("From (click to pick)"));
        filterGrid.add(new JLabel("To (click to pick)"));
        filterGrid.add(new JLabel("Min amount"));
        filterGrid.add(new JLabel("Max amount"));
        filterGrid.add(filterCategory);
        filterGrid.add(fromField);
        filterGrid.add(toField);
        filterGrid.add(minField);
        filterGrid.add(maxField);

        JButton applyButton = new JButton("Apply filter");
        applyButton.addActionListener(e -> onFilter());
        clearFilterButton.addActionListener(e -> onClearFilter());
        JPanel filterButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filterButtons.add(applyButton);
        filterButtons.add(clearFilterButton);

        JPanel filterPanel = new JPanel(new BorderLayout(0, 4));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Filter"));
        filterPanel.add(filterGrid, BorderLayout.CENTER);
        filterPanel.add(filterButtons, BorderLayout.SOUTH);

        JPanel north = new JPanel(new BorderLayout(0, 6));
        north.add(top, BorderLayout.NORTH);
        north.add(filterPanel, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        // ----- bottom: the entry form and its buttons -----
        typeBox.addActionListener(e -> {
            if (!loading) {
                onTypeChanged();
            }
        });

        JPanel form = new JPanel(new GridLayout(2, 6, 8, 4));
        form.add(new JLabel("Type"));
        form.add(new JLabel("Amount"));
        form.add(new JLabel("Date (click to pick)"));
        form.add(new JLabel("Category"));
        form.add(detailLabel);
        form.add(new JLabel("Note"));
        form.add(typeBox);
        form.add(amountField);
        form.add(dateField);
        form.add(categoryBox);
        form.add(detailBox);
        form.add(noteField);

        openButton.addActionListener(e -> onNew());
        addSubmitButton.addActionListener(e -> onAdd());
        updateButton.addActionListener(e -> onEdit());
        deleteButton.addActionListener(e -> onDelete());
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> closeForm());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(addSubmitButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(cancelButton);

        formPanel.add(form, BorderLayout.CENTER);
        formPanel.add(buttons, BorderLayout.SOUTH);
        formPanel.setVisible(false);

        // Only the Add transaction button shows until the form is needed
        JPanel openRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        openRow.add(openButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(openRow, BorderLayout.NORTH);
        bottom.add(formPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        typeBox.setSelectedItem(EXPENSE);
        refresh();
        closeForm();
    }

    // Updates category and detail choices for the selected type.
    private void reloadFormLists() {
        categoryBox.setOptions(categories.getCategories(username, isExpense()));
        detailLabel.setText(isExpense() ? "Payment method" : "Source");
        // The standard choices, then every source / payment method this user has typed before
        List<String> details = new ArrayList<>(Arrays.asList(isExpense() ? PAYMENT_METHODS : INCOME_SOURCES));
        for (Transaction t : manager.getByUser(username)) {
            if (isExpense() == (t instanceof Expense)) {
                details.add(detailOf(t));
            }
        }
        detailBox.setOptions(details);
    }

    // Saves a newly typed category for later use.
    private void rememberCustomCategory() {
        if (categoryBox.isCustom()) {
            categories.addCategory(username, categoryBox.getValue(), isExpense());
        }
    }

    // Combines income and expense categories for filtering.
    private void reloadFilterCategories() {
        List<String> all = new ArrayList<>();
        for (boolean expense : new boolean[]{true, false}) {
            for (String c : categories.getCategories(username, expense)) {
                boolean known = false;
                for (String existing : all) {
                    known = known || existing.equalsIgnoreCase(c);
                }
                if (!known) {
                    all.add(c);
                }
            }
        }
        filterCategory.setOptions(all);
    }

    // Gets the source or payment method for a transaction.
    private static String detailOf(Transaction t) {
        if (t instanceof Income) {
            return ((Income) t).getSource();
        }
        if (t instanceof Expense) {
            return ((Expense) t).getPaymentMethod();
        }
        return "";
    }

    private boolean isExpense() {
        return EXPENSE.equals(typeBox.getSelectedItem());
    }

    // Updates the form choices after the transaction type changes.
    private void onTypeChanged() {
        reloadFormLists();
    }

    // Copies the selected transaction into the form.
    private void fillFormFromSelection() {
        Transaction t = selected();
        if (t == null) {
            if (editing) {
                closeForm();
            }
            return;
        }
        boolean adding = formPanel.isVisible() && !editing;
        loading = true;
        try {
            typeBox.setSelectedItem(t instanceof Income ? INCOME : EXPENSE);
        } finally {
            loading = false;
        }
        reloadFormLists();
        amountField.setText(String.valueOf(t.getAmount()));
        dateField.setText(t.getDate().toString());
        categoryBox.setValue(t.getCategory());
        detailBox.setValue(detailOf(t));
        noteField.setText(t.getNote() == null ? "" : t.getNote());
        editing = !adding;
        showForm();
    }

    // Returns the transaction selected in the table.
    private Transaction selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            return null;
        }
        return rows.get(row);
    }

    // Shows the controls appropriate to the current form mode.
    private void showForm() {
        openButton.setVisible(false);
        addSubmitButton.setVisible(!editing);
        updateButton.setVisible(editing);
        deleteButton.setVisible(editing);
        formPanel.setVisible(true);
        revalidate();
        repaint();
    }

    // Clears the form and restores its default values.
    private void resetFields() {
        amountField.setText("");
        dateField.setText(LocalDate.now().toString());
        categoryBox.clear();
        detailBox.clear();
        noteField.setText("");
    }

    // Validates the fields and builds an income or expense.
    private Transaction buildFromForm() throws InvalidAmountException {
        double amount = parseAmount(amountField.getText(), "amount");
        LocalDate date = parseDate(dateField.getText(), "date");
        String category = categoryBox.getValue();
        if (category.isEmpty()) {
            throw new IllegalArgumentException("Choose or type a category.");
        }
        String detail = detailBox.getValue();
        String note = noteField.getText().trim();
        if (isExpense()) {
            return new Expense(username, amount, date, category, detail, note);
        }
        return new Income(username, amount, date, category, detail, note);
    }

    // Checks whether a text field is empty.
    private static boolean blank(JTextField field) {
        return field.getText().trim().isEmpty();
    }

    // Reads a positive amount from text.
    private static double parseAmount(String text, String name) {
        double value = parseNumber(text, name);
        if (value <= 0) {
            throw new IllegalArgumentException("The " + name + " must be a number above zero.");
        }
        return value;
    }

    // Reads a non-negative amount from text.
    private static double parseAmountOrZero(String text, String name) {
        double value = parseNumber(text, name);
        if (value < 0) {
            throw new IllegalArgumentException("The " + name + " cannot be below zero.");
        }
        return value;
    }

    // Converts text into a finite number or reports invalid input.
    private static double parseNumber(String text, String name) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException("Enter the " + name + ".");
        }
        double value;
        try {
            value = Double.parseDouble(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("The " + name + " must be a number above zero.");
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("The " + name + " must be a number above zero.");
        }
        return value;
    }

    // Converts date text into a LocalDate or reports invalid input.
    private static LocalDate parseDate(String text, String name) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException("Enter the " + name + " as yyyy-mm-dd.");
        }
        try {
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("The " + name + " \"" + t
                    + "\" is not a real date. Use yyyy-mm-dd, for example 2026-03-15.");
        }
    }

    // Refreshes the screen and saves after a transaction change.
    private void changed() {
        refresh();
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

// ---------- showing the data ----------

    @Override
    public void refresh() {
        // While editing, the same entry stays selected after the table is rebuilt
        Transaction editedEntry = editing ? selected() : null;
        loading = true;
        try {
            YearMonth month = YearMonth.now();
            summaryLabel.setText(String.format("This month (%s): income %.2f, expenses %.2f, balance %.2f",
                    month, manager.getTotalIncome(username, month),
                    manager.getTotalExpenses(username, month), manager.getBalance(username, month)));

            List<Transaction> all = manager.getByUser(username);
            rows = new ArrayList<>(filter == null ? all : filter.apply());
            // Newest date first; for the same date the entry added last comes first
            Collections.reverse(rows);
            rows.sort(Comparator.comparing(Transaction::getDate).reversed());

            model.setRowCount(0);
            for (Transaction t : rows) {
                model.addRow(new Object[]{
                        t.getDate().toString(),
                        t instanceof Income ? INCOME : EXPENSE,
                        t.getCategory(),
                        String.format("%.2f", t.getAmount()),
                        detailOf(t),
                        t.getNote() == null ? "" : t.getNote()});
            }
            clearFilterButton.setVisible(filter != null);   // only shown while a filter is applied
            countLabel.setText("Showing " + rows.size() + " of " + all.size() + " entries"
                    + (filter == null ? "" : " (filtered)"));

            if (editedEntry != null) {
                for (int i = 0; i < rows.size(); i++) {
                    if (rows.get(i).getId().equals(editedEntry.getId())) {
                        table.setRowSelectionInterval(i, i);
                    }
                }
            }

            reloadFormLists();
            reloadFilterCategories();
        } finally {
            loading = false;
        }
        // The entry being edited is gone (deleted or filtered out): close the form
        if (editing && table.getSelectedRow() < 0) {
            closeForm();
        }
    }

// ---------- form buttons ----------

    void onAdd() {
        try {
            Transaction t = buildFromForm();
            manager.addTransaction(t);
            rememberCustomCategory();
            changed();
            closeForm();
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    // The Update button: replaces the selected entry (it keeps its id, even if the type changed)
    void onEdit() {
        Transaction old = selected();
        if (old == null) {
            showError("Select an entry in the table first.");
            return;
        }
        try {
            Transaction t = buildFromForm();
            t.setId(old.getId());
            manager.updateTransaction(t);
            rememberCustomCategory();
            changed();
            closeForm();
        } catch (InvalidAmountException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onDelete() {
        Transaction t = selected();
        if (t == null) {
            showError("Select an entry in the table first.");
            return;
        }
        if (!confirm("Delete this entry (" + t.getCategory() + ", " + String.format("%.2f", t.getAmount())
                + ", " + t.getDate() + ")?")) {
            return;
        }
        manager.deleteTransaction(t.getId());
        changed();
        closeForm();
    }

    // The Add transaction button: shows an empty form for a new entry
    void onNew() {
        editing = false;
        table.clearSelection();
        resetFields();
        showForm();
    }

    // Empties the form, hides it and unselects the table row
    void closeForm() {
        editing = false;
        table.clearSelection();
        resetFields();
        formPanel.setVisible(false);
        openButton.setVisible(true);
        revalidate();
        repaint();
    }

// ---------- filter ----------

    // Shows only the entries that match every field that is filled in
    void onFilter() {
        try {
            String category = filterCategory.getValue();
            LocalDate from = blank(fromField) ? null : parseDate(fromField.getText(), "start date");
            LocalDate to = blank(toField) ? null : parseDate(toField.getText(), "end date");
            Double min = blank(minField) ? null : parseAmountOrZero(minField.getText(), "minimum amount");
            Double max = blank(maxField) ? null : parseAmountOrZero(maxField.getText(), "maximum amount");
            if (from != null && to != null && from.isAfter(to)) {
                throw new IllegalArgumentException("The start date is after the end date.");
            }
            if (min != null && max != null && min > max) {
                throw new IllegalArgumentException("The minimum amount is above the maximum amount.");
            }
            if (category.isEmpty() && from == null && to == null && min == null && max == null) {
                filter = null;   // nothing filled in: show everything
            } else {
                filter = new Filter(category, from, to, min, max);
            }
            refresh();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    void onClearFilter() {
        filterCategory.clear();
        fromField.setText("");
        toField.setText("");
        minField.setText("");
        maxField.setText("");
        filter = null;
        refresh();
    }

    // ---------- helpers ----------

// Overridable so screen tests can avoid opening a dialog.
    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, getTitle(),
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // The filter that is currently applied. Several fields together combine their results.
    private class Filter {
        private final String category;
        private final LocalDate from;
        private final LocalDate to;
        private final Double min;
        private final Double max;

        Filter(String category, LocalDate from, LocalDate to, Double min, Double max) {
            this.category = category;
            this.from = from;
            this.to = to;
            this.min = min;
            this.max = max;
        }

        List<Transaction> apply() {
            List<Transaction> result = manager.getByUser(username);
            if (!category.isEmpty()) {
                result = keepCommon(result, manager.searchByCategory(username, category));
            }
            if (from != null || to != null) {
                result = keepCommon(result, manager.searchByDate(username,
                        from == null ? LocalDate.MIN : from, to == null ? LocalDate.MAX : to));
            }
            if (min != null || max != null) {
                result = keepCommon(result, manager.searchByAmount(username,
                        min == null ? 0 : min, max == null ? Double.MAX_VALUE : max));
            }
            return result;
        }

        private List<Transaction> keepCommon(List<Transaction> a, List<Transaction> b) {
            Set<String> ids = new HashSet<>();
            for (Transaction t : b) {
                ids.add(t.getId());
            }
            List<Transaction> kept = new ArrayList<>();
            for (Transaction t : a) {
                if (ids.contains(t.getId())) {
                    kept.add(t);
                }
            }
            return kept;
        }
    }

    // Colours income rows green and expense rows red
    private class TypeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                Object type = model.getValueAt(row, TYPE_COLUMN);
                c.setForeground(INCOME.equals(type) ? new Color(0, 120, 0) : new Color(190, 30, 30));
            }
            return c;
        }
    }
}
