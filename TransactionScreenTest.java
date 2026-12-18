import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;

// Console test for TransactionScreen. No popups: showError, showMessage and confirm are replaced.
public class TransactionScreenTest {

    static int failures = 0;

    static class TestScreen extends TransactionScreen {
        List<String> errors = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        boolean answer = true;
        int confirms = 0;

        TestScreen(String user, TransactionManager tm, CategoryManager cm, Runnable r) {
            super(user, tm, cm, r);
        }

        @Override
        protected void showError(String m) {
            errors.add(m);
        }

        @Override
        protected void showMessage(String m) {
            messages.add(m);
        }

        @Override
        protected boolean confirm(String m) {
            confirms++;
            return answer;
        }

        String lastError() {
            return errors.isEmpty() ? "" : errors.get(errors.size() - 1);
        }
    }

    static int saves = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            failures++;
        }
    }

    static Object field(Object o, String name) throws Exception {
        Field f = TransactionScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    static JTextField tf(Object o, String name) throws Exception {
        return (JTextField) field(o, name);
    }

    @SuppressWarnings("unchecked")
    static JComboBox<String> cb(Object o, String name) throws Exception {
        return (JComboBox<String>) field(o, name);
    }

    static ChoiceField cf(Object o, String name) throws Exception {
        return (ChoiceField) field(o, name);
    }

    static boolean visible(Object o, String name) throws Exception {
        return ((javax.swing.JComponent) field(o, name)).isVisible();
    }

    static boolean filterCleared(Object o) throws Exception {
        return !cf(o, "filterCategory").isCustom() && cf(o, "filterCategory").getValue().isEmpty();
    }

    static JTable table(Object o) throws Exception {
        return (JTable) field(o, "table");
    }

    static int rowCount(Object o) throws Exception {
        return table(o).getModel().getRowCount();
    }

    static String cell(Object o, int r, int c) throws Exception {
        return String.valueOf(table(o).getModel().getValueAt(r, c));
    }

    static void fill(TestScreen s, String type, String amount, String date, String cat,
                     String detail, String note) throws Exception {
        cb(s, "typeBox").setSelectedItem(type);
        tf(s, "amountField").setText(amount);
        tf(s, "dateField").setText(date);
        cf(s, "categoryBox").setValue(cat);
        cf(s, "detailBox").setValue(detail);
        tf(s, "noteField").setText(note);
    }

    static void filter(TestScreen s, String cat, String from, String to, String min, String max)
            throws Exception {
        cf(s, "filterCategory").setValue(cat);
        tf(s, "fromField").setText(from);
        tf(s, "toField").setText(to);
        tf(s, "minField").setText(min);
        tf(s, "maxField").setText(max);
        s.onFilter();
    }

    public static void main(String[] args) throws Exception {
        TransactionManager tm = new TransactionManager();
        CategoryManager cm = new CategoryManager();
        // Another user's entries must never appear
        tm.addTransaction(new Expense("bob", 999, LocalDate.now(), "Food", "Cash", "bob lunch"));
        TestScreen s = new TestScreen("alice", tm, cm, () -> saves++);
        String today = LocalDate.now().toString();

        check("starts empty for a new user", rowCount(s) == 0);
        check("Clear filter button hidden at the start", !visible(s, "clearFilterButton"));
        check("form is hidden at the start", !visible(s, "formPanel"));
        check("date boxes are calendar pickers, not typed", !tf(s, "dateField").isEditable()
                && !tf(s, "fromField").isEditable() && !tf(s, "toField").isEditable());
        s.onNew();
        check("Add transaction shows the form with Add only", visible(s, "formPanel")
                && visible(s, "addSubmitButton") && !visible(s, "updateButton") && !visible(s, "deleteButton"));
        s.closeForm();
        check("Cancel hides the form", !visible(s, "formPanel"));

        // ----- bad input -----
        for (String bad : new String[]{"", "abc", "-5", "0", "NaN"}) {
            fill(s, "Expense", bad, today, "Food", "Cash", "");
            s.onAdd();
        }
        check("bad amounts rejected (5 errors, nothing added)", s.errors.size() == 5 && rowCount(s) == 0);
        check("amount message mentions amount", s.errors.get(1).contains("amount") && s.errors.get(2).contains("above zero"));

        s.errors.clear();
        fill(s, "Expense", "10", "2026-13-40", "Food", "Cash", "");
        s.onAdd();
        check("bad date rejected with format hint", s.lastError().contains("yyyy-mm-dd") && rowCount(s) == 0);
        fill(s, "Expense", "10", "", "Food", "Cash", "");
        s.onAdd();
        check("empty date rejected", s.errors.size() == 2 && rowCount(s) == 0);
        fill(s, "Expense", "10", today, "", "Cash", "");
        s.onAdd();
        check("empty category rejected", s.lastError().contains("category") && rowCount(s) == 0);
        check("no save after failed adds", saves == 0);

        // ----- adding -----
        fill(s, "Income", "2000", "2026-01-05", "Salary", "Employer", "january pay");
        s.onAdd();
        fill(s, "Expense", "600", "2026-01-03", "Bills", "Card", "rent");
        s.onAdd();
        fill(s, "Expense", "240.5", "2026-02-10", "Food", "Cash", "groceries");
        s.onAdd();
        fill(s, "Expense", "60", "2026-02-10", "Transport", "Cash", "bus");
        s.onAdd();
        check("4 entries added, bob's hidden", rowCount(s) == 4 && tm.getByUser("alice").size() == 4);
        check("save callback per change", saves == 4);
        check("newest first", cell(s, 0, 0).equals("2026-02-10") && cell(s, 3, 0).equals("2026-01-03"));
        check("same date: last added first", cell(s, 0, 2).equals("Transport") && cell(s, 1, 2).equals("Food"));
        check("form cleared after add", tf(s, "amountField").getText().isEmpty()
                && tf(s, "dateField").getText().equals(today));

        // ----- type follows category list -----
        cb(s, "typeBox").setSelectedItem("Income");
        ChoiceField catBox = cf(s, "categoryBox");
        check("income type lists income categories", catBox.getOptions().contains("Salary")
                && !catBox.getOptions().contains("Food"));
        check("source list for income", cf(s, "detailBox").getOptions().contains("Employer")
                && !cf(s, "detailBox").getOptions().contains("Card"));
        cb(s, "typeBox").setSelectedItem("Expense");
        check("expense type lists expense categories", catBox.getOptions().contains("Food"));
        check("payment list for expense", cf(s, "detailBox").getOptions().contains("Card"));

        // ----- this month's line -----
        YearMonth now = YearMonth.now();
        fill(s, "Income", "100", today, "Gift", "Bank", "");
        s.onAdd();
        fill(s, "Expense", "30", today, "Food", "Cash", "");
        s.onAdd();
        String sum = ((javax.swing.JLabel) field(s, "summaryLabel")).getText();
        check("summary shows this month's totals", sum.contains(now.toString())
                && sum.contains("income 100.00") && sum.contains("expenses 30.00") && sum.contains("balance 70.00"));

        // ----- select, update -----
        int before = rowCount(s);
        s.errors.clear();
        table(s).clearSelection();
        s.onEdit();
        check("update with nothing selected -> error", s.lastError().contains("Select"));
        // row for the 600 rent
        int rentRow = -1;
        for (int i = 0; i < rowCount(s); i++) {
            if (cell(s, i, 5).equals("rent")) {
                rentRow = i;
            }
        }
        table(s).setRowSelectionInterval(rentRow, rentRow);
        check("selecting a row fills the form", tf(s, "amountField").getText().equals("600.0")
                && cb(s, "typeBox").getSelectedItem().equals("Expense")
                && tf(s, "dateField").getText().equals("2026-01-03")
                && tf(s, "noteField").getText().equals("rent"));
        check("selecting a row shows Update and Delete, not Add", visible(s, "formPanel")
                && !visible(s, "addSubmitButton") && visible(s, "updateButton") && visible(s, "deleteButton"));
        String rentId = tm.searchByText("alice", "rent").get(0).getId();
        tf(s, "amountField").setText("650");
        s.onEdit();
        Transaction rent = tm.findById(rentId);
        check("update changes amount, keeps id and count", rent != null && rent.getAmount() == 650
                && rowCount(s) == before);
        check("form hides after update", !visible(s, "formPanel") && table(s).getSelectedRow() < 0);
        // change type
        for (int i = 0; i < rowCount(s); i++) {
            if (cell(s, i, 5).equals("rent")) {
                table(s).setRowSelectionInterval(i, i);
            }
        }
        cb(s, "typeBox").setSelectedItem("Income");
        cf(s, "categoryBox").setValue("Gift");
        s.onEdit();
        rent = tm.findById(rentId);
        check("update can change the type", rent instanceof Income && rent.getCategory().equals("Gift"));
        // bad update leaves entry alone
        for (int i = 0; i < rowCount(s); i++) {
            if (cell(s, i, 5).equals("rent")) {
                table(s).setRowSelectionInterval(i, i);
            }
        }
        tf(s, "amountField").setText("-1");
        s.errors.clear();
        s.onEdit();
        check("bad update rejected, entry unchanged", s.errors.size() == 1 && tm.findById(rentId).getAmount() == 650);

        // ----- delete -----
        for (int i = 0; i < rowCount(s); i++) {
            if (cell(s, i, 5).equals("rent")) {
                table(s).setRowSelectionInterval(i, i);
            }
        }
        s.answer = false;
        int c0 = s.confirms;
        s.onDelete();
        check("delete asks and 'no' keeps entry", s.confirms == c0 + 1 && tm.findById(rentId) != null);
        s.answer = true;
        s.onDelete();
        check("delete after 'yes' removes entry", tm.findById(rentId) == null);
        check("form hides after delete", !visible(s, "formPanel"));
        s.errors.clear();
        table(s).clearSelection();
        s.onDelete();
        check("delete with nothing selected -> error", s.lastError().contains("Select"));

        // ----- filters (entries now: income 2000 Jan5 Salary; food 240.5 Feb10; bus 60 Feb10; gift 100 today; food 30 today) -----
        int all = rowCount(s);
        filter(s, "food", "", "", "", "");
        check("filter by category (ignores case)", rowCount(s) == 2);
        filter(s, "", "2026-02-01", "2026-02-28", "", "");
        check("filter by date range", rowCount(s) == 2);
        filter(s, "", "", "", "50", "300");
        check("filter by amount range", rowCount(s) == 2 && cell(s, 0, 3).equals("60.00") || cell(s, 1, 3).equals("60.00"));
        filter(s, "Food", "2026-02-01", "2026-02-28", "100", "");
        check("several fields combine", rowCount(s) == 1 && cell(s, 0, 3).equals("240.50"));
        filter(s, "Food", "", "", "500", "");
        check("combined filter with no match -> empty", rowCount(s) == 0);
        filter(s, "", "2026-02-01", "", "", "");
        check("only a start date works", rowCount(s) >= 4);
        s.errors.clear();
        filter(s, "", "2026-03-01", "2026-02-01", "", "");
        check("start after end -> error", s.lastError().contains("start date is after"));
        filter(s, "", "", "", "500", "100");
        check("min above max -> error", s.lastError().contains("minimum amount is above"));
        filter(s, "", "xx", "", "", "");
        check("bad filter date -> error", s.errors.size() == 3 && s.lastError().contains("start date"));
        tf(s, "minField").setText("abc");
        check("number field ignores letters", tf(s, "minField").getText().isEmpty());
        tf(s, "minField").setText("-5");
        check("number field ignores a minus sign", tf(s, "minField").getText().isEmpty());
        tf(s, "minField").setText("1.2.3");
        check("number field allows only one dot", tf(s, "minField").getText().isEmpty());
        tf(s, "minField").setText("12.5");
        check("number field accepts a decimal number", tf(s, "minField").getText().equals("12.5"));
        filter(s, "", "", "", ".", "");
        check("bad filter number -> error", s.errors.size() == 4 && s.lastError().contains("minimum amount"));
        check("failed filter keeps the last good one", ((javax.swing.JLabel) field(s, "countLabel")).getText().contains("filtered"));
        check("Clear filter button shows while filtered", visible(s, "clearFilterButton"));
        s.onClearFilter();
        check("Clear filter button hides when not filtered", !visible(s, "clearFilterButton"));
        check("clear filter shows all", rowCount(s) == all
                && !((javax.swing.JLabel) field(s, "countLabel")).getText().contains("filtered"));
        // filter stays on after a change
        filter(s, "Gift", "", "", "", "");
        fill(s, "Income", "5", today, "Gift", "Cash", "");
        s.onAdd();
        check("filter stays applied after add", rowCount(s) == 2);
        s.onClearFilter();

        // ----- Custom... categories and details -----
        s.errors.clear();
        cb(s, "typeBox").setSelectedItem("Expense");
        check("category list cannot be typed in", !cf(s, "categoryBox").isCustom());
        fill(s, "Expense", "12", today, "Pets", "Mobile wallet", "vet");
        check("unknown category and payment open the typeable field",
                cf(s, "categoryBox").isCustom() && cf(s, "detailBox").isCustom());
        s.onAdd();
        Transaction pets = tm.searchByText("alice", "vet").get(0);
        check("custom category and payment are saved as typed", s.errors.isEmpty()
                && pets.getCategory().equals("Pets") && pets instanceof Expense
                && ((Expense) pets).getPaymentMethod().equals("Mobile wallet"));
        check("form back to the lists after add", !cf(s, "categoryBox").isCustom() && !cf(s, "detailBox").isCustom());
        check("custom category joins the expense list", cm.getCategories("alice", true).contains("Pets")
                && !cm.getCategories("alice", false).contains("Pets") && cf(s, "categoryBox").getOptions().contains("Pets"));
        check("custom payment method joins the list", cf(s, "detailBox").getOptions().contains("Mobile wallet"));
        check("custom category is per user", !cm.getCategories("bob", true).contains("Pets"));
        fill(s, "Expense", "5", today, "Food", "Cash", "");
        cf(s, "categoryBox").setValue("Hobby");
        cb(s, "typeBox").setSelectedItem("Income");
        check("typed custom category stays when the type changes", cf(s, "categoryBox").isCustom()
                && cf(s, "categoryBox").getValue().equals("Hobby"));
        s.onNew();
        check("Add transaction clears a typed custom field", !cf(s, "categoryBox").isCustom()
                && cf(s, "categoryBox").getValue().isEmpty());
        s.closeForm();
        // selecting a row with a custom value shows it typeable
        for (int i = 0; i < rowCount(s); i++) {
            if (cell(s, i, 5).equals("vet")) {
                table(s).setRowSelectionInterval(i, i);
            }
        }
        check("selecting a custom entry shows its typed values", cf(s, "categoryBox").isCustom()
                && cf(s, "categoryBox").getValue().equals("Pets") && cf(s, "detailBox").getValue().equals("Mobile wallet"));
        s.closeForm();
        // filter dropdown works with Custom... too
        filter(s, "pets", "", "", "", "");
        check("filter by a saved custom category", rowCount(s) == 1);
        cf(s, "filterCategory").setValue("zzz-not-a-category");
        check("filter category has no custom field", !cf(s, "filterCategory").isCustom()
                && cf(s, "filterCategory").getValue().isEmpty());
        s.onClearFilter();
        check("filter category is cleared", filterCleared(s));

        // ----- user separation, null callback, refresh -----
        TestScreen b = new TestScreen("bob", tm, cm, null);
        check("other user sees only own entries", rowCount(b) == 1 && cell(b, 0, 5).equals("bob lunch"));
        fill(b, "Expense", "1", today, "Food", "", "");
        b.onAdd();
        check("null callback is fine", rowCount(b) == 2);
        tm.addTransaction(new Expense("alice", 1, LocalDate.now(), "Food", "Cash", "later"));
        int n = rowCount(s);
        s.refresh();
        check("refresh picks up outside changes", rowCount(s) == n + 1);

        System.out.println(failures == 0 ? "ALL GOOD" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
