import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Saves and loads budgets and subscriptions through FileStorage.
public class BudgetStorage {

public static final String BUDGETS_FILE = "budgets.txt";
    public static final String SUBSCRIPTIONS_FILE = "subscriptions.txt";

    private final FileStorage storage;

    public BudgetStorage(FileStorage storage) {
        if (storage == null) {
            throw new IllegalArgumentException("FileStorage is required.");
        }
        this.storage = storage;
    }

    // Checks whether an ID is a positive serial number.
    private static boolean isSerialNumber(String id) {
        try {
            int number = Integer.parseInt(id);
            return number > 0 && String.valueOf(number).equals(id);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public void saveBudgets(List<Budget> list) throws DataFileException {
        if (list == null) {
            throw new IllegalArgumentException("The list of budgets is required.");
        }
        List<String> lines = new ArrayList<>();
        for (Budget b : list) {
            lines.add(b.toFileString());
        }
        storage.writeLines(BUDGETS_FILE, lines);
    }

    // A missing file gives an empty list. A damaged line throws DataFileException and nothing is returned.
    public List<Budget> loadBudgets() throws DataFileException {
        List<String> lines = storage.readLines(BUDGETS_FILE);
        List<Budget> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int number = 0;
        for (String line : lines) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            Budget b;
            try {
                b = Budget.fromFileString(line);
            } catch (IllegalArgumentException e) {
                throw new DataFileException(BUDGETS_FILE + " is damaged at line " + number + ": " + e.getMessage());
            }
            String key = b.getUsername().toLowerCase() + "|" + b.getCategory().toLowerCase();
            if (!seen.add(key)) {
                throw new DataFileException(BUDGETS_FILE + " is damaged at line " + number
                        + ": a second budget for the same user and category.");
            }
            result.add(b);
        }
        return result;
    }

    // Writes subscriptions as lines in the subscriptions file.
    public void saveSubscriptions(List<Subscription> list) throws DataFileException {
        if (list == null) {
            throw new IllegalArgumentException("The list of subscriptions is required.");
        }
        List<String> lines = new ArrayList<>();
        for (Subscription s : list) {
            lines.add(s.toFileString());
        }
        storage.writeLines(SUBSCRIPTIONS_FILE, lines);
    }

    // A missing file gives an empty list. A damaged line throws DataFileException and nothing is returned.
    public List<Subscription> loadSubscriptions() throws DataFileException {
        List<String> lines = storage.readLines(SUBSCRIPTIONS_FILE);
        List<Subscription> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        int number = 0;
        for (String line : lines) {
            number++;
            if (line.isBlank()) {
                continue;
            }
            Subscription s;
            try {
                s = Subscription.fromFileString(line);
            } catch (IllegalArgumentException e) {
                throw new DataFileException(SUBSCRIPTIONS_FILE + " is damaged at line " + number + ": " + e.getMessage());
            }
            if (!ids.add(s.getId())) {
                throw new DataFileException(SUBSCRIPTIONS_FILE + " is damaged at line " + number
                        + ": the same subscription id appears twice.");
            }
            result.add(s);
        }

        Set<String> serialIds = new HashSet<>();
        for (Subscription s : result) {
            if (isSerialNumber(s.getId())) {
                serialIds.add(s.getId());
            }
        }
        int nextSerial = 1;
        boolean changedIds = false;
        for (Subscription s : result) {
            if (!isSerialNumber(s.getId())) {
                while (serialIds.contains(String.valueOf(nextSerial))) {
                    nextSerial++;
                }
                s.setId(String.valueOf(nextSerial++));
                serialIds.add(s.getId());
                changedIds = true;
            }
        }
        if (changedIds) {
            saveSubscriptions(result);
        }
        return result;
    }

}
