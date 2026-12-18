import java.time.LocalDate;

// Throwaway check for Exportable, Transaction, Income and Expense (safe to delete later)
public class TransactionTry {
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
        LocalDate d = LocalDate.of(2026, 3, 15);
        Income inc = new Income("rahim", 5000, d, "Salary", "Company", "March pay");
        Expense exp = new Expense("rahim", 12.5, d, "Food", "Cash", "Lunch");

        check("income type", inc.getType().equals("INCOME"));
        check("expense type", exp.getType().equals("EXPENSE"));
        check("getters", inc.getUsername().equals("rahim") && inc.getAmount() == 5000
                && inc.getDate().equals(d) && inc.getCategory().equals("Salary")
                && inc.getNote().equals("March pay") && inc.getSource().equals("Company"));
        check("expense payment method", exp.getPaymentMethod().equals("Cash"));
        check("ids are unique", !inc.getId().equals(exp.getId()) && inc.getId().length() > 10);
        check("polymorphism: shared list of Transaction",
                ((Transaction) inc).getType().equals("INCOME") && ((Transaction) exp).getType().equals("EXPENSE"));
        check("description income", inc.getDescription().equals("INCOME 5000.00 on 2026-03-15 in Salary from Company"));
        check("description expense", exp.getDescription().equals("EXPENSE 12.50 on 2026-03-15 in Food paid by Cash"));

        check("file string income", inc.toFileString().equals(
                "INCOME|" + inc.getId() + "|rahim|5000.0|2026-03-15|Salary|Company|March pay"));
        check("file string expense", exp.toFileString().equals(
                "EXPENSE|" + exp.getId() + "|rahim|12.5|2026-03-15|Food|Cash|Lunch"));
        check("file string has 8 parts even with empty note",
                new Expense("a", 1, d, "x", "Cash", null).toFileString().split("\\|", -1).length == 8);

        check("csv row", exp.toCsvRow().equals("EXPENSE,2026-03-15,Food,12.50,Cash,Lunch"));
        Expense tricky = new Expense("rahim", 3, d, "Food", "Card", "Tea, \"big\" cup");
        check("csv escapes commas and quotes", tricky.toCsvRow().equals(
                "EXPENSE,2026-03-15,Food,3.00,Card,\"Tea, \"\"big\"\" cup\""));
        check("is Exportable", exp instanceof Exportable);

        check("amount 0 rejected", throwsType(() -> new Income("a", 0, d, "x", "s", ""), InvalidAmountException.class));
        check("negative amount rejected", throwsType(() -> new Expense("a", -5, d, "x", "Cash", ""), InvalidAmountException.class));
        check("NaN rejected", throwsType(() -> new Expense("a", Double.NaN, d, "x", "Cash", ""), InvalidAmountException.class));
        check("infinity rejected", throwsType(() -> new Expense("a", Double.POSITIVE_INFINITY, d, "x", "Cash", ""), InvalidAmountException.class));
        check("blank user rejected", throwsType(() -> new Expense(" ", 5, d, "x", "Cash", ""), IllegalArgumentException.class));
        check("null date rejected", throwsType(() -> new Expense("a", 5, null, "x", "Cash", ""), IllegalArgumentException.class));
        check("blank category rejected", throwsType(() -> new Expense("a", 5, d, "", "Cash", ""), IllegalArgumentException.class));
        check("blank source rejected", throwsType(() -> new Income("a", 5, d, "x", "  ", ""), IllegalArgumentException.class));
        check("blank payment method rejected", throwsType(() -> new Expense("a", 5, d, "x", null, ""), IllegalArgumentException.class));
        check("| in note rejected", throwsType(() -> new Expense("a", 5, d, "x", "Cash", "a|b"), IllegalArgumentException.class));
        check("new line in note rejected", throwsType(() -> new Expense("a", 5, d, "x", "Cash", "a\nb"), IllegalArgumentException.class));
        check("| in category rejected", throwsType(() -> new Expense("a", 5, d, "x|y", "Cash", ""), IllegalArgumentException.class));

        exp.setAmount(20);
        check("setAmount", exp.getAmount() == 20);
        check("setAmount bad keeps old value", throwsType(() -> exp.setAmount(-1), InvalidAmountException.class) && exp.getAmount() == 20);
        exp.setDate(LocalDate.of(2026, 4, 1));
        exp.setCategory("Travel");
        exp.setNote("Bus");
        exp.setPaymentMethod("Card");
        check("other setters", exp.getDate().equals(LocalDate.of(2026, 4, 1)) && exp.getCategory().equals("Travel")
                && exp.getNote().equals("Bus") && exp.getPaymentMethod().equals("Card"));
        exp.setId("saved-id-7");
        check("setId", exp.getId().equals("saved-id-7"));
        inc.setSource("Bonus");
        check("setSource", inc.getSource().equals("Bonus"));
        check("bad setter keeps old value", throwsType(() -> exp.setCategory(""), IllegalArgumentException.class) && exp.getCategory().equals("Travel"));
        check("trims text", new Expense("  bob ", 5, d, " Food ", " Cash ", " hi ").getCategory().equals("Food"));

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println(failed == 0 ? "ALL GOOD" : "SOMETHING FAILED");
    }
}
