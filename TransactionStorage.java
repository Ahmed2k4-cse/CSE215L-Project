import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Saves and loads transactions and personal categories through FileStorage.
public class TransactionStorage {
    public static final String TRANSACTIONS_FILE = "transactions.txt";
    public static final String CATEGORIES_FILE = "categories.txt";

    private final FileStorage storage;

    public TransactionStorage(FileStorage storage) {
        if (storage == null) {
            throw new IllegalArgumentException("FileStorage is required.");
        }
        this.storage = storage;
    }

    public void saveTransactions(List<Transaction> list) throws DataFileException {
        if (list == null) {
            throw new IllegalArgumentException("The list of transactions is required.");
        }
        List<String> lines = new ArrayList<>();
        for (Transaction t : list) {
            lines.add(t.toFileString());
        }
        storage.writeLines(TRANSACTIONS_FILE, lines);
    }

    // A missing file gives an empty list. A damaged line throws DataFileException and nothing is returned.
    public List<Transaction> loadTransactions() throws DataFileException {
        List<String> lines = storage.readLines(TRANSACTIONS_FILE);
        List<Transaction> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        int number = 0;
        for (String line : lines) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            Transaction t;
            try {
                t = fromFileString(line);
            } catch (RuntimeException | InvalidAmountException e) {
                throw new DataFileException(TRANSACTIONS_FILE + " is damaged at line " + number + ": " + e.getMessage());
            }
            if (!ids.add(t.getId())) {
                throw new DataFileException(TRANSACTIONS_FILE + " is damaged at line " + number
                        + ": the same transaction id appears twice.");
            }
            result.add(t);
        }
        return result;
    }

    public void saveCategories(CategoryManager manager) throws DataFileException {
        if (manager == null) {
            throw new IllegalArgumentException("The category manager is required.");
        }
        storage.writeLines(CATEGORIES_FILE, manager.toFileLines());
    }

    // The manager's categories are only replaced when the whole file is good.
    public void loadCategories(CategoryManager manager) throws DataFileException {
        if (manager == null) {
            throw new IllegalArgumentException("The category manager is required.");
        }
        List<String> lines = storage.readLines(CATEGORIES_FILE);
        try {
            manager.loadFromLines(lines);
        } catch (IllegalArgumentException e) {
            throw new DataFileException(CATEGORIES_FILE + " is damaged: " + e.getMessage());
        }
    }

    // type|id|username|amount|date|category|note|detail  (detail = source or payment method)
    private static Transaction fromFileString(String line) throws InvalidAmountException {
        String[] p = line.split("\\|", -1);
        if (p.length != 8) {
            throw new IllegalArgumentException("expected 8 parts but found " + p.length);
        }
        double amount;
        try {
            amount = Double.parseDouble(p[3]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("the amount '" + p[3] + "' is not a number");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(p[4]);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("the date '" + p[4] + "' is not a valid date");
        }
        Transaction t;
        if (p[0].equals("INCOME")) {
            t = new Income(p[2], amount, date, p[5], p[7], p[6]);
        } else if (p[0].equals("EXPENSE")) {
            t = new Expense(p[2], amount, date, p[5], p[7], p[6]);
        } else {
            throw new IllegalArgumentException("unknown type '" + p[0] + "'");
        }
        t.setId(p[1]);
        return t;
    }
}
