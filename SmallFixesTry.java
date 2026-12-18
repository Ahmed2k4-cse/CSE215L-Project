import java.time.*;
import java.util.*;

// Throwaway check for the small fixes to Person 1's classes (safe to delete later)
public class SmallFixesTry {
    static int passed = 0, failed = 0;
    static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
    public static void main(String[] args) throws Exception {
        LocalDate d = LocalDate.of(2026, 3, 5);
        YearMonth mar = YearMonth.of(2026, 3);
        TransactionManager m = new TransactionManager();

        Expense a = new Expense("a", 5, d, "Food", "Cash", "");
        Expense b = new Expense("a", 7, d, "food", "Cash", "");
        Expense c = new Expense("a", 3, d, "FOOD", "Cash", "");
        m.addTransaction(a); m.addTransaction(b); m.addTransaction(c);
        Map<String, Double> t = m.getTotalsByCategory("a", mar);
        check("Food/food/FOOD merge into one category", t.size() == 1);
        check("merged under the first spelling with the full total", t.containsKey("Food") && Math.abs(t.get("Food") - 15) < 0.0001);

        boolean dup = false;
        try { m.addTransaction(a); } catch (IllegalArgumentException e) { dup = true; }
        check("adding the same entry twice is refused", dup && m.getAll().size() == 3);
        m.addTransaction(null);
        check("adding null is still ignored", m.getAll().size() == 3);

        TransactionManager s = new TransactionManager();
        s.addTransaction(new Expense("a", 25, d, "Food", "Card", "Lunch"));
        s.addTransaction(new Expense("a", 3, d, "Food", "Cash", "Tea"));
        s.addTransaction(new Income("a", 100, d, "Gift", "Uncle", ""));
        check("text search no longer matches the amount", s.searchByText("a", "25").isEmpty());
        check("text search finds the note", s.searchByText("a", "lunch").size() == 1);
        check("text search finds the payment method", s.searchByText("a", "CARD").size() == 1);
        check("text search finds the income source", s.searchByText("a", "uncle").size() == 1);
        check("text search finds the category", s.searchByText("a", "gift").size() == 1);
        check("empty keyword still returns everything", s.searchByText("a", "").size() == 3);

        Income inc = new Income("a", 100, d, "Gift", "Uncle, \"Bob\"", "Birthday");
        Expense exp = new Expense("a", 5, d, "Food", "Cash", "Tea");
        check("csv header", Transaction.csvHeader().equals("id,username,amount,date,category,note,type,detail"));
        check("csv row has 8 columns and the source", inc.toCsvRow().endsWith(",INCOME,\"Uncle, \"\"Bob\"\"\""));
        check("csv row has the payment method", exp.toCsvRow().endsWith(",EXPENSE,\"Cash\""));
        check("csv row starts with the id", exp.toCsvRow().startsWith("\"" + exp.getId() + "\",\"a\",5.0,2026-03-05,"));

        Expense nullPay = new Expense("a", 5, d, "Food", null, null);
        Income nullSrc = new Income("a", 5, d, "Gift", null, null);
        check("null payment method becomes empty, not 'null'", nullPay.getPaymentMethod().equals("") && !nullPay.getDescription().contains("null"));
        check("null source becomes empty, not 'null'", nullSrc.getSource().equals("") && !nullSrc.getDescription().contains("null"));
        nullPay.setPaymentMethod(null); nullSrc.setSource(null);
        check("setters treat null as empty too", nullPay.getPaymentMethod().equals("") && nullSrc.getSource().equals(""));
        check("saved line still has 8 parts with empty detail", nullPay.toFileString().split("\\|", -1).length == 8);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println(failed == 0 ? "ALL GOOD" : "SOMETHING FAILED");
    }
}
