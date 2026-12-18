import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public class TransactionTest {
    public static void main(String[] args) {
        try {
            TransactionManager manager = new TransactionManager();

            Income salary = new Income("mir", 30000, LocalDate.of(2026, 12, 1),
                    "Salary", "Part-time job", "December salary");
            Expense food = new Expense("mir", 2500, LocalDate.of(2026, 12, 3),
                    "Food", "Cash", "Groceries");
            Expense transport = new Expense("mir", 800, LocalDate.of(2026, 12, 5),
                    "Transport", "Card", "Bus and ride share");

            manager.addTransaction(salary);
            manager.addTransaction(food);
            manager.addTransaction(transport);

            System.out.println("All transactions:");
            for (Transaction t : manager.getByUser("mir")) {
                System.out.println(t.getDescription());
            }

            System.out.println("\nSearch by category Food:");
            List<Transaction> found = manager.searchByCategory("mir", "Food");
            for (Transaction t : found) {
                System.out.println(t.getDescription());
            }

            YearMonth month = YearMonth.of(2026, 12);
            System.out.println("\nTotal income: " + manager.getTotalIncome("mir", month));
            System.out.println("Total expenses: " + manager.getTotalExpenses("mir", month));
            System.out.println("Balance: " + manager.getBalance("mir", month));

            System.out.println("\nExpense totals by category:");
            Map<String, Double> totals = manager.getTotalsByCategory("mir", month);
            for (String category : totals.keySet()) {
                System.out.println(category + ": " + totals.get(category));
            }

            CategoryManager categories = new CategoryManager();
            categories.addCategory("mir", "Freelancing", false);
            System.out.println("\nIncome categories: " + categories.getCategories("mir", false));

            System.out.println("\nCSV example:");
            System.out.println(salary.toCsvRow());

            System.out.println("\nFile format example:");
            System.out.println(food.toFileString());

        } catch (InvalidAmountException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
