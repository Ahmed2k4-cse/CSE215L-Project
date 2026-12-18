import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

// Console test for ReportManager. Writes only into a temporary folder.
public class ReportManagerTest {

    static int failures = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) {
            failures++;
        }
    }

    static boolean throwsIllegal(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            return true;
        }
        return false;
    }

    interface Export {
        void run() throws DataFileException;
    }

    static boolean exportFails(Export e) {
        try {
            e.run();
        } catch (IllegalArgumentException | DataFileException ex) {
            return ex instanceof IllegalArgumentException;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("reporttest").toFile();
        FileStorage fs = new FileStorage(dir.getPath());
        TransactionManager tm = new TransactionManager();
        ReportManager rm = new ReportManager(tm, fs);
        YearMonth jan = YearMonth.of(2026, 1);
        YearMonth feb = YearMonth.of(2026, 2);

        tm.addTransaction(new Income("alice", 2000, LocalDate.of(2026, 1, 5), "Salary", "Employer", "pay"));
        tm.addTransaction(new Expense("alice", 600, LocalDate.of(2026, 1, 3), "Bills", "Card", "rent, \"flat\""));
        tm.addTransaction(new Expense("alice", 240, LocalDate.of(2026, 1, 20), "Food", "Cash", "groceries"));
        tm.addTransaction(new Expense("alice", 60, LocalDate.of(2026, 1, 21), "food", "Cash", "snacks"));
        tm.addTransaction(new Expense("alice", 99, LocalDate.of(2026, 2, 1), "Transport", "Cash", "feb only"));
        tm.addTransaction(new Expense("bob", 555, LocalDate.of(2026, 1, 9), "Food", "Cash", "bob only"));

        // ----- constructor -----
        check("null manager rejected", throwsIllegal(() -> new ReportManager(null, fs)));
        check("null storage rejected", throwsIllegal(() -> new ReportManager(tm, null)));

        // ----- report -----
        String r = rm.buildMonthlyReport("alice", jan);
        check("report names user and month", r.contains("alice") && r.contains("2026-01"));
        check("report income", r.contains("Total income:   2000.00"));
        check("report expenses (900)", r.contains("Total expenses: 900.00"));
        check("report balance (1100)", r.contains("Balance:        1100.00"));
        check("report category totals", r.contains("Bills") && r.contains("600.00") && r.contains("Food"));
        check("Food and food merge into 300", r.contains("300.00") && !r.contains("snacks"));
        check("report lists no other month's category", !r.contains("Transport"));
        check("report shows entry count", r.contains("Entries this month: 4"));
        check("report excludes other user", !r.contains("555") && !r.contains("bob"));
        String rf = rm.buildMonthlyReport("alice", feb);
        check("other month has its own numbers", rf.contains("Total expenses: 99.00") && rf.contains("Total income:   0.00")
                && rf.contains("Balance:        -99.00"));
        String re = rm.buildMonthlyReport("alice", YearMonth.of(2025, 5));
        check("empty month report says so", re.contains("No entries for this month.") && re.contains("No expenses this month.")
                && re.contains("Total income:   0.00"));
        String rn = rm.buildMonthlyReport("newuser", jan);
        check("new user gets zeros", rn.contains("Total expenses: 0.00") && rn.contains("Entries this month: 0"));
        check("blank user rejected", throwsIllegal(() -> rm.buildMonthlyReport(" ", jan)));
        check("null user rejected", throwsIllegal(() -> rm.buildMonthlyReport(null, jan)));
        check("null month rejected", throwsIllegal(() -> rm.buildMonthlyReport("alice", null)));
        check("countEntries by month and user", rm.countEntries("alice", jan) == 4 && rm.countEntries("alice", feb) == 1
                && rm.countEntries("bob", feb) == 0);

        // ----- CSV -----
        rm.exportCsv("alice", jan, "alice-2026-01.csv");
        List<String> lines = fs.readLines("alice-2026-01.csv");
        check("csv has header + 4 rows", lines.size() == 5);
        check("first line is the header", lines.get(0).equals(Transaction.csvHeader()));
        String all = String.join("\n", lines);
        check("csv has only this user's January entries", !all.contains("bob only") && !all.contains("feb only"));
        check("csv rows are oldest first", lines.get(1).contains("2026-01-03") && lines.get(4).contains("2026-01-21"));
        check("csv escapes comma and quotes in the note", all.contains("\"rent, \"\"flat\"\"\""));
        check("csv rows match toCsvRow", lines.get(2).equals(tm.searchByText("alice", "pay").get(0).toCsvRow()));
        check("csv has type and detail columns", lines.get(1).endsWith("EXPENSE,\"Card\"") && all.contains("INCOME,\"Employer\""));

        rm.exportCsv("alice", feb, "alice-2026-01.csv");
        check("export overwrites the old file", fs.readLines("alice-2026-01.csv").size() == 2);
        check("no .tmp file is left behind", !new File(dir, "alice-2026-01.csv.tmp").exists());

        // ----- bad input -----
        check("empty month throws IllegalArgumentException",
                exportFails(() -> rm.exportCsv("alice", YearMonth.of(2025, 5), "x.csv")));
        check("empty month writes no file", !fs.exists("x.csv"));
        check("blank file name rejected", exportFails(() -> rm.exportCsv("alice", jan, "   ")));
        check("null file name rejected", exportFails(() -> rm.exportCsv("alice", jan, null)));
        check("null month rejected on export", exportFails(() -> rm.exportCsv("alice", null, "y.csv")));
        check("blank user rejected on export", exportFails(() -> rm.exportCsv("", jan, "y.csv")));
        check("path in file name rejected", exportFails(() -> rm.exportCsv("alice", jan, "../evil.csv")));
        check("new user (no entries) cannot export", exportFails(() -> rm.exportCsv("newuser", jan, "z.csv")));
        check("bob's file holds only bob", fileOnlyBob(rm, fs));

        for (File f : dir.listFiles()) {
            f.delete();
        }
        dir.delete();
        System.out.println(failures == 0 ? "ALL GOOD" : failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    static boolean fileOnlyBob(ReportManager rm, FileStorage fs) throws Exception {
        rm.exportCsv("bob", YearMonth.of(2026, 1), "bob.csv");
        List<String> l = fs.readLines("bob.csv");
        return l.size() == 2 && l.get(1).contains("bob only") && !String.join("", l).contains("pay");
    }
}
