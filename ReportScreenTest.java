import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;

// Console test for ReportScreen. No popups: showError and showMessage are replaced.
public class ReportScreenTest {

    static int failures = 0;

    static class TestScreen extends ReportScreen {
        List<String> errors = new ArrayList<>();
        List<String> messages = new ArrayList<>();

        TestScreen(String user, ReportManager rm) {
            super(user, rm);
        }

        @Override
        protected void showError(String m) {
            errors.add(m);
        }

        @Override
        protected void showMessage(String m) {
            messages.add(m);
        }

        String lastError() {
            return errors.isEmpty() ? "" : errors.get(errors.size() - 1);
        }

        String lastMessage() {
            return messages.isEmpty() ? "" : messages.get(messages.size() - 1);
        }
    }

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            failures++;
        }
    }

    static Object field(Object o, String name) throws Exception {
        Field f = ReportScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    static String text(Object s) throws Exception {
        return ((JTextArea) field(s, "reportArea")).getText();
    }

    @SuppressWarnings("unchecked")
    static void choose(Object s, int year, int month) throws Exception {
        ((JSpinner) field(s, "yearSpinner")).setValue(year);
        ((JComboBox<String>) field(s, "monthBox")).setSelectedIndex(month - 1);
    }

    static JTextField fileField(Object s) throws Exception {
        return (JTextField) field(s, "fileField");
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("reportscreen").toFile();
        FileStorage fs = new FileStorage(dir.getPath());
        TransactionManager tm = new TransactionManager();
        ReportManager rm = new ReportManager(tm, fs);
        YearMonth now = YearMonth.now();

        tm.addTransaction(new Income("alice", 1000, LocalDate.of(2026, 1, 5), "Salary", "Employer", "pay"));
        tm.addTransaction(new Expense("alice", 250, LocalDate.of(2026, 1, 6), "Food", "Cash", "shop"));
        tm.addTransaction(new Expense("alice", 80, LocalDate.of(2026, 2, 6), "Bills", "Card", "feb bill"));
        tm.addTransaction(new Expense("bob", 777, LocalDate.of(2026, 1, 6), "Food", "Cash", "bob shop"));

        TestScreen s = new TestScreen("alice", rm);

        // ----- starts on this month -----
        check("starts on the current month", text(s).contains("alice") && text(s).contains(now.toString()));
        check("empty current month shows zeros and message", text(s).contains("Total income:   0.00")
                && text(s).contains("No entries for this month."));
        check("default file name uses user and month", fileField(s).getText().equals("report-alice-" + now + ".csv"));

        // ----- choosing a month -----
        choose(s, 2026, 1);
        check("choosing January 2026 shows its report", text(s).contains("2026-01")
                && text(s).contains("Total income:   1000.00") && text(s).contains("Total expenses: 250.00")
                && text(s).contains("Balance:        750.00") && text(s).contains("Food"));
        check("other user's entries are not shown", !text(s).contains("777") && !text(s).contains("Bills"));
        check("file name follows the chosen month", fileField(s).getText().equals("report-alice-2026-01.csv"));
        choose(s, 2026, 2);
        check("choosing February shows February", text(s).contains("2026-02") && text(s).contains("Bills")
                && text(s).contains("Total expenses: 80.00") && !text(s).contains("Food"));
        choose(s, 2026, 1);

        // ----- refresh keeps the chosen month and picks up new data -----
        tm.addTransaction(new Expense("alice", 50, LocalDate.of(2026, 1, 9), "Transport", "Cash", "bus"));
        s.refresh();
        check("refresh keeps January and shows new entry", text(s).contains("2026-01")
                && text(s).contains("Transport") && text(s).contains("Total expenses: 300.00"));

        // ----- export -----
        s.onExport();
        List<String> lines = fs.readLines("report-alice-2026-01.csv");
        check("export writes header + 3 rows", s.errors.isEmpty() && lines.size() == 4
                && lines.get(0).equals(Transaction.csvHeader()));
        check("export success message names count, month and file", s.lastMessage().contains("3 entries")
                && s.lastMessage().contains("2026-01") && s.lastMessage().contains("report-alice-2026-01.csv"));
        check("exported file has only alice's entries", !String.join("", lines).contains("bob shop"));

        // ----- single entry wording and a custom file name -----
        choose(s, 2026, 2);
        fileField(s).setText("feb.csv");
        s.onExport();
        check("custom file name used, singular wording", fs.exists("feb.csv") && s.lastMessage().contains("1 entry"));

        // ----- empty month -----
        int files = dir.list().length;
        s.errors.clear();
        choose(s, 2020, 7);
        s.onExport();
        check("empty month says so clearly", s.lastMessage().contains("no entries for 2020-07")
                && s.lastMessage().contains("nothing was exported"));
        check("empty month writes no file and no error", dir.list().length == files && s.errors.isEmpty());

        // ----- bad file names -----
        choose(s, 2026, 1);
        fileField(s).setText("   ");
        s.onExport();
        check("blank file name -> error", s.lastError().contains("file name"));
        fileField(s).setText("../x.csv");
        s.onExport();
        check("path in file name -> error", s.errors.size() == 2 && !new File(dir.getParentFile(), "x.csv").exists());

        // ----- file cannot be saved -----
        File notAFolder = File.createTempFile("notafolder", ".txt");
        TestScreen bad = new TestScreen("alice", new ReportManager(tm, new FileStorage(notAFolder.getPath())));
        choose(bad, 2026, 1);
        bad.onExport();
        check("unwritable location -> clear error, no crash", bad.lastError().contains("could not be saved"));
        notAFolder.delete();

        // ----- another user -----
        TestScreen b = new TestScreen("bob", rm);
        choose(b, 2026, 1);
        check("bob sees only his own report", text(b).contains("Total expenses: 777.00") && !text(b).contains("Transport"));
        TestScreen n = new TestScreen("newuser", rm);
        choose(n, 2026, 1);
        n.onExport();
        check("new user: zeros and empty-month message", text(n).contains("Entries this month: 0")
                && n.lastMessage().contains("nothing was exported"));
        check("year shows without a thousands separator", !((JSpinner) field(s, "yearSpinner")).getEditor()
                .toString().isEmpty() && String.valueOf(((JSpinner) field(s, "yearSpinner")).getValue()).equals("2026"));

        for (File f : dir.listFiles()) {
            f.delete();
        }
        dir.delete();
        System.out.println(failures == 0 ? "ALL GOOD" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
