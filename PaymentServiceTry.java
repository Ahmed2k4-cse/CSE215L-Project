import java.time.*;

// Throwaway check for PaymentService (safe to delete later)
public class PaymentServiceTry {
    static int passed = 0, failed = 0;
    static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
    interface Action { void run() throws Exception; }
    static boolean throwsType(Action a, Class<?> type) {
        try { a.run(); } catch (Exception e) { return type.isInstance(e); }
        return false;
    }

    public static void main(String[] args) throws Exception {
        TransactionManager tm = new TransactionManager();
        PaymentService ps = new PaymentService(tm);
        LocalDate due = LocalDate.of(2026, 3, 10);
        LocalDate today = LocalDate.of(2026, 3, 9);
        YearMonth mar = YearMonth.of(2026, 3);

        Subscription netflix = new Subscription("rahim", "Netflix", 15.5, "Entertainment", BillingCycle.MONTHLY, due);
        Expense e = ps.markAsPaid(netflix, "Card", today);

        check("returns an Expense", e != null);
        check("expense is stored in the manager", tm.findById(e.getId()) == e && tm.getAll().size() == 1);
        check("expense amount = price", e.getAmount() == 15.5);
        check("expense user", e.getUsername().equals("rahim"));
        check("expense category = subscription category", e.getCategory().equals("Entertainment"));
        check("expense date = day of payment", e.getDate().equals(today));
        check("expense payment method", e.getPaymentMethod().equals("Card"));
        check("expense note names the subscription", e.getNote().equals("Subscription: Netflix"));
        check("due date moved forward one month", netflix.getNextDueDate().equals(LocalDate.of(2026, 4, 10)));
        check("counted once in the month's expenses", tm.getTotalExpenses("rahim", mar) == 15.5);

        Subscription gym = new Subscription("rahim", "Gym", 10, "Health", BillingCycle.WEEKLY, due);
        ps.markAsPaid(gym, "  Cash  ", today);
        check("weekly moves 7 days", gym.getNextDueDate().equals(due.plusWeeks(1)));
        check("method is trimmed", tm.getAll().get(1).toFileString().endsWith("|Cash"));

        Subscription antivirus = new Subscription("rahim", "Antivirus", 40, "Other", BillingCycle.YEARLY, due);
        ps.markAsPaid(antivirus, "Card", today);
        check("yearly moves one year", antivirus.getNextDueDate().equals(due.plusYears(1)));

        Subscription other = new Subscription("sara", "Music", 5, "Entertainment", BillingCycle.MONTHLY, due);
        ps.markAsPaid(other, "Card", today);
        check("each user's expense is kept apart", tm.getTotalExpenses("rahim", mar) == 15.5 + 10 + 40 && tm.getTotalExpenses("sara", mar) == 5);

        int before = tm.getAll().size();
        LocalDate dueBefore = netflix.getNextDueDate();
        check("blank method refused", throwsType(() -> ps.markAsPaid(netflix, " ", today), IllegalArgumentException.class));
        check("null method refused", throwsType(() -> ps.markAsPaid(netflix, null, today), IllegalArgumentException.class));
        check("null date refused", throwsType(() -> ps.markAsPaid(netflix, "Card", null), IllegalArgumentException.class));
        check("null subscription refused", throwsType(() -> ps.markAsPaid(null, "Card", today), IllegalArgumentException.class));
        check("a refused payment changes nothing", tm.getAll().size() == before && netflix.getNextDueDate().equals(dueBefore));
        check("null manager refused", throwsType(() -> new PaymentService(null), IllegalArgumentException.class));

        // paying today (no date given) uses today's date
        Expense now = ps.markAsPaid(netflix, "Card");
        check("default payment date is today", now.getDate().equals(LocalDate.now()));
        check("paying again moves the date again", netflix.getNextDueDate().equals(LocalDate.of(2026, 5, 10)));

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println(failed == 0 ? "ALL GOOD" : "SOMETHING FAILED");
    }
}
