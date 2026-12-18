import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Manages default categories and categories added by users.
public class CategoryManager {
    private final Map<String, List<String>> personalIncome;
    private final Map<String, List<String>> personalExpense;

    private final List<String> defaultIncome = Arrays.asList(
            "Salary", "Business", "Investment", "Gift");
    private final List<String> defaultExpense = Arrays.asList(
            "Food", "Transport", "Shopping", "Bills", "Education", "Health", "Entertainment");

    public CategoryManager() {
        personalIncome = new HashMap<>();
        personalExpense = new HashMap<>();
    }

    public List<String> getCategories(String user, boolean isExpense) {
        List<String> result = new ArrayList<>();
        if (isExpense) {
            result.addAll(defaultExpense);
            if (personalExpense.containsKey(user)) {
                result.addAll(personalExpense.get(user));
            }
        } else {
            result.addAll(defaultIncome);
            if (personalIncome.containsKey(user)) {
                result.addAll(personalIncome.get(user));
            }
        }
        return result;
    }

    public boolean addCategory(String user, String name, boolean isExpense) {
        if (user == null || user.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            return false;
        }
        String cleanName = name.trim();
        List<String> all = getCategories(user, isExpense);
        for (String category : all) {
            if (category.equalsIgnoreCase(cleanName)) {
                return false;
            }
        }

        Map<String, List<String>> map = isExpense ? personalExpense : personalIncome;
        if (!map.containsKey(user)) {
            map.put(user, new ArrayList<String>());
        }
        map.get(user).add(cleanName);
        return true;
    }

    public boolean removeCategory(String user, String name, boolean isExpense) {
        if (user == null || name == null) {
            return false;
        }
        List<String> defaults = isExpense ? defaultExpense : defaultIncome;
        for (String category : defaults) {
            if (category.equalsIgnoreCase(name.trim())) {
                return false;
            }
        }

        Map<String, List<String>> map = isExpense ? personalExpense : personalIncome;
        if (!map.containsKey(user)) {
            return false;
        }
        List<String> categories = map.get(user);
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).equalsIgnoreCase(name.trim())) {
                categories.remove(i);
                return true;
            }
        }
        return false;
    }

    public List<String> toFileLines() {
        List<String> lines = new ArrayList<>();
        for (String user : personalIncome.keySet()) {
            for (String category : personalIncome.get(user)) {
                lines.add("INCOME|" + clean(user) + "|" + clean(category));
            }
        }
        for (String user : personalExpense.keySet()) {
            for (String category : personalExpense.get(user)) {
                lines.add("EXPENSE|" + clean(user) + "|" + clean(category));
            }
        }
        return lines;
    }

    public void loadFromLines(List<String> lines) {
        personalIncome.clear();
        personalExpense.clear();
        if (lines == null) {
            return;
        }
        for (String line : lines) {
            String[] parts = line.split("\\|", -1);
            if (parts.length == 3) {
                if (parts[0].equals("INCOME")) {
                    addLoaded(personalIncome, parts[1], parts[2]);
                } else if (parts[0].equals("EXPENSE")) {
                    addLoaded(personalExpense, parts[1], parts[2]);
                }
            }
        }
    }

    private void addLoaded(Map<String, List<String>> map, String user, String category) {
        if (!user.trim().isEmpty() && !category.trim().isEmpty()) {
            if (!map.containsKey(user)) {
                map.put(user, new ArrayList<String>());
            }
            if (!map.get(user).contains(category)) {
                map.get(user).add(category);
            }
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.replace("|", "/").replace("\n", " ").replace("\r", " ");
    }
}
