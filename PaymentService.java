import java.time.LocalDate;

// Records a subscription bill as an expense and marks it paid without moving its due date.
public class PaymentService {

    private final TransactionManager transactions;

    public PaymentService(TransactionManager transactions) {
        if (transactions == null) {
            throw new IllegalArgumentException("TransactionManager is required.");
        }
        this.transactions = transactions;
    }

    // Pays the bill today
    public Expense markAsPaid(Subscription subscription, String method) throws InvalidAmountException {
        return markAsPaid(subscription, method, LocalDate.now());
    }

    // The expense is dated on the day of payment.
    // The expense is recorded first, then the subscription is marked paid.
    public Expense markAsPaid(Subscription subscription, String method, LocalDate paidOn)
            throws InvalidAmountException {
        if (subscription == null) {
            throw new IllegalArgumentException("Choose a subscription to pay.");
        }
        if (subscription.isPaid()) {
            throw new IllegalArgumentException("This bill is already marked as paid.");
        }
        if (method == null || method.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method cannot be empty.");
        }
        if (paidOn == null) {
            throw new IllegalArgumentException("Payment date cannot be empty.");
        }
        Expense expense = new Expense(subscription.getUsername(), subscription.getPrice(), paidOn,
                subscription.getCategory(), method.trim(), "Subscription: " + subscription.getName());
        transactions.addTransaction(expense);
        subscription.markPaid();
        return expense;
    }
}
