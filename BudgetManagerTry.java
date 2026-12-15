import java.util.ArrayList;
import java.util.List;

public class BudgetManagerTry {

    static int passed = 0;
    static int failed = 0;

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        BudgetManager m = new BudgetManager();

        // 1. Percent used and remaining
        check("240 of 300 is 80%", m.getPercentUsed(240, 300) == 80.0);
        check("0 of 300 is 0%", m.getPercentUsed(0, 300) == 0.0);
        check("330 of 300 is 110%", Math.abs(m.getPercentUsed(330, 300) - 110.0) < 0.0001);
        check("remaining 60", m.getRemaining(240, 300) == 60.0);
        check("remaining -30 when over", m.getRemaining(330, 300) == -30.0);

        // 2. Status boundaries (limit 100, so spent equals percent)
        check("0 is SAFE", m.getStatus(0, 100) == BudgetStatus.SAFE);
        check("79.99 is SAFE", m.getStatus(79.99, 100) == BudgetStatus.SAFE);
        check("80 is NEARLY_USED", m.getStatus(80, 100) == BudgetStatus.NEARLY_USED);
        check("100 is NEARLY_USED", m.getStatus(100, 100) == BudgetStatus.NEARLY_USED);
        check("100.01 is EXCEEDED", m.getStatus(100.01, 100) == BudgetStatus.EXCEEDED);
        check("food example 240/300 is NEARLY_USED", m.getStatus(240, 300) == BudgetStatus.NEARLY_USED);
        check("food example 330/300 is EXCEEDED", m.getStatus(330, 300) == BudgetStatus.EXCEEDED);

        // 3. Bad inputs to the math
        double[][] bad = {{10, 0}, {10, -5}, {-1, 100}, {Double.NaN, 100}};
        for (double[] p : bad) {
            boolean rejected = false;
            try {
                m.getPercentUsed(p[0], p[1]);
            } catch (IllegalArgumentException e) {
                rejected = true;
            }
            check("getPercentUsed rejects spent=" + p[0] + " limit=" + p[1], rejected);
        }

        // 4. Adding budgets for two users
        m.setBudget("rahim", "Food", 300);
        m.setBudget("rahim", "Travel", 150);
        m.setBudget("sara", "Food", 500);
        check("rahim has 2 budgets", m.getBudgetsFor("rahim").size() == 2);
        check("sara has 1 budget", m.getBudgetsFor("sara").size() == 1);
        check("nobody has 0 budgets", m.getBudgetsFor("nobody").size() == 0);
        check("getAll has 3", m.getAll().size() == 3);

        // 5. Same user and category updates, not duplicates (ignores capitals)
        m.setBudget("RAHIM", "food", 400);
        check("still 2 budgets for rahim", m.getBudgetsFor("rahim").size() == 2);
        boolean updated = false;
        for (Budget b : m.getBudgetsFor("rahim")) {
            if (b.getCategory().equals("Food") && b.getLimit() == 400) {
                updated = true;
            }
        }
        check("food limit updated to 400", updated);
        check("sara's food untouched", m.getBudgetsFor("sara").get(0).getLimit() == 500);

        // 6. Bad limit
        boolean rejected = false;
        try {
            m.setBudget("rahim", "Rent", 0);
        } catch (InvalidAmountException e) {
            rejected = true;
        }
        check("setBudget rejects 0", rejected);
        check("no Rent budget was added", m.getBudgetsFor("rahim").size() == 2);
        rejected = false;
        try {
            m.setBudget("rahim", "Food", -10);
        } catch (InvalidAmountException e) {
            rejected = true;
        }
        check("setBudget rejects -10 for existing", rejected);
        check("food limit still 400", m.getBudgetsFor("rahim").get(0).getLimit() == 400);

        // 7. Removing
        check("remove existing", m.removeBudget("rahim", "TRAVEL"));
        check("rahim now has 1", m.getBudgetsFor("rahim").size() == 1);
        check("remove missing returns false", !m.removeBudget("rahim", "Travel"));

        // 8. Save and load support
        List<Budget> saved = m.getAll();
        saved.clear();
        check("changing the copy does not change the manager", m.getAll().size() == 2);
        List<Budget> loaded = new ArrayList<>();
        loaded.add(new Budget("ali", "Fun", 50));
        m.setBudgets(loaded);
        check("setBudgets replaces everything", m.getAll().size() == 1);
        check("loaded budget is findable", m.getBudgetsFor("ali").size() == 1);
        check("old budgets are gone", m.getBudgetsFor("rahim").isEmpty());

        // 9. Warning level
        check("warning level is 80", m.getWarningPercent() == 80);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
    }
}