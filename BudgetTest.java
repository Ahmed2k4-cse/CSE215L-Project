import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Console test for Person 3's classes: budgets, subscriptions and their managers.
// It walks through the examples from the project description using sample data.
public class BudgetTest {

    static int passed = 0;
    static int failed = 0;

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }

    static boolean same(double a, double b) {
        return Math.abs(a - b) < 0.0001;
    }

    public static void main(String[] args) throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 16);
        BudgetManager budgets = new BudgetManager();
        SubscriptionManager subs = new SubscriptionManager();

        // ---------------------------------------------------------------
        System.out.println("1. Budget: the food example (limit 300)");
        budgets.setBudget("rahim", "Food", 300);
        double limit = budgets.getBudgetsFor("rahim").get(0).getLimit();
        double spent = 240;
        System.out.println("   spent " + spent + " of " + limit + " -> "
                + budgets.getPercentUsed(spent, limit) + "% used, "
                + budgets.getRemaining(spent, limit) + " left, "
                + budgets.getStatus(spent, limit));
        check("240 of 300 is 80% used", same(budgets.getPercentUsed(240, 300), 80));
        check("60 remaining", same(budgets.getRemaining(240, 300), 60));
        check("80% is NEARLY_USED", budgets.getStatus(240, 300) == BudgetStatus.NEARLY_USED);
        check("330 of 300 is EXCEEDED", budgets.getStatus(330, 300) == BudgetStatus.EXCEEDED);
        check("330 of 300 is 30 over (remaining -30)", same(budgets.getRemaining(330, 300), -30));

        // ---------------------------------------------------------------
        System.out.println("2. Budget status limits (limit 100)");
        double[] tries = {0, 50, 79.99, 80, 99.99, 100, 100.01, 150};
        BudgetStatus[] expected = {BudgetStatus.SAFE, BudgetStatus.SAFE, BudgetStatus.SAFE, BudgetStatus.NEARLY_USED,
            BudgetStatus.NEARLY_USED, BudgetStatus.NEARLY_USED, BudgetStatus.EXCEEDED, BudgetStatus.EXCEEDED};
        for (int i = 0; i < tries.length; i++) {
            BudgetStatus s = budgets.getStatus(tries[i], 100);
            System.out.println("   spent " + tries[i] + " -> " + s);
            check("spent " + tries[i] + " is " + expected[i], s == expected[i]);
        }

        // ---------------------------------------------------------------
        System.out.println("3. Budgets for two users");
        budgets.setBudget("rahim", "Travel", 150);
        budgets.setBudget("sara", "Food", 500);
        budgets.setBudget("RAHIM", "food", 400); // same budget, new limit
        check("rahim has 2 budgets (no duplicate)", budgets.getBudgetsFor("rahim").size() == 2);
        check("sara has 1 budget", budgets.getBudgetsFor("sara").size() == 1);
        check("rahim's food limit is now 400", same(budgets.getBudgetsFor("rahim").get(0).getLimit(), 400));
        boolean rejected = false;
        try {
            budgets.setBudget("rahim", "Rent", -5);
        } catch (InvalidAmountException e) {
            rejected = true;
            System.out.println("   rejected: " + e.getMessage());
        }
        check("a negative limit is rejected", rejected);

        // ---------------------------------------------------------------
        System.out.println("4. Subscription: yearly cost");
        Subscription netflix = new Subscription("rahim", "Netflix", 10, "Entertainment", BillingCycle.MONTHLY, LocalDate.of(2026, 12, 25));
        Subscription gym = new Subscription("rahim", "Gym", 2, "Health", BillingCycle.WEEKLY, today.minusDays(2));
        Subscription cloud = new Subscription("rahim", "Cloud", 50, "Bills", BillingCycle.YEARLY, today.plusDays(100));
        Subscription music = new Subscription("sara", "Music", 8, "Entertainment", BillingCycle.MONTHLY, today.plusDays(1));
        System.out.println("   Netflix $10 monthly -> " + netflix.getYearlyCost() + " a year");
        check("monthly 10 -> 120 a year", same(netflix.getYearlyCost(), 120));
        check("weekly 2 -> 104 a year", same(gym.getYearlyCost(), 104));
        check("yearly 50 -> 50 a year", same(cloud.getYearlyCost(), 50));

        // ---------------------------------------------------------------
        System.out.println("5. Subscription: due dates and renewal (today is " + today + ")");
        check("Netflix (25 Dec) is due within 14 days", netflix.isDueSoon(today, 14));
        check("Netflix (25 Dec) is not due within 7 days", !netflix.isDueSoon(today, 7));
        check("Gym is overdue", gym.isOverdue(today));
        check("an overdue bill is not 'due soon'", !gym.isDueSoon(today, 7));
        check("Cloud is neither", !cloud.isOverdue(today) && !cloud.isDueSoon(today, 7));
        netflix.renew();
        System.out.println("   Netflix renewed -> next due " + netflix.getNextDueDate());
        check("monthly renewal moves 25 Dec to 25 Jan", netflix.getNextDueDate().equals(LocalDate.of(2027, 1, 25)));
        Subscription end = new Subscription("rahim", "Test", 5, "Bills", BillingCycle.MONTHLY, LocalDate.of(2027, 1, 31));
        end.renew();
        check("31 Jan monthly renews to 28 Feb", end.getNextDueDate().equals(LocalDate.of(2027, 2, 28)));
        netflix.setNextDueDate(LocalDate.of(2026, 12, 25));

        // ---------------------------------------------------------------
        System.out.println("6. SubscriptionManager with sample data");
        subs.add(netflix);
        subs.add(gym);
        subs.add(cloud);
        subs.add(music);
        List<Subscription> due = subs.getDueSoon("rahim", today);
        for (Subscription s : due) {
            System.out.println("   rahim due soon: " + s.getName() + " on " + s.getNextDueDate());
        }
        check("rahim has 3 subscriptions", subs.getByUser("rahim").size() == 3);
        check("sara's subscription stays separate", subs.getByUser("sara").size() == 1);
        check("rahim due soon: only the overdue gym (Netflix is 9 days away)", due.size() == 1 && due.get(0) == gym);
        check("sara due soon: music", subs.getDueSoon("sara", today).size() == 1);
        System.out.println("   rahim yearly total: " + subs.getTotalYearlyCost("rahim"));
        check("rahim yearly total 274 (120 + 104 + 50)", same(subs.getTotalYearlyCost("rahim"), 274));
        check("remove works", subs.remove(cloud.getId()) && subs.getByUser("rahim").size() == 2);

        // ---------------------------------------------------------------
        System.out.println("7. Save to lines and load back (what BudgetStorage will do later)");
        List<String> budgetLines = new ArrayList<>();
        for (Budget b : budgets.getAll()) {
            budgetLines.add(b.toFileString());
        }
        List<String> subLines = new ArrayList<>();
        for (Subscription s : subs.getAll()) {
            subLines.add(s.toFileString());
        }
        budgetLines.forEach(l -> System.out.println("   " + l));
        subLines.forEach(l -> System.out.println("   " + l));

        List<Budget> loadedBudgets = new ArrayList<>();
        for (String l : budgetLines) {
            loadedBudgets.add(Budget.fromFileString(l));
        }
        List<Subscription> loadedSubs = new ArrayList<>();
        for (String l : subLines) {
            loadedSubs.add(Subscription.fromFileString(l));
        }
        BudgetManager budgets2 = new BudgetManager();
        SubscriptionManager subs2 = new SubscriptionManager();
        budgets2.setBudgets(loadedBudgets);
        subs2.setSubscriptions(loadedSubs);
        check("same number of budgets after reload", budgets2.getAll().size() == budgets.getAll().size());
        check("same number of subscriptions after reload", subs2.getAll().size() == subs.getAll().size());
        check("rahim's yearly total survives reload", same(subs2.getTotalYearlyCost("rahim"), subs.getTotalYearlyCost("rahim")));
        check("subscription ids survive reload", subs2.findById(gym.getId()) != null);
        check("rahim's food limit survives reload", same(budgets2.getBudgetsFor("rahim").get(0).getLimit(), 400));

        boolean badLine = false;
        try {
            Budget.fromFileString("rahim|Food|oops");
        } catch (IllegalArgumentException e) {
            badLine = true;
            System.out.println("   damaged line rejected: " + e.getMessage());
        }
        check("a damaged saved line is rejected", badLine);

        // ---------------------------------------------------------------
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println(failed == 0 ? "ALL GOOD" : "SOMETHING FAILED - see the FAIL lines above");
    }
}
