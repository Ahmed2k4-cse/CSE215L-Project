import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Stores transactions and provides user-specific searches and totals.
public class TransactionManager {
    private final ArrayList<Transaction> transactions;

    public TransactionManager() {
        transactions = new ArrayList<>();
    }

    public void addTransaction(Transaction t) {
        if (t != null) {
            if (findById(t.getId()) != null) {
                throw new IllegalArgumentException("A transaction with this id already exists.");
            }
            transactions.add(t);
        }
    }

    public boolean updateTransaction(Transaction t) {
        if (t == null) {
            return false;
        }
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId().equals(t.getId())) {
                transactions.set(i, t);
                return true;
            }
        }
        return false;
    }

    public boolean deleteTransaction(String id) {
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId().equals(id)) {
                transactions.remove(i);
                return true;
            }
        }
        return false;
    }

    public Transaction findById(String id) {
        for (Transaction t : transactions) {
            if (t.getId().equals(id)) {
                return t;
            }
        }
        return null;
    }

    public List<Transaction> getByUser(String user) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user)) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> searchByCategory(String user, String category) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user) && sameIgnoreCase(t.getCategory(), category)) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> searchByDate(String user, LocalDate from, LocalDate to) {
        List<Transaction> result = new ArrayList<>();
        if (from == null || to == null || from.isAfter(to)) {
            return result;
        }
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user)
                    && !t.getDate().isBefore(from) && !t.getDate().isAfter(to)) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> searchByAmount(String user, double min, double max) {
        List<Transaction> result = new ArrayList<>();
        if (min > max) {
            return result;
        }
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user) && t.getAmount() >= min && t.getAmount() <= max) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> searchByText(String user, String keyword) {
        List<Transaction> result = new ArrayList<>();
        String key = keyword == null ? "" : keyword.toLowerCase();
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user)) {
                String text = (t.getCategory() + " " + t.getNote() + " " + t.getDetail()).toLowerCase();
                if (text.contains(key)) {
                    result.add(t);
                }
            }
        }
        return result;
    }

    public double getTotalIncome(String user, YearMonth month) {
        double total = 0;
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user) && t instanceof Income
                    && YearMonth.from(t.getDate()).equals(month)) {
                total += t.getAmount();
            }
        }
        return total;
    }

    public double getTotalExpenses(String user, YearMonth month) {
        double total = 0;
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user) && t instanceof Expense
                    && YearMonth.from(t.getDate()).equals(month)) {
                total += t.getAmount();
            }
        }
        return total;
    }

    public double getBalance(String user, YearMonth month) {
        return getTotalIncome(user, month) - getTotalExpenses(user, month);
    }

    public Map<String, Double> getTotalsByCategory(String user, YearMonth month) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            if (same(t.getUsername(), user) && t instanceof Expense
                    && YearMonth.from(t.getDate()).equals(month)) {
                String category = t.getCategory();
                if (category == null || category.trim().isEmpty()) {
                    category = "Uncategorized";
                }
                // "Food" and "food" count as one category, shown with the first spelling
                String key = category;
                for (String existing : totals.keySet()) {
                    if (existing.equalsIgnoreCase(category)) {
                        key = existing;
                        break;
                    }
                }
                if (totals.containsKey(key)) {
                    totals.put(key, totals.get(key) + t.getAmount());
                } else {
                    totals.put(key, t.getAmount());
                }
            }
        }
        return totals;
    }

    public List<Transaction> getAll() {
        return new ArrayList<>(transactions);
    }

    public void setTransactions(List<Transaction> list) {
        transactions.clear();
        if (list != null) {
            transactions.addAll(list);
        }
    }

    private boolean same(String a, String b) {
        if (a == null) {
            return b == null;
        }
        return a.equals(b);
    }

    private boolean sameIgnoreCase(String a, String b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.equalsIgnoreCase(b);
    }
}
