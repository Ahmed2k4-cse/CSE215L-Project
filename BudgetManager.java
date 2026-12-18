import java.util.ArrayList;
import java.util.List;

public class BudgetManager {

private final ArrayList<Budget> budgets = new ArrayList<>();
    private double warningPercent = 80;

private Budget find(String user, String category) {
        for (Budget b : budgets) {
            if (b.getUsername().equalsIgnoreCase(user) && b.getCategory().equalsIgnoreCase(category)) {
                return b;
            }
        }
        return null;
    }

    // Checks spending and limit values before calculating status.
    private void checkInputs(double spent, double limit) {
        if (Double.isNaN(spent) || Double.isNaN(limit) || limit <= 0 || spent < 0) {
            throw new IllegalArgumentException("Limit must be above zero and spent cannot be negative.");
        }
    }

    public double getWarningPercent() {
        return warningPercent;
    }

    // Adds a new budget, or updates the limit if this user already has one for the category.
    public void setBudget(String user, String category, double limit) throws InvalidAmountException {
        Budget existing = find(user, category);
        if (existing != null) {
            existing.setLimit(limit);
        } else {
            budgets.add(new Budget(user, category, limit));
        }
    }

    // Removes the budget for one user and category.
    public boolean removeBudget(String user, String category) {
        Budget existing = find(user, category);
        if (existing == null) {
            return false;
        }
        budgets.remove(existing);
        return true;
    }

    // Returns the budgets belonging to one user.
    public List<Budget> getBudgetsFor(String user) {
        List<Budget> result = new ArrayList<>();
        for (Budget b : budgets) {
            if (b.getUsername().equalsIgnoreCase(user)) {
                result.add(b);
            }
        }
        return result;
    }

public double getPercentUsed(double spent, double limit) {
        checkInputs(spent, limit);
        return (spent * 100) / limit;
    }

    // limit - spent. A negative result means the budget is exceeded.
    public double getRemaining(double spent, double limit) {
        checkInputs(spent, limit);
        return limit - spent;
    }

    // Chooses a status based on spending compared with the limit.
    public BudgetStatus getStatus(double spent, double limit) {
        double percent = getPercentUsed(spent, limit);
        if (percent > 100) {
            return BudgetStatus.EXCEEDED;
        }
        if (percent >= warningPercent) {
            return BudgetStatus.NEARLY_USED;
        }
        return BudgetStatus.SAFE;
    }

    // Used when saving and loading.
    public List<Budget> getAll() {
        return new ArrayList<>(budgets);
    }

    // Replaces the in-memory budgets with loaded data.
    public void setBudgets(List<Budget> list) {
        budgets.clear();
        budgets.addAll(list);
    }

}
