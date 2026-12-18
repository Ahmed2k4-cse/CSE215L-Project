import java.time.LocalDate;

// Turns a subscription bill into a real expense and moves the next due date forward.
// The plan is only an upcoming commitment until it is paid, so the cost is never counted twice.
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
    // The expense is created and stored first. Only if that works is the subscription renewed,
    // so a failure never moves the due date without recording the payment.
    public Expense markAsPaid(Subscription subscription, String method, LocalDate paidOn)
            throws InvalidAmountException {
        if (subscription == null) {
            throw new IllegalArgumentException("Choose a subscription to pay.");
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
        try {
            subscription.renew();
        } catch (RuntimeException e) {
            transactions.deleteTransaction(expense.getId());   // undo, so nothing is half done
            throw e;
        }
        return expense;
    }
}
