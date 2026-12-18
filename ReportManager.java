import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

// Builds the monthly report text and exports a month of one user's entries to a CSV file.
public class ReportManager {
    private final TransactionManager manager;
    private final FileStorage storage;

    public ReportManager(TransactionManager manager, FileStorage storage) {
        if (manager == null || storage == null) {
            throw new IllegalArgumentException("The transaction manager and the file storage are required.");
        }
        this.manager = manager;
        this.storage = storage;
    }

    // Income, expenses, balance and the expense total of each category for one month
    public String buildMonthlyReport(String user, YearMonth month) {
        checkUserAndMonth(user, month);
        StringBuilder text = new StringBuilder();
        text.append("Monthly report for ").append(user).append(" - ").append(month).append("\n");
        text.append("--------------------------------------\n");
        text.append(String.format("Total income:   %.2f%n", manager.getTotalIncome(user, month)));
        text.append(String.format("Total expenses: %.2f%n", manager.getTotalExpenses(user, month)));
        text.append(String.format("Balance:        %.2f%n", manager.getBalance(user, month)));
        text.append("\nExpenses by category:\n");
        Map<String, Double> totals = manager.getTotalsByCategory(user, month);
        if (totals.isEmpty()) {
            text.append("  No expenses this month.\n");
        }
        for (Map.Entry<String, Double> e : totals.entrySet()) {
            text.append(String.format("  %-18s %.2f%n", e.getKey(), e.getValue()));
        }
        int count = getEntriesFor(user, month).size();
        text.append("\nEntries this month: ").append(count).append("\n");
        if (count == 0) {
            text.append("No entries for this month.\n");
        }
        return text.toString();
    }

    // Writes the header and then only this user's entries of this month (oldest first)
    public void exportCsv(String user, YearMonth month, String fileName) throws DataFileException {
        checkUserAndMonth(user, month);
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("The file name cannot be empty.");
        }
        String name = fileName.trim();
        for (char c : "/\\:*?\"<>|".toCharArray()) {
            if (name.indexOf(c) >= 0) {
                throw new IllegalArgumentException("The file name cannot contain / \\ : * ? \" < > |");
            }
        }
        List<Transaction> entries = getEntriesFor(user, month);
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("There are no entries for " + month + " to export.");
        }
        entries.sort(Comparator.comparing(Transaction::getDate));
        List<String> lines = new ArrayList<>();
        lines.add(Transaction.csvHeader());
        for (Transaction t : entries) {
            lines.add(t.toCsvRow());
        }
        storage.writeLines(name, lines);
    }

    // How many entries this user has in this month (the screen uses it to say "empty month")
    public int countEntries(String user, YearMonth month) {
        checkUserAndMonth(user, month);
        return getEntriesFor(user, month).size();
    }

    private List<Transaction> getEntriesFor(String user, YearMonth month) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : manager.getByUser(user)) {
            if (YearMonth.from(t.getDate()).equals(month)) {
                result.add(t);
            }
        }
        return result;
    }

    private void checkUserAndMonth(String user, YearMonth month) {
        if (user == null || user.trim().isEmpty()) {
            throw new IllegalArgumentException("The user cannot be empty.");
        }
        if (month == null) {
            throw new IllegalArgumentException("The month cannot be empty.");
        }
    }
}
